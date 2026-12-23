package com.yenaly.han1meviewer.ui.screen.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Cached
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.extensions.ExtensionTranslation
import com.yenaly.han1meviewer.ui.component.SiteCategory
import com.yenaly.han1meviewer.ui.component.SiteCategoryBadge
import com.yenaly.han1meviewer.ui.component.siteCategory
import com.yenaly.han1meviewer.logic.entity.download.HanimeDownloadEntity
import com.yenaly.han1meviewer.ui.component.GlobalToasts
import com.yenaly.han1meviewer.ui.navigation.CrossSiteNavigator
import com.yenaly.han1meviewer.util.formatFileSizeV2
import com.yenaly.han1meviewer.util.storage.StorageManager
import com.yenaly.han1meviewer.util.storage.StorageReport
import com.yenaly.han1meviewer.util.storage.StorageEntry
import com.yenaly.han1meviewer.util.translation.AppTranslation
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

private const val EXTENSIONS_GROUP = "EXTENSIONS"

private val storageScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

private class PendingAction(
    val title: String,
    val message: String,
    val paused: List<HanimeDownloadEntity> = emptyList(),
    val run: suspend (includePaused: Boolean) -> Unit,
)

@Composable
fun StorageScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var report by remember { mutableStateOf<StorageReport?>(null) }
    var revision by remember { mutableIntStateOf(0) }
    var busy by remember { mutableStateOf(false) }
    var pending by remember { mutableStateOf<PendingAction?>(null) }
    var expanded by rememberSaveable { mutableStateOf<String?>(null) }
    var openGroups by rememberSaveable { mutableStateOf(listOf<String>()) }

    LaunchedEffect(revision) {
        busy = true
        try {
            report = StorageManager.instance().scan(context)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            GlobalToasts.show(
                context.getString(R.string.storage_failed, e.message.orEmpty()),
                level = GlobalToasts.ToastLevel.ERROR,
            )
        }
        busy = false
    }

    fun execute(action: PendingAction, includePaused: Boolean) {
        busy = true
        storageScope.launch {
            runCatching { action.run(includePaused) }
                .onSuccess {
                    GlobalToasts.show(
                        context.getString(R.string.storage_done),
                        level = GlobalToasts.ToastLevel.SUCCESS,
                    )
                }
                .onFailure {
                    GlobalToasts.show(
                        context.getString(R.string.storage_failed, it.message.orEmpty()),
                        level = GlobalToasts.ToastLevel.ERROR,
                    )
                }
            scope.launch { revision++ }
        }
    }

    val watchedTitle = stringResource(R.string.storage_delete_watched_title)
    val failedTitle = stringResource(R.string.storage_clean_failed)
    val allCacheTitle = stringResource(R.string.storage_clear_all_cache)
    val appCacheTitle = stringResource(R.string.storage_app_cache)
    val clearCacheTitle = stringResource(R.string.storage_clear_cache)
    val deleteAllTitle = stringResource(R.string.storage_delete_all_site)
    val translationsTitle = stringResource(R.string.storage_clear_translations_title)
    val extensionsTitle = stringResource(R.string.storage_extensions)

    fun confirmWatched(list: List<HanimeDownloadEntity>) {
        pending = PendingAction(
            watchedTitle,
            context.getString(
                R.string.storage_confirm_watched,
                list.size,
                list.sumOf { it.length }.formatFileSizeV2(),
            ),
        ) { StorageManager.instance().deleteWatched(context, list) }
    }

    fun confirmClean(
        failed: List<HanimeDownloadEntity>,
        paused: List<HanimeDownloadEntity>,
        site: SiteType?,
        extension: String? = null,
    ) {
        pending = PendingAction(
            failedTitle,
            context.getString(R.string.storage_confirm_failed, failed.size),
            paused,
        ) { includePaused ->
            StorageManager.instance().cleanIncomplete(
                context, if (includePaused) failed + paused else failed, site, extension,
            )
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "busy") {
            Box(Modifier.fillMaxWidth().height(4.dp)) {
                if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            }
        }
        val data = report
        if (data == null) {
            item(key = "calculating") {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 64.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    CircularProgressIndicator()
                    Text(
                        stringResource(R.string.storage_calculating),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            return@LazyColumn
        }

        item(key = "summary") { OverviewCard(data) }

        item(key = "cleanup_title") {
            SectionLabel(stringResource(R.string.storage_section_cleanup))
        }
        item(key = "cleanup") {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                ),
            ) {
                Column {
                    ActionRow(
                        icon = Icons.Outlined.TaskAlt,
                        title = watchedTitle,
                        summary = stringResource(R.string.storage_downloads_count, data.watched.size) +
                                " · " + data.watched.sumOf { it.length }.formatFileSizeV2(),
                        enabled = !busy && data.watched.isNotEmpty(),
                        onClick = { confirmWatched(data.watched) },
                    )
                    RowDivider()
                    ActionRow(
                        icon = Icons.Outlined.CleaningServices,
                        title = failedTitle,
                        summary = stringResource(
                            R.string.storage_downloads_count, data.failed.size + data.paused.size,
                        ),
                        enabled = !busy,
                        onClick = { confirmClean(data.failed, data.paused, null) },
                    )
                    RowDivider()
                    ActionRow(
                        icon = Icons.Outlined.DeleteSweep,
                        title = allCacheTitle,
                        summary = data.cacheBytes.formatFileSizeV2(),
                        enabled = !busy && data.cacheBytes > 0,
                        destructive = true,
                        onClick = {
                            pending = PendingAction(
                                allCacheTitle,
                                context.getString(R.string.storage_confirm_cache, allCacheTitle),
                            ) { StorageManager.instance().clearAllCache(context) }
                        },
                    )
                    RowDivider()
                    ActionRow(
                        icon = Icons.Outlined.Cached,
                        title = appCacheTitle,
                        summary = data.appCacheBytes.formatFileSizeV2(),
                        enabled = !busy && data.appCacheBytes > 0,
                        destructive = true,
                        onClick = {
                            pending = PendingAction(
                                clearCacheTitle,
                                context.getString(R.string.storage_confirm_cache, appCacheTitle),
                            ) { StorageManager.instance().clearAppCache(context) }
                        },
                    )
                }
            }
        }

        item(key = "per_site") {
            SectionLabel(
                stringResource(
                    if (data.sites.isEmpty() && data.extensions.isEmpty()) R.string.storage_empty
                    else R.string.storage_per_site
                ),
            )
        }
        val largest = maxOf(
            data.sites.maxOfOrNull { it.totalBytes } ?: 0L,
            data.extensions.maxOfOrNull { it.totalBytes } ?: 0L,
        )

        fun toggleGroup(key: String) {
            openGroups = if (key in openGroups) openGroups - key else openGroups + key
        }

        val categories = data.sites.groupBy { it.site.siteCategory() }
        SiteCategory.entries.forEach { category ->
            val entries = categories[category] ?: return@forEach
            val key = category.name
            item(key = "group_$key") {
                GroupHeader(
                    title = stringResource(category.titleRes),
                    summary = stringResource(
                        R.string.storage_downloads_count, entries.sumOf { it.downloadCount },
                    ),
                    bytes = entries.sumOf { it.totalBytes },
                    expanded = key in openGroups,
                    onToggle = { toggleGroup(key) },
                    badge = { SiteCategoryBadge(category, size = 40.dp) },
                )
            }
            if (key !in openGroups) return@forEach
            items(entries, key = { it.site.name }) { entry ->
                val label = CrossSiteNavigator.instance().siteLabel(entry.site)
                StorageEntryCard(
                    label = label,
                    entry = entry,
                    largest = largest,
                    expanded = expanded == entry.site.name,
                    enabled = !busy,
                    translations = entry.translations,
                    onToggle = {
                        expanded = if (expanded == entry.site.name) null else entry.site.name
                    },
                    onClearCache = {
                        pending = PendingAction(
                            clearCacheTitle,
                            context.getString(R.string.storage_confirm_cache, label),
                        ) { StorageManager.instance().clearSiteCache(context, entry.site) }
                    },
                    onDeleteWatched = { confirmWatched(entry.watched) },
                    onClean = { confirmClean(entry.failed, entry.paused, entry.site) },
                    onDeleteAll = {
                        pending = PendingAction(
                            deleteAllTitle,
                            context.getString(R.string.storage_confirm_site_all, label),
                        ) { StorageManager.instance().deleteAllForSite(context, entry.site) }
                    },
                    onClearTranslations = {
                        pending = PendingAction(
                            translationsTitle,
                            context.getString(R.string.storage_confirm_translations, label),
                        ) { AppTranslation.instance().clear(entry.site) }
                    },
                )
            }
        }

        if (data.extensions.isNotEmpty() || data.extensionTranslationBytes > 0) {
            item(key = "group_extensions") {
                GroupHeader(
                    title = extensionsTitle,
                    summary = stringResource(
                        R.string.storage_downloads_count,
                        data.extensions.sumOf { it.downloadCount },
                    ),
                    bytes = data.extensions.sumOf { it.totalBytes } + data.extensionTranslationBytes,
                    expanded = EXTENSIONS_GROUP in openGroups,
                    onToggle = { toggleGroup(EXTENSIONS_GROUP) },
                    badge = {
                        Icon(
                            Icons.Outlined.Extension,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(40.dp).padding(6.dp),
                        )
                    },
                )
            }
        }
        if (EXTENSIONS_GROUP in openGroups) {
            items(data.extensions, key = { "extension_" + it.name }) { entry ->
                val id = "extension_" + entry.name
                StorageEntryCard(
                    label = entry.name,
                    entry = entry,
                    largest = largest,
                    expanded = expanded == id,
                    enabled = !busy,
                    note = stringResource(
                        R.string.storage_extension_data, entry.dataBytes.formatFileSizeV2(),
                    ),
                    onToggle = { expanded = if (expanded == id) null else id },
                    onClearCache = {
                        pending = PendingAction(
                            clearCacheTitle,
                            context.getString(R.string.storage_confirm_cache, entry.name),
                        ) { StorageManager.instance().clearExtensionCache(context, entry.keys) }
                    },
                    onDeleteWatched = { confirmWatched(entry.watched) },
                    onClean = { confirmClean(entry.failed, entry.paused, null, entry.name) },
                    onDeleteAll = {
                        pending = PendingAction(
                            deleteAllTitle,
                            context.getString(R.string.storage_confirm_site_all, entry.name),
                        ) { StorageManager.instance().deleteAllForExtension(context, entry.name) }
                    },
                )
            }
            if (data.extensionTranslationBytes > 0) {
                item(key = "extension_translations") {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        ),
                    ) {
                        ActionRow(
                            icon = Icons.Outlined.Translate,
                            title = translationsTitle,
                            summary = data.extensionTranslationBytes.formatFileSizeV2(),
                            enabled = !busy,
                            onClick = {
                                pending = PendingAction(
                                    translationsTitle,
                                    context.getString(
                                        R.string.storage_confirm_translations, extensionsTitle,
                                    ),
                                ) {
                                    ExtensionTranslation.init(context)
                                    ExtensionTranslation.delete(null)
                                }
                            },
                        )
                    }
                }
            }
        }
    }

    pending?.let { action ->
        var includePaused by remember(action) { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { pending = null },
            title = { Text(action.title) },
            text = {
                Column {
                    Text(action.message)
                    if (action.paused.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { includePaused = !includePaused },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(checked = includePaused, onCheckedChange = { includePaused = it })
                            Text(stringResource(R.string.storage_include_paused, action.paused.size))
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    pending = null
                    execute(action, includePaused)
                }) { Text(stringResource(R.string.confirm), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { pending = null }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 8.dp, top = 8.dp),
    )
}

@Composable
private fun RowDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(start = 72.dp, end = 16.dp),
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
    )
}

