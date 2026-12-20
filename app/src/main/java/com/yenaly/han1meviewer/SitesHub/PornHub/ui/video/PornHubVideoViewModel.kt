package com.yenaly.han1meviewer.SitesHub.PornHub.ui.video

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yenaly.han1meviewer.SitesHub.MissAV.ui.video.SubtitleCue
import com.yenaly.han1meviewer.SitesHub.PornHub.data.model.PornHubChannel
import com.yenaly.han1meviewer.SitesHub.PornHub.data.model.PornHubComment
import com.yenaly.han1meviewer.SitesHub.PornHub.data.model.PornHubDetail
import com.yenaly.han1meviewer.SitesHub.PornHub.data.model.PornHubPlaylist
import com.yenaly.han1meviewer.SitesHub.PornHub.data.model.PornHubSource
import com.yenaly.han1meviewer.SitesHub.PornHub.data.remote.PornHubRepo
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.ui.component.player.SitePlayerState
import com.yenaly.han1meviewer.util.applicationContext
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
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

/** Like / dislike / favourite state of the open video. [busy] blocks double taps. */
data class PornHubActionState(
    val likes: Int = 0,
    val dislikes: Int = 0,
    /** 1 = liked, 0 = disliked, -1 = no vote. */
    val userVote: Int = -1,
    val isFavourite: Boolean = false,
    val busy: Boolean = false,
)

/** The uploader box under the player and its subscribe state. [busy] blocks double taps. */
data class PornHubChannelState(
    val channel: PornHubChannel? = null,
    val busy: Boolean = false,
)

sealed interface PornHubPlaylistsState {
    data object Idle : PornHubPlaylistsState
    data object Loading : PornHubPlaylistsState
    data class Loaded(val items: List<PornHubPlaylist>) : PornHubPlaylistsState
    data class Error(val message: String) : PornHubPlaylistsState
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

    private val _actions = MutableStateFlow(PornHubActionState())
    val actions: StateFlow<PornHubActionState> = _actions.asStateFlow()

    private val _channel = MutableStateFlow(PornHubChannelState())
    val channel: StateFlow<PornHubChannelState> = _channel.asStateFlow()

    private val _playlists = MutableStateFlow<PornHubPlaylistsState>(PornHubPlaylistsState.Idle)
    val playlists: StateFlow<PornHubPlaylistsState> = _playlists.asStateFlow()

