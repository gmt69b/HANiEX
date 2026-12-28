package com.yenaly.han1meviewer.SitesHub.PornHoarder.ui.video

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SitesHub.PornHoarder.common.PornHoarderAuth
import com.yenaly.han1meviewer.SitesHub.PornHoarder.common.PornHoarderConstants
import com.yenaly.han1meviewer.SitesHub.PornHoarder.data.model.PornHoarderCardActions
import com.yenaly.han1meviewer.SitesHub.PornHoarder.data.model.PornHoarderDetail
import com.yenaly.han1meviewer.SitesHub.PornHoarder.data.model.PornHoarderSource
import com.yenaly.han1meviewer.SitesHub.PornHoarder.data.remote.PornHoarderRepo
import com.yenaly.han1meviewer.logic.model.HanimeInfo
import com.yenaly.han1meviewer.ui.component.player.SitePlayerState
import com.yenaly.han1meviewer.util.applicationContext
import dagger.Lazy
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

typealias PornHoarderPlayerState = SitePlayerState

data class PornHoarderVideoActionsState(
    val actionId: String = "",
    val favouriteAction: String = "add",
    val watchlistAction: String = "add",
    val liked: Boolean = false,
    val busy: String? = null,
) {
    val favourite: Boolean get() = favouriteAction == "remove"
    val inWatchlist: Boolean get() = watchlistAction == "remove"
}

sealed interface PornHoarderDetailState {
    data object Loading : PornHoarderDetailState
    data class Success(val detail: PornHoarderDetail) : PornHoarderDetailState
    data class Error(val message: String) : PornHoarderDetailState
}

sealed interface PornHoarderStreamState {
    data object Idle : PornHoarderStreamState
    data class Failed(val reason: String) : PornHoarderStreamState
    data object Success : PornHoarderStreamState
}

