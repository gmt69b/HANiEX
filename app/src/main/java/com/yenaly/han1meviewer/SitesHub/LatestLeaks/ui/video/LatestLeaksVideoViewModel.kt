package com.yenaly.han1meviewer.SitesHub.LatestLeaks.ui.video

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SitesHub.LatestLeaks.data.model.LatestLeaksDetail
import com.yenaly.han1meviewer.SitesHub.LatestLeaks.data.model.LatestLeaksSource
import com.yenaly.han1meviewer.SitesHub.LatestLeaks.data.remote.LatestLeaksRepo
import com.yenaly.han1meviewer.ui.component.player.SitePlayerState
import com.yenaly.han1meviewer.util.applicationContext
import dagger.Lazy
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

typealias LatestLeaksPlayerState = SitePlayerState

sealed interface LatestLeaksDetailState {
    data object Loading : LatestLeaksDetailState
    data class Success(val detail: LatestLeaksDetail) : LatestLeaksDetailState
    data class Error(val message: String) : LatestLeaksDetailState
}

sealed interface LatestLeaksStreamState {
    data object Idle : LatestLeaksStreamState
    data class Failed(val reason: String) : LatestLeaksStreamState
    data object Success : LatestLeaksStreamState
}

@HiltViewModel
class LatestLeaksVideoViewModel @Inject constructor(
    private val latestLeaksRepo: Lazy<LatestLeaksRepo>,
) : ViewModel() {

    private companion object {
        const val TAG = "LatestLeaksVideoVM"
    }

    private val _detailState = MutableStateFlow<LatestLeaksDetailState>(LatestLeaksDetailState.Loading)
    val detailState: StateFlow<LatestLeaksDetailState> = _detailState.asStateFlow()

    private val _playerState = MutableStateFlow(LatestLeaksPlayerState())
    val playerState: StateFlow<LatestLeaksPlayerState> = _playerState.asStateFlow()

    private val _streamState = MutableStateFlow<LatestLeaksStreamState>(LatestLeaksStreamState.Idle)
    val streamState: StateFlow<LatestLeaksStreamState> = _streamState.asStateFlow()

    private val _referer = MutableStateFlow("")
    val referer: StateFlow<String> = _referer.asStateFlow()

    private var currentSources: List<LatestLeaksSource> = emptyList()
    private val failedUrls = mutableSetOf<String>()

    private var currentCode: String = ""
    private var loadJob: Job? = null

    fun load(code: String, force: Boolean = false) {
        if (!force && currentCode == code && _detailState.value is LatestLeaksDetailState.Success) return
        currentCode = code
        loadJob?.cancel()
        failedUrls.clear()
        _detailState.value = LatestLeaksDetailState.Loading
        _streamState.value = LatestLeaksStreamState.Idle
        _referer.value = ""
        currentSources = emptyList()
        _playerState.update {
            it.copy(
                url = "",
                quality = "",
                qualityOptions = emptyMap(),
                isReady = false,
                isPlaying = false,
                position = 0L,
                duration = 0L,
            )
        }
        loadJob = viewModelScope.launch {
            latestLeaksRepo.get().detail(code)
                .onSuccess { detail ->
                    _detailState.value = LatestLeaksDetailState.Success(detail)
                    applySources(detail)
                }
                .onFailure {
                    Log.e(TAG, "detail failed", it)
                    _detailState.value =
                        LatestLeaksDetailState.Error(it.message ?: it.javaClass.simpleName)
                }
        }
    }

    private fun pick(sources: List<LatestLeaksSource>): LatestLeaksSource? =
        sources.maxByOrNull { it.height } ?: sources.firstOrNull()

    private fun playSource(source: LatestLeaksSource) {
        _referer.value = source.referer
        latestLeaksRepo.get().rememberReferer(currentCode, source.referer)
        _playerState.update {
            it.copy(
                url = source.url,
                quality = source.label,
                qualityOptions = currentSources.associate { s -> s.label to s.url },
                isReady = true,
            )
        }
        _streamState.value = LatestLeaksStreamState.Success
    }

    private fun applySources(detail: LatestLeaksDetail) {
        currentSources = detail.sources
        val chosen = pick(currentSources)
        if (chosen == null) {
            _streamState.value =
                LatestLeaksStreamState.Failed(applicationContext.getString(R.string.latestleaks_err_no_link))
            return
        }
        playSource(chosen)
    }

    /** Called by the player when [url] cannot be played: try the next available source. */
    fun onPlaybackFailed(url: String) {
        if (url.isBlank() || url != _playerState.value.url) return
        failedUrls.add(url)
        val next = currentSources
            .sortedByDescending { it.height }
            .firstOrNull { it.url !in failedUrls }
        if (next != null) {
            playSource(next)
        } else {
            _playerState.update { it.copy(isReady = false, isPlaying = false) }
            _streamState.value =
                LatestLeaksStreamState.Failed(applicationContext.getString(R.string.latestleaks_err_no_link))
        }
    }

    fun retry() = load(currentCode, force = true)

    fun setQuality(quality: String) {
        val source = currentSources.firstOrNull { it.label == quality } ?: return
        failedUrls.remove(source.url)
        playSource(source)
    }

    fun setSpeed(speed: Float) = _playerState.update { it.copy(speed = speed) }

    fun setPlaying(playing: Boolean) = _playerState.update { it.copy(isPlaying = playing) }

    fun setPosition(position: Long, duration: Long) = _playerState.update {
        it.copy(position = position, duration = if (duration > 0) duration else it.duration)
    }

    fun setFullscreen(fullscreen: Boolean) = _playerState.update { it.copy(isFullscreen = fullscreen) }

    override fun onCleared() {
        super.onCleared()
        loadJob?.cancel()
    }
}
