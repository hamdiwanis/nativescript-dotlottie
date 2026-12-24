package org.nativescript.dotlottie

import android.content.Context
import android.graphics.Color
import android.graphics.PointF
import android.os.Handler
import android.os.Looper
import android.widget.FrameLayout
import com.dotlottie.dlplayer.Fit
import com.dotlottie.dlplayer.Mode
import com.lottiefiles.dotlottie.core.model.Config
import com.lottiefiles.dotlottie.core.util.DotLottieEventListener
import com.lottiefiles.dotlottie.core.util.DotLottieSource
import com.lottiefiles.dotlottie.core.util.StateMachineEventListener
import com.lottiefiles.dotlottie.core.widget.DotLottieAnimation
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.io.File
import java.util.concurrent.CancellationException

/**
 * A thin wrapper around the LottieFiles DotLottieAnimation view for NativeScript.
 *
 * It takes and returns only plain JVM types (String, Int, Float, Double, Boolean), so the
 * NativeScript runtime can call it without dealing with Kotlin unsigned types, default
 * arguments or lambdas. It keeps the playback options and applies them on every load, because
 * the underlying view drops calls made before the animation has loaded.
 *
 * The iOS side has a Swift class with the same method names (NSCDotLottieView).
 */
class NSDotLottieView(context: Context) : FrameLayout(context) {

    private companion object {
        /**
         * Every option setter of the player also puts back the theme in Config, which would undo a
         * theme set after the load, and slots with it. A theme that no file has is ignored instead.
         */
        const val KEEP_THEME = "nativescript-dotlottie:keep"
    }

    /** Receives every player and state machine event. The payload is a JSON object, or null. */
    interface Listener {
        fun onEvent(name: String, payload: String?)
    }

    var listener: Listener? = null

    /** onFrame and onRender fire on every frame, so they are only sent when asked for. */
    private var frameEventsEnabled: Boolean = false

    fun setFrameEvents(enabled: Boolean) {
        frameEventsEnabled = enabled
    }

    val player: DotLottieAnimation = DotLottieAnimation(context)

    private val mainHandler = Handler(Looper.getMainLooper())

    private var source: DotLottieSource? = null

    private var autoplay = true
    private var loop = false
    private var loopCount = 0
    private var speed = 1f
    private var playMode = 0
    private var useFrameInterpolation = false
    private var themeId = ""
    private var marker = ""
    private var stateMachineId = ""
    private var animationId = ""
    private var segmentStart = -1f
    private var segmentEnd = -1f
    private var fit = Fit.CONTAIN
    private var alignX = 0.5f
    private var alignY = 0.5f
    private var themeData: String? = null
    private var slots: String? = null

    /** Set when the app asked for no theme or no state machine, so the file's own must not be used. */
    private var themeCleared = false
    private var stateMachineCleared = false

    /** What the loaded file says to start with, kept because the player parses the manifest on every call. */
    private var fileDefaults: FileDefaults? = null

    /** themes maps an animation to its initial theme, when it has one. */
    private class FileDefaults(val themes: Map<String, String>, val stateMachine: String)

    /** Whether the state machine that runs is the file's initial one, started without the app asking. */
    private var fileStateMachineStarted = false

    /** Whether the options were applied to the current player. Its load event also comes on every change of animation. */
    private var prepared = false

    /** Load events of the player for a load that was already reported. */
    private var loadEventsToSkip = 0

    /** The last of play, pause, stop and complete that the app was told. */
    private var reported = ""

    private enum class Playback { PLAYING, PAUSED, STOPPED }

    private var playback = Playback.STOPPED
    private var frame = 0f

    /** Where playback was when the view left its window. The player it gets on its return starts from the beginning. */
    private var resume: Pair<Playback, Float>? = null

    /** The slots set one by one, to set them again on that player. */
    private val slotSetters = LinkedHashMap<String, () -> Boolean>()

