package com.yenaly.han1meviewer.ui.screen.history

import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import com.yenaly.han1meviewer.ui.component.SiteImageLoadersViewModel

import androidx.lifecycle.ViewModel
import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import coil3.compose.AsyncImage
import com.yenaly.han1meviewer.SitesHub.FapFolder.data.local.FapFolderHistoryRepo
import com.yenaly.han1meviewer.SitesHub.HentaiMama.data.local.HentaiMamaHistoryRepo
import com.yenaly.han1meviewer.SitesHub.MissAV.data.repository.MissAvHistoryRepo
import com.yenaly.han1meviewer.SitesHub.OnAir.data.local.OnAirHistoryRepo
import com.yenaly.han1meviewer.SitesHub.Strawberry.data.local.StrawberryHistoryRepo
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.logic.DatabaseRepo
import com.yenaly.han1meviewer.logic.entity.WatchHistoryEntity
import com.yenaly.han1meviewer.ui.activity.MainActivity
import com.yenaly.han1meviewer.ui.navigation.CrossSiteNavigator
import com.yenaly.han1meviewer.ui.navigation.PendingVideoOpen
import com.yenaly.han1meviewer.ui.component.HistoryGridCard
import com.yenaly.han1meviewer.ui.component.rememberHistoryTags
import com.yenaly.han1meviewer.logic.SiteCheckIn
import com.yenaly.han1meviewer.ui.component.GlobalToasts
import com.yenaly.han1meviewer.util.openDownloadedHanimeVideoLocally
import com.yenaly.han1meviewer.util.offline.LocalDownloadedCodes
import com.yenaly.han1meviewer.util.offline.DownloadedVideoCheck
import com.yenaly.han1meviewer.logic.entity.download.FinishedDownloadRef
import androidx.compose.runtime.rememberCoroutineScope
import com.yenaly.han1meviewer.util.offline.LocalWatchEntry
import com.yenaly.han1meviewer.util.offline.LocalWatchStore
import com.yenaly.han1meviewer.ui.component.SiteImageLoaders
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import dagger.Lazy
import com.yenaly.han1meviewer.util.ignoreErrors

data class UnifiedHistoryItem(
    val site: SiteType,
    val code: String,
    val title: String,
    val coverUrl: String,
    val watchDate: Long,
    val positionMs: Long,
    val durationMs: Long,
    val path: String?,
    val subtitle: String?,
    val completed: Boolean,
    val autoPlay: Boolean = false,
) {
    val key: String get() = "${site.name}:$code"

    /** Only videos that were really played belong to the all-sites watch history. */
    val played: Boolean get() = positionMs > 0L || completed

    val progress: Float?
        get() = if (durationMs > 0L) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else null

    fun toRequest(): PendingVideoOpen = PendingVideoOpen(
        site = site,
        videoCode = code,
        path = path,

        resumePosition = if (site == SiteType.HENTAIMAMA && !completed) positionMs else 0L,
        title = title,
        autoPlay = autoPlay,
    )
}

