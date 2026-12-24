import Foundation
import UIKit
import DotLottie

/// A thin Objective-C friendly wrapper around the LottieFiles DotLottieAnimation player for
/// NativeScript. dotlottie-ios is pure Swift, so the NativeScript runtime cannot call it directly.
///
/// The selectors use bare colons (`setSegment::`) so the JavaScript names match the Android
/// wrapper (org.nativescript.dotlottie.NSDotLottieView) exactly. Lists and objects cross the
/// bridge as JSON strings.
@objc(NSCDotLottieView)
public class NSCDotLottieView: UIView {

    /// Receives every player and state machine event. The payload is a JSON object, or nil.
    @objc public var onEvent: ((String, String?) -> Void)?

    /// onFrame and onRender fire on every frame, so they are only sent when asked for.
    fileprivate var frameEventsEnabled: Bool = false

    @objc(setFrameEvents:)
    public func setFrameEvents(_ enabled: Bool) {
        frameEventsEnabled = enabled
    }

    private var animation: DotLottieAnimation?
    private var displayLink: CADisplayLink?
    private var lastTick: CFTimeInterval = 0
    private var renderSize: (Int, Int) = (0, 0)
    private var touchStart: CGPoint?
    private var observer: PlayerObserver?
    private var stateMachineObserver: MachineObserver?
    private var pendingLoad: (() -> Void)?
    private var loadSource: ((AnimationConfig) -> DotLottieAnimation?)?

    private var autoplay = true
    private var loop = false
    private var loopCount = 0
    private var speed: Float = 1
    private var playMode = 0
    private var useFrameInterpolation = false
    private var themeId = ""
    private var themeData: String?
    private var marker = ""
    private var stateMachineId = ""
    private var animationId = ""
    private var segment: (Float, Float)?
    private var layoutFit: Fit = .contain
    private var alignX: Float = 0.5
    private var alignY: Float = 0.5
    private var slots: String?

    /// Set when the app asked for no theme or no state machine, so the file's own must not be used.
    private var themeCleared = false
    private var stateMachineCleared = false

    /// Whether the state machine that runs is the file's initial one, started without the app asking.
    private var fileStateMachineStarted = false

    /// What the current file says to start with. The player parses the manifest on every call, so
    /// this is read once per load, when first needed.
    private var cachedDefaults: (themes: [String: String], stateMachine: String)?

    /// The animation the theme was last chosen for, to see when a state machine switches.
    private var shownAnimation = ""

    /// How many of the next frames still have the old theme, and are not shown.
    private var staleFrames = 0

    /// Whether the options were applied to the current player. Until then nothing is drawn, so the
    /// first frame already has the theme. The load event also comes on every change of animation.
    private var prepared = false

    /// Load events of the player for a load that was already reported. Starting a state machine drops them.
    private var loadEventsToSkip = 0

    /// The last of play, pause, stop and complete that the app was told.
    private var reported = ""

    public override init(frame: CGRect) {
        super.init(frame: frame)
        backgroundColor = .clear
        clipsToBounds = true
        layer.contentsGravity = .resize
    }

    required init?(coder: NSCoder) {
        fatalError("init(coder:) has not been implemented")
    }

    deinit {
        tearDown()
    }

    public override func layoutSubviews() {
        super.layoutSubviews()
        resizeRenderer()
    }

    public override func didMoveToWindow() {
        super.didMoveToWindow()
        updateDisplayLink()
    }

    // The SDK's UIKit view never redraws and its SwiftUI view stops ticking when hosted
    // outside a view controller, so this view runs its own frame loop: each display frame
    // advances the player and puts the frame it renders into this view's layer.

    /// The player renders at the view's size in pixels, so fit and align apply to the view.
    /// The first resize waits for the theme, because it is what makes the player draw with it.
    private func resizeRenderer() {
        guard let animation = animation, prepared else { return }
        let scale = window?.screen.scale ?? UIScreen.main.scale
        let width = Int((bounds.width * scale).rounded())
        let height = Int((bounds.height * scale).rounded())
        guard width > 0, height > 0, (width, height) != renderSize else { return }
        renderSize = (width, height)
        animation.resize(width: width, height: height)
        if let image = animation.frameImage() {
            show(image)
        }
    }

