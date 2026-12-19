package com.yenaly.han1meviewer.SitesHub.JavGuru.ui.history

import androidx.compose.runtime.Composable
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.SitesHub.JavGuru.common.JavGuruImageLoader
import com.yenaly.han1meviewer.SitesHub.JavGuru.data.local.JavGuruHistoryEntity
import com.yenaly.han1meviewer.SitesHub.JavGuru.data.repository.JavGuruHistoryRepo
import com.yenaly.han1meviewer.ui.component.SiteHistoryEntry
import com.yenaly.han1meviewer.ui.component.SiteHistoryScreen
import kotlinx.coroutines.flow.map

@Composable
fun JavGuruHistoryScreen(
    onNavigateToVideo: (String) -> Unit,
    onBack: () -> Unit,
) {
    val repo = hiltViewModel<JavGuruHistoryViewModel>().repo
    val entries = remember { repo.loadAll().map { list -> list.map { it.toEntry() } } }
    SiteHistoryScreen(
        site = SiteType.JAVGURU,
        entries = entries,
        emptyHint = R.string.javguru_no_history,
        imageLoader = { JavGuruImageLoader.get(it) },
        onDeleteAll = { repo.deleteAll() },
        onDelete = { repo.deleteByVideoCode(it) },
        onNavigateToVideo = onNavigateToVideo,
        onBack = onBack,
    )
}

private fun JavGuruHistoryEntity.toEntry() = SiteHistoryEntry(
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