@HiltViewModel
class UnifiedHistoryViewModel @Inject constructor(
    @ApplicationContext private val application: Context,
    private val missAvHistoryRepo: MissAvHistoryRepo,
    private val fapFolderHistoryRepo: FapFolderHistoryRepo,
    private val hentaiMamaHistoryRepo: HentaiMamaHistoryRepo,
    private val onAirHistoryRepo: OnAirHistoryRepo,
    private val strawberryHistoryRepo: StrawberryHistoryRepo,
    private val localWatchStore: Lazy<LocalWatchStore>,
) : ViewModel() {

    init {

    }

    private fun <T> safe(flow: kotlinx.coroutines.flow.Flow<List<T>>) =
        flow.catch { emit(emptyList()) }

    val items: StateFlow<List<UnifiedHistoryItem>?> = combine(
        combine(
        safe(DatabaseRepo.WatchHistory.loadAll().map { it.toList() }),
        safe(missAvHistoryRepo.loadAll()),
        safe(hentaiMamaHistoryRepo.loadAll()),
        safe(onAirHistoryRepo.loadAll()),
        safe(fapFolderHistoryRepo.loadAll()),
    ) { hanime, missav, mama, onair, fap ->
        buildList {
            hanime.forEach { add(it.toItem()) }
            missav.forEach {
                add(
                    UnifiedHistoryItem(
                        site = SiteType.MISSAV,
                        code = it.videoCode,
                        title = it.title,
                        coverUrl = it.coverUrl,
                        watchDate = it.watchDate,
                        positionMs = it.lastPosition,
                        durationMs = it.totalDuration,
                        path = "/en/${it.videoCode}",
                        subtitle = null,
                        completed = it.totalDuration > 0 &&
                                it.lastPosition >= it.totalDuration - 3_000L,
                    )
                )
            }
            mama.forEach {
                add(
                    UnifiedHistoryItem(
                        site = SiteType.HENTAIMAMA,
                        code = it.videoCode,
                        title = it.title,
                        coverUrl = it.coverUrl,
                        watchDate = it.watchDate,
                        positionMs = it.lastPosition,
                        durationMs = it.totalDuration,
                        path = it.lastEpisodeUrl.ifBlank { null },
                        subtitle = it.lastEpisodeTitle.ifBlank { null },
                        completed = it.completed,
                    )
                )
            }
            onair.forEach {
                add(
                    UnifiedHistoryItem(
                        site = SiteType.ONAIR,
                        code = it.videoId,
                        title = it.title,
                        coverUrl = it.coverUrl,
                        watchDate = it.watchDate,
                        positionMs = it.lastPosition,
                        durationMs = it.totalDuration,
                        path = null,
                        subtitle = it.uploaderName,
                        completed = it.completed,
                    )
                )
            }
            fap.forEach {
                add(
                    UnifiedHistoryItem(
                        site = SiteType.FAPFOLDER,
                        code = it.postId.toString(),
                        title = it.title,
                        coverUrl = it.coverUrl,
                        watchDate = it.watchDate,
                        positionMs = it.lastPosition,
                        durationMs = it.totalDuration,

                        path = it.postSlug?.ifBlank { null },
                        subtitle = it.authorName,
                        completed = it.completed,
                        autoPlay = it.isVideo,
                    )
                )
            }
        }
    },
        safe(strawberryHistoryRepo.loadAll()),
    ) { base, strawberry ->
        (base + strawberry.map {
            UnifiedHistoryItem(
                site = SiteType.STRAWBERRY,
                code = it.videoId,
                title = it.title,
                coverUrl = it.coverUrl,
                watchDate = it.watchDate,
                positionMs = it.lastPosition,
                durationMs = it.totalDuration,
                path = null,
                subtitle = it.uploaderName,
                completed = it.completed,
            )
        }).sortedByDescending { it.watchDate }
    }.combine(com.yenaly.han1meviewer.sites.SiteRegistry.observeHistories()) { base, registrySites ->
        (base + registrySites.map { (registrySite, row) ->
            UnifiedHistoryItem(
                site = registrySite,
                code = row.videoCode,
                title = row.title,
                coverUrl = row.coverUrl,
                watchDate = row.watchDate,
                positionMs = row.lastPosition,
                durationMs = row.totalDuration,
                path = null,
                subtitle = null,
                completed = row.totalDuration > 0 &&
                        row.lastPosition >= row.totalDuration - 3_000L,
            )
        }).sortedByDescending { it.watchDate }
    }.combine(localWatchStore.get().entries) { base, local ->
        // Pages that were only opened ("viewed") and albums stay in the per-site / album histories.
        mergeHistory(base, local).filter { it.played }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private fun WatchHistoryEntity.toItem() = UnifiedHistoryItem(
        site = SiteType.HANIME,
        code = videoCode,
        title = title,
        coverUrl = coverUrl,
        watchDate = watchDate,
        positionMs = progress,
        durationMs = 0L,
        path = null,
        subtitle = null,
        completed = watched,
    )

    fun delete(item: UnifiedHistoryItem) {
        localWatchStore.get().forget(SiteCheckIn.dishCode(item.site, item.code))
        viewModelScope.launch {
            ignoreErrors {
                when (item.site) {
                    SiteType.HANIME, SiteType.JAVCHU -> {
                        val entity = DatabaseRepo.WatchHistory.findBy(item.code)
                        if (entity != null) DatabaseRepo.WatchHistory.delete(entity)
                    }

                    SiteType.MISSAV -> missAvHistoryRepo.deleteByVideoCode(item.code)
                    SiteType.HENTAIMAMA -> hentaiMamaHistoryRepo.deleteByVideoCode(item.code)
                    SiteType.ONAIR -> onAirHistoryRepo.deleteByVideoId(item.code)
                    SiteType.STRAWBERRY -> strawberryHistoryRepo.deleteByVideoId(item.code)
                    SiteType.FAPFOLDER -> item.code.toLongOrNull()?.let {
                        fapFolderHistoryRepo.deleteByPostId(it)
                    }
                    SiteType.REDGIFS -> Unit
                    else -> com.yenaly.han1meviewer.sites.SiteRegistry.history(item.site)?.delete(item.code)
                }
            }
        }
    }

    fun clear(site: SiteType?) {
        localWatchStore.get().clear(site)
        viewModelScope.launch {
            ignoreErrors {
                if (site == null || site == SiteType.HANIME) DatabaseRepo.WatchHistory.deleteAll()
                if (site == null || site == SiteType.MISSAV) missAvHistoryRepo.deleteAll()
                if (site == null || site == SiteType.HENTAIMAMA) hentaiMamaHistoryRepo.deleteAll()
                if (site == null || site == SiteType.ONAIR) onAirHistoryRepo.deleteAll()
                if (site == null || site == SiteType.STRAWBERRY) strawberryHistoryRepo.deleteAll()
                if (site == null || site == SiteType.FAPFOLDER) fapFolderHistoryRepo.deleteAll()
                com.yenaly.han1meviewer.sites.SiteRegistry.historySites().forEach { registrySite ->
                    if (site == null || site == registrySite) com.yenaly.han1meviewer.sites.SiteRegistry.history(registrySite)?.deleteAll()
                }
            }
        }
    }
}

private fun mergeHistory(
    base: List<UnifiedHistoryItem>,
    local: Map<String, LocalWatchEntry>,
): List<UnifiedHistoryItem> {
    val byKey = LinkedHashMap<String, UnifiedHistoryItem>()
    for (item in base) {
        val old = byKey[item.key]
        if (old == null || item.watchDate > old.watchDate) byKey[item.key] = item
    }
    for (e in local.values) {
        val key = "${e.site.name}:${e.rawCode}"
        val cur = byKey[key]
        if (cur == null) {
            byKey[key] = UnifiedHistoryItem(
                site = e.site,
                code = e.rawCode,
                title = e.title,
                coverUrl = e.coverUrl,
                watchDate = e.watchedAt,
                positionMs = e.positionMs,
                durationMs = e.durationMs,
                path = null,
                subtitle = null,
                completed = e.completed,
            )
        } else if (e.watchedAt > cur.watchDate) {
            byKey[key] = cur.copy(
                watchDate = e.watchedAt,
                positionMs = e.positionMs,
                durationMs = if (e.durationMs > 0) e.durationMs else cur.durationMs,
                completed = e.completed,
                title = cur.title.ifBlank { e.title },
                coverUrl = cur.coverUrl.ifBlank { e.coverUrl },
            )
        }
    }
    return byKey.values.sortedByDescending { it.watchDate }
}

private fun siteBadge(site: SiteType): String = when (site) {
    SiteType.HANIME, SiteType.JAVCHU -> "Hanime / Javchu"
    else -> CrossSiteNavigator.instance().siteLabel(site)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UnifiedHistoryScreen(
    activity: MainActivity,
    onBack: () -> Unit,
    viewModel: UnifiedHistoryViewModel = hiltViewModel(),
) {
    val items by viewModel.items.collectAsStateWithLifecycle()
    var filter by remember { mutableStateOf<SiteType?>(null) }
    var itemToDelete by remember { mutableStateOf<UnifiedHistoryItem?>(null) }
    var showClearConfirm by remember { mutableStateOf(false) }
    var showSitePicker by remember { mutableStateOf(false) }
    var openChoice by remember { mutableStateOf<Pair<UnifiedHistoryItem, String>?>(null) }
    val downloads by LocalDownloadedCodes.instance().refs.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val appContext = LocalContext.current

    val allItems = items.orEmpty()
    val siteCounts = remember(allItems) {
        allItems.groupingBy { it.site }.eachCount().entries.sortedByDescending { it.value }
    }
    val effectiveFilter = filter?.takeIf { f -> siteCounts.any { it.key == f } }
    val visible = remember(items, effectiveFilter) {
        items?.filter { effectiveFilter == null || it.site == effectiveFilter }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.site_watch_history_all_sites)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
                actions = {
                    IconButton(onClick = {
                        com.yenaly.han1meviewer.ui.navigation.NavigationManager.getNavigator()
                            ?.navigateSafely(com.yenaly.han1meviewer.ui.navigation.settings.MediaHistoryRoute)
                    }) {
                        Icon(
                            Icons.Default.PhotoLibrary,
                            contentDescription = stringResource(R.string.media_history_title),
                        )
                    }
                    IconButton(
                        onClick = { showClearConfirm = true },
                        enabled = !visible.isNullOrEmpty(),
                    ) {
                        Icon(Icons.Default.DeleteSweep, contentDescription = stringResource(R.string.site_clear_history))
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            if (allItems.isNotEmpty()) {
                SiteFilterBar(
                    selected = effectiveFilter,
                    count = visible?.size ?: 0,
                    onClick = { showSitePicker = true },
                    onReset = { filter = null },
                )
            }

            when {
                visible == null -> LinearProgressIndicator(modifier = Modifier.fillMaxWidth())

                visible.isEmpty() -> Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            stringResource(R.string.site_nothing_watched_yet),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            stringResource(R.string.hist_all_sites_only_played),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 8.dp),
                        )
                    }
                }

                else -> LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 160.dp),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(visible, key = { it.key }) { item ->
                        val downloaded = downloads[SiteCheckIn.dishCode(item.site, item.code)]
                        UnifiedHistoryCard(
                            item = item,
                            downloaded = downloaded,
                            onClick = {
                                if (downloaded == null) {
                                    activity.requestCrossSiteOpen(item.toRequest())
                                } else {

                                    scope.launch {
                                        if (DownloadedVideoCheck.instance().exists(appContext, downloaded.videoUri)) {
                                            openChoice = item to downloaded.videoUri
                                        } else {
                                            activity.requestCrossSiteOpen(item.toRequest())
                                        }
                                    }
                                }
                            },
                            onDelete = { itemToDelete = item },
                        )
                    }
                }
            }
        }
    }

    if (showSitePicker) {
        SitePickerSheet(
            siteCounts = siteCounts.map { it.key to it.value },
            total = allItems.size,
            selected = effectiveFilter,
            onSelect = { filter = it },
            onDismiss = { showSitePicker = false },
        )
    }

    openChoice?.let { (item, videoUri) ->
        AlertDialog(
            onDismissRequest = { openChoice = null },
            title = { Text(stringResource(R.string.history_downloaded_title)) },
            text = {
                Text(
                    stringResource(
                        R.string.history_downloaded_message,
                        item.title.ifBlank { item.code },
                    )
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    openChoice = null
                    appContext.openDownloadedHanimeVideoLocally(videoUri) {
                        GlobalToasts.show(
                            appContext.getString(R.string.offl_not_found),
                            level = GlobalToasts.ToastLevel.WARNING,
                        )
                    }
                }) { Text(stringResource(R.string.history_open_downloaded)) }
            },
            dismissButton = {
                TextButton(onClick = {
                    openChoice = null
                    activity.requestCrossSiteOpen(item.toRequest())
                }) { Text(stringResource(R.string.history_open_video_page)) }
            },
        )
    }

    itemToDelete?.let { item ->
        AlertDialog(
            onDismissRequest = { itemToDelete = null },
            title = { Text(stringResource(R.string.site_remove_from_history)) },
            text = { Text(item.title.ifBlank { item.code }) },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.delete(item)
                    itemToDelete = null
                }) { Text(stringResource(R.string.remove)) }
            },
            dismissButton = { TextButton(onClick = { itemToDelete = null }) { Text(stringResource(R.string.cancel)) } },
        )
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text(stringResource(R.string.site_clear_history_2)) },
            text = {
                Text(
                    if (effectiveFilter == null) stringResource(R.string.site_this_removes_the_watch_history_of)
                    else stringResource(R.string.site_this_removes_the_watch_history_of_2, siteBadge(effectiveFilter))
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.clear(effectiveFilter)
                    showClearConfirm = false
                }) { Text(stringResource(R.string.site_clear)) }
            },
            dismissButton = { TextButton(onClick = { showClearConfirm = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

/** One compact row that shows the active site filter and opens the site picker. */
@Composable
private fun SiteFilterBar(
    selected: SiteType?,
    count: Int,
    onClick: () -> Unit,
    onReset: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp),
    ) {
        Row(
            modifier = Modifier
                .heightIn(min = 52.dp)
                .padding(start = 16.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Default.FilterList, contentDescription = null)
            Text(
                text = selected?.let { siteBadge(it) } ?: stringResource(R.string.site_all),
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp),
            )
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
            if (selected != null) {
                IconButton(onClick = onReset) {
                    Icon(Icons.Default.Close, contentDescription = stringResource(R.string.site_all))
                }
            } else {
                Icon(
                    Icons.Default.ArrowDropDown,
                    contentDescription = null,
                    modifier = Modifier.padding(horizontal = 12.dp),
                )
            }
        }
    }
}

