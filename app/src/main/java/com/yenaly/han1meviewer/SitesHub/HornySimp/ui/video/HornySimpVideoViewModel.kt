package com.yenaly.han1meviewer.SitesHub.HornySimp.ui.video

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yenaly.han1meviewer.SitesHub.HornySimp.data.model.HornySimpDetail
import com.yenaly.han1meviewer.SitesHub.HornySimp.data.model.HornySimpEngagement
import com.yenaly.han1meviewer.SitesHub.HornySimp.data.model.HornySimpSource
import com.yenaly.han1meviewer.SitesHub.HornySimp.data.remote.HornySimpNetwork
import com.yenaly.han1meviewer.SitesHub.HornySimp.data.remote.HornySimpRepo
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.ui.component.player.SitePlayerState
import com.yenaly.han1meviewer.util.applicationContext
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import dagger.Lazy

typealias HornySimpPlayerState = SitePlayerState

sealed interface HornySimpDetailState {
    data object Loading : HornySimpDetailState
    data class Success(val detail: HornySimpDetail) : HornySimpDetailState
    data class Error(val message: String) : HornySimpDetailState
}

sealed interface HornySimpStreamState {
    data object Idle : HornySimpStreamState
    data class Failed(val reason: String) : HornySimpStreamState
    data object Success : HornySimpStreamState
}

enum class HornySimpVote(val wire: String) {
    LIKE("like"),
    DISLIKE("dislike");

    companion object {
        fun fromWire(value: String?): HornySimpVote? = entries.firstOrNull { it.wire == value }
    }
}

data class HornySimpEngagementState(
    val likes: Int = 0,
    val dislikes: Int = 0,
    val ratingPercent: Int? = null,
    val views: String = "",
    val userVote: HornySimpVote? = null,
    val submitting: Boolean = false,
)

@HiltViewModel
class HornySimpVideoViewModel @Inject constructor(
    private val hornySimpRepo: Lazy<HornySimpRepo>,
) : ViewModel() {

    private companion object {
        const val TAG = "HornySimpVideoVM"
    }

    private val _detailState = MutableStateFlow<HornySimpDetailState>(HornySimpDetailState.Loading)
    val detailState: StateFlow<HornySimpDetailState> = _detailState.asStateFlow()

    private val _playerState = MutableStateFlow(HornySimpPlayerState())
    val playerState: StateFlow<HornySimpPlayerState> = _playerState.asStateFlow()

    private val _streamState = MutableStateFlow<HornySimpStreamState>(HornySimpStreamState.Idle)
    val streamState: StateFlow<HornySimpStreamState> = _streamState.asStateFlow()

    private val _referer = MutableStateFlow("")
    val referer: StateFlow<String> = _referer.asStateFlow()

    private val _engagement = MutableStateFlow(HornySimpEngagementState())
    val engagement: StateFlow<HornySimpEngagementState> = _engagement.asStateFlow()

    private val _voteErrors = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val voteErrors: SharedFlow<Unit> = _voteErrors.asSharedFlow()

    private var currentDetail: HornySimpDetail? = null
    private var voteJob: Job? = null
    private var syncJob: Job? = null

    private var currentSources: List<HornySimpSource> = emptyList()

    private var currentCode: String = ""
    private var loadJob: Job? = null

    fun load(code: String, force: Boolean = false) {
        if (!force && currentCode == code && _detailState.value is HornySimpDetailState.Success) return
        currentCode = code
        loadJob?.cancel()
        voteJob?.cancel()
        syncJob?.cancel()
        currentDetail = null
        _engagement.value = HornySimpEngagementState()
        _detailState.value = HornySimpDetailState.Loading
        _streamState.value = HornySimpStreamState.Idle
        _referer.value = ""
        currentSources = emptyList()
        _playerState.update {
            it.copy(url = "", quality = "", qualityOptions = emptyMap(), isReady = false, isPlaying = false)
        }
        loadJob = viewModelScope.launch {
            hornySimpRepo.get().detail(code)
                .onSuccess { detail ->
                    currentDetail = detail
                    _engagement.value = HornySimpEngagementState(
                        likes = detail.likes,
                        dislikes = detail.dislikes,
                        ratingPercent = detail.ratingPercent,
                        views = detail.views,
                        userVote = HornySimpVote.fromWire(detail.userVote),
                    )
                    _detailState.value = HornySimpDetailState.Success(detail)
                    applySources(detail)
                    syncEngagement(detail)
                }
                .onFailure {
                    Log.e(TAG, "detail failed", it)
                    _detailState.value =
                        HornySimpDetailState.Error(it.message ?: it.javaClass.simpleName)
                }
        }
    }

    private fun syncEngagement(detail: HornySimpDetail) {
        if (detail.postId <= 0L || detail.nonce.isBlank()) return
        syncJob?.cancel()
        syncJob = viewModelScope.launch {
            hornySimpRepo.get().syncEngagement(detail.postId, detail.nonce, detail.pageUrl)
                .onSuccess { applyEngagement(it) }
                .onFailure { Log.w(TAG, "engagement sync failed", it) }
        }
    }

    private fun applyEngagement(result: HornySimpEngagement) = _engagement.update {
        it.copy(
            likes = result.likes,
            dislikes = result.dislikes,
            ratingPercent = result.ratingPercent ?: it.ratingPercent,
            views = result.views ?: it.views,
            userVote = HornySimpVote.fromWire(result.userVote),
        )
    }

    fun vote(vote: HornySimpVote) {
        val detail = currentDetail ?: return
        if (detail.postId <= 0L || detail.nonce.isBlank()) return
        if (_engagement.value.submitting) return
        _engagement.update { it.copy(submitting = true) }
        voteJob?.cancel()
        voteJob = viewModelScope.launch {
            hornySimpRepo.get().vote(detail.postId, detail.nonce, detail.pageUrl, vote.wire)
                .onSuccess { applyEngagement(it) }
                .onFailure {
                    Log.e(TAG, "vote failed", it)
                    _voteErrors.tryEmit(Unit)
                }
            _engagement.update { it.copy(submitting = false) }
        }
    }

    private fun serverOf(source: HornySimpSource): Int =
        source.label.removePrefix("Server ").takeWhile { it.isDigit() }.toIntOrNull() ?: Int.MAX_VALUE

    private fun pick(sources: List<HornySimpSource>): HornySimpSource? {
        val firstServer = sources.minOfOrNull(::serverOf) ?: return null
        val pool = sources.filter { serverOf(it) == firstServer }
        return pool.maxByOrNull { it.height } ?: pool.firstOrNull()
    }

    private fun applySources(detail: HornySimpDetail) {
        val chosen = pick(detail.sources)
        if (chosen == null) {
            _streamState.value =
                HornySimpStreamState.Failed(applicationContext.getString(R.string.hornysimp_err_no_link))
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
        _streamState.value = HornySimpStreamState.Success
    }

    fun retry() = load(currentCode, force = true)

    fun setQuality(quality: String) {
        val url = _playerState.value.qualityOptions[quality] ?: return
        currentSources.firstOrNull { it.label == quality }?.let {
            _referer.value = it.referer
            // Downloads look the referer up by video code, and each server needs its own.
            HornySimpNetwork.get().rememberStreamReferer(currentCode, it.referer)
        }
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
        voteJob?.cancel()
        syncJob?.cancel()
    }
}
