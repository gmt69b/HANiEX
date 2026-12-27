package com.yenaly.han1meviewer.SitesHub.PornHoarder.ui.history

import androidx.lifecycle.ViewModel
import com.yenaly.han1meviewer.SitesHub.PornHoarder.data.repository.PornHoarderHistoryRepo
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class PornHoarderHistoryViewModel @Inject constructor(
    val repo: PornHoarderHistoryRepo,
) : ViewModel()
