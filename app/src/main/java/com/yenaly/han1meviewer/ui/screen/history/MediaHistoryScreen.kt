package com.yenaly.han1meviewer.ui.screen.history

import android.content.Intent
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.SitesHub.FapFolder.data.local.FapFolderHistoryRepo
import com.yenaly.han1meviewer.logic.SiteCheckIn
import com.yenaly.han1meviewer.sites.SiteRegistry
import com.yenaly.han1meviewer.ui.activity.MainActivity
import com.yenaly.han1meviewer.ui.component.AlbumHistorySites
import com.yenaly.han1meviewer.ui.component.HistoryGridCard
import com.yenaly.han1meviewer.ui.component.SiteImageLoadersViewModel
import com.yenaly.han1meviewer.ui.component.shorts.MediaHistoryEntry
import com.yenaly.han1meviewer.ui.component.shorts.MediaHistoryStore
import com.yenaly.han1meviewer.ui.navigation.CrossSiteNavigator
import com.yenaly.han1meviewer.ui.navigation.PendingVideoOpen
import com.yenaly.han1meviewer.ui.navigation.SiteDeepLink
import com.yenaly.han1meviewer.util.ignoreErrors
import com.yenaly.han1meviewer.util.offline.LocalWatchStore
import dagger.Lazy
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date
import javax.inject.Inject

data class MediaAlbumItem(
    val site: SiteType,
    val code: String,
    val title: String,
    val coverUrl: String,
    val watchDate: Long,
    val path: String?,
    val subtitle: String?,
) {
    val key: String get() = "${site.name}:$code"
}

@HiltViewModel
class MediaHistoryViewModel @Inject constructor(
    private val fapFolderHistoryRepo: FapFolderHistoryRepo,
    private val localWatchStore: Lazy<LocalWatchStore>,
) : ViewModel() {

    /** Albums / galleries / posts of every album site, newest first. Videos are not listed here. */
    val albums: StateFlow<List<MediaAlbumItem>?> = combine(
        SiteRegistry.observeHistories().catch { emit(emptyList()) },
        fapFolderHistoryRepo.loadAll().catch { emit(emptyList()) },
    ) { registry, fap ->
        buildList {
            registry.forEach { (site, row) ->
                if (site in AlbumHistorySites) {
                    add(
                        MediaAlbumItem(
                            site = site,
                            code = row.videoCode,
                            title = row.title,
                            coverUrl = row.coverUrl,
                            watchDate = row.watchDate,
                            path = null,
                            subtitle = null,
                        )
                    )
                }
            }
            fap.filter { !it.isVideo }.forEach {
                add(
                    MediaAlbumItem(
                        site = SiteType.FAPFOLDER,
                        code = it.postId.toString(),
                        title = it.title,
                        coverUrl = it.coverUrl,
                        watchDate = it.watchDate,
                        path = it.postSlug?.ifBlank { null },
                        subtitle = it.authorName,
                    )
                )
            }
        }.sortedByDescending { it.watchDate }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val shorts: StateFlow<List<MediaHistoryEntry>> = MediaHistoryStore.entries

    fun deleteAlbum(item: MediaAlbumItem) {
        viewModelScope.launch {
            ignoreErrors {
                if (item.site == SiteType.FAPFOLDER) {
                    item.code.toLongOrNull()?.let { fapFolderHistoryRepo.deleteByPostId(it) }
                } else {
                    SiteRegistry.history(item.site)?.delete(item.code)
                    localWatchStore.get().forget(SiteCheckIn.dishCode(item.site, item.code))
                }
            }
        }
    }

    fun clearAlbums() {
        viewModelScope.launch {
            ignoreErrors {
                AlbumHistorySites.forEach { site -> SiteRegistry.history(site)?.deleteAll() }
                albums.value.orEmpty().filter { it.site == SiteType.FAPFOLDER }.forEach { item ->
                    item.code.toLongOrNull()?.let { fapFolderHistoryRepo.deleteByPostId(it) }
                }
            }
        }
    }

    fun deleteShort(entry: MediaHistoryEntry) = MediaHistoryStore.delete(entry)

    fun clearShorts() = MediaHistoryStore.clear()
}

private enum class MediaTab(val titleRes: Int) {
    ALBUMS(R.string.media_history_tab_albums),
    SHORTS(R.string.media_history_tab_shorts),
}

private fun siteName(site: SiteType): String = CrossSiteNavigator.instance().siteLabel(site)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MediaHistoryScreen(
    activity: MainActivity,
    onBack: () -> Unit,
    viewModel: MediaHistoryViewModel = hiltViewModel(),
) {
    val albums by viewModel.albums.collectAsStateWithLifecycle()
    val shorts by viewModel.shorts.collectAsStateWithLifecycle()
    var tab by remember { mutableStateOf(MediaTab.ALBUMS) }
    var showClearConfirm by remember { mutableStateOf(false) }
    val context = LocalContext.current

    val currentEmpty = if (tab == MediaTab.ALBUMS) albums.isNullOrEmpty() else shorts.isEmpty()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.media_history_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.back),
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { showClearConfirm = true }, enabled = !currentEmpty) {
                        Icon(
                            Icons.Default.DeleteSweep,
                            contentDescription = stringResource(R.string.site_clear_history),
                        )
                    }
                },
            )
        },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            PrimaryTabRow(selectedTabIndex = tab.ordinal) {
                MediaTab.entries.forEach { entry ->
                    Tab(
                        selected = tab == entry,
                        onClick = { tab = entry },
                        text = { Text(stringResource(entry.titleRes)) },
                    )
                }
            }
            when (tab) {
                MediaTab.ALBUMS -> AlbumsTab(
                    items = albums,
                    onOpen = { item ->
                        activity.requestCrossSiteOpen(
                            PendingVideoOpen(
                                site = item.site,
                                videoCode = item.code,
                                path = item.path,
                                title = item.title,
                            )
                        )
                    },
                    onDelete = viewModel::deleteAlbum,
                )

                MediaTab.SHORTS -> ShortsTab(
                    items = shorts,
                    onOpen = { entry ->
                        when (val result = SiteDeepLink.resolve(entry.pageUrl)) {
                            is SiteDeepLink.Result.Open -> activity.requestCrossSiteOpen(result.request)
                            is SiteDeepLink.Result.Unavailable -> {
                                val _ = runCatching {
                                    context.startActivity(
                                        Intent(Intent.ACTION_VIEW, entry.pageUrl.toUri())
                                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    )
                                }
                            }
                        }
                    },
                    onDelete = viewModel::deleteShort,
                )
            }
        }
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text(stringResource(R.string.site_clear_history_2)) },
            text = {
                Text(
                    stringResource(
                        if (tab == MediaTab.ALBUMS) R.string.media_history_clear_albums
                        else R.string.media_history_clear_shorts
                    )
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (tab == MediaTab.ALBUMS) viewModel.clearAlbums() else viewModel.clearShorts()
                    showClearConfirm = false
                }) { Text(stringResource(R.string.site_clear)) }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}

