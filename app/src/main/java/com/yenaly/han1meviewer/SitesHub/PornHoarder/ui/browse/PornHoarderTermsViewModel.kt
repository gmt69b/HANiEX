package com.yenaly.han1meviewer.SitesHub.PornHoarder.ui.browse

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yenaly.han1meviewer.SitesHub.PornHoarder.data.model.PornHoarderTerm
import com.yenaly.han1meviewer.SitesHub.PornHoarder.data.remote.PornHoarderRepo
import dagger.Lazy
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class PornHoarderTermsUiState(
    val routeTitle: String = "",
    val title: String = "",
    val terms: List<PornHoarderTerm> = emptyList(),
    val page: Int = 1,
    val hasNext: Boolean = false,
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val error: String? = null,
)

@HiltViewModel
class PornHoarderTermsViewModel @Inject constructor(
    private val repo: Lazy<PornHoarderRepo>,
) : ViewModel() {

    private val _state = MutableStateFlow(PornHoarderTermsUiState())
    val state: StateFlow<PornHoarderTermsUiState> = _state.asStateFlow()

    private var path: String = ""
    private var job: Job? = null

    fun load(title: String, path: String) {
        // Keep the loaded directory when returning from a term's video list.
        if (this.path == path && _state.value.routeTitle == title &&
            (_state.value.terms.isNotEmpty() || _state.value.error != null)
        ) return
        this.path = path
        _state.value = PornHoarderTermsUiState(routeTitle = title, title = title, isLoading = true)
        fetch(1, append = false)
    }

    fun refresh() {
        if (path.isBlank()) return
        _state.update { it.copy(isLoading = true, error = null) }
        fetch(1, append = false)
    }

    fun loadMore() {
        val current = _state.value
        if (current.isLoading || current.isLoadingMore || !current.hasNext) return
        val next = current.page + 1
        _state.update { it.copy(isLoadingMore = true, error = null) }
        fetch(next, append = true)
    }

    private fun fetch(page: Int, append: Boolean) {
        val p = path
        if (p.isBlank()) return
        val fallbackTitle = _state.value.title
        job?.cancel()
        job = viewModelScope.launch {
            repo.get().terms(p, page, fallbackTitle)
                .onSuccess { result ->
                    _state.update { old ->
                        val merged = if (append) {
                            (old.terms + result.terms).distinctBy { it.url }
                        } else {
                            result.terms
                        }
                        old.copy(
                            title = result.title.ifBlank { old.title },
                            terms = merged,
                            page = page,
                            hasNext = result.hasNext && result.terms.isNotEmpty(),
                            isLoading = false,
                            isLoadingMore = false,
                            error = null,
                        )
                    }
                }
                .onFailure { e ->
                    _state.update {
                        it.copy(
                            isLoading = false,
                            isLoadingMore = false,
                            error = e.message ?: e.javaClass.simpleName,
                        )
                    }
                }
        }
    }

    override fun onCleared() {
        super.onCleared()
        job?.cancel()
    }
}
