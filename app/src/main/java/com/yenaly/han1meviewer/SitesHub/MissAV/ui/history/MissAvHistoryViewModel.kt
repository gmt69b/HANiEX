package com.yenaly.han1meviewer.SitesHub.MissAV.ui.history
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yenaly.han1meviewer.logic.model.HanimeInfo
import com.yenaly.han1meviewer.logic.state.PageLoadingState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

import com.yenaly.han1meviewer.SitesHub.MissAV.data.local.MissAvHistoryDao
import com.yenaly.han1meviewer.SitesHub.MissAV.data.local.MissAvHistoryEntity
import com.yenaly.han1meviewer.SitesHub.MissAV.data.repository.MissAvHistoryRepo
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import com.yenaly.han1meviewer.util.offline.LocalWatchStore
import dagger.Lazy
import com.yenaly.han1meviewer.util.ignoreErrors
import com.yenaly.han1meviewer.ui.component.SiteHistoryEntry
data class MissAvHistoryItem(
    val videoInfo: HanimeInfo,
    val watchDate: Long,
    val watchDuration: Long,
    val lastPosition: Long,
    val totalDuration: Long,
    val watchCount: Int,
    val playCount: Int,
    val isPlayed: Boolean,
    val lastPlayedDate: Long?
) {
    val formattedWatchDate: String
        get() = SimpleDateFormat("MMM dd, yyyy • HH:mm", Locale.getDefault())
            .format(Date(watchDate))

    val formattedWatchDuration: String
        get() {
            val m = watchDuration / 60000
            val s = (watchDuration % 60000) / 1000
            return if (m > 0) { if (s > 0) "${m}m ${s}s" else "${m}m" } else "${s}s"
        }

    val formattedLastPosition: String
        get() {
            val m = lastPosition / 60000
            val s = (lastPosition % 60000) / 1000
            return if (m > 0) { if (s > 0) "${m}m ${s}s" else "${m}m" } else "${s}s"
        }

    val progressPercentage: Float
        get() = if (totalDuration > 0) lastPosition.toFloat() / totalDuration else 0f
}

