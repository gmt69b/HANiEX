package com.yenaly.han1meviewer.ui.component

import com.yenaly.han1meviewer.ui.theme.SpacingNormal
import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.ImageLoader
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.logic.SiteCheckIn
import com.yenaly.han1meviewer.ui.screen.RetryableImage
import com.yenaly.han1meviewer.util.offline.LocalWatchStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date

/**
 * Sites whose history is about galleries / albums / posts instead of videos.
 * They are shown in the "Albums, shorts & GIFs" history and never in the video watch history.
 */
val AlbumHistorySites: Set<SiteType> = setOf(
    SiteType.BALBUMS,
    SiteType.BLINKGIRL,
    SiteType.BUONDUA,
    SiteType.COSER,
    SiteType.COSPLAYBOOBS,
    SiteType.COSPLAYTELE,
    SiteType.STRAWBERRYFIELDS,
    SiteType.LEAKGALLERY,
    SiteType.COOMER,
)

enum class SiteHistoryKind { VIDEO, ALBUM }

data class SiteHistoryEntry(
    val videoCode: String,
    val title: String,
    val coverUrl: String,

    val progress: Float?,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val watchDate: Long = 0L,
    /** Total time really spent playing, 0 when unknown. */
    val watchDurationMs: Long = 0L,
    /** null = derive from the playback fields. false = the page was only opened ("viewed"). */
    val played: Boolean? = null,
) {
    val isPlayed: Boolean
        get() = played ?: (positionMs > 0L || watchDurationMs > 0L)

    val isCompleted: Boolean
        get() = durationMs > 0L && positionMs >= durationMs - 3_000L
}

private enum class HistoryStatusFilter(@StringRes val labelRes: Int) {
    ALL(R.string.site_all),
    PLAYED(R.string.hist_filter_played),
    VIEWED(R.string.hist_filter_viewed),
    COMPLETED(R.string.hist_filter_completed),
}

/**
 * The one default history screen of every site.
 *
 * VIDEO: MissAV-style list (thumbnail, played / viewed status, time watched, last position, progress)
 * with a status filter. ALBUM: plain grid.
 */
