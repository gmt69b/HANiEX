package com.yenaly.han1meviewer.SitesHub.AzNude.ui.history

import androidx.compose.runtime.Composable
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.SitesHub.AzNude.common.AzNudeImageLoader
import com.yenaly.han1meviewer.SitesHub.AzNude.data.local.AzNudeHistoryEntity
import com.yenaly.han1meviewer.SitesHub.AzNude.data.repository.AzNudeHistoryRepo
import com.yenaly.han1meviewer.ui.component.SiteHistoryEntry
import com.yenaly.han1meviewer.ui.component.SiteHistoryScreen
import kotlinx.coroutines.flow.map

@Composable
fun AzNudeHistoryScreen(
    onNavigateToVideo: (String) -> Unit,
    onBack: () -> Unit,
) {
    val repo = hiltViewModel<AzNudeHistoryViewModel>().repo
    val entries = remember { repo.loadAll().map { list -> list.map { it.toEntry() } } }
    SiteHistoryScreen(
        site = SiteType.AZNUDE,
        entries = entries,
        emptyHint = R.string.aznude_no_history,
        imageLoader = { AzNudeImageLoader.get(it) },
        onDeleteAll = { repo.deleteAll() },
        onDelete = { repo.deleteByVideoCode(it) },
        onNavigateToVideo = onNavigateToVideo,
        onBack = onBack,
    )
}

private fun AzNudeHistoryEntity.toEntry() = SiteHistoryEntry(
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