@Composable
private fun LegendItem(color: Color, label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(8.dp).clip(CircleShape).background(color))
            Spacer(Modifier.width(6.dp))
            Text(
                label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
        Text(
            value,
            style = MaterialTheme.typography.titleSmall,
            maxLines = 1,
            modifier = Modifier.padding(top = 2.dp),
        )
    }
}

@Composable
private fun UsageBar(
    downloads: Long,
    cache: Long,
    scale: Long,
    modifier: Modifier = Modifier,
    height: Dp = 12.dp,
) {
    val total = scale.coerceAtLeast(1L).toFloat()
    val d = (downloads / total).coerceIn(0f, 1f)
    val c = (cache / total).coerceIn(0f, 1f - d)
    val rest = (1f - d - c).coerceAtLeast(0f)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(height / 2))
            .background(MaterialTheme.colorScheme.surfaceVariant),
    ) {
        if (d > 0f) Box(Modifier.weight(d).fillMaxSize().background(MaterialTheme.colorScheme.primary))
        if (c > 0f) Box(Modifier.weight(c).fillMaxSize().background(MaterialTheme.colorScheme.tertiary))
        if (rest > 0f) Spacer(Modifier.weight(rest))
    }
}

@Composable
private fun OverviewCard(data: StorageReport) {
    val used = data.downloadBytes + data.cacheBytes + data.extensionDataBytes
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
        ),
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Column {
                Text(
                    stringResource(R.string.storage_total_used),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    used.formatFileSizeV2(),
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            UsageBar(data.downloadBytes, data.cacheBytes, used)
            Row(Modifier.fillMaxWidth()) {
                LegendItem(
                    MaterialTheme.colorScheme.primary,
                    stringResource(R.string.storage_label_downloads),
                    data.downloadBytes.formatFileSizeV2(),
                    Modifier.weight(1f),
                )
                LegendItem(
                    MaterialTheme.colorScheme.tertiary,
                    stringResource(R.string.storage_label_cache),
                    data.cacheBytes.formatFileSizeV2(),
                    Modifier.weight(1f),
                )
                LegendItem(
                    MaterialTheme.colorScheme.outline,
                    stringResource(R.string.storage_label_free),
                    data.freeBytes.formatFileSizeV2(),
                    Modifier.weight(1f),
                )
            }
            if (data.extensionDataBytes > 0) {
                Text(
                    stringResource(
                        R.string.storage_extension_data, data.extensionDataBytes.formatFileSizeV2(),
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (data.otherDownloadBytes > 0) {
                Text(
                    stringResource(R.string.storage_other, data.otherDownloadBytes.formatFileSizeV2()),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun ActionRow(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    summary: String? = null,
    enabled: Boolean = true,
    destructive: Boolean = false,
) {
    val alpha = if (enabled) 1f else 0.38f
    val tint = if (destructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(
                    (if (destructive) MaterialTheme.colorScheme.errorContainer
                    else MaterialTheme.colorScheme.secondaryContainer).copy(alpha = alpha),
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = tint.copy(alpha = alpha), modifier = Modifier.size(22.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = alpha),
            )
            if (summary != null) {
                Text(
                    summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = alpha),
                )
            }
        }
    }
}

@Composable
private fun GroupHeader(
    title: String,
    summary: String,
    bytes: Long,
    expanded: Boolean,
    onToggle: () -> Unit,
    badge: @Composable () -> Unit,
) {
    val chevron by animateFloatAsState(if (expanded) 180f else 0f, label = "groupChevron")
    Card(
        onClick = onToggle,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            badge()
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(
                    summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                bytes.formatFileSizeV2(),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
            )
            Icon(
                Icons.Outlined.ExpandMore,
                contentDescription = null,
                modifier = Modifier.rotate(chevron),
            )
        }
    }
}

@Composable
private fun StorageEntryCard(
    label: String,
    entry: StorageEntry,
    largest: Long,
    expanded: Boolean,
    enabled: Boolean,
    onToggle: () -> Unit,
    onClearCache: () -> Unit,
    onDeleteWatched: () -> Unit,
    onClean: () -> Unit,
    onDeleteAll: () -> Unit,
    translations: Int = 0,
    note: String? = null,
    onClearTranslations: () -> Unit = {},
) {
    val chevron by animateFloatAsState(if (expanded) 180f else 0f, label = "chevron")
    Card(
        onClick = onToggle,
        modifier = Modifier.fillMaxWidth().animateContentSize(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
    ) {
        Column {
            Row(
                modifier = Modifier.padding(start = 16.dp, end = 12.dp, top = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        label.firstOrNull()?.uppercase().orEmpty(),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        label,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        stringResource(R.string.storage_downloads_count, entry.downloadCount),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    entry.totalBytes.formatFileSizeV2(),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
                Icon(
                    Icons.Outlined.ExpandMore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.rotate(chevron),
                )
            }
            Column(
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                UsageBar(entry.downloadBytes, entry.cacheBytes, largest, height = 6.dp)
                Row(Modifier.fillMaxWidth()) {
                    Text(
                        stringResource(R.string.storage_downloads_size, entry.downloadBytes.formatFileSizeV2()),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        stringResource(R.string.storage_cache_size, entry.cacheBytes.formatFileSizeV2()),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (note != null) {
                    Text(
                        note,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            AnimatedVisibility(expanded) {
                Column {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    ActionRow(
                        icon = Icons.Outlined.Cached,
                        title = stringResource(R.string.storage_clear_cache),
                        summary = entry.cacheBytes.formatFileSizeV2(),
                        enabled = enabled && entry.cacheBytes > 0,
                        onClick = onClearCache,
                    )
                    ActionRow(
                        icon = Icons.Outlined.TaskAlt,
                        title = stringResource(R.string.storage_delete_watched_title),
                        summary = stringResource(R.string.storage_downloads_count, entry.watched.size),
                        enabled = enabled && entry.watched.isNotEmpty(),
                        onClick = onDeleteWatched,
                    )
                    ActionRow(
                        icon = Icons.Outlined.CleaningServices,
                        title = stringResource(R.string.storage_clean_failed),
                        summary = stringResource(
                            R.string.storage_downloads_count, entry.failed.size + entry.paused.size,
                        ),
                        enabled = enabled,
                        onClick = onClean,
                    )
                    if (translations > 0) {
                        ActionRow(
                            icon = Icons.Outlined.Translate,
                            title = stringResource(R.string.storage_clear_translations_title),
                            summary = translations.toString(),
                            enabled = enabled,
                            onClick = onClearTranslations,
                        )
                    }
                    ActionRow(
                        icon = Icons.Outlined.DeleteForever,
                        title = stringResource(R.string.storage_delete_all_site),
                        enabled = enabled && (entry.downloadBytes > 0 || entry.downloadCount > 0),
                        destructive = true,
                        onClick = onDeleteAll,
                    )
                }
            }
        }
    }
}
