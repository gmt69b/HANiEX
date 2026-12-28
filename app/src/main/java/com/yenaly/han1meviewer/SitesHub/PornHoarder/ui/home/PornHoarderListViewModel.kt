package com.yenaly.han1meviewer.SitesHub.PornHoarder.ui.home

import androidx.lifecycle.viewModelScope
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SitesHub.PornHoarder.common.PornHoarderAuth
import com.yenaly.han1meviewer.SitesHub.PornHoarder.common.PornHoarderConstants
import com.yenaly.han1meviewer.SitesHub.PornHoarder.data.model.PornHoarderChannel
import com.yenaly.han1meviewer.SitesHub.PornHoarder.data.model.PornHoarderListPage
import com.yenaly.han1meviewer.SitesHub.PornHoarder.data.model.PornHoarderSearchFilters
import com.yenaly.han1meviewer.SitesHub.PornHoarder.data.remote.PornHoarderRepo
import com.yenaly.han1meviewer.ui.viewmodel.SiteListUiState
import com.yenaly.han1meviewer.ui.viewmodel.SitePagedListViewModel
import com.yenaly.han1meviewer.util.applicationContext
import dagger.Lazy
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface PornHoarderListSource {

    data class Path(val path: String) : PornHoarderListSource
    data class Search(
        val query: String,
        val filters: PornHoarderSearchFilters = PornHoarderSearchFilters(),
    ) : PornHoarderListSource
}

typealias PornHoarderListUiState = SiteListUiState

@HiltViewModel
class PornHoarderListViewModel @Inject constructor(
    private val pornHoarderRepo: Lazy<PornHoarderRepo>,
) : SitePagedListViewModel<PornHoarderListSource, PornHoarderListPage>() {

    private val _channel = MutableStateFlow<PornHoarderChannel?>(null)
    val channel: StateFlow<PornHoarderChannel?> = _channel.asStateFlow()

    private val _channelBusy = MutableStateFlow(false)
    val channelBusy: StateFlow<Boolean> = _channelBusy.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private var currentReferer: String = "${PornHoarderConstants.BASE_URL}/"

    override fun itemsOf(result: PornHoarderListPage) = result.items

    override fun hasNextOf(result: PornHoarderListPage) = result.hasNext

    override suspend fun fetch(src: PornHoarderListSource, page: Int): Result<PornHoarderListPage> {
        val result = when (src) {
            is PornHoarderListSource.Path -> {
                if (page == 1) currentReferer = PornHoarderConstants.pagedUrl(src.path, 1)
                pornHoarderRepo.get().listing(src.path, page)
            }

            is PornHoarderListSource.Search -> {
                if (page == 1) currentReferer = "${PornHoarderConstants.BASE_URL}/search/"
                pornHoarderRepo.get().search(src.query, page, src.filters)
            }
        }
        if (page == 1) _channel.value = result.getOrNull()?.channel
        return result
    }

    fun clearChannel() {
        _channel.value = null
    }

    fun toggleChannel() {
        val channel = _channel.value ?: return
        if (_channelBusy.value) return
        if (!PornHoarderAuth.isLoggedIn) {
            _messages.tryEmit(applicationContext.getString(R.string.pornhoarder_account_required))
            return
        }
        val add = !channel.subscribed
        _channelBusy.value = true
        viewModelScope.launch {
            val result = pornHoarderRepo.get().toggleChannel(channel.id, channel.type, add, currentReferer)
            _channelBusy.value = false
            result.onSuccess { res ->
                if (res.message.contains("logged in", ignoreCase = true)) {
                    PornHoarderAuth.logout()
                    _messages.tryEmit(res.message)
                    return@onSuccess
                }
                if (res.ok) {
                    _channel.value = channel.copy(action = if (add) "remove" else "add")
                    _messages.tryEmit(
                        applicationContext.getString(
                            if (add) R.string.pornhoarder_subscribed
                            else R.string.pornhoarder_unsubscribed,
                        )
                    )
                } else {
                    if (res.message.contains("already", ignoreCase = true)) {
                        _channel.value = channel.copy(action = "remove")
                    }
                    _messages.tryEmit(
                        res.message.ifBlank {
                            applicationContext.getString(R.string.pornhoarder_action_failed)
                        }
                    )
                }
            }.onFailure { error ->
                _messages.tryEmit(
                    error.message?.takeIf { it.isNotBlank() }
                        ?: applicationContext.getString(R.string.pornhoarder_action_failed)
                )
            }
        }
    }
}