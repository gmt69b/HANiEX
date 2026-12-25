package com.yenaly.han1meviewer.SitesHub.PimpBunny.ui.entities

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yenaly.han1meviewer.SitesHub.PimpBunny.common.PimpBunnyConstants
import com.yenaly.han1meviewer.SitesHub.PimpBunny.data.model.PimpBunnyEntity
import com.yenaly.han1meviewer.SitesHub.PimpBunny.data.model.PimpBunnyEntityPage
import com.yenaly.han1meviewer.SitesHub.PimpBunny.data.remote.PimpBunnyRepo
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import dagger.Lazy

data class PimpBunnyEntitySource(
    val kind: PimpBunnyConstants.EntityKind,
)

data class PimpBunnyEntityUiState(
    val items: List<PimpBunnyEntity> = emptyList(),
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val hasNext: Boolean = false,
    val error: String? = null,
)

@HiltViewModel
class PimpBunnyEntityViewModel @Inject constructor(
    private val pimpBunnyRepo: Lazy<PimpBunnyRepo>,
) : ViewModel() {

    private val _state = MutableStateFlow(PimpBunnyEntityUiState())
    val state: StateFlow<PimpBunnyEntityUiState> = _state.asStateFlow()

    private var source: PimpBunnyEntitySource? = null
    private var nextUrl: String? = null
    private var job: Job? = null

    fun setSource(newSource: PimpBunnyEntitySource, force: Boolean = false) {
        if (!force && newSource == source && _state.value.items.isNotEmpty()) return
        source = newSource
        nextUrl = null
        job?.cancel()
        _state.value = PimpBunnyEntityUiState(isLoading = true)
        job = viewModelScope.launch {
            pimpBunnyRepo.get().entities(firstUrl(newSource), newSource.kind)
                .onSuccess { applyFirst(it) }
                .onFailure { e ->
                    _state.value = PimpBunnyEntityUiState(error = e.message ?: e.javaClass.simpleName)
                }
        }
    }

    fun refresh() {
        source?.let { setSource(it, force = true) }
    }

    fun loadMore() {
        val current = _state.value
        val url = nextUrl ?: return
        val kind = source?.kind ?: return
        if (current.isLoading || current.isLoadingMore || !current.hasNext) return
        _state.update { it.copy(isLoadingMore = true) }
        job = viewModelScope.launch {
            pimpBunnyRepo.get().entities(url, kind)
                .onSuccess { result ->
                    nextUrl = result.nextUrl?.takeIf { it != url }
                    _state.update { old ->
                        old.copy(
                            items = (old.items + result.items).distinctBy { it.path },
                            isLoadingMore = false,
                            hasNext = nextUrl != null && result.items.isNotEmpty(),
                        )
                    }
                }
                .onFailure { _state.update { old -> old.copy(isLoadingMore = false) } }
        }
    }

    private fun applyFirst(result: PimpBunnyEntityPage) {
        nextUrl = result.nextUrl
        _state.value = PimpBunnyEntityUiState(
            items = result.items,
            hasNext = result.nextUrl != null && result.items.isNotEmpty(),
        )
    }

    private fun firstUrl(src: PimpBunnyEntitySource): String =
        PimpBunnyConstants.absUrl(src.kind.listPath)
}
