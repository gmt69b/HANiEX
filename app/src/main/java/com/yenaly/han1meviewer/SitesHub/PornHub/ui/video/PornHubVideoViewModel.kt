package com.yenaly.han1meviewer.SitesHub.PornHub.ui.video

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yenaly.han1meviewer.SitesHub.MissAV.ui.video.SubtitleCue
import com.yenaly.han1meviewer.SitesHub.PornHub.data.model.PornHubComment
import com.yenaly.han1meviewer.SitesHub.PornHub.data.model.PornHubDetail
import com.yenaly.han1meviewer.SitesHub.PornHub.data.model.PornHubSource
import com.yenaly.han1meviewer.SitesHub.PornHub.data.remote.PornHubRepo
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

typealias PornHubPlayerState = SitePlayerState

data class PornHubCommentsUiState(
    val items: List<PornHubComment> = emptyList(),
    val popular: Boolean = true,
    val page: Int = 1,
    val isLoading: Boolean = false,
    val hasMore: Boolean = false,
    val failed: Boolean = false,
)

sealed interface PornHubDetailState {
    data object Loading : PornHubDetailState
    data class Success(val detail: PornHubDetail) : PornHubDetailState
    data class Error(val message: String) : PornHubDetailState
}

sealed interface PornHubStreamState {
    data object Idle : PornHubStreamState
    data class Failed(val reason: String) : PornHubStreamState
    data object Success : PornHubStreamState
}

@HiltViewModel
class PornHubVideoViewModel @Inject constructor(
    private val pornHubRepo: Lazy<PornHubRepo>,
) : ViewModel() {

    private companion object {
        const val TAG = "PornHubVideoVM"
    }

    private val _detailState = MutableStateFlow<PornHubDetailState>(PornHubDetailState.Loading)
    val detailState: StateFlow<PornHubDetailState> = _detailState.asStateFlow()

    private val _playerState = MutableStateFlow(PornHubPlayerState())
    val playerState: StateFlow<PornHubPlayerState> = _playerState.asStateFlow()

    private val _streamState = MutableStateFlow<PornHubStreamState>(PornHubStreamState.Idle)
    val streamState: StateFlow<PornHubStreamState> = _streamState.asStateFlow()

    private val _referer = MutableStateFlow("")
    val referer: StateFlow<String> = _referer.asStateFlow()

    private var currentSources: List<PornHubSource> = emptyList()

    private val _comments = MutableStateFlow(PornHubCommentsUiState())
    val comments: StateFlow<PornHubCommentsUiState> = _comments.asStateFlow()
    private var currentDetail: PornHubDetail? = null
    private var commentsJob: Job? = null

    private var currentCode: String = ""
    private var loadJob: Job? = null

    fun load(code: String, force: Boolean = false) {
        if (!force && currentCode == code && _detailState.value is PornHubDetailState.Success) return
        currentCode = code
        loadJob?.cancel()
        _detailState.value = PornHubDetailState.Loading
        _streamState.value = PornHubStreamState.Idle
        _referer.value = ""
        currentSources = emptyList()
        currentDetail = null
        commentsJob?.cancel()
        _comments.value = PornHubCommentsUiState()
        _playerState.update {
            it.copy(url = "", quality = "", qualityOptions = emptyMap(), isReady = false, isPlaying = false)
        }
        loadJob = viewModelScope.launch {
            pornHubRepo.get().detail(code)
                .onSuccess { detail ->
                    currentDetail = detail
                    _comments.value = PornHubCommentsUiState(
                        items = detail.comments,
                        hasMore = detail.commentId.isNotBlank() && detail.comments.isNotEmpty(),
                    )
                    _detailState.value = PornHubDetailState.Success(detail)
                    applySources(detail)
                }
                .onFailure {
                    Log.e(TAG, "detail failed", it)
                    _detailState.value =
                        PornHubDetailState.Error(it.message ?: it.javaClass.simpleName)
                }
        }
    }

    private fun pick(sources: List<PornHubSource>): PornHubSource? =
        sources.maxByOrNull { it.height } ?: sources.firstOrNull()

    private fun applySources(detail: PornHubDetail) {
        val chosen = pick(detail.sources)
        if (chosen == null) {
            _streamState.value =
                PornHubStreamState.Failed(applicationContext.getString(R.string.pornhub_err_no_link))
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
        _streamState.value = PornHubStreamState.Success
    }

    fun retry() = load(currentCode, force = true)

    /** Switches between Popular and Newest comments and reloads page 1. */
    fun setCommentsSort(popular: Boolean) {
        val detail = currentDetail ?: return
        if (popular == _comments.value.popular && _comments.value.page == 1 && !_comments.value.failed) return
        commentsJob?.cancel()
        _comments.value = PornHubCommentsUiState(popular = popular, isLoading = true)
        commentsJob = viewModelScope.launch {
            pornHubRepo.get().comments(detail, popular, 1)
                .onSuccess { list ->
                    _comments.value = PornHubCommentsUiState(
                        items = list, popular = popular, page = 1, hasMore = list.isNotEmpty(),
                    )
                }
                .onFailure { _comments.value = PornHubCommentsUiState(popular = popular, failed = true) }
        }
    }

    fun loadMoreComments() {
        val detail = currentDetail ?: return
        val cur = _comments.value
        if (cur.isLoading || !cur.hasMore) return
        _comments.value = cur.copy(isLoading = true, failed = false)
        commentsJob = viewModelScope.launch {
            pornHubRepo.get().comments(detail, cur.popular, cur.page + 1)
                .onSuccess { list ->
                    val known = cur.items.mapTo(HashSet()) { it.id }
                    val fresh = list.filter { it.id !in known }
                    _comments.value = cur.copy(
                        items = cur.items + fresh, page = cur.page + 1,
                        isLoading = false, hasMore = fresh.isNotEmpty(),
                    )
                }
                .onFailure { _comments.value = cur.copy(isLoading = false, failed = true) }
        }
    }

    /** Official captions (if the video has any). */
    suspend fun loadCaptions(): Result<List<SubtitleCue>> {
        val detail = currentDetail ?: return Result.success(emptyList())
        return pornHubRepo.get().captions(detail)
    }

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
