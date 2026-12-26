package com.yenaly.han1meviewer.SitesHub.XXXParodyHD.ui.video

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SitesHub.XXXParodyHD.common.XXXParodyHDSettings
import com.yenaly.han1meviewer.SitesHub.XXXParodyHD.data.model.XXXParodyHDDetail
import com.yenaly.han1meviewer.SitesHub.XXXParodyHD.data.model.XXXParodyHDSource
import com.yenaly.han1meviewer.SitesHub.XXXParodyHD.data.remote.XXXParodyHDRepo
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

typealias XXXParodyHDPlayerState = SitePlayerState

sealed interface XXXParodyHDDetailState {
    data object Loading : XXXParodyHDDetailState
    data class Success(val detail: XXXParodyHDDetail) : XXXParodyHDDetailState
    data class Error(val message: String) : XXXParodyHDDetailState
}

sealed interface XXXParodyHDStreamState {
    data object Idle : XXXParodyHDStreamState
    data class Failed(val reason: String) : XXXParodyHDStreamState
    data object Success : XXXParodyHDStreamState
}

data class XXXParodyHDEngagement(
    val likes: String = "",
    val dislikes: String = "",
    val pct: String = "",
    val userVote: String? = null,
    val submitting: Boolean = false,
)

@HiltViewModel
class XXXParodyHDVideoViewModel @Inject constructor(
    private val xxxParodyHdRepo: Lazy<XXXParodyHDRepo>,
) : ViewModel() {

    private companion object {
        const val TAG = "XXXParodyHDVideoVM"
    }

    private val _detailState = MutableStateFlow<XXXParodyHDDetailState>(XXXParodyHDDetailState.Loading)
    val detailState: StateFlow<XXXParodyHDDetailState> = _detailState.asStateFlow()

    private val _engagement = MutableStateFlow(XXXParodyHDEngagement())
    val engagement: StateFlow<XXXParodyHDEngagement> = _engagement.asStateFlow()

    private val _playerState = MutableStateFlow(XXXParodyHDPlayerState())
    val playerState: StateFlow<XXXParodyHDPlayerState> = _playerState.asStateFlow()

    private val _streamState = MutableStateFlow<XXXParodyHDStreamState>(XXXParodyHDStreamState.Idle)
    val streamState: StateFlow<XXXParodyHDStreamState> = _streamState.asStateFlow()

    private val _referer = MutableStateFlow("")
    val referer: StateFlow<String> = _referer.asStateFlow()

    private var currentSources: List<XXXParodyHDSource> = emptyList()
    private val failedUrls = mutableSetOf<String>()

    private var currentCode: String = ""
    private var loadJob: Job? = null
    private var viewJob: Job? = null
    private var voteJob: Job? = null

    fun load(code: String, force: Boolean = false) {
        if (!force && currentCode == code && _detailState.value is XXXParodyHDDetailState.Success) return
        currentCode = code
        loadJob?.cancel()
        viewJob?.cancel()
        voteJob?.cancel()
        failedUrls.clear()
        _detailState.value = XXXParodyHDDetailState.Loading
        _engagement.value = XXXParodyHDEngagement()
        _streamState.value = XXXParodyHDStreamState.Idle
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
            xxxParodyHdRepo.get().detail(code)
                .onSuccess { detail ->
                    _detailState.value = XXXParodyHDDetailState.Success(detail)
                    _engagement.value = XXXParodyHDEngagement(
                        likes = detail.likes,
                        dislikes = detail.dislikes,
                        pct = detail.ratingPercent,
                        userVote = if (detail.postId.isNotBlank()) {
                            XXXParodyHDSettings.savedVote(detail.postId)
                        } else null,
                    )
                    if (detail.postId.isNotBlank()) {
                        registerView(detail)
                    }
                    applySources(detail)
                }
                .onFailure {
                    Log.e(TAG, "detail failed", it)
                    _detailState.value =
                        XXXParodyHDDetailState.Error(it.message ?: it.javaClass.simpleName)
                }
        }
    }

    private fun registerView(detail: XXXParodyHDDetail) {
        viewJob?.cancel()
        viewJob = viewModelScope.launch {
            xxxParodyHdRepo.get().registerView(detail.postId)
                .onSuccess { views ->
                    if (views.isBlank()) return@onSuccess
                    val current = _detailState.value
                    if (current is XXXParodyHDDetailState.Success && current.detail.code == currentCode) {
                        _detailState.value = current.copy(detail = current.detail.copy(views = views))
                    }
                }
        }
    }

    fun vote(choice: String) {
        val detail = (_detailState.value as? XXXParodyHDDetailState.Success)?.detail ?: return
        if (detail.postId.isBlank() || choice !in setOf("up", "down")) return
        val cur = _engagement.value
        if (cur.userVote != null || cur.submitting) return
        voteJob?.cancel()
        _engagement.value = cur.copy(submitting = true)
        voteJob = viewModelScope.launch {
            xxxParodyHdRepo.get().vote(detail.postId, choice)
                .onSuccess { result ->
                    XXXParodyHDSettings.rememberVote(detail.postId, choice)
                    _engagement.value = XXXParodyHDEngagement(
                        likes = result.up.toString(),
                        dislikes = result.down.toString(),
                        pct = result.pct.toString(),
                        userVote = choice,
                    )
                }
                .onFailure {
                    Log.w(TAG, "vote failed", it)
                    _engagement.update { it.copy(submitting = false) }
                }
        }
    }

    private fun pick(sources: List<XXXParodyHDSource>): XXXParodyHDSource? =
        sources.maxByOrNull { it.height } ?: sources.firstOrNull()

    private fun playSource(source: XXXParodyHDSource) {
        _referer.value = source.referer
        xxxParodyHdRepo.get().rememberReferer(currentCode, source.referer)
        _playerState.update {
            it.copy(
                url = source.url,
                quality = source.label,
                qualityOptions = currentSources.associate { s -> s.label to s.url },
                isReady = true,
            )
        }
        _streamState.value = XXXParodyHDStreamState.Success
    }

    private fun applySources(detail: XXXParodyHDDetail) {
        currentSources = detail.sources
        val chosen = pick(currentSources)
        if (chosen == null) {
            _streamState.value =
                XXXParodyHDStreamState.Failed(applicationContext.getString(R.string.xxxparodyhd_err_no_link))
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
                XXXParodyHDStreamState.Failed(applicationContext.getString(R.string.xxxparodyhd_err_no_link))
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
        viewJob?.cancel()
        voteJob?.cancel()
    }
}
