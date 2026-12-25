package com.yenaly.han1meviewer.SitesHub.Sxyprn.ui.history

import androidx.lifecycle.ViewModel
import com.yenaly.han1meviewer.SitesHub.Sxyprn.data.repository.SxyprnHistoryRepo
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class SxyprnHistoryViewModel @Inject constructor(
    val repo: SxyprnHistoryRepo,
) : ViewModel()