@Composable
private fun AlbumsTab(
    items: List<MediaAlbumItem>?,
    onOpen: (MediaAlbumItem) -> Unit,
    onDelete: (MediaAlbumItem) -> Unit,
) {
    var filter by remember { mutableStateOf<SiteType?>(null) }
    val all = items.orEmpty()
    val siteCounts = remember(all) {
        all.groupingBy { it.site }.eachCount().entries.sortedByDescending { it.value }
    }
    val effective = filter?.takeIf { f -> siteCounts.any { it.key == f } }
    val visible = remember(all, effective) { all.filter { effective == null || it.site == effective } }

    when {
        items == null -> LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        all.isEmpty() -> EmptyHint(stringResource(R.string.media_history_empty_albums))
        else -> Column(Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = effective == null,
                    onClick = { filter = null },
                    label = { Text("${stringResource(R.string.site_all)} · ${all.size}") },
                    leadingIcon = if (effective == null) {
                        { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    } else null,
                )
                siteCounts.forEach { (site, count) ->
                    val selected = effective == site
                    FilterChip(
                        selected = selected,
                        onClick = { filter = if (selected) null else site },
                        label = { Text("${siteName(site)} · $count") },
                        leadingIcon = if (selected) {
                            { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        } else null,
                    )
                }
            }
            val context = LocalContext.current
            val loaders = hiltViewModel<SiteImageLoadersViewModel>().loaders
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 160.dp),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(visible, key = { it.key }) { item ->
                    val dateText = remember(item.watchDate) {
                        DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
                            .format(Date(item.watchDate))
                    }
                    HistoryGridCard(
                        title = item.title.ifBlank { item.code },
                        coverUrl = item.coverUrl,
                        onClick = { onOpen(item) },
                        onDelete = { onDelete(item) },
                        siteBadge = siteName(item.site),
                        subtitle = item.subtitle,
                        meta = dateText,
                        imageLoader = remember(item.site) { loaders.forSite(item.site, context) },
                    )
                }
            }
        }
    }
}

@Composable
private fun ShortsTab(
    items: List<MediaHistoryEntry>,
    onOpen: (MediaHistoryEntry) -> Unit,
    onDelete: (MediaHistoryEntry) -> Unit,
) {
    // null = everything, true = GIFs only, false = shorts only
    var gifFilter by remember { mutableStateOf<Boolean?>(null) }
    val visible = remember(items, gifFilter) {
        items.filter { gifFilter == null || it.isGif == gifFilter }
    }

    if (items.isEmpty()) {
        EmptyHint(stringResource(R.string.media_history_empty_shorts))
        return
    }

    Column(Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf<Pair<Boolean?, String>>(
                null to "${stringResource(R.string.site_all)} · ${items.size}",
                false to "${stringResource(R.string.media_history_badge_short)} · ${items.count { !it.isGif }}",
                true to "${stringResource(R.string.media_history_badge_gif)} · ${items.count { it.isGif }}",
            ).forEach { (value, label) ->
                FilterChip(
                    selected = gifFilter == value,
                    onClick = { gifFilter = value },
                    label = { Text(label) },
                    leadingIcon = if (gifFilter == value) {
                        { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    } else null,
                )
            }
        }
        val context = LocalContext.current
        val loaders = hiltViewModel<SiteImageLoadersViewModel>().loaders
        val gifBadge = stringResource(R.string.media_history_badge_gif)
        val shortBadge = stringResource(R.string.media_history_badge_short)
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 160.dp),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(visible, key = { it.key }) { entry ->
                val dateText = remember(entry.viewedAt) {
                    DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
                        .format(Date(entry.viewedAt))
                }
                val site = entry.siteType
                HistoryGridCard(
                    title = entry.title.ifBlank { entry.id },
                    coverUrl = entry.coverUrl,
                    onClick = { onOpen(entry) },
                    onDelete = { onDelete(entry) },
                    siteBadge = "${site?.let { siteName(it) } ?: entry.site} · ${if (entry.isGif) gifBadge else shortBadge}",
                    meta = dateText,
                    imageLoader = remember(site) { site?.let { loaders.forSite(it, context) } },
                )
            }
        }
    }
}

@Composable
private fun EmptyHint(text: String) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
