package com.yenaly.han1meviewer.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yenaly.han1meviewer.logic.model.HanimeInfo
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SiteListUiState(
    val items: List<HanimeInfo> = emptyList(),
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val hasNext: Boolean = false,
    val error: String? = null,
)

/**
 * Paged video list shared by sites. A subclass says how to fetch page [P] of source [S]
 * and how to read the videos and next-page flag from it.
 */
abstract class SitePagedListViewModel<S : Any, P : Any> : ViewModel() {

    private val _state = MutableStateFlow(SiteListUiState())
    val state: StateFlow<SiteListUiState> = _state.asStateFlow()

    private var source: S? = null
    private var page = 1
    private var job: Job? = null

    protected abstract suspend fun fetch(src: S, page: Int): Result<P>
    protected abstract fun itemsOf(result: P): List<HanimeInfo>
    protected abstract fun hasNextOf(result: P): Boolean

    fun setSource(newSource: S, force: Boolean = false) {
        if (!force && newSource == source && _state.value.items.isNotEmpty()) return
        source = newSource
        page = 1
        job?.cancel()
        _state.value = SiteListUiState(isLoading = true)
        job = viewModelScope.launch {
            fetch(newSource, 1)
                .onSuccess { result ->
                    val items = itemsOf(result)
                    _state.value = SiteListUiState(
                        items = items,
                        hasNext = hasNextOf(result) && items.isNotEmpty(),
                    )
                }
                .onFailure { e ->
                    _state.value = SiteListUiState(error = e.message ?: e.javaClass.simpleName)
                }
        }
    }

    fun refresh() {
        source?.let { setSource(it, force = true) }
    }

    fun loadMore() {
        val current = _state.value
        val src = source ?: return
        if (current.isLoading || current.isLoadingMore || !current.hasNext) return
        _state.update { it.copy(isLoadingMore = true) }
        job = viewModelScope.launch {
            val next = page + 1
            fetch(src, next)
                .onSuccess { result ->
                    page = next
                    val items = itemsOf(result)
                    _state.update { old ->
                        old.copy(
                            items = (old.items + items).distinctBy { it.videoCode },
                            isLoadingMore = false,
                            hasNext = hasNextOf(result) && items.isNotEmpty(),
                        )
                    }
                }
                .onFailure { _state.update { old -> old.copy(isLoadingMore = false) } }
        }
    }
}
