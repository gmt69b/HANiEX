package com.yenaly.han1meviewer.SitesHub.Sxyprn.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yenaly.han1meviewer.SitesHub.Sxyprn.common.SxyprnConstants
import com.yenaly.han1meviewer.SitesHub.Sxyprn.data.model.SxyprnListPage
import com.yenaly.han1meviewer.SitesHub.Sxyprn.data.remote.SxyprnRepo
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

sealed interface SxyprnListSource {

    data class Path(val path: String) : SxyprnListSource
    data class Search(val query: String) : SxyprnListSource
}

data class SxyprnListUiState(
    val items: List<HanimeInfo> = emptyList(),
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val hasNext: Boolean = false,
    val error: String? = null,
)

@HiltViewModel
class SxyprnListViewModel @Inject constructor(
    private val sxyprnRepo: Lazy<SxyprnRepo>,
) : ViewModel() {

    private val _state = MutableStateFlow(SxyprnListUiState())
    val state: StateFlow<SxyprnListUiState> = _state.asStateFlow()

    private var source: SxyprnListSource? = null
    private var nextUrl: String? = null
    private var job: Job? = null

    fun setSource(newSource: SxyprnListSource, force: Boolean = false) {
        if (!force && newSource == source && _state.value.items.isNotEmpty()) return
        source = newSource
        nextUrl = null
        job?.cancel()
        _state.value = SxyprnListUiState(isLoading = true)
        job = viewModelScope.launch {
            sxyprnRepo.get().videos(firstUrl(newSource))
                .onSuccess { applyFirst(it) }
                .onFailure { e ->
                    _state.value = SxyprnListUiState(error = e.message ?: e.javaClass.simpleName)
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
            sxyprnRepo.get().videos(url)
                .onSuccess { result ->
                    nextUrl = result.nextUrl?.takeIf { it != url }
                    _state.update { old ->
                        val merged = (old.items + result.items).distinctBy { it.videoCode }
                        old.copy(
                            items = merged,
                            isLoadingMore = false,
                            hasNext = nextUrl != null && merged.size > old.items.size,
                        )
                    }
                }
                .onFailure { _state.update { old -> old.copy(isLoadingMore = false) } }
        }
    }

    private fun applyFirst(result: SxyprnListPage) {
        nextUrl = result.nextUrl
        _state.value = SxyprnListUiState(
            items = result.items,
            hasNext = result.nextUrl != null && result.items.isNotEmpty(),
        )
    }

    private fun firstUrl(src: SxyprnListSource): String = when (src) {
        is SxyprnListSource.Path -> SxyprnConstants.absUrl(src.path)
        is SxyprnListSource.Search ->
            SxyprnConstants.searchUrl(src.query)
    }
}
