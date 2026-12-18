package com.yenaly.han1meviewer.SitesHub.PornHub.ui.history

import androidx.lifecycle.ViewModel
import com.yenaly.han1meviewer.SitesHub.PornHub.data.repository.PornHubHistoryRepo
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class PornHubHistoryViewModel @Inject constructor(
    val repo: PornHubHistoryRepo,
) : ViewModel()
