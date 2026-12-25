package com.yenaly.han1meviewer.SitesHub.Sxyprn.ui.video

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yenaly.han1meviewer.SitesHub.Sxyprn.data.model.SxyprnDetail
import com.yenaly.han1meviewer.SitesHub.Sxyprn.data.model.SxyprnSource
import com.yenaly.han1meviewer.SitesHub.Sxyprn.data.remote.SxyprnRepo
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.ui.component.player.SitePlayerState
import com.yenaly.han1meviewer.util.applicationContext
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import dagger.Lazy

typealias SxyprnPlayerState = SitePlayerState

sealed interface SxyprnDetailState {
    data object Loading : SxyprnDetailState
    data class Success(val detail: SxyprnDetail) : SxyprnDetailState
    data class Error(val message: String) : SxyprnDetailState
}

sealed interface SxyprnStreamState {
    data object Idle : SxyprnStreamState
    data class Failed(val reason: String) : SxyprnStreamState
    data object Success : SxyprnStreamState
}

@HiltViewModel
class SxyprnVideoViewModel @Inject constructor(
    private val sxyprnRepo: Lazy<SxyprnRepo>,
) : ViewModel() {

    private companion object {
        const val TAG = "SxyprnVideoVM"
    }

    private val _detailState = MutableStateFlow<SxyprnDetailState>(SxyprnDetailState.Loading)
    val detailState: StateFlow<SxyprnDetailState> = _detailState.asStateFlow()

    private val _playerState = MutableStateFlow(SxyprnPlayerState())
    val playerState: StateFlow<SxyprnPlayerState> = _playerState.asStateFlow()

    private val _streamState = MutableStateFlow<SxyprnStreamState>(SxyprnStreamState.Idle)
    val streamState: StateFlow<SxyprnStreamState> = _streamState.asStateFlow()

    private val _referer = MutableStateFlow("")
    val referer: StateFlow<String> = _referer.asStateFlow()

    private var currentSources: List<SxyprnSource> = emptyList()

    private var currentCode: String = ""
    private var loadJob: Job? = null

    fun load(code: String, force: Boolean = false) {
        if (!force && currentCode == code && _detailState.value is SxyprnDetailState.Success) return
        currentCode = code
        loadJob?.cancel()
        _detailState.value = SxyprnDetailState.Loading
        _streamState.value = SxyprnStreamState.Idle
        _referer.value = ""
        currentSources = emptyList()
        _playerState.update {
            it.copy(url = "", quality = "", qualityOptions = emptyMap(), isReady = false, isPlaying = false)
        }
        loadJob = viewModelScope.launch {
            sxyprnRepo.get().detail(code)
                .onSuccess { detail ->
                    _detailState.value = SxyprnDetailState.Success(detail)
                    applySources(detail)
                }
                .onFailure {
                    Log.e(TAG, "detail failed", it)
                    _detailState.value =
                        SxyprnDetailState.Error(it.message ?: it.javaClass.simpleName)
                }
        }
    }

    private fun pick(sources: List<SxyprnSource>): SxyprnSource? =
        sources.maxByOrNull { it.height } ?: sources.firstOrNull()

    private fun applySources(detail: SxyprnDetail) {
        val chosen = pick(detail.sources)
        if (chosen == null) {
            _streamState.value =
                SxyprnStreamState.Failed(applicationContext.getString(R.string.sxyprn_err_no_link))
            return
        }
        currentSources = detail.sources
        _referer.value = chosen.referer
        _playerState.update {
            it.copy(
                url = chosen.url,
                quality = chosen.label,
                qualityOptions = detail.sources.associate { s -> s.label to s.url },
                isReady = true,
            )
        }
        _streamState.value = SxyprnStreamState.Success
    }

    fun retry() = load(currentCode, force = true)

    fun setQuality(quality: String) {
        val url = _playerState.value.qualityOptions[quality] ?: return
        currentSources.firstOrNull { it.label == quality }?.let { _referer.value = it.referer }
        _playerState.update { it.copy(quality = quality, url = url) }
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