    private val eventListener = object : DotLottieEventListener {
        override fun onLoad() {
            if (loadEventsToSkip > 0) {
                loadEventsToSkip--
                return
            }
            reported = ""
            onPlayerLoaded()
            emit("load", null)
        }
        override fun onLoadError(error: Throwable) {
            // A load that another one replaces, or whose view leaves the window, is cancelled and has not failed.
            if (error is CancellationException) return
            emit("loadError", JSONObject().put("message", error.message ?: error.toString()))
        }
        override fun onPlay() = onPlaybackEvent("play")
        override fun onPause() = onPlaybackEvent("pause")
        override fun onStop() = onPlaybackEvent("stop")
        override fun onComplete() = onPlaybackEvent("complete")
        override fun onFreeze() = emit("freeze", null)
        override fun onUnFreeze() = emit("unfreeze", null)
        override fun onDestroy() {
            if (prepared) resume = Pair(playback, frame)
            startOver()
            emit("destroy", null)
        }
        override fun onLoop(loopCount: Int) = emit("loop", JSONObject().put("loopCount", loopCount))
        override fun onFrame(frame: Float) {
            this@NSDotLottieView.frame = frame
            if (frameEventsEnabled) emit("frame", JSONObject().put("frameNo", frame.toDouble()))
        }
        override fun onRender(frameNo: Float) {
            if (frameEventsEnabled) emit("render", JSONObject().put("frameNo", frameNo.toDouble()))
        }
    }

    private val stateMachineListener = object : StateMachineEventListener {
        override fun onStart() = emit("stateMachineStart", null)
        override fun onStop() = emit("stateMachineStop", null)
        override fun onStateEntered(enteringState: String) =
            emit("stateMachineStateEntered", JSONObject().put("state", enteringState))
        override fun onStateExit(leavingState: String) =
            emit("stateMachineStateExit", JSONObject().put("state", leavingState))
        override fun onTransition(previousState: String, newState: String) =
            emit("stateMachineTransition", JSONObject().put("previousState", previousState).put("newState", newState))
        override fun onBooleanInputValueChange(inputName: String, oldValue: Boolean, newValue: Boolean) =
            emit("stateMachineInputChange", JSONObject().put("inputName", inputName).put("type", "boolean").put("oldValue", oldValue).put("newValue", newValue))
        override fun onNumericInputValueChange(inputName: String, oldValue: Float, newValue: Float) =
            emit("stateMachineInputChange", JSONObject().put("inputName", inputName).put("type", "numeric").put("oldValue", oldValue.toDouble()).put("newValue", newValue.toDouble()))
        override fun onStringInputValueChange(inputName: String, oldValue: String, newValue: String) =
            emit("stateMachineInputChange", JSONObject().put("inputName", inputName).put("type", "string").put("oldValue", oldValue).put("newValue", newValue))
        override fun onInputFired(inputName: String) =
            emit("stateMachineInputFired", JSONObject().put("inputName", inputName))
        override fun onCustomEvent(message: String) =
            emit("stateMachineCustomEvent", JSONObject().put("message", message))
        override fun onError(message: String) =
            emit("stateMachineError", JSONObject().put("message", message))
    }

