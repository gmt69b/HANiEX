package com.yenaly.han1meviewer.SitesHub.PornHub.ui.performers

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yenaly.han1meviewer.SitesHub.PornHub.data.model.PornHubPerformer
import com.yenaly.han1meviewer.SitesHub.PornHub.data.remote.PornHubRepo
import dagger.Lazy
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PornHubPerformersUiState(
    val items: List<PornHubPerformer> = emptyList(),
    val isLoading: Boolean = true,
    val isLoadingMore: Boolean = false,
    val hasNext: Boolean = false,
    val error: String? = null,
)

@HiltViewModel
class PornHubPerformersViewModel @Inject constructor(
    private val pornHubRepo: Lazy<PornHubRepo>,
) : ViewModel() {

    private val _state = MutableStateFlow(PornHubPerformersUiState())
    val state: StateFlow<PornHubPerformersUiState> = _state.asStateFlow()

    private var firstUrl: String? = null
    private var nextUrl: String? = null
    private var job: Job? = null

    fun load(url: String, force: Boolean = false) {
        if (!force && firstUrl == url && _state.value.items.isNotEmpty()) return
        firstUrl = url
        nextUrl = null
        job?.cancel()
        _state.value = PornHubPerformersUiState(isLoading = true)
        job = viewModelScope.launch {
            pornHubRepo.get().performers(url)
                .onSuccess { page ->
                    nextUrl = page.nextUrl
                    _state.value = PornHubPerformersUiState(
                        items = page.items,
                        isLoading = false,
                        hasNext = nextUrl != null,
                    )
                }
                .onFailure { e ->
                    _state.value = PornHubPerformersUiState(
                        isLoading = false,
                        error = e.message ?: e.javaClass.simpleName,
                    )
                }
        }
    }

    fun refresh() = firstUrl?.let { load(it, force = true) }

    fun loadMore() {
        val url = nextUrl ?: return
        val current = _state.value
        if (current.isLoading || current.isLoadingMore || !current.hasNext) return
        _state.update { it.copy(isLoadingMore = true) }
        job = viewModelScope.launch {
            pornHubRepo.get().performers(url)
                .onSuccess { page ->
                    val known = _state.value.items.map { it.path }.toHashSet()
                    val fresh = page.items.filter { it.path !in known }
                    nextUrl = page.nextUrl?.takeIf { it != url && fresh.isNotEmpty() }
                    _state.update {
                        it.copy(items = it.items + fresh, isLoadingMore = false, hasNext = nextUrl != null)
                    }
                }
                .onFailure { _state.update { it.copy(isLoadingMore = false, hasNext = false) } }
        }
    }
}