@HiltViewModel
class PornHoarderVideoViewModel @Inject constructor(
    private val pornHoarderRepo: Lazy<PornHoarderRepo>,
) : ViewModel() {

    private companion object {
        const val TAG = "PornHoarderVideoVM"
    }

    private val _detailState = MutableStateFlow<PornHoarderDetailState>(PornHoarderDetailState.Loading)
    val detailState: StateFlow<PornHoarderDetailState> = _detailState.asStateFlow()

    private val _playerState = MutableStateFlow(PornHoarderPlayerState())
    val playerState: StateFlow<PornHoarderPlayerState> = _playerState.asStateFlow()

    private val _streamState = MutableStateFlow<PornHoarderStreamState>(PornHoarderStreamState.Idle)
    val streamState: StateFlow<PornHoarderStreamState> = _streamState.asStateFlow()

    private val _referer = MutableStateFlow("")
    val referer: StateFlow<String> = _referer.asStateFlow()

    private val _actions = MutableStateFlow(PornHoarderVideoActionsState())
    val actions: StateFlow<PornHoarderVideoActionsState> = _actions.asStateFlow()

    private val _relatedActions = MutableStateFlow<Map<String, PornHoarderCardActions>>(emptyMap())
    val relatedActions: StateFlow<Map<String, PornHoarderCardActions>> = _relatedActions.asStateFlow()

    private val relatedBusyCards = mutableSetOf<String>()

    private val _actionMessages = MutableSharedFlow<String>(extraBufferCapacity = 2)
    val actionMessages: SharedFlow<String> = _actionMessages.asSharedFlow()

    private var currentSources: List<PornHoarderSource> = emptyList()
    private val failedUrls = mutableSetOf<String>()

    private var currentCode: String = ""
    private var loadJob: Job? = null

    fun load(code: String, force: Boolean = false) {
        if (!force && currentCode == code && _detailState.value is PornHoarderDetailState.Success) return
        currentCode = code
        loadJob?.cancel()
        failedUrls.clear()
        _detailState.value = PornHoarderDetailState.Loading
        _streamState.value = PornHoarderStreamState.Idle
        _referer.value = ""
        _actions.value = PornHoarderVideoActionsState()
        _relatedActions.value = emptyMap()
        relatedBusyCards.clear()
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
            pornHoarderRepo.get().detail(code)
                .onSuccess { detail ->
                    _detailState.value = PornHoarderDetailState.Success(detail)
                    _actions.value = PornHoarderVideoActionsState(
                        actionId = detail.actionId.ifBlank { detail.code.substringAfter('/', "") },
                        favouriteAction = detail.favouriteAction,
                        liked = detail.liked,
                    )
                    _relatedActions.value = detail.relatedActions
                    applySources(detail)
                }
                .onFailure {
                    Log.e(TAG, "detail failed", it)
                    _detailState.value =
                        PornHoarderDetailState.Error(it.message ?: it.javaClass.simpleName)
                }
        }
    }

    private fun pick(sources: List<PornHoarderSource>): PornHoarderSource? =
        sources.maxByOrNull { it.height } ?: sources.firstOrNull()

    private fun playSource(source: PornHoarderSource) {
        _referer.value = source.referer
        pornHoarderRepo.get().rememberReferer(currentCode, source.referer)
        _playerState.update {
            it.copy(
                url = source.url,
                quality = source.label,
                qualityOptions = currentSources.associate { s -> s.label to s.url },
                isReady = true,
            )
        }
        _streamState.value = PornHoarderStreamState.Success
    }

    private fun applySources(detail: PornHoarderDetail) {
        currentSources = detail.sources
        val chosen = pick(currentSources)
        if (chosen == null) {
            _streamState.value =
                PornHoarderStreamState.Failed(applicationContext.getString(R.string.pornhoarder_err_no_link))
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
                PornHoarderStreamState.Failed(applicationContext.getString(R.string.pornhoarder_err_no_link))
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

    private fun actionReferer(): String =
        (_detailState.value as? PornHoarderDetailState.Success)?.detail?.pageUrl
            ?: PornHoarderConstants.videoUrl(currentCode)

    private fun appString(res: Int): String = applicationContext.getString(res)

    private fun actionId(): String =
        _actions.value.actionId.ifBlank { currentCode.substringAfter('/', "") }

    private fun emitActionMessage(message: String) {
        if (message.isNotBlank()) _actionMessages.tryEmit(message)
    }

    /** Re-reads the favourite/liked state after signing in on the same video screen. */
    fun refreshActions() {
        val code = currentCode
        if (code.isBlank()) return
        viewModelScope.launch {
            pornHoarderRepo.get().detailActions(code).onSuccess { fresh ->
                _actions.update {
                    it.copy(
                        actionId = fresh.actionId.ifBlank { it.actionId },
                        favouriteAction = fresh.favouriteAction,
                        liked = fresh.liked,
                    )
                }
            }
        }
    }

    fun toggleFavourite() {
        val state = _actions.value
        if (state.busy != null) return
        if (!PornHoarderAuth.isLoggedIn) {
            emitActionMessage(appString(R.string.pornhoarder_account_required))
            return
        }
        val id = actionId()
        if (id.isBlank()) return
        val add = !state.favourite
        _actions.update { it.copy(busy = "favourite") }
        viewModelScope.launch {
            val result = pornHoarderRepo.get().toggleFavourite(id, add, actionReferer())
            _actions.update { it.copy(busy = null) }
            result.onSuccess { res ->
                if (res.message.contains("logged in", ignoreCase = true)) {
                    PornHoarderAuth.logout()
                    emitActionMessage(res.message)
                    return@onSuccess
                }
                if (res.ok) {
                    _actions.update { it.copy(favouriteAction = if (add) "remove" else "add") }
                    emitActionMessage(
                        appString(
                            if (add) R.string.pornhoarder_favourite_added
                            else R.string.pornhoarder_favourite_removed,
                        )
                    )
                } else {
                    if (res.message.contains("already", ignoreCase = true)) {
                        _actions.update { it.copy(favouriteAction = "remove") }
                    }
                    emitActionMessage(res.message.ifBlank { appString(R.string.pornhoarder_action_failed) })
                }
            }.onFailure { error ->
                emitActionMessage(error.message?.takeIf { it.isNotBlank() } ?: appString(R.string.pornhoarder_action_failed))
            }
        }
    }

    fun toggleWatchlist() {
        val state = _actions.value
        if (state.busy != null) return
        if (!PornHoarderAuth.isLoggedIn) {
            emitActionMessage(appString(R.string.pornhoarder_account_required))
            return
        }
        val id = actionId()
        if (id.isBlank()) return
        val add = !state.inWatchlist
        _actions.update { it.copy(busy = "watchlist") }
        viewModelScope.launch {
            val result = pornHoarderRepo.get().toggleWatchlist(id, add, actionReferer())
            _actions.update { it.copy(busy = null) }
            result.onSuccess { res ->
                if (res.message.contains("logged in", ignoreCase = true)) {
                    PornHoarderAuth.logout()
                    emitActionMessage(res.message)
                    return@onSuccess
                }
                if (res.ok) {
                    _actions.update { it.copy(watchlistAction = if (add) "remove" else "add") }
                    emitActionMessage(
                        appString(
                            if (add) R.string.pornhoarder_watchlist_added
                            else R.string.pornhoarder_watchlist_removed,
                        )
                    )
                } else {
                    if (res.message.contains("already", ignoreCase = true)) {
                        _actions.update { it.copy(watchlistAction = "remove") }
                    }
                    emitActionMessage(res.message.ifBlank { appString(R.string.pornhoarder_action_failed) })
                }
            }.onFailure { error ->
                emitActionMessage(error.message?.takeIf { it.isNotBlank() } ?: appString(R.string.pornhoarder_action_failed))
            }
        }
    }

    fun likeVideo() {
        val state = _actions.value
        if (state.busy != null || state.liked) return
        if (!PornHoarderAuth.isLoggedIn) {
            emitActionMessage(appString(R.string.pornhoarder_account_required))
            return
        }
        val id = actionId()
        if (id.isBlank()) return
        _actions.update { it.copy(busy = "like") }
        viewModelScope.launch {
            val result = pornHoarderRepo.get().likeVideo(id, actionReferer())
            _actions.update { it.copy(busy = null) }
            result.onSuccess { res ->
                if (res.message.contains("logged in", ignoreCase = true)) {
                    PornHoarderAuth.logout()
                    emitActionMessage(res.message)
                    return@onSuccess
                }
                if (res.ok) {
                    _actions.update { it.copy(liked = true) }
                    emitActionMessage(appString(R.string.pornhoarder_liked_toast))
                } else {
                    if (res.message.contains("already", ignoreCase = true) ||
                        res.message.contains("liked", ignoreCase = true)
                    ) {
                        _actions.update { it.copy(liked = true) }
                    }
                    emitActionMessage(res.message.ifBlank { appString(R.string.pornhoarder_action_failed) })
                }
            }.onFailure { error ->
                emitActionMessage(error.message?.takeIf { it.isNotBlank() } ?: appString(R.string.pornhoarder_action_failed))
            }
        }
    }

    fun toggleRelatedWatchlist(video: HanimeInfo) = toggleRelatedAction(video, watchlist = true)

    fun toggleRelatedFavourite(video: HanimeInfo) = toggleRelatedAction(video, watchlist = false)

    private fun toggleRelatedAction(video: HanimeInfo, watchlist: Boolean) {
        if (!PornHoarderAuth.isLoggedIn) {
            emitActionMessage(appString(R.string.pornhoarder_account_required))
            return
        }
        val code = video.videoCode
        val token = code.substringAfter('/', "").trim()
        if (token.isBlank() || !relatedBusyCards.add(code)) return
        val current = _relatedActions.value[code] ?: PornHoarderCardActions()
        val add = if (watchlist) !current.inWatchlist else !current.favourite
        viewModelScope.launch {
            val referer = actionReferer()
            val result = if (watchlist) {
                pornHoarderRepo.get().toggleWatchlist(token, add, referer)
            } else {
                pornHoarderRepo.get().toggleFavourite(token, add, referer)
            }
            relatedBusyCards.remove(code)
            result.onSuccess { res ->
                if (res.message.contains("logged in", ignoreCase = true)) {
                    PornHoarderAuth.logout()
                    emitActionMessage(res.message)
                    return@onSuccess
                }
                val updated = when {
                    res.ok && watchlist -> current.copy(watchlistAction = if (add) "remove" else "add")
                    res.ok -> current.copy(favouriteAction = if (add) "remove" else "add")
                    res.message.contains("already", ignoreCase = true) && watchlist ->
                        current.copy(watchlistAction = "remove")

                    res.message.contains("already", ignoreCase = true) ->
                        current.copy(favouriteAction = "remove")

                    else -> current
                }
                if (updated != current) {
                    _relatedActions.update { it + (code to updated) }
                }
                if (res.ok) {
                    emitActionMessage(
                        appString(
                            when {
                                watchlist && add -> R.string.pornhoarder_watchlist_added
                                watchlist -> R.string.pornhoarder_watchlist_removed
                                add -> R.string.pornhoarder_favourite_added
                                else -> R.string.pornhoarder_favourite_removed
                            }
                        )
                    )
                } else {
                    emitActionMessage(res.message.ifBlank { appString(R.string.pornhoarder_action_failed) })
                }
            }.onFailure { error ->
                emitActionMessage(
                    error.message?.takeIf { it.isNotBlank() }
                        ?: appString(R.string.pornhoarder_action_failed)
                )
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        loadJob?.cancel()
    }
}