@HiltViewModel
class MissAvHistoryViewModel @Inject constructor(
    private val repo: MissAvHistoryRepo,
    private val dao: MissAvHistoryDao,
    private val localWatchStore: Lazy<LocalWatchStore>,
) : ViewModel() {

    /** Feeds the shared site history screen (same UI as every other video site). */
    val entries: Flow<List<SiteHistoryEntry>> = repo.loadAll().map { list ->
        list.map { h ->
            SiteHistoryEntry(
                videoCode = h.videoCode,
                title = h.title,
                coverUrl = h.coverUrl,
                progress = if (h.totalDuration > 0L) h.lastPosition.toFloat() / h.totalDuration else null,
                positionMs = h.lastPosition,
                durationMs = h.totalDuration,
                watchDate = h.watchDate,
                watchDurationMs = h.watchDuration,
                played = h.isPlayed || h.playCount > 0 || h.lastPosition > 0L || h.watchDuration > 0L,
            )
        }
    }

    suspend fun deleteAllNow() = withContext(Dispatchers.IO) { repo.deleteAll() }

    suspend fun deleteOneNow(videoCode: String) =
        withContext(Dispatchers.IO) { repo.deleteByVideoCode(videoCode) }

    private val _historyState =
        MutableStateFlow<PageLoadingState<List<MissAvHistoryItem>>>(PageLoadingState.NoMoreData)
    val historyState = _historyState.asStateFlow()

    private val _historyItems = MutableStateFlow<List<MissAvHistoryItem>>(emptyList())
    val historyItems = _historyItems.asStateFlow()

    private val _isLoadingMore = MutableStateFlow(false)
    val isLoadingMore = _isLoadingMore.asStateFlow()

    private val _loadedPageCount = MutableStateFlow(0)
    val loadedPageCount = _loadedPageCount.asStateFlow()

    private var currentPage = 1
    private var hasMore = true
    private val pageSize = 20
    private var totalCount = 0

    fun loadHistory() {
        viewModelScope.launch {
            _historyState.value = PageLoadingState.Loading
            loadHistoryPage(1)
        }
    }

    suspend fun loadHistoryPage(page: Int) {
        try {
            if (page == 1) {
                totalCount = withContext(Dispatchers.IO) { dao.getTotalCount() }
                if (totalCount == 0) {
                    hasMore = false
                    _historyState.value = PageLoadingState.NoMoreData
                    return
                }
            }

            val offset = (page - 1) * pageSize
            val histories = withContext(Dispatchers.IO) { dao.getPage(pageSize, offset) }

            if (histories.isEmpty()) {
                hasMore = false
                if (page == 1) _historyState.value = PageLoadingState.NoMoreData
                _isLoadingMore.value = false
                return
            }

            val pageItems = histories.map { h ->
                MissAvHistoryItem(
                    videoInfo = HanimeInfo(
                        title = h.title,
                        coverUrl = h.coverUrl,
                        videoCode = h.videoCode,
                        duration = "",
                        views = "",
                        uploadTime = "",
                        itemType = HanimeInfo.NORMAL,
                        currentArtist = "",
                        reviews = "",
                    ),
                    watchDate = h.watchDate,
                    watchDuration = h.watchDuration,
                    lastPosition = h.lastPosition,
                    totalDuration = h.totalDuration,
                    watchCount = h.watchCount,
                    playCount = h.playCount,
                    isPlayed = h.isPlayed,
                    lastPlayedDate = h.lastPlayedDate,
                )
            }

            _historyItems.update { cur -> if (page == 1) pageItems else cur + pageItems }
            currentPage = page
            _loadedPageCount.value = page
            _isLoadingMore.value = false
            if (pageItems.isNotEmpty()) _historyState.value = PageLoadingState.Success(pageItems)

            if (_historyItems.value.size >= totalCount) {
                hasMore = false
                _historyState.value = PageLoadingState.NoMoreData
            }
        } catch (e: Exception) {
            _historyState.value = PageLoadingState.Error(e)
            _isLoadingMore.value = false
        }
    }

    fun refresh() {
        viewModelScope.launch {
            currentPage = 1
            hasMore = true
            _historyItems.value = emptyList()
            _loadedPageCount.value = 0
            _historyState.value = PageLoadingState.Loading
            loadHistoryPage(1)
        }
    }

    fun loadMore() {
        if (_isLoadingMore.value || !hasMore || _historyState.value is PageLoadingState.Loading) return
        viewModelScope.launch {
            _isLoadingMore.value = true
            loadHistoryPage(currentPage + 1)
        }
    }

    fun deleteAllHistory() {
        viewModelScope.launch {
            ignoreErrors {
                withContext(Dispatchers.IO) { repo.deleteAll() }
                localWatchStore.get().clear(com.yenaly.han1meviewer.SiteType.MISSAV)
                _historyItems.value = emptyList()
                _historyState.value = PageLoadingState.NoMoreData
                totalCount = 0
                hasMore = false
            }
        }
    }

    fun deleteHistoryItem(videoCode: String) {
        viewModelScope.launch {
            ignoreErrors {
                withContext(Dispatchers.IO) { repo.deleteByVideoCode(videoCode) }
                localWatchStore.get().forget(com.yenaly.han1meviewer.logic.SiteCheckIn.dishCode(com.yenaly.han1meviewer.SiteType.MISSAV, videoCode))
                _historyItems.update { list -> list.filter { it.videoInfo.videoCode != videoCode } }
                totalCount = _historyItems.value.size
                if (_historyItems.value.isEmpty()) {
                    _historyState.value = PageLoadingState.NoMoreData
                }
            }
        }
    }

    fun updateWatchHistory(
        videoCode: String,
        title: String,
        coverUrl: String,
        currentPosition: Long,
        totalDuration: Long,
        isPlaying: Boolean,
        wasPlayed: Boolean,
    ) {
        viewModelScope.launch {
            ignoreErrors {
                repo.upsertWatchProgress(
                    videoCode = videoCode,
                    title = title,
                    coverUrl = coverUrl,
                    currentPosition = currentPosition,
                    totalDuration = totalDuration,
                    isPlaying = isPlaying,
                    wasPlayed = wasPlayed,
                )
            }
        }
    }

    suspend fun getByVideoCode(videoCode: String): MissAvHistoryEntity? =
        repo.getByVideoCode(videoCode)
}
