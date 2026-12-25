package com.yenaly.han1meviewer.SitesHub.PimpBunny.ui.history

import androidx.lifecycle.ViewModel
import com.yenaly.han1meviewer.SitesHub.PimpBunny.data.repository.PimpBunnyHistoryRepo
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class PimpBunnyHistoryViewModel @Inject constructor(
    val repo: PimpBunnyHistoryRepo,
) : ViewModel()
