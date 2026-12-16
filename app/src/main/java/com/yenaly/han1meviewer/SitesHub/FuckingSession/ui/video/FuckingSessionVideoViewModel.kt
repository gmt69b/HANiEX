package com.yenaly.han1meviewer.SitesHub.FuckingSession.ui.video

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yenaly.han1meviewer.SitesHub.FuckingSession.data.model.FuckingSessionDetail
import com.yenaly.han1meviewer.SitesHub.FuckingSession.data.model.FuckingSessionServer
import com.yenaly.han1meviewer.SitesHub.FuckingSession.data.model.FuckingSessionSource
import com.yenaly.han1meviewer.SitesHub.FuckingSession.data.remote.FuckingSessionRepo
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

typealias FuckingSessionPlayerState = SitePlayerState

sealed interface FuckingSessionDetailState {
    data object Loading : FuckingSessionDetailState
    data class Success(val detail: FuckingSessionDetail) : FuckingSessionDetailState
    data class Error(val message: String) : FuckingSessionDetailState
}

sealed interface FuckingSessionStreamState {
    data object Idle : FuckingSessionStreamState
    data class Failed(val reason: String) : FuckingSessionStreamState
    data object Success : FuckingSessionStreamState
}

@HiltViewModel
class FuckingSessionVideoViewModel @Inject constructor(
    private val fuckingSessionRepo: Lazy<FuckingSessionRepo>,
) : ViewModel() {

    private companion object {
        const val TAG = "FuckingSessionVideoVM"
    }

    private val _detailState = MutableStateFlow<FuckingSessionDetailState>(FuckingSessionDetailState.Loading)
    val detailState: StateFlow<FuckingSessionDetailState> = _detailState.asStateFlow()

    private val _playerState = MutableStateFlow(FuckingSessionPlayerState())
    val playerState: StateFlow<FuckingSessionPlayerState> = _playerState.asStateFlow()

    private val _streamState = MutableStateFlow<FuckingSessionStreamState>(FuckingSessionStreamState.Idle)
    val streamState: StateFlow<FuckingSessionStreamState> = _streamState.asStateFlow()

    private val _referer = MutableStateFlow("")
    val referer: StateFlow<String> = _referer.asStateFlow()

    private val _activeServer = MutableStateFlow<FuckingSessionServer?>(null)
    val activeServer: StateFlow<FuckingSessionServer?> = _activeServer.asStateFlow()

    private val _switchingTo = MutableStateFlow<String?>(null)
    val switchingTo: StateFlow<String?> = _switchingTo.asStateFlow()

    /** Servers that did not work for the current video. */
    private val failedServers = mutableSetOf<String>()
    private var switchJob: Job? = null

    private var currentSources: List<FuckingSessionSource> = emptyList()

    private var currentCode: String = ""
    private var loadJob: Job? = null

    fun load(code: String, force: Boolean = false) {
        if (!force && currentCode == code && _detailState.value is FuckingSessionDetailState.Success) return
        currentCode = code
        loadJob?.cancel()
        switchJob?.cancel()
        failedServers.clear()
        _activeServer.value = null
        _switchingTo.value = null
        _detailState.value = FuckingSessionDetailState.Loading
        _streamState.value = FuckingSessionStreamState.Idle
        _referer.value = ""
        currentSources = emptyList()
        _playerState.update {
            it.copy(url = "", quality = "", qualityOptions = emptyMap(), isReady = false, isPlaying = false)
        }
        loadJob = viewModelScope.launch {
            fuckingSessionRepo.get().detail(code)
                .onSuccess { detail ->
                    _detailState.value = FuckingSessionDetailState.Success(detail)
                    applySources(detail)
                }
                .onFailure {
                    Log.e(TAG, "detail failed", it)
                    _detailState.value =
                        FuckingSessionDetailState.Error(it.message ?: it.javaClass.simpleName)
                }
        }
    }

    private fun pick(sources: List<FuckingSessionSource>): FuckingSessionSource? =
        sources.maxByOrNull { it.height } ?: sources.firstOrNull()

    private fun applySources(detail: FuckingSessionDetail) {
        val active = detail.activeServer
        detail.servers.takeWhile { it != active }.forEach { failedServers.add(it.url) }
        _activeServer.value = active
        if (!play(detail.sources)) {
            _streamState.value =
                FuckingSessionStreamState.Failed(applicationContext.getString(R.string.fuckingsession_err_no_link))
        }
    }

    private fun play(sources: List<FuckingSessionSource>): Boolean {
        val chosen = pick(sources) ?: return false
        currentSources = sources
        _referer.value = chosen.referer
        fuckingSessionRepo.get().rememberReferer(currentCode, chosen.referer)
        _playerState.update {
            it.copy(
                url = chosen.url,
                quality = chosen.label,
                qualityOptions = sources.associate { s -> s.label to s.url },
                isReady = true,
            )
        }
        _streamState.value = FuckingSessionStreamState.Success
        return true
    }

    /** Called by the player when [url] cannot be played: move on to the next server. */
    fun onPlaybackFailed(url: String) {
        if (url != _playerState.value.url || switchJob?.isActive == true) return
        _activeServer.value?.let { failedServers.add(it.url) }
        switchServer(first = null)
    }

    /** A server picked by the user; the others are still used if it does not work. */
    fun selectServer(server: FuckingSessionServer) {
        if (server == _activeServer.value && server.url !in failedServers) return
        failedServers.remove(server.url)
        switchServer(first = server)
    }

    private fun switchServer(first: FuckingSessionServer?) {
        val detail = (_detailState.value as? FuckingSessionDetailState.Success)?.detail ?: return
        val candidates = (listOfNotNull(first) + detail.servers).distinct()
            .filter { it.url !in failedServers }
        switchJob?.cancel()
        switchJob = viewModelScope.launch {
            for (server in candidates) {
                _switchingTo.value = server.name
                val sources = fuckingSessionRepo.get().sources(server, detail.pageUrl)
                if (sources.isNotEmpty()) {
                    _activeServer.value = server
                    _switchingTo.value = null
                    play(sources)
                    return@launch
                }
                failedServers.add(server.url)
            }
            _switchingTo.value = null
            _streamState.value = FuckingSessionStreamState.Failed(
                applicationContext.getString(R.string.fuckingsession_err_all_servers)
            )
        }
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
        switchJob?.cancel()
    }
}
