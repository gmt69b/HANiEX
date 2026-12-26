package com.yenaly.han1meviewer.SitesHub.XXXParodyHD.ui.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yenaly.han1meviewer.Preferences
import com.yenaly.han1meviewer.SitesHub.XXXParodyHD.ui.history.XXXParodyHDHistoryViewModel
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

@Composable
fun rememberXXXParodyHDWatched(): Set<String> {
    val context = LocalContext.current
    val repo = hiltViewModel<XXXParodyHDHistoryViewModel>().repo
    val flow = remember {
        repo.loadAll()
            .map { list -> list.map { it.videoCode }.toSet() }
            .catch { emit(emptySet()) }
    }
    val watched by flow.collectAsStateWithLifecycle(initialValue = emptySet())
    return if (Preferences.showPlayedIndicator) watched else emptySet()
}
