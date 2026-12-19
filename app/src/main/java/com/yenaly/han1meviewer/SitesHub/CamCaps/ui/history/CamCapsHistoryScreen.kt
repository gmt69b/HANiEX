package com.yenaly.han1meviewer.SitesHub.CamCaps.ui.history

import androidx.compose.runtime.Composable
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.SitesHub.CamCaps.common.CamCapsImageLoader
import com.yenaly.han1meviewer.SitesHub.CamCaps.data.local.CamCapsHistoryEntity
import com.yenaly.han1meviewer.SitesHub.CamCaps.data.repository.CamCapsHistoryRepo
import com.yenaly.han1meviewer.ui.component.SiteHistoryEntry
import com.yenaly.han1meviewer.ui.component.SiteHistoryScreen
import kotlinx.coroutines.flow.map

@Composable
fun CamCapsHistoryScreen(
    onNavigateToVideo: (String) -> Unit,
    onBack: () -> Unit,
) {
    val repo = hiltViewModel<CamCapsHistoryViewModel>().repo
    val entries = remember { repo.loadAll().map { list -> list.map { it.toEntry() } } }
    SiteHistoryScreen(
        site = SiteType.CAMCAPS,
        entries = entries,
        emptyHint = R.string.camcaps_no_history,
        imageLoader = { CamCapsImageLoader.get(it) },
        onDeleteAll = { repo.deleteAll() },
        onDelete = { repo.deleteByVideoCode(it) },
        onNavigateToVideo = onNavigateToVideo,
        onBack = onBack,
    )
}

private fun CamCapsHistoryEntity.toEntry() = SiteHistoryEntry(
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
