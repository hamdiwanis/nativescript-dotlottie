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
import org.json.JSONObject
import java.io.File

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

    /** What the current source was loaded with. */
    private var loaded = Loaded()

    private data class Loaded(
        val stateMachineId: String = "",
        val themeId: String = "",
        val fit: Fit = Fit.CONTAIN,
        val alignX: Float = 0.5f,
        val alignY: Float = 0.5f,
    )

    private val eventListener = object : DotLottieEventListener {
        override fun onLoad() {
            onPlayerLoaded()
            emit("load", null)
        }
        override fun onLoadError(error: Throwable) {
            emit("loadError", JSONObject().put("message", error.message ?: error.toString()))
        }
        override fun onPlay() = emit("play", null)
        override fun onPause() = emit("pause", null)
        override fun onStop() = emit("stop", null)
        override fun onComplete() = emit("complete", null)
        override fun onFreeze() = emit("freeze", null)
        override fun onUnFreeze() = emit("unfreeze", null)
        override fun onDestroy() = emit("destroy", null)
        override fun onLoop(loopCount: Int) = emit("loop", JSONObject().put("loopCount", loopCount))
        override fun onFrame(frame: Float) {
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
        loaded = Loaded(if (machineCanStartFirst()) stateMachineId else "", themeId, fit, alignX, alignY)
        val builder = Config.Builder()
            .source(newSource)
            .autoplay(autoplay)
            .loop(loop)
            .loopCount(loopCount.coerceAtLeast(0).toUInt())
            .speed(speed)
            .playMode(modeOf(playMode))
            .useFrameInterpolation(useFrameInterpolation)
            .marker(marker)
            .themeId(themeId)
            .stateMachineId(loaded.stateMachineId)
            .layout(fit, Pair(alignX, alignY))
        player.load(builder.build())
    }

    /**
     * Applies what Config cannot carry, once the player exists. The view also rebuilds its player
     * from the original Config when it is attached to a window again, so options changed since
     * the load are applied here too.
     *
     * A state machine takes over the loop, speed, mode and segment, so nothing here may set them
     * once it runs. The player starts it before it draws the first frame when it can.
     */
    private fun onPlayerLoaded() {
        player.removeStateMachineEventListener(stateMachineListener)
        player.addStateMachineEventListener(stateMachineListener)
        if (!player.stateMachineStatus().isNullOrEmpty()) {
            if (machineCanStartFirst() && loaded.stateMachineId == stateMachineId && loaded.themeId == themeId) {
                if (loaded.fit != fit || loaded.alignX != alignX || loaded.alignY != alignY) {
                    keepStateSettings()
                    player.setLayout(fit, Pair(alignX, alignY))
                }
                return
            }
            if (isStateMachineRunning()) player.stateMachineStop()
        }
        if (animationId.isNotEmpty() && animationId != player.activeAnimationId) {
            player.loadAnimation(animationId)
        }
        applyPlaybackOptions()
        val data = themeData
        if (data != null) {
            player.setThemeData(data)
        } else if (themeId.isNotEmpty() && themeId != player.activeThemeId) {
            player.setTheme(themeId)
        } else if (themeId.isEmpty() && player.activeThemeId.isNotEmpty()) {
            player.resetTheme()
        }
        slots?.let { player.setSlots(it) }
        if (stateMachineId.isNotEmpty() && player.stateMachineLoad(stateMachineId)) {
            player.stateMachineStart()
        }
    }

    /** These have to be applied to the loaded file, before a state machine starts. */
    private fun machineCanStartFirst(): Boolean = animationId.isEmpty() && themeData == null && slots == null

    private fun applyPlaybackOptions() {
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

    fun play() = player.play()
    fun pause() = player.pause()
    fun stop() = player.stop()
    fun freeze() = player.freeze()
    fun unfreeze() = player.unFreeze()
    fun setCurrentFrame(frame: Float) = player.setFrame(frame)

    fun setAutoplay(value: Boolean) {
        autoplay = value
    }

    fun setLoop(value: Boolean) {
        loop = value
        keepStateSettings()
        player.setLoop(value)
    }

    fun setLoopCount(value: Int) {
        loopCount = value
        keepStateSettings()
        player.setLoopCount(value.coerceAtLeast(0).toUInt())
    }

    fun setSpeed(value: Float) {
        speed = value
        keepStateSettings()
        player.setSpeed(value)
    }

    /** 0 forward, 1 reverse, 2 bounce, 3 reverse bounce. */
    fun setPlayMode(value: Int) {
        playMode = value
        keepStateSettings()
        player.setPlayMode(modeOf(value))
    }

    fun setUseFrameInterpolation(value: Boolean) {
        useFrameInterpolation = value
        keepStateSettings()
        player.setUseFrameInterpolation(value)
    }

    fun setSegment(start: Float, end: Float) {
        keepStateSettings()
        segmentStart = start
        segmentEnd = end
        player.setSegment(start, end)
    }

    fun resetSegment() {
        keepStateSettings()
        segmentStart = -1f
        segmentEnd = -1f
        if (player.isLoaded) player.setSegment(0f, player.totalFrames)
    }

    fun setMarker(value: String) {
        marker = value
        if (player.isLoaded) {
            keepStateSettings()
            if (value.isEmpty()) player.setSegment(0f, player.totalFrames) else player.setMarker(value)
        }
    }

    /** fit: contain, fill, cover, fit-width, fit-height or none; align 0..1 on each axis. */
    fun setLayout(fitName: String, x: Float, y: Float) {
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
        if (player.isLoaded) player.loadAnimation(id)
    }

    // endregion

    // region Themes

    /** Applies a theme from the .lottie file; an empty id removes the theme. */
    fun setTheme(id: String) {
        themeId = id
        themeData = null
        if (player.isLoaded) {
            if (id.isEmpty()) player.resetTheme() else player.setTheme(id)
        }
    }

    /** Applies a theme from its JSON text, not from the file. */
    fun setThemeData(json: String) {
        themeData = json
        themeId = ""
        if (player.isLoaded) player.setThemeData(json)
    }

    fun resetTheme() {
        themeId = ""
        themeData = null
        player.resetTheme()
    }

    // endregion

    // region Slots

    /** Sets several slots at once from a JSON object keyed by slot id. Kept across reloads. */
    fun setSlots(json: String) {
        slots = json
        player.setSlots(json)
    }

    fun setSlot(id: String, json: String): Boolean = player.setSlot(id, json)

    /** r, g, b and a are 0..1. */
    fun setColorSlot(id: String, r: Float, g: Float, b: Float, a: Float): Boolean =
        player.setColorSlot(id, Color.argb(to255(a), to255(r), to255(g), to255(b)))

    fun setScalarSlot(id: String, value: Float): Boolean = player.setScalarSlot(id, value)
    fun setTextSlot(id: String, text: String): Boolean = player.setTextSlot(id, text)
    fun setVectorSlot(id: String, x: Float, y: Float): Boolean = player.setVectorSlot(id, PointF(x, y))
    fun setPositionSlot(id: String, x: Float, y: Float): Boolean = player.setPositionSlot(id, PointF(x, y))
    fun setImageSlot(id: String, src: String): Boolean = player.setImageSlotSrc(id, src)
    fun clearSlot(id: String): Boolean = player.clearSlot(id)

    fun clearSlots(): Boolean {
        slots = null
        return player.clearSlots()
    }

    fun resetSlot(id: String): Boolean = player.resetSlot(id)

    fun resetSlots(): Boolean {
        slots = null
        return player.resetSlots()
    }

    fun getSlotIds(): String = JSONArray(player.getSlotIds()).toString()
    fun getSlotType(id: String): String? = player.getSlotType(id)
    fun getSlot(id: String): String? = player.getSlot(id)
    fun getSlots(): String = player.getSlots()

    private fun to255(v: Float): Int = (v.coerceIn(0f, 1f) * 255f + 0.5f).toInt()

    // endregion

    // region State machines

    fun setStateMachineId(id: String) {
        stateMachineId = id
        if (!player.isLoaded) return
        // Stop the old one first: a state machine keeps the options it finds, to put them back later.
        stateMachineStop()
        if (id.isNotEmpty() && player.stateMachineLoad(id)) player.stateMachineStart()
    }

    fun stateMachineLoad(id: String): Boolean = player.stateMachineLoad(id)
    fun stateMachineLoadData(json: String): Boolean = player.stateMachineLoadData(json)
    fun stateMachineStart(): Boolean = player.stateMachineStart()
    fun stateMachineStop(): Boolean {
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
