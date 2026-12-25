package com.yenaly.han1meviewer.SitesHub.PimpBunny.ui.video

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yenaly.han1meviewer.SitesHub.PimpBunny.data.model.PimpBunnyDetail
import com.yenaly.han1meviewer.SitesHub.PimpBunny.data.model.PimpBunnySource
import com.yenaly.han1meviewer.SitesHub.PimpBunny.data.remote.PimpBunnyRepo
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

typealias PimpBunnyPlayerState = SitePlayerState

sealed interface PimpBunnyDetailState {
    data object Loading : PimpBunnyDetailState
    data class Success(val detail: PimpBunnyDetail) : PimpBunnyDetailState
    data class Error(val message: String) : PimpBunnyDetailState
}

sealed interface PimpBunnyStreamState {
    data object Idle : PimpBunnyStreamState
    data class Failed(val reason: String) : PimpBunnyStreamState
    data object Success : PimpBunnyStreamState
}

@HiltViewModel
class PimpBunnyVideoViewModel @Inject constructor(
    private val pimpBunnyRepo: Lazy<PimpBunnyRepo>,
) : ViewModel() {

    private companion object {
        const val TAG = "PimpBunnyVideoVM"
    }

    private val _detailState = MutableStateFlow<PimpBunnyDetailState>(PimpBunnyDetailState.Loading)
    val detailState: StateFlow<PimpBunnyDetailState> = _detailState.asStateFlow()

    private val _playerState = MutableStateFlow(PimpBunnyPlayerState())
    val playerState: StateFlow<PimpBunnyPlayerState> = _playerState.asStateFlow()

    private val _streamState = MutableStateFlow<PimpBunnyStreamState>(PimpBunnyStreamState.Idle)
    val streamState: StateFlow<PimpBunnyStreamState> = _streamState.asStateFlow()

    private val _referer = MutableStateFlow("")
    val referer: StateFlow<String> = _referer.asStateFlow()

    private var currentSources: List<PimpBunnySource> = emptyList()

    private var currentCode: String = ""
    private var loadJob: Job? = null

    fun load(code: String, force: Boolean = false) {
        if (!force && currentCode == code && _detailState.value is PimpBunnyDetailState.Success) return
        currentCode = code
        loadJob?.cancel()
        _detailState.value = PimpBunnyDetailState.Loading
        _streamState.value = PimpBunnyStreamState.Idle
        _referer.value = ""
        currentSources = emptyList()
        _playerState.update {
            it.copy(url = "", quality = "", qualityOptions = emptyMap(), isReady = false, isPlaying = false)
        }
        loadJob = viewModelScope.launch {
            pimpBunnyRepo.get().detail(code)
                .onSuccess { detail ->
                    _detailState.value = PimpBunnyDetailState.Success(detail)
                    applySources(detail)
                }
                .onFailure {
                    Log.e(TAG, "detail failed", it)
                    _detailState.value =
                        PimpBunnyDetailState.Error(it.message ?: it.javaClass.simpleName)
                }
        }
    }

    private fun pick(sources: List<PimpBunnySource>): PimpBunnySource? =
        sources.firstOrNull { it.isDefault } ?: sources.maxByOrNull { it.height }

    private fun applySources(detail: PimpBunnyDetail) {
        val chosen = pick(detail.sources)
        if (chosen == null) {
            _streamState.value =
                PimpBunnyStreamState.Failed(applicationContext.getString(R.string.pimpbunny_err_no_link))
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
        _streamState.value = PimpBunnyStreamState.Success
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
