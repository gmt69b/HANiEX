package com.yenaly.han1meviewer.SitesHub.PimpBunny.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yenaly.han1meviewer.SitesHub.PimpBunny.common.PimpBunnyConstants
import com.yenaly.han1meviewer.SitesHub.PimpBunny.data.model.PimpBunnyListPage
import com.yenaly.han1meviewer.SitesHub.PimpBunny.data.model.PimpBunnyProfile
import com.yenaly.han1meviewer.SitesHub.PimpBunny.data.remote.PimpBunnyRepo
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

sealed interface PimpBunnyListSource {

    data class Path(val path: String) : PimpBunnyListSource
    data class Search(val query: String) : PimpBunnyListSource
}

data class PimpBunnyListUiState(
    val items: List<HanimeInfo> = emptyList(),
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val hasNext: Boolean = false,
    val error: String? = null,
    val profile: PimpBunnyProfile? = null,
)

@HiltViewModel
class PimpBunnyListViewModel @Inject constructor(
    private val pimpBunnyRepo: Lazy<PimpBunnyRepo>,
) : ViewModel() {

    private val _state = MutableStateFlow(PimpBunnyListUiState())
    val state: StateFlow<PimpBunnyListUiState> = _state.asStateFlow()

    private var source: PimpBunnyListSource? = null
    private var nextUrl: String? = null
    private var job: Job? = null

    fun setSource(newSource: PimpBunnyListSource, force: Boolean = false) {
        if (!force && newSource == source && _state.value.items.isNotEmpty()) return
        source = newSource
        nextUrl = null
        job?.cancel()
        _state.value = PimpBunnyListUiState(isLoading = true)
        job = viewModelScope.launch {
            pimpBunnyRepo.get().videos(firstUrl(newSource))
                .onSuccess { applyFirst(it) }
                .onFailure { e ->
                    _state.value = PimpBunnyListUiState(error = e.message ?: e.javaClass.simpleName)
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
            pimpBunnyRepo.get().videos(url)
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

    private fun applyFirst(result: PimpBunnyListPage) {
        nextUrl = result.nextUrl
        _state.value = PimpBunnyListUiState(
            items = result.items,
            profile = result.profile,
            hasNext = result.nextUrl != null && result.items.isNotEmpty(),
        )
    }

    private fun firstUrl(src: PimpBunnyListSource): String = when (src) {
        is PimpBunnyListSource.Path -> PimpBunnyConstants.absUrl(src.path)
        is PimpBunnyListSource.Search ->
            PimpBunnyConstants.searchUrl(src.query)
    }
}