    private func updateDisplayLink() {
        if window != nil && animation != nil {
            guard displayLink == nil else { return }
            let link = CADisplayLink(target: DisplayLinkTarget(owner: self), selector: #selector(DisplayLinkTarget.onFrame(_:)))
            link.add(to: .main, forMode: .common)
            displayLink = link
            lastTick = 0
        } else {
            displayLink?.invalidate()
            displayLink = nil
        }
    }

    fileprivate func tick(_ link: CADisplayLink) {
        guard let animation = animation, prepared, renderSize.0 > 0 else { return }
        let now = link.timestamp
        let milliseconds = lastTick == 0 ? Float(0) : Float((now - lastTick) * 1000)
        lastTick = now
        // tick returns an image only when the frame changed.
        let image = animation.tick(milliseconds: milliseconds)
        if stateMachineChangedTheme() {
            staleFrames = 1
        } else if staleFrames > 0 {
            staleFrames -= 1
        } else if let image = image {
            show(image)
        }
    }

    /// The player takes in a new theme when it draws, but shows it only once the frame number
    /// changes. So the next frame is left out, and when nothing plays, this goes one frame away and back.
    private func themeDidChange() {
        guard let animation = animation, prepared, renderSize.0 > 0 else { return }
        if animation.isPlaying() {
            staleFrames = 1
            return
        }
        _ = animation.frameImage()
        let frame = animation.currentFrame()
        _ = animation.setFrame(frame: frame >= 1 ? frame - 1 : frame + 1)
        _ = animation.setFrame(frame: frame)
        if let image = animation.frameImage() {
            show(image)
        }
    }

    /// The player's images all point at one pixel buffer that it draws over, so the layer
    /// would keep showing whichever frame it uploaded first. Give it a copy of the pixels.
    private func show(_ image: CGImage) {
        guard let pixels = image.dataProvider?.data,
              let provider = CGDataProvider(data: pixels),
              let copy = CGImage(
                width: image.width,
                height: image.height,
                bitsPerComponent: image.bitsPerComponent,
                bitsPerPixel: image.bitsPerPixel,
                bytesPerRow: image.bytesPerRow,
                space: image.colorSpace ?? CGColorSpaceCreateDeviceRGB(),
                bitmapInfo: image.bitmapInfo,
                provider: provider,
                decode: nil,
                shouldInterpolate: false,
                intent: .defaultIntent)
        else {
            layer.contents = image
            return
        }
        layer.contents = copy
    }

    // MARK: Touches

    // State machines react to pointer events, given in the player's pixels.
    private func post(_ make: (Float, Float) -> Event, _ touches: Set<UITouch>) {
        guard let animation = animation, animation.isStateMachineRunning(), let touch = touches.first else { return }
        let point = touch.location(in: self)
        let scale = window?.screen.scale ?? UIScreen.main.scale
        animation.stateMachinePostEvent(make(Float(point.x * scale), Float(point.y * scale)))
    }

    public override func touchesBegan(_ touches: Set<UITouch>, with event: UIEvent?) {
        touchStart = touches.first?.location(in: self)
        post({ .pointerDown(x: $0, y: $1) }, touches)
        super.touchesBegan(touches, with: event)
    }

    public override func touchesMoved(_ touches: Set<UITouch>, with event: UIEvent?) {
        post({ .pointerMove(x: $0, y: $1) }, touches)
        super.touchesMoved(touches, with: event)
    }

    public override func touchesEnded(_ touches: Set<UITouch>, with event: UIEvent?) {
        post({ .pointerUp(x: $0, y: $1) }, touches)
        // A touch that ends within 10 points of where it began is a click.
        if let start = touchStart, let end = touches.first?.location(in: self),
           hypot(end.x - start.x, end.y - start.y) < 10 {
            post({ .click(x: $0, y: $1) }, touches)
        }
        touchStart = nil
        super.touchesEnded(touches, with: event)
    }

    public override func touchesCancelled(_ touches: Set<UITouch>, with event: UIEvent?) {
        post({ .pointerUp(x: $0, y: $1) }, touches)
        touchStart = nil
        super.touchesCancelled(touches, with: event)
    }

    // MARK: Events

    fileprivate func emit(_ name: String, _ payload: [String: Any]? = nil) {
        var json: String?
        if let payload = payload,
           let data = try? JSONSerialization.data(withJSONObject: payload),
           let text = String(data: data, encoding: .utf8) {
            json = text
        }
        if Thread.isMainThread {
            onEvent?(name, json)
        } else {
            DispatchQueue.main.async { [weak self] in self?.onEvent?(name, json) }
        }
    }

    fileprivate func playerSentLoad() {
        if loadEventsToSkip > 0 {
            loadEventsToSkip -= 1
            return
        }
        reported = ""
        playerDidLoad()
        emit("load")
    }

    /// keepPlayback makes the player send events that change nothing, and the app is not told those.
    fileprivate func playbackEvent(_ name: String) {
        guard let animation = animation else { return }
        let isNews: Bool
        switch name {
        case "play": isNews = animation.isPlaying() && reported != name
        case "pause": isNews = animation.isPaused() && reported != name
        case "stop": isNews = animation.isStopped() && (reported == "play" || reported == "pause")
        default: isNews = true
        }
        guard isNews else { return }
        reported = name
        emit(name)
    }

    /// The player does not apply every AnimationConfig field to a .lottie file (loop, for
    /// one, is lost), so every option is set again once it has loaded, as on Android.
    ///
    /// The state machine starts last. From then on its states set the loop, speed, mode and segment,
    /// and it goes back to the options it found when it stops.
    fileprivate func playerDidLoad() {
        guard let animation = animation else { return }
        if prepared {
            animationDidChange()
            return
        }
        prepared = true
        if !animationId.isEmpty && animation.activeAnimationId() != animationId {
            if (try? animation.loadAnimationById(animationId)) != nil { loadEventsToSkip += 1 }
        }
        applyPlaybackOptions()
        applyTheme()
        if let slots = slots {
            _ = animation.setSlots(slots)
        }
        shownAnimation = animation.activeAnimationId()
        let machine = wantedStateMachine()
        if !machine.isEmpty && animation.stateMachineLoad(id: machine) {
            loadEventsToSkip = 0
            reported = ""
            _ = animation.stateMachineStart()
            fileStateMachineStarted = stateMachineId.isEmpty
            _ = stateMachineChangedTheme()
        }
        resizeRenderer()
    }

    /// The app switched to another animation in the file.
    private func animationDidChange() {
        guard let animation = animation, !animation.isStateMachineRunning() else { return }
        applyPlaybackOptions()
        applyTheme()
        if let slots = slots {
            _ = animation.setSlots(slots)
        }
    }

    /// Only for a loaded file: before that there is no manifest.
    private var fileDefaults: (themes: [String: String], stateMachine: String) {
        if let known = cachedDefaults { return known }
        let manifest = animation?.manifest()
        var themes: [String: String] = [:]
        for item in manifest?.animations ?? [] {
            if let theme = item.initialTheme, !theme.isEmpty { themes[item.id] = theme }
        }
        let defaults = (themes: themes, stateMachine: manifest?.initial?.stateMachine ?? "")
        cachedDefaults = defaults
        return defaults
    }

    /// The theme the current animation should have: the one the app set, or else its initial theme.
    private func wantedTheme() -> String {
        if themeData != nil || themeCleared { return "" }
        if !themeId.isEmpty { return themeId }
        guard let animation = animation, !fileDefaults.themes.isEmpty else { return "" }
        return fileDefaults.themes[animation.activeAnimationId()] ?? ""
    }

    /// The state machine the app set, or else the file's initial one. That one does not start when the
    /// app picked an animation itself, or does not want the file to play on its own.
    private func wantedStateMachine() -> String {
        if !stateMachineId.isEmpty { return stateMachineId }
        if stateMachineCleared || !autoplay || !animationId.isEmpty { return "" }
        return fileDefaults.stateMachine
    }

    /// Puts the theme on the current animation that it should have, or takes it off.
    private func applyTheme() {
        guard let animation = animation else { return }
        let theme = wantedTheme()
        if let themeData = themeData {
            _ = animation.setThemeData(themeData)
        } else if !theme.isEmpty {
            _ = animation.setTheme(theme)
        } else if !animation.activeThemeId().isEmpty {
            _ = animation.resetTheme()
        }
    }

    /// A state machine takes the theme off when it switches to another animation. This applies the
    /// initial theme of the new one, unless the state has set a theme itself. The player sends no
    /// event for the switch, so this runs on every frame, but only for files with initial themes.
    private func stateMachineChangedTheme() -> Bool {
        guard let animation = animation, themeId.isEmpty, !fileDefaults.themes.isEmpty,
              animation.isStateMachineRunning() else { return false }
        let current = animation.activeAnimationId()
        if current == shownAnimation { return false }
        shownAnimation = current
        guard animation.activeThemeId().isEmpty else { return false }
        let theme = wantedTheme()
        return !theme.isEmpty && animation.setTheme(theme)
    }

    private func applyPlaybackOptions() {
        keepPlayback { animation in
            animation.setLoop(loop: loop)
            animation.setLoopCount(loopCount)
            animation.setSpeed(speed: speed)
            animation.setMode(mode: modeOf(playMode))
            animation.setFrameInterpolation(useFrameInterpolation)
            animation.setLayout(layout: Layout(fit: layoutFit, alignX: alignX, alignY: alignY))
            if let segment = segment {
                animation.setSegments(segments: segment)
            }
            if !marker.isEmpty {
                animation.setMarker(marker: marker)
            }
        }
    }

    /// Every setter of the player sends the autoplay option too, and that starts an animation that is
    /// not playing or pauses one that is. This puts playback back to what it was.
    private func keepPlayback(_ change: (DotLottieAnimation) -> Void) {
        guard let animation = animation else { return }
        let playing = animation.isPlaying()
        let paused = animation.isPaused()
        let frame = animation.currentFrame()
        change(animation)
        if animation.isPlaying() == playing { return }
        if playing {
            _ = animation.play()
        } else if paused {
            _ = animation.pause()
        } else {
            _ = animation.stop()
            _ = animation.setFrame(frame: frame)
        }
    }

    // MARK: Loading

    /// Loads a .lottie or .json file from an http(s) URL.
    @objc(loadUrl:)
    public func loadUrl(_ url: String) {
        load { DotLottieAnimation(webURL: url, config: $0) }
    }

    /// Loads a .lottie or .json file from an absolute path on the device.
    @objc(loadFile:)
    public func loadFile(_ path: String) {
        guard let data = FileManager.default.contents(atPath: path) else {
            emit("loadError", ["message": "Cannot read \(path)"])
            return
        }
        loadData(data)
    }

    /// Loads a file from the app bundle by name, with or without its extension.
    @objc(loadAsset:)
    public func loadAsset(_ name: String) {
        let base = (name as NSString).deletingPathExtension
        load { DotLottieAnimation(fileName: base, config: $0) }
    }

    /// Loads Lottie JSON text.
    @objc(loadJson:)
    public func loadJson(_ json: String) {
        load { DotLottieAnimation(animationData: json, config: $0) }
    }

    /// Loads the bytes of a .lottie (ZIP) or .json file.
    @objc(loadData:)
    public func loadData(_ data: Data) {
        // A .lottie file is a ZIP archive, which starts with "PK".
        let isZip = data.count > 1 && data[data.startIndex] == 0x50 && data[data.startIndex + 1] == 0x4B
        if isZip {
            load { DotLottieAnimation(dotLottieData: data, config: $0) }
        } else {
            load { DotLottieAnimation(lottieData: data, config: $0) }
        }
    }

    /// Loads the same source again, for example after the options changed.
    @objc public func reload() {
        guard let source = loadSource else { return }
        load(source)
    }

    private func load(_ make: @escaping (AnimationConfig) -> DotLottieAnimation?) {
        loadSource = make
        tearDown()

        var config = AnimationConfig()
        config.autoplay = autoplay
        config.loop = loop
        config.loopCount = loopCount
        config.mode = modeOf(playMode)
        config.speed = speed
        config.useFrameInterpolation = useFrameInterpolation
        config.segments = segment
        config.layout = Layout(fit: layoutFit, alignX: alignX, alignY: alignY)
        config.marker = marker
        config.themeId = themeId
        config.animationId = animationId

        guard let animation = make(config) else {
            emit("loadError", ["message": "Cannot create the player"])
            return
        }
        self.animation = animation

        let observer = PlayerObserver(owner: self)
        self.observer = observer
        animation.subscribe(observer: observer)

        let machineObserver = MachineObserver(owner: self)
        self.stateMachineObserver = machineObserver
        _ = animation.stateMachineSubscribe(machineObserver)

        renderSize = (0, 0)
        updateDisplayLink()

        // Loading from bundle or data happens in the initializer, before we could subscribe,
        // so the load event may already have been missed.
        if animation.isLoaded() {
            loadEventsToSkip = 1
            playerDidLoad()
            emit("load")
        } else if animation.error() {
            emit("loadError", ["message": animation.errorMessage()])
        }
    }

    private func tearDown() {
        if let animation = animation {
            if let observer = observer {
                animation.unsubscribe(observer: observer)
            }
            if let machineObserver = stateMachineObserver {
                _ = animation.stateMachineUnsubscribe(machineObserver)
            }
            if animation.isStateMachineRunning() {
                _ = animation.stateMachineStop()
            }
            _ = animation.stop()
        }
        displayLink?.invalidate()
        displayLink = nil
        layer.contents = nil
        animation = nil
        prepared = false
        staleFrames = 0
        cachedDefaults = nil
        loadEventsToSkip = 0
        reported = ""
        fileStateMachineStarted = false
        observer = nil
        stateMachineObserver = nil
    }

    private func modeOf(_ value: Int) -> Mode {
        switch value {
        case 1: return .reverse
        case 2: return .bounce
        case 3: return .reverseBounce
        default: return .forward
        }
    }

    private func modeIndex(_ mode: Mode) -> Int {
        switch mode {
        case .reverse: return 1
        case .bounce: return 2
        case .reverseBounce: return 3
        default: return 0
        }
    }

    private func fitOf(_ value: String) -> Fit {
        switch value {
        case "fill": return .fill
        case "cover": return .cover
        case "fit-width": return .fitWidth
        case "fit-height": return .fitHeight
        case "none": return .none
        default: return .contain
        }
    }

    private static func jsonString(_ value: Any) -> String? {
        guard JSONSerialization.isValidJSONObject(value),
              let data = try? JSONSerialization.data(withJSONObject: value) else { return nil }
        return String(data: data, encoding: .utf8)
    }

    // MARK: Playback

    @objc public func play() { _ = animation?.play() }
    @objc public func pause() { _ = animation?.pause() }
    @objc public func stop() { _ = animation?.stop() }
    /// dotlottie-ios has no freeze; pausing is the closest match.
    @objc public func freeze() { _ = animation?.pause() }
    @objc public func unfreeze() { _ = animation?.play() }

    // setFrame: would clash with UIView's frame setter.
    @objc(setCurrentFrame:)
    public func setCurrentFrame(_ frame: Float) { _ = animation?.setFrame(frame: frame) }

    @objc(setAutoplay:)
    public func setAutoplay(_ value: Bool) {
        autoplay = value
    }

    @objc(setLoop:)
    public func setLoop(_ value: Bool) {
        loop = value
        keepPlayback { $0.setLoop(loop: value) }
    }

    @objc(setLoopCount:)
    public func setLoopCount(_ value: Int) {
        loopCount = max(0, value)
        keepPlayback { $0.setLoopCount(loopCount) }
    }

    @objc(setSpeed:)
    public func setSpeed(_ value: Float) {
        speed = value
        keepPlayback { $0.setSpeed(speed: value) }
    }

    /// 0 forward, 1 reverse, 2 bounce, 3 reverse bounce.
    @objc(setPlayMode:)
    public func setPlayMode(_ value: Int) {
        playMode = value
        keepPlayback { $0.setMode(mode: modeOf(value)) }
    }

    @objc(setUseFrameInterpolation:)
    public func setUseFrameInterpolation(_ value: Bool) {
        useFrameInterpolation = value
        keepPlayback { $0.setFrameInterpolation(value) }
    }

    @objc(setSegment::)
    public func setSegment(_ start: Float, _ end: Float) {
        segment = (start, end)
        keepPlayback { $0.setSegments(segments: (start, end)) }
    }

    @objc public func resetSegment() {
        segment = nil
        guard let animation = animation, animation.isLoaded() else { return }
        keepPlayback { $0.setSegments(segments: (0, animation.totalFrames())) }
    }

    @objc(setMarker:)
    public func setMarker(_ value: String) {
        marker = value
        guard let animation = animation, animation.isLoaded() else { return }
        keepPlayback {
            if value.isEmpty {
                $0.setSegments(segments: (0, animation.totalFrames()))
            } else {
                $0.setMarker(marker: value)
            }
        }
    }

    /// fit: contain, fill, cover, fit-width, fit-height or none; align 0..1 on each axis.
    @objc(setLayout:::)
    public func setLayout(_ fit: String, _ x: Float, _ y: Float) {
        layoutFit = fitOf(fit)
        alignX = x
        alignY = y
        keepPlayback { $0.setLayout(layout: Layout(fit: layoutFit, alignX: x, alignY: y)) }
    }

    @objc(setAudioVolume:)
    public func setAudioVolume(_ volume: Float) { animation?.setAudioVolume(volume: volume) }

    /// Switches to another animation in the same .lottie file.
    @objc(loadAnimation:)
    public func loadAnimation(_ id: String) {
        animationId = id
        guard let animation = animation, animation.isLoaded() else { return }
        if fileStateMachineStarted { _ = stateMachineStop() }
        try? animation.loadAnimationById(id)
        // At once, so no frame has the old theme. The load event that follows applies themeData.
        if themeData == nil {
            applyTheme()
            shownAnimation = id
            themeDidChange()
        }
    }

    // MARK: Themes

    /// Applies a theme from the .lottie file; an empty id removes the theme, the file's initial one too.
    @objc(setTheme:)
    public func setTheme(_ id: String) {
        themeId = id
        themeData = nil
        themeCleared = id.isEmpty
        guard let animation = animation, animation.isLoaded() else { return }
        if id.isEmpty {
            _ = animation.resetTheme()
        } else {
            _ = animation.setTheme(id)
        }
        themeDidChange()
    }

    /// Applies a theme from its JSON text, not from the file.
    @objc(setThemeData:)
    public func setThemeData(_ json: String) {
        themeData = json
        themeId = ""
        themeCleared = false
        if let animation = animation, animation.isLoaded() {
            _ = animation.setThemeData(json)
            themeDidChange()
        }
    }

    @objc public func resetTheme() {
        themeId = ""
        themeData = nil
        themeCleared = true
        _ = animation?.resetTheme()
        themeDidChange()
    }

    // MARK: Slots

    /// Sets several slots at once from a JSON object keyed by slot id. Kept across reloads.
    @objc(setSlots:)
    public func setSlots(_ json: String) {
        slots = json
        _ = animation?.setSlots(json)
    }

    @objc(setSlot::)
    public func setSlot(_ id: String, _ json: String) -> Bool {
        animation?.setSlot(slotId: id, json: json) ?? false
    }

    /// r, g, b and a are 0..1. dotlottie-ios takes no alpha for colour slots, so a is ignored.
    @objc(setColorSlot:::::)
    public func setColorSlot(_ id: String, _ r: Float, _ g: Float, _ b: Float, _ a: Float) -> Bool {
        animation?.setColorSlot(slotId: id, r: r, g: g, b: b) ?? false
    }

    @objc(setScalarSlot::)
    public func setScalarSlot(_ id: String, _ value: Float) -> Bool {
        animation?.setScalarSlot(slotId: id, value: value) ?? false
    }

    @objc(setTextSlot::)
    public func setTextSlot(_ id: String, _ text: String) -> Bool {
        animation?.setTextSlot(slotId: id, text: text) ?? false
    }

    @objc(setVectorSlot:::)
    public func setVectorSlot(_ id: String, _ x: Float, _ y: Float) -> Bool {
        animation?.setVectorSlot(slotId: id, x: x, y: y) ?? false
    }

    @objc(setPositionSlot:::)
    public func setPositionSlot(_ id: String, _ x: Float, _ y: Float) -> Bool {
        animation?.setPositionSlot(slotId: id, x: x, y: y) ?? false
    }

    /// src is a file path or a data: URL.
    @objc(setImageSlot::)
    public func setImageSlot(_ id: String, _ src: String) -> Bool {
        guard let animation = animation else { return false }
        if src.hasPrefix("data:") {
            return animation.setImageSlotDataUrl(slotId: id, dataUrl: src)
        }
        return animation.setImageSlotPath(slotId: id, path: src)
    }

    @objc(clearSlot:)
    public func clearSlot(_ id: String) -> Bool {
        animation?.clearSlot(slotId: id) ?? false
    }

    @objc public func clearSlots() -> Bool {
        slots = nil
        return animation?.clearSlots() ?? false
    }

    @objc(resetSlot:)
    public func resetSlot(_ id: String) -> Bool {
        animation?.resetSlot(slotId: id) ?? false
    }

    @objc public func resetSlots() -> Bool {
        slots = nil
        return animation?.resetSlots() ?? false
    }

    @objc public func getSlotIds() -> String {
        NSCDotLottieView.jsonString(animation?.getSlotIds() ?? []) ?? "[]"
    }

    @objc(getSlotType:)
    public func getSlotType(_ id: String) -> String? {
        animation?.getSlotType(slotId: id)
    }

    @objc(getSlot:)
    public func getSlot(_ id: String) -> String? {
        animation?.getSlot(slotId: id)
    }

    @objc public func getSlots() -> String {
        animation?.getSlots() ?? "{}"
    }

    // MARK: State machines

    /// An empty id stops the state machine, and keeps the file's initial one from starting.
    @objc(setStateMachineId:)
    public func setStateMachineId(_ id: String) {
        stateMachineId = id
        stateMachineCleared = id.isEmpty
        fileStateMachineStarted = false
        guard let animation = animation, animation.isLoaded() else { return }
        // Stop the old one first: a state machine keeps the options it finds, to put them back later.
        if animation.isStateMachineRunning() {
            _ = animation.stateMachineStop()
            applyPlaybackOptions()
        }
        if !id.isEmpty && animation.stateMachineLoad(id: id) {
            loadEventsToSkip = 0
            reported = ""
            _ = animation.stateMachineStart()
        }
    }

    @objc(stateMachineLoad:)
    public func stateMachineLoad(_ id: String) -> Bool {
        fileStateMachineStarted = false
        return animation?.stateMachineLoad(id: id) ?? false
    }

    @objc(stateMachineLoadData:)
    public func stateMachineLoadData(_ json: String) -> Bool {
        fileStateMachineStarted = false
        return animation?.stateMachineLoadData(json) ?? false
    }

    @objc public func stateMachineStart() -> Bool {
        guard let animation = animation else { return false }
        loadEventsToSkip = 0
        reported = ""
        let started = animation.stateMachineStart()
        if started { emit("stateMachineStart") }
        return started
    }

    @objc public func stateMachineStop() -> Bool {
        fileStateMachineStarted = false
        guard let animation = animation else { return false }
        let stopped = animation.stateMachineStop()
        if stopped {
            // The options may have changed while it ran.
            applyPlaybackOptions()
            emit("stateMachineStop")
        }
        return stopped
    }

    @objc(stateMachineFire:)
    public func stateMachineFire(_ event: String) {
        animation?.stateMachineFire(event: event)
    }

    @objc(stateMachineSetNumericInput::)
    public func stateMachineSetNumericInput(_ key: String, _ value: Float) -> Bool {
        animation?.stateMachineSetNumericInput(key: key, value: value) ?? false
    }

    @objc(stateMachineSetStringInput::)
    public func stateMachineSetStringInput(_ key: String, _ value: String) -> Bool {
        animation?.stateMachineSetStringInput(key: key, value: value) ?? false
    }

    @objc(stateMachineSetBooleanInput::)
    public func stateMachineSetBooleanInput(_ key: String, _ value: Bool) -> Bool {
        animation?.stateMachineSetBooleanInput(key: key, value: value) ?? false
    }

    @objc(stateMachineResetInput:)
    public func stateMachineResetInput(_ key: String) -> Bool {
        animation?.stateMachineResetInput(key: key) ?? false
    }

    @objc(stateMachineOverrideState::)
    public func stateMachineOverrideState(_ state: String, _ immediate: Bool) -> Bool {
        animation?.stateMachineOverrideCurrentState(state, immediate: immediate) ?? false
    }

    @objc(stateMachineSetSeed:)
    public func stateMachineSetSeed(_ seed: Double) -> Bool {
        animation?.stateMachineSetSeed(UInt64(max(0, seed))) ?? false
    }

    @objc public func stateMachineCurrentState() -> String {
        animation?.stateMachineCurrentState() ?? ""
    }

    @objc public func stateMachineStatus() -> String {
        animation?.stateMachineStatus() ?? ""
    }

    @objc(getStateMachine:)
    public func getStateMachine(_ id: String) -> String? {
        guard let definition = animation?.getStateMachine(id), !definition.isEmpty else { return nil }
        return definition
    }

    /// The value as a one-item JSON array ([1], ["a"], [true]), or nil when the input does not exist.
    @objc(stateMachineGetInput:)
    public func stateMachineGetInput(_ key: String) -> String? {
        guard let animation = animation, let type = animation.stateMachineGetInputs()[key] else { return nil }
        let value: Any
        switch type.lowercased() {
        case "numeric": value = Double(animation.stateMachineGetNumericInput(key: key))
        case "boolean": value = animation.stateMachineGetBooleanInput(key: key)
        case "string": value = animation.stateMachineGetStringInput(key: key)
        default: return nil
        }
        return NSCDotLottieView.jsonString([value])
    }

    /// Every input name mapped to its type, as a JSON object.
    @objc public func stateMachineGetInputs() -> String {
        NSCDotLottieView.jsonString(animation?.stateMachineGetInputs() ?? [:]) ?? "{}"
    }

    // MARK: Read-only state

    @objc public func isLoaded() -> Bool { animation?.isLoaded() ?? false }
    @objc public func isPlaying() -> Bool { animation?.isPlaying() ?? false }
    @objc public func isPaused() -> Bool { animation?.isPaused() ?? false }
    @objc public func isStopped() -> Bool { animation?.isStopped() ?? true }
    @objc public func getTotalFrames() -> Float { animation?.totalFrames() ?? 0 }
    @objc public func getCurrentFrame() -> Float { animation?.currentFrame() ?? 0 }
    @objc public func getDuration() -> Float { animation?.duration() ?? 0 }
    @objc public func getSpeed() -> Float { animation?.speed() ?? speed }
    @objc public func getLoop() -> Bool { animation?.loop() ?? loop }
    @objc public func getLoopCount() -> Int { animation?.loopCount() ?? 0 }
    @objc public func getPlayMode() -> Int { animation.map { modeIndex($0.mode()) } ?? playMode }
    @objc public func getAudioVolume() -> Float { animation?.audioVolume() ?? 1 }
    /// The player's last error message, or an empty string.
    @objc public func getError() -> String {
        guard let animation = animation, animation.error() else { return "" }
        return animation.errorMessage()
    }
    @objc public func getActiveThemeId() -> String { animation?.activeThemeId() ?? "" }
    @objc public func getActiveAnimationId() -> String { animation?.activeAnimationId() ?? "" }

    @objc public func getSegment() -> String {
        let s = animation?.segments() ?? (0, 0)
        return NSCDotLottieView.jsonString([Double(s.0), Double(s.1)]) ?? "[0,0]"
    }

    /// [{name, time, duration}] as JSON, with time and duration in frames.
    @objc public func getMarkers() -> String {
        let markers = (animation?.markers() ?? []).map {
            ["name": $0.name, "time": Double($0.time), "duration": Double($0.duration)] as [String: Any]
        }
        return NSCDotLottieView.jsonString(markers) ?? "[]"
    }

    /// The .lottie manifest as JSON, or nil for a plain .json animation.
    @objc public func getManifest() -> String? {
        guard let m = animation?.manifest() else { return nil }
        var out: [String: Any] = [:]
        if let v = m.version { out["version"] = v }
        if let g = m.generator { out["generator"] = g }
        out["animations"] = m.animations.map { a -> [String: Any] in
            var o: [String: Any] = ["id": a.id]
            if let v = a.name { o["name"] = v }
            if let v = a.initialTheme { o["initialTheme"] = v }
            if let v = a.background { o["background"] = v }
            if let v = a.themes { o["themes"] = v }
            return o
        }
        if let themes = m.themes {
            out["themes"] = themes.map { t -> [String: Any] in
                var o: [String: Any] = ["id": t.id]
                if let n = t.name { o["name"] = n }
                return o
            }
        }
        if let machines = m.stateMachines {
            out["stateMachines"] = machines.map { s -> [String: Any] in
                var o: [String: Any] = ["id": s.id]
                if let n = s.name { o["name"] = n }
                return o
            }
        }
        if let initial = m.initial {
            var o: [String: Any] = [:]
            if let v = initial.animation { o["animation"] = v }
            if let v = initial.stateMachine { o["stateMachine"] = v }
            out["initial"] = o
        }
        return NSCDotLottieView.jsonString(out)
    }

    /// Stops playback and frees the native player. The view cannot be used afterwards.
    @objc public func destroy() {
        onEvent = nil
        loadSource = nil
        tearDown()
    }
}

private final class PlayerObserver: Observer {
    weak var owner: NSCDotLottieView?

