package com.yenaly.han1meviewer.SitesHub.XXXParodyHD.ui.browse

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yenaly.han1meviewer.SitesHub.XXXParodyHD.data.model.XXXParodyHDTerm
import com.yenaly.han1meviewer.SitesHub.XXXParodyHD.data.model.XXXParodyHDTermOption
import com.yenaly.han1meviewer.SitesHub.XXXParodyHD.data.remote.XXXParodyHDRepo
import dagger.Lazy
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class XXXParodyHDTermsUiState(
    val routeTitle: String = "",
    val title: String = "",
    val terms: List<XXXParodyHDTerm> = emptyList(),
    val letters: List<XXXParodyHDTermOption> = emptyList(),
    val sorts: List<XXXParodyHDTermOption> = emptyList(),
    val hasSearch: Boolean = false,
    val letter: String? = null,
    val sort: String? = null,
    val search: String? = null,
    val isLoading: Boolean = false,
    val error: String? = null,
)

@HiltViewModel
class XXXParodyHDTermsViewModel @Inject constructor(
    private val repo: Lazy<XXXParodyHDRepo>,
) : ViewModel() {

    private val _state = MutableStateFlow(XXXParodyHDTermsUiState())
    val state: StateFlow<XXXParodyHDTermsUiState> = _state.asStateFlow()

    private var path: String = ""
    private var job: Job? = null

    fun load(title: String, path: String) {
        // Keep the loaded directory when returning from a term's video list.
        if (this.path == path && _state.value.routeTitle == title &&
            (_state.value.terms.isNotEmpty() || _state.value.error != null)
        ) return
        this.path = path
        _state.value = XXXParodyHDTermsUiState(routeTitle = title, title = title, isLoading = true)
        fetch()
    }

    fun setLetter(letter: String?) {
        if (_state.value.letter == letter) return
        _state.update { it.copy(letter = letter) }
        fetch()
    }

    fun setSort(sort: String?) {
        if (_state.value.sort == sort) return
        _state.update { it.copy(sort = sort) }
        fetch()
    }

    fun submitSearch(query: String) {
        val trimmed = query.trim().ifBlank { null }
        if (_state.value.search == trimmed) return
        _state.update { it.copy(search = trimmed) }
        fetch()
    }

    fun refresh() = fetch()

    private fun fetch() {
        val p = path
        if (p.isBlank()) return
        val cur = _state.value
        job?.cancel()
        _state.update { it.copy(isLoading = true, error = null) }
        job = viewModelScope.launch {
            repo.get().terms(p, cur.letter, cur.sort, cur.search)
                .onSuccess { page ->
                    _state.update {
                        it.copy(
                            title = page.title.ifBlank { it.title },
                            terms = page.terms,
                            letters = page.letters,
                            sorts = page.sorts,
                            hasSearch = page.hasSearch,
                            isLoading = false,
                            error = null,
                        )
                    }
                }
                .onFailure { e ->
                    _state.update {
                        it.copy(isLoading = false, error = e.message ?: e.javaClass.simpleName)
                    }
                }
        }
    }

    override fun onCleared() {
        super.onCleared()
        job?.cancel()
    }
}
