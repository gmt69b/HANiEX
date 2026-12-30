package com.yenaly.han1meviewer.SitesHub.Balbums.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yenaly.han1meviewer.SitesHub.Balbums.common.BalbumsConstants
import com.yenaly.han1meviewer.SitesHub.Balbums.data.model.BalbumsListPage
import com.yenaly.han1meviewer.SitesHub.Balbums.data.remote.BalbumsRepo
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

sealed interface BalbumsSource {
    data class Browse(
        val query: String = "",
        val sort: BalbumsConstants.Sort = BalbumsConstants.Sort.LATEST,
        val mode: BalbumsConstants.SearchMode = BalbumsConstants.SearchMode.BROAD,
    ) : BalbumsSource

    data class Live(val kind: BalbumsConstants.LiveKind) : BalbumsSource

    data class Top(val kind: BalbumsConstants.TopKind, val lapse: String) : BalbumsSource

    data class Url(val url: String) : BalbumsSource

    fun firstUrl(): String = when (this) {
        is Browse -> BalbumsConstants.browseUrl(query = query, sort = sort, mode = mode.key)
        is Live -> BalbumsConstants.liveUrl(kind)
        is Top -> BalbumsConstants.topUrl(kind, lapse)
        is Url -> url
    }
}

data class BalbumsListUiState(
    val items: List<HanimeInfo> = emptyList(),
    val heading: String? = null,
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val nextUrl: String? = null,
    val error: String? = null,
) {
    val hasNext: Boolean get() = nextUrl != null
}

@HiltViewModel
class BalbumsListViewModel @Inject constructor(
    private val balbumsRepo: Lazy<BalbumsRepo>,
) : ViewModel() {

    private val _state = MutableStateFlow(BalbumsListUiState())
    val state: StateFlow<BalbumsListUiState> = _state.asStateFlow()

    private var source: BalbumsSource? = null
    private var job: Job? = null

    fun setSource(newSource: BalbumsSource, force: Boolean = false) {
        if (!force && newSource == source && _state.value.items.isNotEmpty()) return
        source = newSource
        job?.cancel()
        _state.value = BalbumsListUiState(isLoading = true)
        job = viewModelScope.launch {
            balbumsRepo.get().list(newSource.firstUrl())
                .onSuccess { applyFirst(it) }
                .onFailure { e ->
                    _state.value = BalbumsListUiState(error = e.message ?: e.javaClass.simpleName)
                }
        }
    }

    fun refresh() {
        source?.let { setSource(it, force = true) }
    }

    fun loadMore() {
        val current = _state.value
        val next = current.nextUrl ?: return
        if (current.isLoading || current.isLoadingMore) return
        _state.update { it.copy(isLoadingMore = true) }
        job = viewModelScope.launch {
            balbumsRepo.get().list(next)
                .onSuccess { result ->
                    _state.update { old ->
                        val merged = (old.items + result.items).distinctBy { it.videoCode }

                        val progressed = merged.size > old.items.size
                        old.copy(
                            items = merged,
                            isLoadingMore = false,
                            nextUrl = result.nextUrl.takeIf { progressed && it != next },
                        )
                    }
                }
                .onFailure { _state.update { old -> old.copy(isLoadingMore = false) } }
        }
    }

    private fun applyFirst(result: BalbumsListPage) {
        _state.value = BalbumsListUiState(
            items = result.items,
            heading = result.heading,
            nextUrl = result.nextUrl.takeIf { result.items.isNotEmpty() },
        )
    }
}
