package com.yenaly.han1meviewer.SitesHub.PornHub.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yenaly.han1meviewer.SitesHub.PornHub.common.PornHubConstants
import com.yenaly.han1meviewer.SitesHub.PornHub.data.model.PornHubListPage
import com.yenaly.han1meviewer.SitesHub.PornHub.data.model.PornHubProfile
import com.yenaly.han1meviewer.SitesHub.PornHub.data.remote.PornHubRepo
import com.yenaly.han1meviewer.logic.model.HanimeInfo
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import dagger.Lazy

sealed interface PornHubListSource {

    /** A ready listing path such as `/video?o=ht`. */
    data class Path(val path: String) : PornHubListSource

    data class Search(val query: String, val orderParam: String = "") : PornHubListSource

    /** A category or a performer / channel page ([path]) with a sort [orderParam]. */
    data class Browse(val path: String, val orderParam: String) : PornHubListSource
}

data class PornHubListUiState(
    val items: List<HanimeInfo> = emptyList(),
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val hasNext: Boolean = false,
    val error: String? = null,
    val profile: PornHubProfile? = null,
)

@HiltViewModel
class PornHubListViewModel @Inject constructor(
    private val pornHubRepo: Lazy<PornHubRepo>,
) : ViewModel() {

    private val _state = MutableStateFlow(PornHubListUiState())
    val state: StateFlow<PornHubListUiState> = _state.asStateFlow()

    private var source: PornHubListSource? = null
    private var nextUrl: String? = null
    private var job: Job? = null

    fun setSource(newSource: PornHubListSource, force: Boolean = false) {
        if (!force && newSource == source && _state.value.items.isNotEmpty()) return
        source = newSource
        nextUrl = null
        job?.cancel()
        val keepProfile = _state.value.profile
        _state.value = PornHubListUiState(isLoading = true, profile = keepProfile)
        job = viewModelScope.launch {
            first(newSource)
                .onSuccess { applyFirst(it, keepProfile) }
                .onFailure { e ->
                    _state.value = PornHubListUiState(
                        error = e.message ?: e.javaClass.simpleName,
                        profile = keepProfile,
                    )
                }
        }
    }

    fun refresh() {
        source?.let { setSource(it, force = true) }
    }

    fun loadMore() {
        val current = _state.value
        val url = nextUrl ?: return
        if (current.isLoading || current.isLoadingMore || !current.hasNext) return
        _state.update { it.copy(isLoadingMore = true) }
        job = viewModelScope.launch {
            pornHubRepo.get().videos(url)
                .onSuccess { result ->
                    nextUrl = result.nextUrl?.takeIf { it != url }
                    _state.update { old ->
                        val merged = (old.items + result.items).distinctBy { it.videoCode }
                        old.copy(
                            items = merged,
                            isLoadingMore = false,
                            hasNext = nextUrl != null && result.items.isNotEmpty(),
                        )
                    }
                }
                .onFailure { _state.update { old -> old.copy(isLoadingMore = false) } }
        }
    }

    private suspend fun first(src: PornHubListSource): Result<PornHubListPage> = when (src) {
        is PornHubListSource.Path -> pornHubRepo.get().videos(PornHubConstants.absUrl(src.path))
        is PornHubListSource.Search ->
            pornHubRepo.get().videos(PornHubConstants.searchUrl(src.query, src.orderParam))
        is PornHubListSource.Browse ->
            if (PornHubConstants.isProfilePath(src.path)) pornHubRepo.get().profileVideos(src.path, src.orderParam)
            else pornHubRepo.get().videos(PornHubConstants.listUrl(src.path, src.orderParam))
    }

    private fun applyFirst(result: PornHubListPage, previousProfile: PornHubProfile?) {
        nextUrl = result.nextUrl
        _state.value = PornHubListUiState(
            items = result.items,
            hasNext = result.nextUrl != null && result.items.isNotEmpty(),
            profile = result.profile ?: previousProfile,
        )
    }
}