/** Searchable list of every site that has history, most watched first. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SitePickerSheet(
    siteCounts: List<Pair<SiteType, Int>>,
    total: Int,
    selected: SiteType?,
    onSelect: (SiteType?) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    val needle = query.trim()
    val matches = siteCounts.filter { (site, _) -> siteBadge(site).contains(needle, ignoreCase = true) }

    fun choose(site: SiteType?) {
        onSelect(site)
        scope.launch { sheetState.hide() }.invokeOnCompletion {
            if (!sheetState.isVisible) onDismiss()
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(modifier = Modifier.fillMaxHeight(0.85f)) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(stringResource(R.string.search)) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = if (query.isNotEmpty()) {
                    {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Default.Close, contentDescription = stringResource(R.string.close))
                        }
                    }
                } else null,
                singleLine = true,
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            )
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
            ) {
                if (needle.isEmpty()) {
                    item(key = "all") {
                        SitePickerRow(
                            label = stringResource(R.string.site_all),
                            count = total,
                            selected = selected == null,
                            onClick = { choose(null) },
                        )
                    }
                }
                items(matches, key = { it.first.name }) { (site, count) ->
                    SitePickerRow(
                        label = siteBadge(site),
                        count = count,
                        selected = selected == site,
                        onClick = { choose(site) },
                    )
                }
                if (matches.isEmpty()) {
                    item(key = "empty") {
                        Text(
                            text = stringResource(R.string.search_no_results),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SitePickerRow(
    label: String,
    count: Int,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(if (selected) colors.secondaryContainer else Color.Transparent)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .heightIn(min = 56.dp)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(if (selected) colors.primary else colors.surfaceContainerHighest),
            contentAlignment = Alignment.Center,
        ) {
            if (selected) {
                Icon(Icons.Default.Check, contentDescription = null, tint = colors.onPrimary)
            } else {
                Text(text = label.take(1).uppercase(), style = MaterialTheme.typography.titleSmall)
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 12.dp),
        )
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.labelLarge,
            color = colors.onSurfaceVariant,
        )
    }
}

@Composable
private fun UnifiedHistoryCard(
    item: UnifiedHistoryItem,
    downloaded: FinishedDownloadRef?,
    onClick: () -> Unit,
    onDelete: () -> Unit,
) {
    val context = LocalContext.current
    val dateText = remember(item.watchDate) {
        DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
            .format(Date(item.watchDate))
    }

    val imageLoaders = hiltViewModel<SiteImageLoadersViewModel>().loaders
    val loader = remember(item.site) { imageLoaders.forSite(item.site, context) }
    HistoryGridCard(
        title = item.title.ifBlank { item.code },
        coverUrl = item.coverUrl.ifBlank { "" },
        onClick = onClick,
        onDelete = onDelete,
        siteBadge = siteBadge(item.site),
        subtitle = item.subtitle,
        meta = dateText,
        progress = item.progress?.let { if (item.completed) 1f else it },
        tags = rememberHistoryTags(
            site = item.site,
            rawCode = item.code,
            positionMs = item.positionMs,
            durationMs = item.durationMs,
            completed = item.completed,
            watchDate = item.watchDate,
        ),
        imageLoader = loader,
        localCover = downloaded?.coverUri,
        localVideoUri = downloaded?.videoUri,
    )
}