@Composable
fun SiteHistoryScreen(
    entries: Flow<List<SiteHistoryEntry>>,
    @StringRes emptyHint: Int,
    imageLoader: (Context) -> ImageLoader,
    onDeleteAll: suspend () -> Unit,
    onDelete: suspend (videoCode: String) -> Unit,
    onNavigateToVideo: (String) -> Unit,
    onBack: () -> Unit,
    titleOf: (String) -> String = { it },
    site: SiteType? = null,
    kind: SiteHistoryKind = if (site != null && site in AlbumHistorySites) {
        SiteHistoryKind.ALBUM
    } else {
        SiteHistoryKind.VIDEO
    },
) {
    val scope = rememberCoroutineScope()
    val rawItems by entries.collectAsState(initial = emptyList())
    val items = remember(rawItems) { rawItems.distinctBy { it.videoCode } }

    var filter by remember { mutableStateOf(HistoryStatusFilter.ALL) }
    var showClearConfirm by remember { mutableStateOf(false) }
    var itemToDelete by remember { mutableStateOf<SiteHistoryEntry?>(null) }

    val visible = remember(items, filter, kind) {
        if (kind != SiteHistoryKind.VIDEO) items else when (filter) {
            HistoryStatusFilter.ALL -> items
            HistoryStatusFilter.PLAYED -> items.filter { it.isPlayed }
            HistoryStatusFilter.VIEWED -> items.filter { !it.isPlayed }
            HistoryStatusFilter.COMPLETED -> items.filter { it.isCompleted }
        }
    }
    val counts = remember(items) {
        mapOf(
            HistoryStatusFilter.ALL to items.size,
            HistoryStatusFilter.PLAYED to items.count { it.isPlayed },
            HistoryStatusFilter.VIEWED to items.count { !it.isPlayed },
            HistoryStatusFilter.COMPLETED to items.count { it.isCompleted },
        )
    }

    Scaffold(
        topBar = {
            SiteTopAppBar(
                title = { Text(stringResource(R.string.watch_history)) },
                navigationIcon = { SiteBackButton(onClick = onBack) },
                actions = {
                    if (items.isNotEmpty()) {
                        IconButton(onClick = { showClearConfirm = true }) {
                            Icon(Icons.Default.DeleteSweep, contentDescription = stringResource(R.string.site_clear_history))
                        }
                    }
                },
            )
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            if (kind == SiteHistoryKind.VIDEO && items.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    HistoryStatusFilter.entries.forEach { option ->
                        val selected = filter == option
                        FilterChip(
                            selected = selected,
                            onClick = { filter = option },
                            label = { Text("${stringResource(option.labelRes)} · ${counts[option] ?: 0}") },
                            leadingIcon = if (selected) {
                                { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                            } else null,
                        )
                    }
                }
            }

            when {
                items.isEmpty() -> Box(Modifier.fillMaxSize()) {
                    SiteEmptyContent(hint = stringResource(emptyHint))
                }

                visible.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        stringResource(R.string.hist_empty_filtered),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                kind == SiteHistoryKind.VIDEO -> {
                    val loader = imageLoader(LocalContext.current)
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(visible, key = { it.videoCode }) { entry ->
                            SiteVideoHistoryCard(
                                entry = entry,
                                title = titleOf(entry.title).ifBlank { entry.videoCode },
                                site = site,
                                imageLoader = loader,
                                onClick = { onNavigateToVideo(entry.videoCode) },
                                onDelete = { itemToDelete = entry },
                            )
                        }
                    }
                }

                else -> {
                    val loader = imageLoader(LocalContext.current)
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 160.dp),
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(SpacingNormal),
                        verticalArrangement = Arrangement.spacedBy(SpacingNormal),
                        contentPadding = PaddingValues(SpacingNormal),
                    ) {
                        items(visible, key = { it.videoCode }) { entry ->
                            val tags = if (site != null) {
                                rememberHistoryTags(
                                    site = site,
                                    rawCode = entry.videoCode,
                                    positionMs = entry.positionMs,
                                    durationMs = entry.durationMs,
                                    completed = entry.isCompleted,
                                    watchDate = entry.watchDate,
                                )
                            } else emptyList()
                            HistoryGridCard(
                                title = titleOf(entry.title),
                                coverUrl = entry.coverUrl,
                                onClick = { onNavigateToVideo(entry.videoCode) },
                                onDelete = { itemToDelete = entry },
                                progress = entry.progress,
                                tags = tags,
                                imageLoader = loader,
                            )
                        }
                    }
                }
            }
        }
    }

    itemToDelete?.let { entry ->
        AlertDialog(
            onDismissRequest = { itemToDelete = null },
            title = { Text(stringResource(R.string.site_remove_from_history)) },
            text = { Text(titleOf(entry.title).ifBlank { entry.videoCode }) },
            confirmButton = {
                TextButton(onClick = {
                    itemToDelete = null
                    scope.launch {
                        onDelete(entry.videoCode)
                        if (site != null) LocalWatchStore.instance().forget(SiteCheckIn.dishCode(site, entry.videoCode))
                    }
                }) { Text(stringResource(R.string.remove)) }
            },
            dismissButton = { TextButton(onClick = { itemToDelete = null }) { Text(stringResource(R.string.cancel)) } },
        )
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text(stringResource(R.string.site_clear_history_2)) },
            text = { Text(stringResource(R.string.hist_clear_site_confirm)) },
            confirmButton = {
                TextButton(onClick = {
                    showClearConfirm = false
                    scope.launch {
                        onDeleteAll()
                        if (site != null) LocalWatchStore.instance().clear(site)
                    }
                }) { Text(stringResource(R.string.site_clear)) }
            },
            dismissButton = { TextButton(onClick = { showClearConfirm = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

private fun formatMs(ms: Long): String {
    val total = (ms / 1000).coerceAtLeast(0)
    val h = total / 3600
    val m = (total % 3600) / 60
    val s = total % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%d:%02d".format(m, s)
}

@Composable
private fun SiteVideoHistoryCard(
    entry: SiteHistoryEntry,
    title: String,
    site: SiteType?,
    imageLoader: ImageLoader,
    onClick: () -> Unit,
    onDelete: () -> Unit,
) {
    val dateText = remember(entry.watchDate) {
        DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(entry.watchDate))
    }
    val played = entry.isPlayed
    val completed = entry.isCompleted

    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .width(120.dp)
                    .height(68.dp)
                    .clip(RoundedCornerShape(8.dp)),
            ) {
                RetryableImage(
                    model = entry.coverUrl,
                    contentDescription = title,
                    placeholder = painterResource(R.drawable.h_chan_loading),
                    error = painterResource(R.drawable.h_chan_load_failed),
                    contentScale = ContentScale.Crop,
                    imageLoader = imageLoader,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = dateText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(if (played) R.string.missav_played else R.string.missav_viewed),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (played) MaterialTheme.colorScheme.tertiary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (entry.watchDurationMs > 0L) {
                        Text(
                            text = "⏱ ${formatMs(entry.watchDurationMs)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (entry.positionMs > 0L && entry.durationMs > 0L) {
                        Text(
                            text = "📍 ${formatMs(entry.positionMs)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (entry.durationMs > 0L) {
                    LinearProgressIndicator(
                        progress = {
                            if (completed) 1f
                            else (entry.positionMs.toFloat() / entry.durationMs).coerceIn(0f, 1f)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 2.dp),
                        color = if (completed) MaterialTheme.colorScheme.tertiary
                        else MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    )
                }
                if (site != null) {
                    HistoryTagRow(
                        rememberHistoryTags(
                            site = site,
                            rawCode = entry.videoCode,
                            positionMs = entry.positionMs,
                            durationMs = entry.durationMs,
                            completed = completed,
                            watchDate = entry.watchDate,
                        ),
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
            }

            IconButton(
                onClick = onDelete,
                modifier = Modifier
                    .size(28.dp)
                    .align(Alignment.Top),
            ) {
                Icon(
                    Icons.Default.Close,
                    contentDescription = stringResource(R.string.remove),
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}
