package com.yenaly.han1meviewer.ui.player

import android.util.Size
import android.content.Context
import android.graphics.SurfaceTexture
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.util.Log
import android.view.Surface
import com.yenaly.han1meviewer.FirebaseConstants
import com.yenaly.han1meviewer.HANIME_MEDIA_HEADERS
import com.yenaly.han1meviewer.Preferences
import com.yenaly.han1meviewer.ResolutionLinkMap
import com.yenaly.han1meviewer.ui.player.HanimePlayerController.Companion.RESUME_THRESHOLD_MS
import com.yenaly.han1meviewer.ui.player.kernel.KernelListener
import com.yenaly.han1meviewer.ui.player.kernel.KernelType
import com.yenaly.han1meviewer.ui.player.kernel.MediaRequest
import com.yenaly.han1meviewer.ui.player.kernel.PlayerKernel
import com.yenaly.han1meviewer.ui.player.kernel.PlayerKernelFactory
import com.yenaly.han1meviewer.util.HAnalytics
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.time.Duration.Companion.milliseconds

class HanimePlayerController(
    context: Context,
    val kernelType: KernelType,
) : KernelListener {

    companion object {
        private const val TAG = "HanimePlayerController"

        private const val RESUME_THRESHOLD_MS = 5_000L

        private const val PROGRESS_INTERVAL_MS = 100L
    }

    private val appContext = context.applicationContext

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    private var kernel: PlayerKernel = PlayerKernelFactory.create(kernelType, appContext)

    /** Null while the mpv kernel is in use. */
    val exoPlayer: androidx.media3.common.Player?
        get() = (kernel as? com.yenaly.han1meviewer.ui.player.kernel.ExoPlayerKernel)?.player

    private val _uiState = MutableStateFlow(PlayerUiState())
    val uiState: StateFlow<PlayerUiState> = _uiState.asStateFlow()

    private val _progress = MutableStateFlow(PlayerProgress())
    val progress: StateFlow<PlayerProgress> = _progress.asStateFlow()

    private val _events = MutableSharedFlow<PlayerEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<PlayerEvent> = _events.asSharedFlow()

    private var qualityLinks: List<Pair<String, String>> = emptyList()

    private var savedProgressMs = 0L

    private var hasRestoredProgress = false

    private var wifiTipShowed = false

    private var speedBoostBase = PlayerDefaults.DEF_SPEED

    private var preloadedUrl: String? = null

    private var preloadedReady = false

    private var playWhenReady = false

    private var pendingVideoUrls: ResolutionLinkMap? = null

    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    @Volatile
    private var pausedByAudioFocusLoss = false

    private var audioFocusRequest: AudioFocusRequest? = null

    private val audioFocusChangeListener = AudioManager.OnAudioFocusChangeListener { focusChange ->
        when (focusChange) {
            AudioManager.AUDIOFOCUS_LOSS,
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT,
                -> {
                if (_uiState.value.state == PlayerState.PLAYING) {
                    pausedByAudioFocusLoss = true
                    pause()
                }
            }

            AudioManager.AUDIOFOCUS_GAIN -> {
                if (pausedByAudioFocusLoss) {
                    pausedByAudioFocusLoss = false
                    play()
                }
            }
        }
    }

    init {
        kernel.listener = this
        scope.launch {
            var lastState: PlayerState? = null
            _uiState.collect { ui ->
                if (ui.state != lastState) {
                    Log.i(TAG, "UI state: $lastState -> ${ui.state}")
                    lastState = ui.state
                }
            }
        }
    }

    fun setMedia(
        title: String,
        videoUrls: ResolutionLinkMap,
        savedProgressMs: Long = 0L,
        posterUrl: String? = null,
    ) {
        this.savedProgressMs = savedProgressMs
        playWhenReady = false
        hasRestoredProgress = false
        preloadedUrl = null
        preloadedReady = false
        if (Preferences.disableMobileDataWarning) wifiTipShowed = true

        val effectiveUrls = pendingVideoUrls ?: videoUrls
        pendingVideoUrls = null
        val links = effectiveUrls.entries.map { it.key to it.value.link }
        qualityLinks = links

        val preferredQuality = Preferences.videoQuality
        val index = links.indexOfFirst { it.first == preferredQuality }
            .takeIf { it >= 0 } ?: 0

        val preferredSpeedIndex = PlayerDefaults.speedArray
            .indexOfFirst { it == Preferences.playerSpeed }
            .takeIf { it >= 0 } ?: PlayerDefaults.DEF_SPEED_INDEX

        _uiState.value = PlayerUiState(
            title = title,
            qualities = links.map { it.first },
            currentQualityIndex = index,
            speedIndex = preferredSpeedIndex,
            posterUrl = posterUrl,
            hasMedia = links.isNotEmpty(),
        )
        _progress.value = PlayerProgress()
        Log.i(
            TAG,
            "setMedia: qualities=${links.map { it.first }}, " +
                    "preferred=$preferredQuality, index=$index, savedProgress=$savedProgressMs"
        )
    }

    fun startVideo() {
        if (!_uiState.value.hasMedia) return
        if (!wifiTipShowed && !isWifiConnected()) {
            _events.tryEmit(PlayerEvent.RequestWifiConfirmation)
            return
        }
        startPlayback()
    }

    fun confirmWifiAndPlay() {
        wifiTipShowed = true
        startPlayback()
    }

    fun preload() {
        val state = _uiState.value
        if (!state.hasMedia || state.state != PlayerState.IDLE) return
        if (preloadedUrl != null) return
        if (!wifiTipShowed && !isWifiConnected()) return
        val url = qualityLinks.getOrNull(state.currentQualityIndex)?.second ?: return
        Log.i(TAG, "preload: $url")
        reprepareKernel(positionMs = 0L, startPaused = true)
        preloadedUrl = url
    }

    private fun startPlayback() {
        val quality = qualityLinks.getOrNull(_uiState.value.currentQualityIndex) ?: return
        Log.i(TAG, "startPlayback: ${quality.first} -> ${quality.second}")
        HAnalytics.logEvent(
            FirebaseConstants.EVENT_PLAYBACK_START,
            FirebaseConstants.PARAM_QUALITY to quality.first,
            FirebaseConstants.PARAM_KERNEL to kernelType.name,
            FirebaseConstants.PARAM_METHOD to "start",
        )
        if (preloadedUrl == quality.second && preloadedReady) {
            playWhenReady = true
            preloadedUrl = null
            preloadedReady = false
            requestAudioFocus()
            _uiState.update { it.copy(state = PlayerState.BUFFERING, errorReason = null) }
            kernel.start()
            return
        }
        preloadedUrl = null
        preloadedReady = false
        _uiState.update { it.copy(state = PlayerState.PREPARING, errorReason = null) }
        reprepareKernel(positionMs = 0L)
    }

    fun retry() {
        if (!_uiState.value.hasMedia) return
        HAnalytics.logEvent(
            FirebaseConstants.EVENT_PLAYBACK_START,
            FirebaseConstants.PARAM_QUALITY to (qualityLinks.getOrNull(_uiState.value.currentQualityIndex)?.first),
            FirebaseConstants.PARAM_KERNEL to kernelType.name,
            FirebaseConstants.PARAM_METHOD to "retry",
        )
        _uiState.update { it.copy(state = PlayerState.PREPARING, errorReason = null) }
        reprepareKernel(positionMs = 0L)
    }

    fun switchQuality(index: Int) {
        if (!_uiState.value.hasMedia) return
        if (index == _uiState.value.currentQualityIndex) return
        val position = kernel.currentPositionMs
        HAnalytics.logEvent(
            FirebaseConstants.EVENT_VIDEO_QUALITY_SWITCH,
            FirebaseConstants.PARAM_FROM_QUALITY to (qualityLinks.getOrNull(_uiState.value.currentQualityIndex)?.first),
            FirebaseConstants.PARAM_QUALITY to (qualityLinks.getOrNull(index)?.first),
            FirebaseConstants.PARAM_KERNEL to kernelType.name,
        )
        _uiState.update { it.copy(currentQualityIndex = index, state = PlayerState.PREPARING, errorReason = null) }
        Log.i(TAG, "switchQuality: ${_uiState.value.qualities.getOrNull(index)} @$position")
        reprepareKernel(positionMs = position)
    }

    fun switchVideoUrls(videoUrls: ResolutionLinkMap) {
        val links = videoUrls.entries.map { it.key to it.value.link }
        if (links.isEmpty() || links == qualityLinks) return
        if (!_uiState.value.hasMedia) {
            pendingVideoUrls = videoUrls
            return
        }

        val state = _uiState.value
        val previousQuality = qualityLinks.getOrNull(state.currentQualityIndex)?.first
        val preferredQuality = Preferences.videoQuality
        val newIndex = links.indexOfFirst { it.first == previousQuality }.takeIf { it >= 0 }
            ?: links.indexOfFirst { it.first == preferredQuality }.takeIf { it >= 0 }
            ?: 0
        qualityLinks = links
        _uiState.update {
            it.copy(qualities = links.map { link -> link.first }, currentQualityIndex = newIndex)
        }
        Log.i(
            TAG,
            "switchVideoUrls: qualities=${links.map { it.first }}, index=$newIndex, state=${state.state}"
        )

        when (state.state) {
            PlayerState.PLAYING, PlayerState.BUFFERING, PlayerState.PREPARING -> {
                val position = kernel.currentPositionMs
                _uiState.update { it.copy(state = PlayerState.PREPARING, errorReason = null) }
                reprepareKernel(positionMs = position)
            }

            PlayerState.PAUSED -> {
                val position = kernel.currentPositionMs
                _uiState.update { it.copy(state = PlayerState.PREPARING, errorReason = null) }
                reprepareKernel(positionMs = position, startPaused = true)
            }

            else -> {
                _uiState.update { it.copy(state = PlayerState.IDLE, hasVideoFrame = false, errorReason = null) }
                _progress.value = PlayerProgress()
                preloadedUrl = null
                preloadedReady = false
                preload()
            }
        }
    }

    private fun reprepareKernel(positionMs: Long, startPaused: Boolean = false) {
        preloadedUrl = null
        preloadedReady = false
        playWhenReady = !startPaused
        _uiState.update { it.copy(hasVideoFrame = false) }
        kernel.release()
        kernel = PlayerKernelFactory.create(kernel.type, appContext)
        kernel.listener = this
        currentSurface?.let { kernel.setSurface(it) }
        val state = _uiState.value
        val quality = qualityLinks.getOrNull(state.currentQualityIndex) ?: return
        kernel.prepare(
            MediaRequest(
                url = quality.second,
                title = state.title,
                headers = HANIME_MEDIA_HEADERS,
                looping = state.isLooping,
                startPositionMs = positionMs,
                speed = PlayerDefaults.speedArray[state.speedIndex],
                startPaused = startPaused,
            )
        )
        surfaceSize?.let { kernel.onSurfaceSizeChanged(it.width, it.height) }
    }

    fun release() {
        playWhenReady = false
        preloadedUrl = null
        preloadedReady = false
        pendingVideoUrls = null
        stopTicker()
        abandonAudioFocus()
        kernel.release()
        currentSurface?.release()
        currentSurface = null
        surfaceSize = null
        scope.cancel()
    }

    fun play() {
        playWhenReady = true
        requestAudioFocus()
        if (_uiState.value.state == PlayerState.COMPLETED) {
            if (kernel.type == KernelType.MpvPlayer) {
                _uiState.update { it.copy(state = PlayerState.PREPARING, errorReason = null) }
                reprepareKernel(positionMs = 0L)
                return
            }
            kernel.seekTo(0L)
        }
        kernel.start()
        _uiState.update { it.copy(state = PlayerState.PLAYING) }
    }

    fun pause() {
        playWhenReady = false
        kernel.pause()
        _uiState.update { it.copy(state = PlayerState.PAUSED) }
    }

    fun togglePlayPause() {
        if (_uiState.value.state == PlayerState.PLAYING) pause() else play()
    }

    fun seekTo(positionMs: Long) {
        kernel.seekTo(positionMs.coerceAtLeast(0L))
    }

    fun restartFromBeginning() {
        hasRestoredProgress = true
        play()
        seekTo(0L)
    }

    fun setSpeedIndex(index: Int) {
        val speed = PlayerDefaults.speedArray.getOrNull(index) ?: return
        _uiState.update { it.copy(speedIndex = index) }
        val playing = kernel.isPlaying
        kernel.setSpeed(speed)
        if (!playing) kernel.pause()
    }

    fun beginSpeedBoost() {
        val state = _uiState.value
        speedBoostBase = PlayerDefaults.speedArray[state.speedIndex]
        kernel.setSpeed(speedBoostBase * Preferences.longPressSpeedTime)
    }

    fun endSpeedBoost() {
        kernel.setSpeed(speedBoostBase)
    }

    fun setLooping(looping: Boolean) {
        _uiState.update { it.copy(isLooping = looping) }
        kernel.setLooping(looping)
    }

    fun setSuperResolution(index: Int) {
        _uiState.update { it.copy(superResolutionIndex = index) }
        kernel.setSuperResolution(index)
    }

    fun setGestureLocked(locked: Boolean) {
        _uiState.update { it.copy(isGestureLocked = locked) }
    }

    private var currentSurface: Surface? = null
    private var surfaceSize: Size? = null

    fun attachSurfaceTexture(surfaceTexture: SurfaceTexture) {
        currentSurface?.release()
        currentSurface = Surface(surfaceTexture)
        kernel.setSurface(currentSurface)
    }

    fun onSurfaceSizeChanged(width: Int, height: Int) {
        if (width <= 0 || height <= 0) return
        surfaceSize = Size(width, height)
        kernel.onSurfaceSizeChanged(width, height)
    }

    override fun onVideoFrameReady() {
        _uiState.update { if (it.hasVideoFrame) it else it.copy(hasVideoFrame = true) }
    }

    override fun onPreparing() = Unit

    override fun onPrepared() {
        if (preloadedUrl != null) {
            preloadedReady = true
            onPreloadReady()
            return
        }
        val state = _uiState.value.state
        if (!playWhenReady && (state == PlayerState.PREPARING || state == PlayerState.BUFFERING)) {
            _uiState.update { it.copy(state = PlayerState.PAUSED) }
            _progress.value = PlayerProgress(
                positionMs = kernel.currentPositionMs,
                durationMs = kernel.durationMs.takeIf { it > 0 } ?: _progress.value.durationMs,
                bufferedPercent = _progress.value.bufferedPercent,
            )
        }
    }

    private fun onPreloadReady() {
        scope.launch(Dispatchers.Default) {
            val duration = awaitKernelDuration()
            if (duration > 0) {
                _uiState.update { ui ->
                    if (ui.durationMs != duration) ui.copy(durationMs = duration) else ui
                }
            }
            val resumeTo = savedProgressMs
            if (!Preferences.allowResumePlayback || !isResumableProgress(resumeTo, duration)) {
                return@launch
            }
            withContext(Dispatchers.Main) {
                if (preloadedUrl != null && _uiState.value.state == PlayerState.IDLE &&
                    !hasRestoredProgress
                ) {
                    hasRestoredProgress = true
                    kernel.seekTo(resumeTo)
                    _events.tryEmit(PlayerEvent.ShowResumeButton(resumeTo))
                    Log.i(TAG, "preload pre-seek to ${resumeTo}ms (duration=${duration}ms)")
                }
            }
        }
    }

    private suspend fun awaitKernelDuration(): Long {
        for (i in 0 until 25) {
            val duration = kernel.durationMs
            if (duration > 0) return duration
            delay(300.milliseconds)
        }
        return 0L
    }

    private fun isResumableProgress(progressMs: Long, durationMs: Long): Boolean {
        return progressMs > RESUME_THRESHOLD_MS &&
                durationMs > 0 &&
                progressMs < durationMs - RESUME_THRESHOLD_MS
    }

    override fun onBuffering() {
        if (!playWhenReady) return
        _uiState.update { state ->
            if (state.state in BUFFERING_STATES) state.copy(state = PlayerState.BUFFERING, errorReason = null) else state
        }
    }

    override fun onPlaying() {
        if (!playWhenReady) return
        maybeRestoreWatchProgress()
        _uiState.update { it.copy(state = PlayerState.PLAYING) }
        startTicker()
    }

    override fun onPaused() {
        _uiState.update { state ->
            if (state.state == PlayerState.PLAYING || state.state == PlayerState.BUFFERING) {
                state.copy(state = PlayerState.PAUSED)
            } else {
                state
            }
        }
    }

    override fun onCompleted() {
        stopTicker()
        abandonAudioFocus()
        _uiState.update { it.copy(state = PlayerState.COMPLETED) }
    }

    override fun onSeekComplete() = Unit

    override fun onBufferedUpdate(percent: Int) {
        _progress.update { it.copy(bufferedPercent = percent) }
    }

    override fun onVideoSizeChanged(width: Int, height: Int) {
        _uiState.update { it.copy(videoWidth = width, videoHeight = height) }
    }

    override fun onError(error: Throwable?, reason: PlayerErrorReason?) {
        if (_uiState.value.state == PlayerState.IDLE) {
            Log.w(TAG, "preload failed, ignore: $error")
            preloadedUrl = null
            preloadedReady = false
            return
        }
        stopTicker()
        abandonAudioFocus()
        val failureReason = reason
            ?: classifyPlayerError(error, isLocalSource = currentVideoUrl.isLocalMediaSource())
        Log.e(TAG, "onError($failureReason): $error")
        HAnalytics.logError(
            eventName = FirebaseConstants.EVENT_PLAYER_ERROR,
            source = "player",
            throwable = error,
            FirebaseConstants.PARAM_REASON to failureReason.name,
            FirebaseConstants.PARAM_KERNEL to kernelType.name,
            FirebaseConstants.PARAM_QUALITY to (qualityLinks.getOrNull(_uiState.value.currentQualityIndex)?.first),
        )
        _uiState.update { it.copy(state = PlayerState.ERROR, errorReason = failureReason) }
    }

    private fun maybeRestoreWatchProgress() {
        if (hasRestoredProgress || !_uiState.value.hasMedia) return
        if (savedProgressMs <= RESUME_THRESHOLD_MS) return
        if (!Preferences.allowResumePlayback) return
        val duration = kernel.durationMs
        if (duration > 0 && !isResumableProgress(savedProgressMs, duration)) {
            hasRestoredProgress = true
            Log.w(
                TAG,
                "saved progress ${savedProgressMs}ms out of range (duration=${duration}ms), skip resume",
            )
            return
        }
        hasRestoredProgress = true
        kernel.seekTo(savedProgressMs)
        _events.tryEmit(PlayerEvent.ShowResumeButton(savedProgressMs))
    }

    private var tickerJob: Job? = null

    private fun startTicker() {
        if (tickerJob?.isActive == true) return
        Log.i(TAG, "startTicker")
        tickerJob = scope.launch {
            while (isActive) {
                _progress.value = PlayerProgress(
                    positionMs = kernel.currentPositionMs,
                    durationMs = kernel.durationMs,
                    bufferedPercent = _progress.value.bufferedPercent,
                )
                delay(PROGRESS_INTERVAL_MS.milliseconds)
            }
        }
    }

    private fun stopTicker() {
        tickerJob?.cancel()
        tickerJob = null
    }

    private fun requestAudioFocus() {
        if (audioFocusRequest != null) return
        audioFocusRequest = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
            .setOnAudioFocusChangeListener(audioFocusChangeListener)
            .build()
            .also { audioManager.requestAudioFocus(it) }
    }

    private fun abandonAudioFocus() {
        audioFocusRequest?.let { audioManager.abandonAudioFocusRequest(it) }
        audioFocusRequest = null
        pausedByAudioFocusLoss = false
    }

    val isPlaying: Boolean
        get() = kernel.isPlaying

    val isActiveForPip: Boolean
        get() = _uiState.value.state == PlayerState.PLAYING

    val currentPositionMs: Long
        get() = kernel.currentPositionMs

    val durationMs: Long
        get() = kernel.durationMs

    val currentVideoUrl: String?
        get() = qualityLinks.getOrNull(_uiState.value.currentQualityIndex)?.second

    val isPortraitVideo: Boolean
        get() = _uiState.value.videoWidth > 0 &&
                _uiState.value.videoHeight > 0 &&
                _uiState.value.videoWidth <= _uiState.value.videoHeight

    private fun isWifiConnected(): Boolean {
        val cm = appContext.getSystemService(ConnectivityManager::class.java) ?: return true
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
    }
}

private val BUFFERING_STATES = setOf(
    PlayerState.PREPARING,
    PlayerState.BUFFERING,
    PlayerState.PLAYING,
)