    init(owner: NSCDotLottieView) {
        self.owner = owner
    }

    func onLoad() { owner?.playerSentLoad() }

    func onLoadError() { owner?.emit("loadError", ["message": "The animation could not be loaded"]) }
    func onPlay() { owner?.playbackEvent("play") }
    func onPause() { owner?.playbackEvent("pause") }
    func onStop() { owner?.playbackEvent("stop") }
    func onComplete() { owner?.playbackEvent("complete") }
    func onLoop(loopCount: UInt32) { owner?.emit("loop", ["loopCount": Int(loopCount)]) }

    func onFrame(frameNo: Float) {
        guard let owner = owner, owner.frameEventsEnabled else { return }
        owner.emit("frame", ["frameNo": Double(frameNo)])
    }

    func onRender(frameNo: Float) {
        guard let owner = owner, owner.frameEventsEnabled else { return }
        owner.emit("render", ["frameNo": Double(frameNo)])
    }
}

private final class MachineObserver: StateMachineObserver {
    weak var owner: NSCDotLottieView?

    init(owner: NSCDotLottieView) {
        self.owner = owner
    }

    func onTransition(previousState: String, newState: String) {
        owner?.emit("stateMachineTransition", ["previousState": previousState, "newState": newState])
    }

    func onStateEntered(enteringState: String) {
        owner?.emit("stateMachineStateEntered", ["state": enteringState])
    }

    func onStateExit(leavingState: String) {
        owner?.emit("stateMachineStateExit", ["state": leavingState])
    }
}

/// CADisplayLink keeps its target alive, so it holds the view weakly.
private final class DisplayLinkTarget: NSObject {
    weak var owner: NSCDotLottieView?

    init(owner: NSCDotLottieView) {
        self.owner = owner
    }

    @objc func onFrame(_ link: CADisplayLink) {
        guard let owner = owner else {
            link.invalidate()
            return
        }
        owner.tick(link)
    }
}