    /** One-off messages (toasts) for finished or failed account actions. */
    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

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
        _actions.value = PornHubActionState()
        _channel.value = PornHubChannelState()
        _playlists.value = PornHubPlaylistsState.Idle
        commentsJob?.cancel()
        _comments.value = PornHubCommentsUiState()
        _playerState.update {
            it.copy(url = "", quality = "", qualityOptions = emptyMap(), isReady = false, isPlaying = false)
        }
        loadJob = viewModelScope.launch {
            pornHubRepo.get().detail(code)
                .onSuccess { detail ->
                    currentDetail = detail
                    _actions.value = PornHubActionState(
                        likes = detail.likes,
                        dislikes = detail.dislikes,
                        userVote = detail.userVote,
                        isFavourite = detail.isFavourite,
                    )
                    _channel.value = PornHubChannelState(channel = detail.channel)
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

    // ---- account actions ----------------------------------------------------------------------

    private fun say(res: Int, vararg args: Any) {
        _messages.tryEmit(applicationContext.getString(res, *args))
    }

    private fun fail(e: Throwable) {
        if (e.message == PornHubRepo.SIGN_IN_REQUIRED) say(R.string.pornhub_act_signin)
        else say(R.string.pornhub_act_failed, e.message ?: e.javaClass.simpleName)
    }

    private fun runAction(block: suspend (PornHubDetail) -> Unit) {
        val detail = currentDetail ?: return
        if (_actions.value.busy) return
        _actions.update { it.copy(busy = true) }
        viewModelScope.launch {
            try {
                block(detail)
            } finally {
                _actions.update { it.copy(busy = false) }
            }
        }
    }

    fun like() = vote(true)

    fun dislike() = vote(false)

    private fun vote(like: Boolean) = runAction { detail ->
        val now = _actions.value
        if ((like && now.userVote == 1) || (!like && now.userVote == 0)) {
            say(if (like) R.string.pornhub_act_liked else R.string.pornhub_act_disliked)
            return@runAction
        }
        pornHubRepo.get()
            .rateVideo(detail.copy(likes = now.likes, dislikes = now.dislikes), like)
            .onSuccess {
                _actions.update { s ->
                    var up = s.likes
                    var down = s.dislikes
                    if (like) {
                        up += 1
                        if (s.userVote == 0) down = (down - 1).coerceAtLeast(0)
                    } else {
                        down += 1
                        if (s.userVote == 1) up = (up - 1).coerceAtLeast(0)
                    }
                    s.copy(likes = up, dislikes = down, userVote = if (like) 1 else 0)
                }
                say(if (like) R.string.pornhub_act_liked else R.string.pornhub_act_disliked)
            }
            .onFailure(::fail)
    }

    fun toggleFavourite() = runAction { detail ->
        pornHubRepo.get().toggleFavourite(detail, _actions.value.isFavourite)
            .onSuccess { isFavourite ->
                _actions.update { it.copy(isFavourite = isFavourite) }
                say(if (isFavourite) R.string.pornhub_act_fav_added else R.string.pornhub_act_fav_removed)
            }
            .onFailure(::fail)
    }

    /** Subscribes to / unsubscribes from the uploader shown under the player. */
    fun toggleSubscribe() {
        val detail = currentDetail ?: return
        val state = _channel.value
        val channel = state.channel ?: return
        if (state.busy) return
        _channel.value = state.copy(busy = true)
        viewModelScope.launch {
            val subscribe = !channel.isSubscribed
            pornHubRepo.get().setSubscribed(detail, channel, subscribe)
                .onSuccess { updated ->
                    // Another video may have been opened while the request ran.
                    if (currentDetail === detail) _channel.value = PornHubChannelState(updated)
                    say(
                        if (subscribe) R.string.pornhub_act_subscribed else R.string.pornhub_act_unsubscribed,
                        channel.name,
                    )
                }
                .onFailure {
                    if (currentDetail === detail) _channel.update { s -> s.copy(busy = false) }
                    fail(it)
                }
        }
    }

    fun addToWatchLater() = runAction { detail ->
        pornHubRepo.get().addToWatchLater(detail)
            .onSuccess { say(R.string.pornhub_act_later_added) }
            .onFailure(::fail)
    }

    fun loadPlaylists() {
        if (_playlists.value is PornHubPlaylistsState.Loading) return
        _playlists.value = PornHubPlaylistsState.Loading
        viewModelScope.launch {
            pornHubRepo.get().userPlaylists()
                .onSuccess { _playlists.value = PornHubPlaylistsState.Loaded(it) }
                .onFailure {
                    _playlists.value = PornHubPlaylistsState.Error(
                        if (it.message == PornHubRepo.SIGN_IN_REQUIRED)
                            applicationContext.getString(R.string.pornhub_act_signin)
                        else it.message ?: it.javaClass.simpleName
                    )
                }
        }
    }

    fun addToPlaylist(playlist: PornHubPlaylist) = runAction { detail ->
        pornHubRepo.get().addToPlaylist(detail, playlist.id)
            .onSuccess { say(R.string.pornhub_act_playlist_added) }
            .onFailure(::fail)
    }

    fun reportVideo(reason: String) = runAction { detail ->
        pornHubRepo.get().reportVideo(detail, reason)
            .onSuccess { say(R.string.pornhub_act_reported) }
            .onFailure(::fail)
    }

    fun rateComment(comment: PornHubComment, up: Boolean) {
        val detail = currentDetail ?: return
        viewModelScope.launch {
            pornHubRepo.get().rateComment(detail, comment, up)
                .onSuccess {
                    _comments.update { state ->
                        state.copy(items = state.items.map {
                            if (it.id == comment.id) it.copy(upvotes = it.upvotes + if (up) 1 else -1) else it
                        })
                    }
                }
                .onFailure(::fail)
        }
    }

    fun reportComment(comment: PornHubComment) {
        val detail = currentDetail ?: return
        viewModelScope.launch {
            pornHubRepo.get().reportComment(detail, comment)
                .onSuccess {
                    _comments.update { state -> state.copy(items = state.items.filter { it.id != comment.id }) }
                    say(R.string.pornhub_act_comment_reported)
                }
                .onFailure(::fail)
        }
    }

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
