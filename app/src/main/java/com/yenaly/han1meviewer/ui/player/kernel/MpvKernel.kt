package com.yenaly.han1meviewer.ui.player.kernel

import com.yenaly.han1meviewer.util.logHost
import com.yenaly.han1meviewer.worker.PlaybackPriority

import android.content.Context
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.os.ParcelFileDescriptor
import android.util.Log
import android.view.Surface
import androidx.core.net.toUri
import com.yenaly.han1meviewer.BuildConfig
import com.yenaly.han1meviewer.Preferences
import com.yenaly.han1meviewer.USER_AGENT
import com.yenaly.han1meviewer.ui.player.PlayerErrorReason
import com.yenaly.han1meviewer.logic.network.HProxySelector
import com.yenaly.han1meviewer.ui.component.GlobalToasts
import com.yenaly.han1meviewer.util.AnimeShaders
import com.yenaly.han1meviewer.util.AnimeShaders.getCert
import `is`.xyz.mpv.MPVLib
import java.util.Collections
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicLong

class MpvKernel(
    private val context: Context,
) : PlayerKernel {

    companion object {
        private const val TAG = "MpvKernel"

        private const val END_OF_FILE_TOLERANCE_SEC = 2.0

        private val mpvGeneration = AtomicLong(0)

        private val liveKernels = Collections.synchronizedList(arrayListOf<MpvKernel>())

        private val mpvControlThread = Executors.newSingleThreadExecutor { r ->
            Thread(r, "mpv-control").apply { priority = Thread.NORM_PRIORITY + 1 }
        }
    }

    init {
        liveKernels.add(this)
    }

    private var myGeneration = 0L

    private var hasIssuedLoad = false

    private var superseded = false

    private fun claimMpvOwnership() {
        myGeneration = mpvGeneration.incrementAndGet()

        synchronized(liveKernels) {
            for (k in liveKernels) {
                if (k !== this && k.myGeneration < myGeneration) k.onSuperseded()
            }
        }
    }

    private fun onSuperseded() {
        if (superseded) return
        superseded = true
        MPVLib.removeObserver(mpvEventObserver)
    }

    private val shouldTearDownGlobalMpv: Boolean
        get() = hasIssuedLoad && myGeneration > 0 && myGeneration == mpvGeneration.get()

    override val type = KernelType.MpvPlayer

    override var listener: KernelListener? = null

    @Volatile
    private var sourceIsLocal = false
    private var prepareFailureReason: PlayerErrorReason? = null

    private val mainHandler = Handler(Looper.getMainLooper())

    private var currentSurface: Surface? = null
    @Volatile
    private var requestedSurfaceSize: String? = null

    private var pendingPath: String? = null
    private var pendingRequest: MediaRequest? = null

    private val certFile = getCert(context)

    @Volatile
    private var mpvTimePos = 0.0

    @Volatile
    private var mpvCacheDuration = 0.0

    @Volatile
    private var mpvDuration = 0.0

    @Volatile
    private var corePaused = false

    private val STALL_THRESHOLD_MS = 3000L

    private val STALL_CACHE_EMPTY_SEC = 1.0

    @Volatile
    private var lastTimePosAtMs = 0L

    private val STALL_TO_ERROR_WINDOW_MS = 20_000L
    private val STALL_TO_ERROR_MIN_ADVANCE_SEC = 0.5

    private var stallCheckpointAtMs = 0L

    @Volatile
    private var stallCheckpointPos = 0.0

    private var stallReported = false

    private val stallWatchdog = object : Runnable {
        override fun run() {
            if (!fileActive) return
            val now = android.os.SystemClock.elapsedRealtime()
            when {
                corePaused -> {

                    stallReported = false
                    stallCheckpointAtMs = now
                    stallCheckpointPos = mpvTimePos
                }

                now - lastTimePosAtMs > STALL_THRESHOLD_MS && mpvCacheDuration < STALL_CACHE_EMPTY_SEC -> {

                    if (!stallReported) {
                        stallReported = true
                        Log.w(TAG, "playback stalled (no advance, cache empty), report BUFFERING")
                        listener?.onBuffering()
                    }

                    if (now - stallCheckpointAtMs >= STALL_TO_ERROR_WINDOW_MS) {
                        val advanced = mpvTimePos - stallCheckpointPos
                        if (advanced < STALL_TO_ERROR_MIN_ADVANCE_SEC) {
                            fileActive = false
                            Log.e(
                                TAG,
                                "playback dead: only ${advanced}s advanced in " +
                                        "${STALL_TO_ERROR_WINDOW_MS / 1000}s, report ERROR",
                            )
                            stopStallWatchdog()
                            listener?.onError(
                                IllegalStateException("playback stalled"),
                                if (sourceIsLocal) PlayerErrorReason.FILE_CORRUPTED else PlayerErrorReason.NETWORK,
                            )
                            return
                        }
                        stallCheckpointAtMs = now
                        stallCheckpointPos = mpvTimePos
                    }
                }

                stallReported -> {
                    stallReported = false
                    stallCheckpointAtMs = now
                    stallCheckpointPos = mpvTimePos
                    Log.i(TAG, "playback resumed after stall")
                    listener?.onPlaying()
                }
            }
            mainHandler.postDelayed(this, 1000)
        }
    }

    private fun startStallWatchdog() {
        mainHandler.removeCallbacks(stallWatchdog)
        stallReported = false
        val now = android.os.SystemClock.elapsedRealtime()
        lastTimePosAtMs = now
        stallCheckpointAtMs = now
        stallCheckpointPos = mpvTimePos
        mainHandler.postDelayed(stallWatchdog, 1000)
    }

    private fun stopStallWatchdog() {
        mainHandler.removeCallbacks(stallWatchdog)
    }

    private val prepareTimeout = Runnable {
        if (pendingLoad) {
            pendingLoad = false
            Log.e(TAG, "prepare timeout, report ERROR")
            listener?.onError(
                IllegalStateException("prepare timeout"),
                PlayerErrorReason.TIMEOUT,
            )
        }
    }

    private fun schedulePrepareTimeout() {
        cancelPrepareTimeout()
        val timeoutMs = Preferences.mpvNetworkTimeout.coerceAtLeast(10) * 1000L + 15_000L
        mainHandler.postDelayed(prepareTimeout, timeoutMs)
    }

    private fun cancelPrepareTimeout() {
        mainHandler.removeCallbacks(prepareTimeout)
    }

    private var currentPfd: ParcelFileDescriptor? = null
    private var detachFd: Int? = null
    private var pfdFilePath = false

    private var reportedVideoWidth = 0
    private var reportedVideoHeight = 0
    private var reportedDisplayWidth = 0
    private var reportedDisplayHeight = 0
    private var lastReportedSizeW = 0
    private var lastReportedSizeH = 0

    @Volatile
    private var pendingLoad = false

    @Volatile
    private var fileActive = false

    override val videoWidth: Int
        get() = displaySize().first

    override val videoHeight: Int
        get() = displaySize().second

    private fun displaySize(): Pair<Int, Int> {
        val dw = MPVLib.getPropertyInt("video-params/dw") ?: 0
        val dh = MPVLib.getPropertyInt("video-params/dh") ?: 0
        if (dw > 0 && dh > 0) return dw to dh
        return (MPVLib.getPropertyInt("video-params/w") ?: 0) to
                (MPVLib.getPropertyInt("video-params/h") ?: 0)
    }

    private val voName: String
        get() = parseCustomMpvParams()["vo"]
            ?: if (Preferences.enableGPUNextRenderer) "gpu-next" else "gpu"

    private val mpvOptions: Map<String, String>
        get() = buildMap {

            put("vo", voName)

            put("profile", when (Preferences.mpvProfile) {
                "gpu-hq" -> "gpu-hq"
                "fast" -> "fast"
                else -> "default"
            })

            put("hwdec", when (Preferences.mpvHwdec) {
                "Auto" -> "auto"
                "HW" -> "mediacodec-copy"
                "HW+" -> "mediacodec"
                "SW" -> "no"
                // FFmpeg 以 --disable-vulkan 编译，历史保存的 Vulkan/Vulkan+ 值回落到自动选择。
                else -> "auto"
            })

            put("msg-level", "all=" + if (BuildConfig.DEBUG) "debug" else "warn")

            // 插帧设置：关闭时也要写回默认值，否则全局 mpv 实例会保留上一次的选项。
            val interpolation = Preferences.mpvInterpolation
            put("interpolation", if (interpolation) "yes" else "no")
            if (interpolation) {
                put("tscale", "oversample")       // 时间插值算法
                put("video-sync", "display-resample") // 同步刷新率
            } else {
                put("video-sync", "audio")
            }

            put("cache", "yes")
            put("cache-secs", Preferences.mpvCacheSecs.toString())
            put("vd-lavc-threads", Runtime.getRuntime().availableProcessors().toString())
            if (Preferences.mpvFramedrop) {
                put("framedrop", "vo")
            } else {
                put("framedrop", "no")
            }

            put("deband", if (Preferences.mpvDeband) "yes" else "no")
            put("cache-pause", "no")
            put("network-timeout", Preferences.mpvNetworkTimeout.toString())

            put("tls-ca-file", certFile)
            put("tls-verify", if (Preferences.mpvTlsVerify) "no" else "yes")

            // 单独为 MPV 播放器配置代理，因为它不走 ProxySelector，也不支持 socks 代理。
            // http-proxy 必须每次都写：切换到直连/系统代理/SOCKS 时显式写空串清除旧值。
            val proxyIp = Preferences.proxyIp
            val proxyPort = Preferences.proxyPort
            val useHttpProxy = Preferences.proxyType == HProxySelector.TYPE_HTTP &&
                    proxyIp.isNotBlank() && proxyPort != -1
            put(
                "http-proxy",
                if (useHttpProxy) "http://$proxyIp:$proxyPort" else "",
            )
            put("user-agent", USER_AGENT)
        }

    private val observedProperties = listOf(
        "time-pos" to MPVLib.mpvFormat.MPV_FORMAT_DOUBLE,
        "duration" to MPVLib.mpvFormat.MPV_FORMAT_DOUBLE,
        "pause" to MPVLib.mpvFormat.MPV_FORMAT_FLAG,
        "playback-active" to MPVLib.mpvFormat.MPV_FORMAT_FLAG,
        "video-params/w" to MPVLib.mpvFormat.MPV_FORMAT_INT64,
        "video-params/h" to MPVLib.mpvFormat.MPV_FORMAT_INT64,
        "video-params/dw" to MPVLib.mpvFormat.MPV_FORMAT_INT64,
        "video-params/dh" to MPVLib.mpvFormat.MPV_FORMAT_INT64,
        "demuxer-cache-duration" to MPVLib.mpvFormat.MPV_FORMAT_DOUBLE,
        "paused-for-cache" to MPVLib.mpvFormat.MPV_FORMAT_FLAG,
    )

    private fun parseCustomMpvParams(): LinkedHashMap<String, String> {
        val map = linkedMapOf<String, String>()
        Preferences.customMpvParams.split(";").forEach { entry ->
            val trimmedEntry = entry.trim()
            if (trimmedEntry.isEmpty() || trimmedEntry.startsWith("#")) return@forEach
            val parts = trimmedEntry.split(",", limit = 2)
            if (parts.size == 2) {
                val key = parts[0].trim()
                val value = parts[1].trim()
                // ytdl hook 在 Android 上会 fork 子进程并可能触发 fdsan；不允许自定义参数重新启用。
                if (key.equals("ytdl", ignoreCase = true)) return@forEach
                if (key.isNotEmpty() && value.isNotEmpty()) {
                    map[key] = value
                }
            }
        }
        return map
    }

    private fun init() {
        mpvOptions.forEach { (key, value) ->
            Log.i("MPV_config", "$key")
            MPVLib.setOptionString(key, value)
        }
        try {
            parseCustomMpvParams().forEach { (key, value) ->
                Log.i("MPV_config", "custom: $key")
                MPVLib.setOptionString(key, value)
            }
        } catch (e: Exception) {
            GlobalToasts.show(e.message.orEmpty(), level = GlobalToasts.ToastLevel.ERROR)
        }
        observedProperties.forEach { (name, type) ->
            MPVLib.observeProperty(name, type)
        }
        MPVLib.addObserver(mpvEventObserver)
    }

    private fun prepareUri(uri: Uri): String? {
        return when (uri.scheme) {
            "http", "https" -> uri.toString()

            "file", "content" -> {
                try {
                    currentPfd = context.contentResolver.openFileDescriptor(uri, "r")
                    detachFd = currentPfd?.detachFd()
                    Log.d(TAG, "Detached FD = $detachFd")
                    pfdFilePath = true
                    if (detachFd != null) "fd://$detachFd" else null
                } catch (e: SecurityException) {
                    Log.e(TAG, "No permission to open local file", e)
                    prepareFailureReason = PlayerErrorReason.PERMISSION_DENIED
                    null
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to open local file", e)
                    prepareFailureReason = PlayerErrorReason.FILE_NOT_FOUND
                    null
                }
            }

            else -> {
                prepareFailureReason = PlayerErrorReason.SOURCE_UNAVAILABLE
                null
            }
        }
    }

    private fun releaseCurrentPfd(from: String? = null) {
        if (!pfdFilePath) return
        try {
            currentPfd?.let {
                Log.i(TAG, "Closing currentPfd: $it")
                it.close()
            }
            detachFd?.let { fd ->
                Log.i(TAG, "Closing detachFd: $fd")
                try {
                    ParcelFileDescriptor.adoptFd(fd).close()
                } catch (e: Exception) {
                    Log.w(TAG, "detachFd $fd already closed or invalid", e)
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error releasing PFD", e)
        } finally {
            currentPfd = null
            detachFd = null
            mainHandler.postDelayed({
                Log.i(TAG, "${from ?: "releaseCurrentPfd"} completed. PFD cleared.")
            }, 200)
        }
    }

    override fun prepare(request: MediaRequest) {
        claimMpvOwnership()
        currentSurface?.let { MPVLib.attachSurface(it) }
        init()
        if (request.url.isEmpty()) {
            Log.e(TAG, "视频链接为空")
            return
        }
        Log.i(TAG, "URL Link = ${request.url.logHost()}")
        MPVLib.setOptionString("force-window", "yes")

        prepareFailureReason = null
        val uri = request.url.toUri()
        val scheme = uri.scheme?.lowercase()
        sourceIsLocal = scheme == "file" || scheme == "content"
        val path = prepareUri(uri)
        if (path == null) {
            listener?.onError(null, prepareFailureReason ?: PlayerErrorReason.SOURCE_UNAVAILABLE)
            return
        }
        if (currentSurface != null) {
            loadFile(path, request)
        } else {

            pendingPath = path
            pendingRequest = request
        }
        listener?.onPreparing()
    }

    private fun applyHttpHeaders(headers: Map<String, String>) {
        val fields = headers.entries
            .filterNot { it.key.equals("User-Agent", ignoreCase = true) }
            .joinToString(",") { "${it.key}: ${it.value}" }
        // 空值也必须写入：mpv 是进程级单例，否则上一次请求的 Referer 等头会残留。
        MPVLib.setOptionString("http-header-fields", fields)
    }

    private fun loadFile(path: String, request: MediaRequest) {
        hasIssuedLoad = true
        applyHttpHeaders(request.headers)

        MPVLib.setPropertyBoolean("pause", request.startPaused)

        if (request.startPositionMs > 0) {
            MPVLib.setOptionString("start", (request.startPositionMs / 1000.0).toString())
        } else {
            MPVLib.setOptionString("start", "none")
        }
        MPVLib.setPropertyDouble("speed", request.speed.toDouble())
        schedulePrepareTimeout()
        MPVLib.command(arrayOf("loadfile", path))

        setLooping(request.looping)
    }

    override fun start() {
        MPVLib.setPropertyBoolean("pause", false)

        if (fileActive) listener?.onPlaying()
    }

    override fun pause() {
        MPVLib.setPropertyBoolean("pause", true)
    }

    override fun seekTo(positionMs: Long) {
        Log.i(TAG, "seekTo: ${positionMs / 1000.0}")
        MPVLib.command(arrayOf("seek", (positionMs / 1000.0).toString(), "absolute", "exact"))
    }

    override fun setSpeed(speed: Float) {
        MPVLib.setPropertyDouble("speed", speed.toDouble())
    }

    override fun setLooping(looping: Boolean) {
        MPVLib.setPropertyString("loop-file", if (looping) "inf" else "no")
    }

    override fun setSurface(surface: Surface?) {
        currentSurface = surface
        if (myGeneration == 0L || myGeneration != mpvGeneration.get()) return
        if (surface != null) {
            MPVLib.attachSurface(surface)
            // Bring video output back after a surface loss turned it off.
            MPVLib.setOptionString("force-window", "yes")
            MPVLib.setPropertyString("vo", voName)

            val path = pendingPath
            val request = pendingRequest
            if (path != null && request != null) {
                pendingPath = null
                pendingRequest = null
                loadFile(path, request)
            }
        } else {
            // Stop rendering first: the video output must not outlive its surface.
            MPVLib.setPropertyString("vo", "null")
            MPVLib.setOptionString("force-window", "no")
            MPVLib.detachSurface()
        }
    }

    override fun onSurfaceSizeChanged(width: Int, height: Int) {
        val generation = myGeneration
        if (generation == 0L || generation != mpvGeneration.get() || width <= 0 || height <= 0) return
        val size = "${width}x$height"
        if (requestedSurfaceSize == size) return
        requestedSurfaceSize = size
        mpvControlThread.execute {
            if (generation == mpvGeneration.get() && requestedSurfaceSize == size) {
                MPVLib.setPropertyString("android-surface-size", size)
            }
        }
    }

    override val isPlaying: Boolean

        get() = MPVLib.getPropertyBoolean("pause") == false

    override val currentPositionMs: Long
        get() = (mpvTimePos * 1000).toLong()

    override val durationMs: Long
        get() = (mpvDuration * 1000).toLong()

    private fun clearSuperResolution() {
        MPVLib.command(arrayOf("change-list", "glsl-shaders", "clr", ""))
    }

    override fun setSuperResolution(index: Int) {
        if (index != 0) {
            val cmd = arrayOf(
                "change-list", "glsl-shaders", "set",
                AnimeShaders.getShader(context, index),
            )
            MPVLib.command(cmd)
        } else {
            clearSuperResolution()
        }
    }

    override fun release() {
        requestedSurfaceSize = null
        PlaybackPriority.onStopped()
        stopStallWatchdog()
        cancelPrepareTimeout()
        fileActive = false
        pendingLoad = false

        if (shouldTearDownGlobalMpv) {
            clearSuperResolution()
            MPVLib.setPropertyBoolean("pause", true)
            MPVLib.command(arrayOf("loadfile", "", "replace"))
            MPVLib.setPropertyString("vo", "null")
            MPVLib.setOptionString("force-window", "no")
            MPVLib.detachSurface()
        } else {
            Log.i(TAG, "release: skip global teardown (gen=$myGeneration, loaded=$hasIssuedLoad)")
        }
        synchronized(liveKernels) { liveKernels.remove(this) }
        if (!superseded) {
            MPVLib.removeObserver(mpvEventObserver)
        }
        mainHandler.postDelayed({ releaseCurrentPfd("mpv-release") }, 200)
        currentSurface = null
        myGeneration = 0L
        pendingPath = null
        pendingRequest = null
        listener = null
    }

    private val mpvEventObserver = object : MPVLib.EventObserver {

        override fun eventProperty(property: String) = Unit

        override fun eventProperty(property: String, value: Long) {

            when (property) {
                "video-params/w" -> reportedVideoWidth = value.toInt()
                "video-params/h" -> reportedVideoHeight = value.toInt()
                "video-params/dw" -> reportedDisplayWidth = value.toInt()
                "video-params/dh" -> reportedDisplayHeight = value.toInt()
            }
            val useDisplay = reportedDisplayWidth > 0 && reportedDisplayHeight > 0
            val w = if (useDisplay) reportedDisplayWidth else reportedVideoWidth
            val h = if (useDisplay) reportedDisplayHeight else reportedVideoHeight
            if (w > 0 && h > 0 && (w != lastReportedSizeW || h != lastReportedSizeH)) {
                lastReportedSizeW = w
                lastReportedSizeH = h
                mainHandler.post { listener?.onVideoSizeChanged(w, h) }
            }
        }

        override fun eventProperty(property: String, value: Boolean) {
            when (property) {

                "pause" -> corePaused = value

                "paused-for-cache" -> mainHandler.post {
                    if (value) PlaybackPriority.onBuffering() else PlaybackPriority.onStable()
                    if (value) {
                        listener?.onBuffering()
                    } else if (!corePaused) {
                        listener?.onPlaying()
                    }
                }
            }
        }

        override fun eventProperty(property: String, value: String) = Unit

        override fun eventProperty(property: String, value: `is`.xyz.mpv.MPVNode) = Unit

        override fun eventProperty(property: String, value: Double) {
            when (property) {
                "time-pos" -> {
                    mpvTimePos = value

                    lastTimePosAtMs = android.os.SystemClock.elapsedRealtime()
                }
                "demuxer-cache-duration" -> mpvCacheDuration = value
                "duration" -> mpvDuration = value
            }
            if (mpvDuration > 0) {
                val bufferedTime = (mpvTimePos + mpvCacheDuration).coerceAtMost(mpvDuration)
                val bufferPercent = ((bufferedTime / mpvDuration) * 100).toInt()
                mainHandler.post { listener?.onBufferedUpdate(bufferPercent) }
            }
        }

        override fun event(eventId: Int) {
            mainHandler.post {
                when (eventId) {
                    MPVLib.mpvEventId.MPV_EVENT_START_FILE -> {

                        mpvTimePos = 0.0
                        mpvCacheDuration = 0.0
                        mpvDuration = 0.0
                        pendingLoad = true
                        fileActive = false
                        stopStallWatchdog()
                        listener?.onPreparing()
                    }

                    MPVLib.mpvEventId.MPV_EVENT_FILE_LOADED -> {

                        pendingLoad = false
                        fileActive = true
                        cancelPrepareTimeout()
                        startStallWatchdog()
                        listener?.onPrepared()
                    }

                    MPVLib.mpvEventId.MPV_EVENT_PLAYBACK_RESTART -> {
                        if (fileActive) listener?.onVideoFrameReady()

                        if (corePaused) {
                            listener?.onPrepared()
                        } else {

                            listener?.onPlaying()
                        }
                    }

                    MPVLib.mpvEventId.MPV_EVENT_END_FILE -> {
                        stopStallWatchdog()
                        cancelPrepareTimeout()
                        when {

                            pendingLoad -> {
                                pendingLoad = false
                                releaseCurrentPfd("MPV_EVENT_END_FILE(error)")
                                listener?.onError(
                                    null,
                                    if (sourceIsLocal) PlayerErrorReason.FILE_CORRUPTED else PlayerErrorReason.NETWORK,
                                )
                            }

                            fileActive -> {
                                fileActive = false

                                val reachedEnd = mpvDuration <= 0.0 ||
                                        mpvTimePos >= mpvDuration - END_OF_FILE_TOLERANCE_SEC
                                if (reachedEnd) {
                                    releaseCurrentPfd("MPV_EVENT_END_FILE")
                                    listener?.onCompleted()
                                } else {
                                    Log.e(
                                        TAG,
                                        "stream ended at ${mpvTimePos}s / ${mpvDuration}s, treat as error",
                                    )
                                    releaseCurrentPfd("MPV_EVENT_END_FILE(interrupted)")
                                    listener?.onError(
                                    null,
                                    if (sourceIsLocal) PlayerErrorReason.FILE_CORRUPTED else PlayerErrorReason.NETWORK,
                                )
                                }
                            }

                            else -> Log.i(TAG, "ignore stale END_FILE (no active load)")
                        }
                    }

                    MPVLib.mpvEventId.MPV_EVENT_SHUTDOWN -> {
                        Log.e(TAG, "event: $eventId")
                    }
                }
            }
        }
    }
}
