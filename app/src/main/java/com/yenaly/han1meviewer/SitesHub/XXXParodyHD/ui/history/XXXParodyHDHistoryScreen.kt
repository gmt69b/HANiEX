package com.yenaly.han1meviewer.SitesHub.XXXParodyHD.ui.history

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.SitesHub.XXXParodyHD.common.XXXParodyHDImageLoader
import com.yenaly.han1meviewer.SitesHub.XXXParodyHD.data.local.XXXParodyHDHistoryEntity
import com.yenaly.han1meviewer.ui.component.SiteHistoryEntry
import com.yenaly.han1meviewer.ui.component.SiteHistoryScreen
import kotlinx.coroutines.flow.map

@Composable
fun XXXParodyHDHistoryScreen(
    onNavigateToVideo: (String) -> Unit,
    onBack: () -> Unit,
) {
    val repo = hiltViewModel<XXXParodyHDHistoryViewModel>().repo
    val entries = remember { repo.loadAll().map { list -> list.map { it.toEntry() } } }
    SiteHistoryScreen(
        site = SiteType.XXXPARODYHD,
        entries = entries,
        emptyHint = R.string.xxxparodyhd_no_history,
        imageLoader = { XXXParodyHDImageLoader.get(it) },
        onDeleteAll = { repo.deleteAll() },
        onDelete = { repo.deleteByVideoCode(it) },
        onNavigateToVideo = onNavigateToVideo,
        onBack = onBack,
    )
}

private fun XXXParodyHDHistoryEntity.toEntry() = SiteHistoryEntry(
    videoCode = videoCode,
    title = title,
    coverUrl = coverUrl,
    progress = if (totalDuration > 0L) lastPosition.toFloat() / totalDuration else null,
    positionMs = lastPosition,
    durationMs = totalDuration,
    watchDate = watchDate,
    watchDurationMs = watchDuration,
    played = isPlayed || playCount > 0 || lastPosition > 0L || watchDuration > 0L,
)
