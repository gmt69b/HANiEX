package com.yenaly.han1meviewer.SitesHub.PornHub.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yenaly.han1meviewer.SitesHub.PornHub.common.PornHubConstants
import com.yenaly.han1meviewer.SitesHub.PornHub.data.model.PornHubProfile
import com.yenaly.han1meviewer.SitesHub.PornHub.data.remote.PornHubRepo
import dagger.Lazy
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PornHubProfileUiState(
    val profile: PornHubProfile? = null,
    val isLoading: Boolean = true,
    val error: String? = null,
    val subscribeBusy: Boolean = false,
    /** One-shot text for a toast (subscribe failure); cleared by [PornHubProfileViewModel.consumeMessage]. */
    val message: String? = null,
)

/** Header, bio and details of a performer / channel ("community") page. */
@HiltViewModel
class PornHubProfileViewModel @Inject constructor(
    private val pornHubRepo: Lazy<PornHubRepo>,
) : ViewModel() {

    private val _state = MutableStateFlow(PornHubProfileUiState())
    val state: StateFlow<PornHubProfileUiState> = _state.asStateFlow()

    private var loadedPath: String? = null

    fun load(path: String, force: Boolean = false) {
        if (!force && loadedPath == path && _state.value.profile != null) return
        loadedPath = path
        _state.value = PornHubProfileUiState(isLoading = true)
        viewModelScope.launch {
            pornHubRepo.get().profile(path)
                .onSuccess { p -> _state.value = PornHubProfileUiState(profile = p, isLoading = false) }
                .onFailure { e ->
                    _state.value = PornHubProfileUiState(
                        isLoading = false,
                        error = e.message ?: e.javaClass.simpleName,
                    )
                }
        }
    }

    fun toggleSubscribe(path: String) {
        val current = _state.value
        val profile = current.profile ?: return
        val channel = profile.channel ?: return
        if (current.subscribeBusy) return
        _state.update { it.copy(subscribeBusy = true) }
        viewModelScope.launch {
            val referer = PornHubConstants.absUrl(PornHubConstants.profileRoot(path))
            pornHubRepo.get().setProfileSubscribed(channel, !channel.isSubscribed, referer)
                .onSuccess { updated ->
                    _state.update {
                        it.copy(
                            profile = profile.copy(channel = updated),
                            subscribeBusy = false,
                        )
                    }
                }
                .onFailure { e ->
                    _state.update {
                        it.copy(subscribeBusy = false, message = e.message ?: e.javaClass.simpleName)
                    }
                }
        }
    }

    fun consumeMessage() = _state.update { it.copy(message = null) }
}
