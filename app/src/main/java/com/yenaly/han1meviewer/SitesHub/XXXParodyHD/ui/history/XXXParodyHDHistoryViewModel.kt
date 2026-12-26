package com.yenaly.han1meviewer.SitesHub.XXXParodyHD.ui.history

import androidx.lifecycle.ViewModel
import com.yenaly.han1meviewer.SitesHub.XXXParodyHD.data.repository.XXXParodyHDHistoryRepo
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class XXXParodyHDHistoryViewModel @Inject constructor(
    val repo: XXXParodyHDHistoryRepo,
) : ViewModel()
