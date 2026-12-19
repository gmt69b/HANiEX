package com.yenaly.han1meviewer.SitesHub.PornHub.ui.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yenaly.han1meviewer.SitesHub.PornHub.data.model.PornHubNotification
import com.yenaly.han1meviewer.SitesHub.PornHub.data.remote.PornHubRepo
import dagger.Lazy
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class PornHubNotificationsUiState(
    val items: List<PornHubNotification> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null,
)

@HiltViewModel
class PornHubNotificationsViewModel @Inject constructor(
    private val repo: Lazy<PornHubRepo>,
) : ViewModel() {

    private val _state = MutableStateFlow(PornHubNotificationsUiState())
    val state: StateFlow<PornHubNotificationsUiState> = _state.asStateFlow()

    private var job: Job? = null

    fun load(force: Boolean = false) {
        val current = _state.value
        if (!force && (current.isLoading || current.items.isNotEmpty())) return
        job?.cancel()
        _state.value = PornHubNotificationsUiState(items = current.items, isLoading = true)
        job = viewModelScope.launch {
            repo.get().notifications()
                .onSuccess { _state.value = PornHubNotificationsUiState(items = it) }
                .onFailure {
                    _state.value = PornHubNotificationsUiState(
                        error = it.message ?: it.javaClass.simpleName,
                    )
                }
        }
    }
}
