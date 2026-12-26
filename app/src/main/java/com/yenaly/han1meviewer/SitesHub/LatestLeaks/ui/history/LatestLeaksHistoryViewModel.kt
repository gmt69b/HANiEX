package com.yenaly.han1meviewer.SitesHub.LatestLeaks.ui.history

import androidx.lifecycle.ViewModel
import com.yenaly.han1meviewer.SitesHub.LatestLeaks.data.repository.LatestLeaksHistoryRepo
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class LatestLeaksHistoryViewModel @Inject constructor(
    val repo: LatestLeaksHistoryRepo,
) : ViewModel()