    init {
        addView(player, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        player.addEventListener(eventListener)
    }

    /** keepPlayback makes the player send events that change nothing, and the app is not told those. */
    private fun onPlaybackEvent(name: String) {
        notePlayback()
        val isNews = when (name) {
            "play" -> playback == Playback.PLAYING && reported != name
            "pause" -> playback == Playback.PAUSED && reported != name
            "stop" -> playback == Playback.STOPPED && (reported == "play" || reported == "pause")
            else -> true
        }
        if (!isNews) return
        reported = name
        emit(name, null)
    }

    private fun emit(name: String, payload: JSONObject?) {
        val l = listener ?: return
        val json = payload?.toString()
        if (Looper.myLooper() == Looper.getMainLooper()) {
            l.onEvent(name, json)
        } else {
            mainHandler.post { listener?.onEvent(name, json) }
        }
    }

    // region Loading

    /** Loads a .lottie or .json file from an http(s) URL. */
    fun loadUrl(url: String) = load(DotLottieSource.Url(url))

    /** Loads a .lottie or .json file from an absolute path on the device. */
    fun loadFile(path: String) {
        val bytes = try {
            File(path).readBytes()
        } catch (e: Exception) {
            emit("loadError", JSONObject().put("message", "Cannot read $path: ${e.message}"))
            return
        }
        loadData(bytes)
    }

    /** Loads a file from the APK assets folder, e.g. "anim.lottie". */
    fun loadAsset(path: String) = load(DotLottieSource.Asset(path))

    /** Loads Lottie JSON text. */
    fun loadJson(json: String) = load(DotLottieSource.Json(json))

    /** Loads the bytes of a .lottie (ZIP) or .json file. */
    fun loadData(data: ByteArray) {
        // The player reads Data only as a .lottie file, which is a ZIP archive and starts with "PK".
        val isZip = data.size > 1 && data[0] == 'P'.code.toByte() && data[1] == 'K'.code.toByte()
        load(if (isZip) DotLottieSource.Data(data) else DotLottieSource.Json(String(data, Charsets.UTF_8)))
    }

    /** Loads the same source again, for example after the options changed. */
    fun reload() {
        source?.let { load(it) }
    }

    private fun load(newSource: DotLottieSource) {
        source = newSource
        startOver()
        resume = null
        slotSetters.clear()
        val builder = Config.Builder()
            .source(newSource)
            .autoplay(autoplay)
            .loop(loop)
            .loopCount(loopCount.coerceAtLeast(0).toUInt())
            .speed(speed)
            .playMode(modeOf(playMode))
            .useFrameInterpolation(useFrameInterpolation)
            .marker(marker)
            .layout(fit, Pair(alignX, alignY))
            .themeId(KEEP_THEME)
        player.load(builder.build())
    }

    /** Before a new player loads the file: hides it until it has its theme and state. */
    private fun startOver() {
        prepared = false
        fileDefaults = null
        fileStateMachineStarted = false
        loadEventsToSkip = 0
        reported = ""
        player.alpha = 0f
    }

    private fun readDefaults() {
        val manifest = player.manifest()
        fileDefaults = FileDefaults(
            manifest?.animations.orEmpty().associate { it.id to it.initialTheme.orEmpty() }.filterValues { it.isNotEmpty() },
            manifest?.initial?.stateMachine.orEmpty(),
        )
    }

    /** The theme an animation should have: the one the app set, or else the animation's initial theme. */
    private fun wantedTheme(animation: String): String = when {
        themeData != null || themeCleared -> ""
        themeId.isNotEmpty() -> themeId
        else -> fileDefaults?.themes?.get(animation).orEmpty()
    }

    /**
     * The state machine the app set, or else the file's initial one. That one does not start when the
     * app picked an animation itself, or does not want the file to play on its own.
     */
    private fun wantedStateMachine(): String = when {
        stateMachineId.isNotEmpty() -> stateMachineId
        stateMachineCleared || !autoplay || animationId.isNotEmpty() -> ""
        else -> fileDefaults?.stateMachine.orEmpty()
    }

    /**
     * Applies the options once the player exists. Config cannot carry them all, and the player drops
     * the theme in it. The view also rebuilds its player from the original Config when it is
     * attached to a window again, so options changed since the load are applied here too.
     *
     * A state machine takes over the loop, speed, mode and segment, so it starts last.
     */
    private fun onPlayerLoaded() {
        if (prepared) {
            onAnimationChanged()
            return
        }
        prepared = true
        readDefaults()
        player.removeStateMachineEventListener(stateMachineListener)
        player.addStateMachineEventListener(stateMachineListener)
        if (animationId.isNotEmpty() && animationId != player.activeAnimationId) {
            player.loadAnimation(animationId)
            if (animationId == player.activeAnimationId) loadEventsToSkip++
        }
        applyPlaybackOptions()
        applyTheme()
        slots?.let { player.setSlots(it) }
        slotSetters.values.forEach { it() }
        val machine = wantedStateMachine()
        if (machine.isNotEmpty() && player.stateMachineLoad(machine)) {
            player.stateMachineStart()
            fileStateMachineStarted = stateMachineId.isEmpty()
        }
        val resumed = resume
        resume = null
        if (resumed != null && !isStateMachineRunning()) continueFrom(resumed.first, resumed.second)
        notePlayback()
        // The player has already drawn a frame without all this. It needs another to take in a theme,
        // one more when a state machine starts, and puts what it draws on screen a frame later.
        val themed = themeData != null || slots != null || slotSetters.isNotEmpty() || player.activeThemeId.isNotEmpty()
        val asOpened = !themed && resumed == null && animationId.isEmpty() && segmentStart < 0 && marker.isEmpty() && playMode == 0
        if (themed) redrawIfStill()
        val hidden = when {
            machine.isNotEmpty() -> 4
            asOpened -> 0
            themed && !player.isPlaying -> 6
            else -> 3
        }
        afterFrames(hidden) { if (prepared) player.alpha = 1f }
    }

    private fun notePlayback() {
        playback = when {
            player.isPlaying -> Playback.PLAYING
            player.isPaused -> Playback.PAUSED
            else -> Playback.STOPPED
        }
    }

    private fun continueFrom(state: Playback, frame: Float) {
        when (state) {
            Playback.PLAYING -> player.play()
            Playback.PAUSED -> player.pause()
            Playback.STOPPED -> player.stop()
        }
        player.setFrame(frame)
    }

    /**
     * The player takes in a new theme when it draws, but shows it only once the frame number
     * changes, which it never does when nothing plays. So this goes one frame away and back.
     */
    private fun redrawIfStill() {
        if (player.isPlaying) return
        afterFrames(3) {
            if (prepared && !player.isPlaying) {
                val frame = player.currentFrame
                player.setFrame(if (frame >= 1f) frame - 1f else frame + 1f)
                player.setFrame(frame)
            }
        }
    }

    private fun afterFrames(count: Int, action: () -> Unit) {
        if (count == 0) action() else player.postOnAnimation { afterFrames(count - 1, action) }
    }

    /** The app or a state machine switched to another animation in the file. */
    private fun onAnimationChanged() {
        if (isStateMachineRunning()) {
            slotSetters.clear()
            applyInitialTheme()
            return
        }
        applyPlaybackOptions()
        applyTheme()
        slots?.let { player.setSlots(it) }
    }

    /** Puts the theme on the current animation that it should have, or takes it off. */
    private fun applyTheme() {
        val data = themeData
        val theme = wantedTheme(player.activeAnimationId)
        if (data != null) {
            player.setThemeData(data)
        } else if (theme.isNotEmpty() && theme != player.activeThemeId) {
            player.setTheme(theme)
        } else if (theme.isEmpty() && player.activeThemeId.isNotEmpty()) {
            player.resetTheme()
        }
    }

    /**
     * A state machine takes the theme off when it switches to another animation. This applies the
     * initial theme of the new one, unless the state has set a theme itself.
     */
    private fun applyInitialTheme() {
        if (themeId.isNotEmpty() || fileDefaults?.themes.isNullOrEmpty() || player.activeThemeId.isNotEmpty()) return
        val theme = wantedTheme(player.activeAnimationId)
        if (theme.isNotEmpty()) player.setTheme(theme)
    }

    /**
     * Every setter of the player sends the autoplay option too, and that starts an animation that is
     * not playing or pauses one that is. This puts playback back to what it was.
     */
    private fun keepPlayback(change: () -> Unit) {
        val playing = player.isPlaying
        val paused = player.isPaused
        val frame = player.currentFrame
        change()
        if (player.isPlaying == playing) return
        when {
            playing -> player.play()
            paused -> player.pause()
            else -> {
                player.stop()
                player.setFrame(frame)
            }
        }
    }

    private fun applyPlaybackOptions() = keepPlayback {
        player.setLoop(loop)
        player.setSpeed(speed)
        player.setPlayMode(modeOf(playMode))
        player.setUseFrameInterpolation(useFrameInterpolation)
        player.setLayout(fit, Pair(alignX, alignY))
        player.setMarker(marker)
        if (segmentStart >= 0 && segmentEnd > segmentStart) {
            player.setSegment(segmentStart, segmentEnd)
        }
        // Last, because the setters above reset it to the value from the load.
        player.setLoopCount(loopCount.coerceAtLeast(0).toUInt())
    }

    private fun isStateMachineRunning(): Boolean =
        player.stateMachineStatus().let { it == "Running" || it == "Tweening" }

    /**
     * Every setter of the player sends all of its stored options, not just the one that changed.
     * While a state machine runs, that would undo what the current state has set. This stores the
     * values in use first, so a setter called after it changes one thing only.
     */
    private fun keepStateSettings() {
        if (!isStateMachineRunning()) return
        val stateLoop = player.loop
        val stateSpeed = player.speed
        val stateMode = player.playMode
        val stateInterpolation = player.useFrameInterpolation
        val stateSegment = player.segment
        val stateMarker = player.marker
        player.setLoop(stateLoop)
        player.setSpeed(stateSpeed)
        player.setPlayMode(stateMode)
        player.setUseFrameInterpolation(stateInterpolation)
        if (segmentStart >= 0) player.setSegment(stateSegment.first, stateSegment.second)
        player.setMarker(stateMarker)
    }

    private fun modeOf(value: Int): Mode = when (value) {
        1 -> Mode.REVERSE
        2 -> Mode.BOUNCE
        3 -> Mode.REVERSE_BOUNCE
        else -> Mode.FORWARD
    }

    private fun modeIndex(mode: Mode): Int = when (mode) {
        Mode.REVERSE -> 1
        Mode.BOUNCE -> 2
        Mode.REVERSE_BOUNCE -> 3
        else -> 0
    }

    private fun fitOf(value: String): Fit = when (value) {
        "fill" -> Fit.FILL
        "cover" -> Fit.COVER
        "fit-width" -> Fit.FIT_WIDTH
        "fit-height" -> Fit.FIT_HEIGHT
        "none" -> Fit.NONE
        else -> Fit.CONTAIN
    }

    // endregion

    // region Playback

    fun play() {
        player.play()
        notePlayback()
    }

    fun pause() {
        player.pause()
        notePlayback()
    }

    fun stop() {
        player.stop()
        notePlayback()
    }

    fun freeze() {
        player.freeze()
        notePlayback()
    }

    fun unfreeze() {
        player.unFreeze()
        notePlayback()
    }

    fun setCurrentFrame(frame: Float) = player.setFrame(frame)

    fun setAutoplay(value: Boolean) {
        autoplay = value
    }

    fun setLoop(value: Boolean) = keepPlayback {
        loop = value
        keepStateSettings()
        player.setLoop(value)
    }

    fun setLoopCount(value: Int) = keepPlayback {
        loopCount = value
        keepStateSettings()
        player.setLoopCount(value.coerceAtLeast(0).toUInt())
    }

    fun setSpeed(value: Float) = keepPlayback {
        speed = value
        keepStateSettings()
        player.setSpeed(value)
    }

    /** 0 forward, 1 reverse, 2 bounce, 3 reverse bounce. */
    fun setPlayMode(value: Int) = keepPlayback {
        playMode = value
        keepStateSettings()
        player.setPlayMode(modeOf(value))
    }

    fun setUseFrameInterpolation(value: Boolean) = keepPlayback {
        useFrameInterpolation = value
        keepStateSettings()
        player.setUseFrameInterpolation(value)
    }

    fun setSegment(start: Float, end: Float) = keepPlayback {
        keepStateSettings()
        segmentStart = start
        segmentEnd = end
        player.setSegment(start, end)
    }

    fun resetSegment() = keepPlayback {
        keepStateSettings()
        segmentStart = -1f
        segmentEnd = -1f
        if (player.isLoaded) player.setSegment(0f, player.totalFrames)
    }

    fun setMarker(value: String) = keepPlayback {
        marker = value
        if (player.isLoaded) {
            keepStateSettings()
            if (value.isEmpty()) player.setSegment(0f, player.totalFrames) else player.setMarker(value)
        }
    }

    /** fit: contain, fill, cover, fit-width, fit-height or none; align 0..1 on each axis. */
    fun setLayout(fitName: String, x: Float, y: Float) = keepPlayback {
        fit = fitOf(fitName)
        alignX = x
        alignY = y
        keepStateSettings()
        player.setLayout(fit, Pair(x, y))
    }

    fun setAudioVolume(volume: Float) = player.setAudioVolume(volume)

    /** Switches to another animation in the same .lottie file. */
    fun loadAnimation(id: String) {
        animationId = id
        if (!player.isLoaded) return
        if (fileStateMachineStarted) stateMachineStop()
        slotSetters.clear()
        player.loadAnimation(id)
        // At once, so no frame has the old theme. The load event that follows applies themeData.
        if (themeData == null) applyTheme()
    }

    // endregion

    // region Themes

    /** Applies a theme from the .lottie file; an empty id removes the theme, the file's initial one too. */
    fun setTheme(id: String) {
        themeId = id
        themeData = null
        themeCleared = id.isEmpty()
        if (player.isLoaded) {
            if (id != player.activeThemeId) slotSetters.clear()
            if (id.isEmpty()) player.resetTheme() else player.setTheme(id)
            redrawIfStill()
        }
    }

    /** Applies a theme from its JSON text, not from the file. */
    fun setThemeData(json: String) {
        themeData = json
        themeId = ""
        themeCleared = false
        if (player.isLoaded) {
            slotSetters.clear()
            player.setThemeData(json)
            redrawIfStill()
        }
    }

    fun resetTheme() {
        themeId = ""
        themeData = null
        themeCleared = true
        slotSetters.clear()
        player.resetTheme()
        redrawIfStill()
    }

    // endregion

    // region Slots

    /** Sets several slots at once from a JSON object keyed by slot id. Kept across reloads. */
    fun setSlots(json: String) {
        slots = json
        val ids = try { JSONObject(json).keys() } catch (_: JSONException) { null }
        ids?.forEach { slotSetters.remove(it) }
        player.setSlots(json)
    }

    private fun keepSlot(id: String, set: () -> Boolean): Boolean {
        val done = set()
        if (done) slotSetters[id] = set
        return done
    }

    fun setSlot(id: String, json: String): Boolean = keepSlot(id) { player.setSlot(id, json) }

    /** r, g, b and a are 0..1. */
    fun setColorSlot(id: String, r: Float, g: Float, b: Float, a: Float): Boolean =
        keepSlot(id) { player.setColorSlot(id, Color.argb(to255(a), to255(r), to255(g), to255(b))) }

    fun setScalarSlot(id: String, value: Float): Boolean = keepSlot(id) { player.setScalarSlot(id, value) }
    fun setTextSlot(id: String, text: String): Boolean = keepSlot(id) { player.setTextSlot(id, text) }
    fun setVectorSlot(id: String, x: Float, y: Float): Boolean = keepSlot(id) { player.setVectorSlot(id, PointF(x, y)) }
    fun setPositionSlot(id: String, x: Float, y: Float): Boolean = keepSlot(id) { player.setPositionSlot(id, PointF(x, y)) }
    fun setImageSlot(id: String, src: String): Boolean = keepSlot(id) { player.setImageSlotSrc(id, src) }
    fun clearSlot(id: String): Boolean = keepSlot(id) { player.clearSlot(id) }

    fun clearSlots(): Boolean {
        slots = null
        slotSetters.clear()
        return player.clearSlots()
    }

    fun resetSlot(id: String): Boolean = keepSlot(id) { player.resetSlot(id) }

    fun resetSlots(): Boolean {
        slots = null
        slotSetters.clear()
        return player.resetSlots()
    }

    fun getSlotIds(): String = JSONArray(player.getSlotIds()).toString()
    fun getSlotType(id: String): String? = player.getSlotType(id)
    fun getSlot(id: String): String? = player.getSlot(id)
    fun getSlots(): String = player.getSlots()

    private fun to255(v: Float): Int = (v.coerceIn(0f, 1f) * 255f + 0.5f).toInt()

    // endregion

    // region State machines

    /** An empty id stops the state machine, and keeps the file's initial one from starting. */
    fun setStateMachineId(id: String) {
        stateMachineId = id
        stateMachineCleared = id.isEmpty()
        if (!player.isLoaded) return
        // Stop the old one first: a state machine keeps the options it finds, to put them back later.
        stateMachineStop()
        if (id.isNotEmpty() && player.stateMachineLoad(id)) player.stateMachineStart()
    }

    fun stateMachineLoad(id: String): Boolean {
        fileStateMachineStarted = false
        return player.stateMachineLoad(id)
    }

    fun stateMachineLoadData(json: String): Boolean {
        fileStateMachineStarted = false
        return player.stateMachineLoadData(json)
    }

    fun stateMachineStart(): Boolean = player.stateMachineStart()
    fun stateMachineStop(): Boolean {
        fileStateMachineStarted = false
        if (!isStateMachineRunning()) return false
        val stopped = player.stateMachineStop()
        // The options may have changed while it ran.
        applyPlaybackOptions()
        return stopped
    }
    fun stateMachineFire(event: String) = player.stateMachineFireEvent(event)
    fun stateMachineSetNumericInput(key: String, value: Float): Boolean = player.stateMachineSetNumericInput(key, value)
    fun stateMachineSetStringInput(key: String, value: String): Boolean = player.stateMachineSetStringInput(key, value)
    fun stateMachineSetBooleanInput(key: String, value: Boolean): Boolean = player.stateMachineSetBooleanInput(key, value)
    fun stateMachineResetInput(key: String): Boolean = player.stateMachineResetInput(key)
    fun stateMachineOverrideState(state: String, immediate: Boolean): Boolean = player.stateMachineOverrideCurrentState(state, immediate)
    fun stateMachineSetSeed(seed: Double): Boolean = player.stateMachineSetSeed(seed.toLong())
    fun stateMachineCurrentState(): String = player.stateMachineCurrentState() ?: ""
    fun stateMachineStatus(): String = player.stateMachineStatus() ?: ""
    fun getStateMachine(id: String): String? = player.getStateMachine(id)

    /** The value as JSON (a number, string or boolean), or null when the input does not exist. */
    fun stateMachineGetInput(key: String): String? {
        val type = player.stateMachineGetInputs()[key] ?: return null
        val value: Any? = when (type.lowercase()) {
            "numeric" -> player.stateMachineGetNumericInput(key)?.toDouble()
            "boolean" -> player.stateMachineGetBooleanInput(key)
            "string" -> player.stateMachineGetStringInput(key)
            else -> null
        }
        return value?.let { JSONArray().put(it).toString() }
    }

    /** Every input name mapped to its type, as a JSON object. */
    fun stateMachineGetInputs(): String = JSONObject(player.stateMachineGetInputs() as Map<*, *>).toString()

    // endregion

    // region Read-only state

    fun isLoaded(): Boolean = player.isLoaded
    fun isPlaying(): Boolean = player.isPlaying
    fun isPaused(): Boolean = player.isPaused
    fun isStopped(): Boolean = player.isStopped
    fun getTotalFrames(): Float = player.totalFrames
    fun getCurrentFrame(): Float = player.currentFrame
    fun getDuration(): Float = player.duration
    fun getSpeed(): Float = player.speed
    fun getLoop(): Boolean = player.loop
    fun getLoopCount(): Int = player.loopCount.toInt()
    fun getPlayMode(): Int = modeIndex(player.playMode)
    fun getAudioVolume(): Float = player.audioVolume
    fun getActiveThemeId(): String = player.activeThemeId
    fun getActiveAnimationId(): String = player.activeAnimationId

    fun getSegment(): String {
        val s = player.segment
        return JSONArray().put(s.first.toDouble()).put(s.second.toDouble()).toString()
    }

    /** [{name, time, duration}] as JSON, with time and duration in frames. */
    fun getMarkers(): String {
        val out = JSONArray()
        player.markers.forEach {
            out.put(JSONObject().put("name", it.name).put("time", it.start.toDouble()).put("duration", (it.end - it.start).toDouble()))
        }
        return out.toString()
    }

    /** The .lottie manifest as JSON, or null for a plain .json animation. */
    fun getManifest(): String? {
        val m = player.manifest() ?: return null
        val out = JSONObject()
        m.version?.let { out.put("version", it) }
        m.generator?.let { out.put("generator", it) }
        val animations = JSONArray()
        m.animations.forEach { a ->
            val o = JSONObject().put("id", a.id)
            a.name?.let { o.put("name", it) }
            a.initialTheme?.let { o.put("initialTheme", it) }
            a.background?.let { o.put("background", it) }
            a.themes?.let { o.put("themes", JSONArray(it)) }
            animations.put(o)
        }
        out.put("animations", animations)
        m.themes?.let { list ->
            val themes = JSONArray()
            list.forEach { t -> themes.put(JSONObject().put("id", t.id).apply { t.name?.let { put("name", it) } }) }
            out.put("themes", themes)
        }
        m.stateMachines?.let { list ->
            val machines = JSONArray()
            list.forEach { s -> machines.put(JSONObject().put("id", s.id).apply { s.name?.let { put("name", it) } }) }
            out.put("stateMachines", machines)
        }
        m.initial?.let { i ->
            val o = JSONObject()
            i.animation?.let { o.put("animation", it) }
            i.stateMachine?.let { o.put("stateMachine", it) }
            out.put("initial", o)
        }
        return out.toString()
    }

    // endregion

    /** Stops playback and frees the native player. The view cannot be used afterwards. */
    fun destroy() {
        listener = null
        mainHandler.removeCallbacksAndMessages(null)
        try {
            player.removeStateMachineEventListener(stateMachineListener)
            player.clearEventListeners()
            player.destroy()
        } catch (_: Exception) {
        }
    }
}
