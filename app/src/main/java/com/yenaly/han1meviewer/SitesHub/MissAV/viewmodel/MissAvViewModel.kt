package com.yenaly.han1meviewer.SitesHub.MissAV.viewmodel
import androidx.lifecycle.ViewModel
import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.ui.screen.SiteSearchSettings
import android.util.Log
import androidx.lifecycle.viewModelScope
import com.yenaly.han1meviewer.logic.model.HanimeInfo
import com.yenaly.han1meviewer.logic.state.PageLoadingState
import com.yenaly.han1meviewer.logic.state.VideoLoadingState
import com.yenaly.han1meviewer.logic.state.WebsiteState
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

import com.yenaly.han1meviewer.SitesHub.MissAV.data.model.MissAvHomePage
import com.yenaly.han1meviewer.SitesHub.MissAV.data.remote.MissAvNetworkRepo
import com.yenaly.han1meviewer.SitesHub.MissAV.common.MissAvOptions
import com.yenaly.han1meviewer.SitesHub.MissAV.data.model.MissAvVideoInfo
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import dagger.Lazy
@HiltViewModel
class MissAvViewModel @Inject constructor(
    @ApplicationContext private val application: Context,
    private val missAvNetworkRepo: Lazy<MissAvNetworkRepo>,
) : ViewModel() {

    companion object {
        private const val TAG = "MissAvViewModel"
    }

    private val _homePageFlow =
        MutableStateFlow<WebsiteState<MissAvHomePage>>(WebsiteState.Loading)
    val homePageFlow = _homePageFlow.asStateFlow()

    private val _popularFlow =
        MutableStateFlow<PageLoadingState<MissAvHomePage>>(PageLoadingState.Loading)
    val popularFlow = _popularFlow.asStateFlow()

    private val _videoFlow =
        MutableStateFlow<VideoLoadingState<MissAvVideoInfo>>(VideoLoadingState.Loading)
    val videoFlow = _videoFlow.asStateFlow()

    /**
     * The path [videoFlow] was last requested for. The view model is shared by every video page on
     * the back stack, so a page must compare this with its own path before trusting [videoFlow].
     */
    private val _videoPath = MutableStateFlow<String?>(null)
    val videoPath = _videoPath.asStateFlow()

    private val _relatedFlow =
        MutableStateFlow<WebsiteState<List<HanimeInfo>>>(WebsiteState.Loading)
    val relatedFlow = _relatedFlow.asStateFlow()

    private var relatedJob: Job? = null

    private val _searchFlow =
        MutableStateFlow<PageLoadingState<MutableList<HanimeInfo>>?>(null)
    val searchFlow = _searchFlow.asStateFlow()

    private val _searchResults = MutableStateFlow<List<HanimeInfo>>(emptyList())
    val searchResults = _searchResults.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery = _searchQuery.asStateFlow()

    private val _selectedSort =
        MutableStateFlow<String?>(SiteSearchSettings.defaultSort(SiteType.MISSAV))
    val selectedSort = _selectedSort.asStateFlow()

    private val _selectedFilter = MutableStateFlow<String?>(null)
    val selectedFilter = _selectedFilter.asStateFlow()

    private val _selectedGenre = MutableStateFlow<String?>(null)
    val selectedGenre = _selectedGenre.asStateFlow()

    private val _currentPage = MutableStateFlow(1)
    val currentPage = _currentPage.asStateFlow()

    private val _hasSearched = MutableStateFlow(false)
    val hasSearched = _hasSearched.asStateFlow()

    private val _hasMorePages = MutableStateFlow(true)
    val hasMorePages = _hasMorePages.asStateFlow()

    private val _isLoadingMore = MutableStateFlow(false)
    val isLoadingMore = _isLoadingMore.asStateFlow()

    private var searchJob: Job? = null

    private var activeQuery = ""
    private var activeSort: String? = null
    private var activeFilter: String? = null
    private var activeGenre: String? = null
    private var pageFailed = false

    val submittedQuery: String get() = activeQuery

    fun setSearchQuery(query: String) { _searchQuery.value = query }

    fun setSort(sort: String?) { _selectedSort.value = sort }

    fun setFilter(filter: String?) { _selectedFilter.value = filter }

    fun setGenre(genre: String?) { _selectedGenre.value = genre }

    fun resetSearch() {
        searchJob?.cancel()
        _searchQuery.value = ""
        _selectedSort.value = SiteSearchSettings.defaultSort(SiteType.MISSAV)
        _selectedFilter.value = null
        _selectedGenre.value = null
        _currentPage.value = 1
        _hasSearched.value = false
        _hasMorePages.value = true
        _isLoadingMore.value = false
        _searchResults.value = emptyList()
        _searchFlow.value = null
        activeQuery = ""
        activeSort = null
        activeFilter = null
        activeGenre = null
        pageFailed = false
    }

    fun refreshSearch() {
        if (!_hasSearched.value) return
        performSearch(resetPage = true, useSubmitted = true)
    }

    fun performSearch(resetPage: Boolean = true, useSubmitted: Boolean = false) {
        searchJob?.cancel()
        if (resetPage) {
            if (!useSubmitted) {
                activeQuery = _searchQuery.value.trim()
                activeSort = _selectedSort.value
                activeFilter = _selectedFilter.value
                activeGenre = _selectedGenre.value
            }
            _currentPage.value = 1
            _searchResults.value = emptyList()
            _hasMorePages.value = true
            pageFailed = false
        }
        _hasSearched.value = true
        _isLoadingMore.value = true

        val query = activeQuery
        val sort = activeSort
        val filter = activeFilter
        val isBrowsing = query.isBlank()
        val genreToUse = if (isBrowsing) {
            activeGenre ?: MissAvOptions.DEFAULT_GENRE_KEY
        } else {
            MissAvOptions.DEFAULT_GENRE_KEY
        }
        val page = _currentPage.value

        searchJob = viewModelScope.launch {
            runCatching {
                val flow = when {
                    genreToUse != MissAvOptions.DEFAULT_GENRE_KEY && query.isBlank() ->
                        missAvNetworkRepo.get().getGenreVideos(genreToUse, page, sort, filter)
                    query.isNotBlank() ->
                        missAvNetworkRepo.get().searchVideos(query, page, sort, filter)
                    else ->
                        missAvNetworkRepo.get().getGenreVideos(genreToUse, page, sort, filter)
                }
                flow.collect { state ->
                    if (!isActive) return@collect
                    _searchFlow.value = state
                    when (state) {
                        is PageLoadingState.Success -> {
                            val incoming = state.info
                            _searchResults.update { prev ->
                                if (resetPage) incoming
                                else (prev + incoming).distinctBy(HanimeInfo::videoCode)
                            }
                            if (incoming.isEmpty()) {
                                _hasMorePages.value = false
                                _searchFlow.value = PageLoadingState.NoMoreData
                            }
                            pageFailed = false
                            _isLoadingMore.value = false
                        }
                        is PageLoadingState.NoMoreData -> {
                            _hasMorePages.value = false
                            _isLoadingMore.value = false
                        }
                        is PageLoadingState.Error -> {
                            failPage(resetPage)
                        }
                        is PageLoadingState.Loading -> Unit
                    }
                }
            }.onFailure { e ->
                if (e is kotlinx.coroutines.CancellationException) throw e
                Log.e(TAG, "performSearch failure", e)
                _searchFlow.value = PageLoadingState.Error(e)
                failPage(resetPage)
            }
        }
    }

    private fun failPage(wasReset: Boolean) {
        if (!wasReset) {
            _currentPage.value = (_currentPage.value - 1).coerceAtLeast(1)
            pageFailed = true
        }
        _isLoadingMore.value = false
    }

    fun loadNextPage(force: Boolean = false) {
        if (_isLoadingMore.value || !_hasMorePages.value) return
        if (pageFailed && !force) return
        if (_searchFlow.value is PageLoadingState.Loading) return
        _currentPage.value = _currentPage.value + 1
        performSearch(resetPage = false)
    }

    fun getHomePage() {
        viewModelScope.launch {
            runCatching {
                _homePageFlow.value = WebsiteState.Loading
                missAvNetworkRepo.get().getHomePage().collect { state ->
                    if (!isActive) return@collect
                    _homePageFlow.value = state
                }
            }.onFailure { e ->
                Log.e(TAG, "Home page exception", e)
                _homePageFlow.value = WebsiteState.Error(e)
            }
        }
    }

    fun getPopularVideos(page: Int = 1) {
        viewModelScope.launch {
            runCatching {
                _popularFlow.value = PageLoadingState.Loading
                missAvNetworkRepo.get().getPopularVideos(page).collect { state ->
                    if (!isActive) return@collect
                    _popularFlow.value = state
                }
            }.onFailure { e ->
                Log.e(TAG, "Popular videos exception", e)
                _popularFlow.value = PageLoadingState.Error(e)
            }
        }
    }

    fun getGenreVideos(
        genrePath: String,
        page: Int = 1,
        sort: String? = null,
        filter: String? = null,
        onResult: (List<HanimeInfo>) -> Unit,
    ) {
        viewModelScope.launch {
            runCatching {
                onResult(missAvNetworkRepo.get().getGenreVideosSync(genrePath, page, sort, filter))
            }.onFailure { e ->
                Log.e(TAG, "Genre videos error", e)
                onResult(emptyList())
            }
        }
    }

    fun searchVideos(
        query: String,
        page: Int = 1,
        sort: String? = null,
        filter: String? = null,
    ) {
        setSearchQuery(query)
        setSort(sort)
        setFilter(filter)
        performSearch(resetPage = page == 1)
    }

    fun getVideoDetail(path: String) {
        _videoPath.value = path
        viewModelScope.launch {
            runCatching {
                _videoFlow.value = VideoLoadingState.Loading
                missAvNetworkRepo.get().getVideoDetail(path).collect { state ->
                    if (!isActive) return@collect
                    _videoFlow.value = state
                }
            }.onFailure { e ->
                Log.e(TAG, "Video detail exception", e)
                _videoFlow.value = VideoLoadingState.Error(e)
            }
        }
    }

    fun getRelatedVideos(videoCode: String) {
        relatedJob?.cancel()
        _relatedFlow.value = WebsiteState.Loading
        relatedJob = viewModelScope.launch {
            runCatching {
                missAvNetworkRepo.get().getRelatedVideos(videoCode).collect { state ->
                    if (!isActive) return@collect
                    _relatedFlow.value = state
                }
            }.onFailure { e ->
                Log.e(TAG, "Related videos exception", e)
                _relatedFlow.value = WebsiteState.Error(e)
            }
        }
    }

    fun retryHomePage() = getHomePage()
    fun retryVideoDetail(path: String) = getVideoDetail(path)
}
