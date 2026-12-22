@file:Suppress("DEPRECATION")

package com.yenaly.han1meviewer.ui.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import kotlinx.coroutines.launch
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.PagerState
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.key
import androidx.compose.ui.platform.LocalConfiguration
import com.yenaly.han1meviewer.Preferences
import com.yenaly.han1meviewer.SiteSwitchLayout
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.ui.theme.SpacingLarge
import com.yenaly.han1meviewer.ui.theme.SpacingNormal
import com.yenaly.han1meviewer.util.applicationContext

data class SiteSwitchOption(
    val name: String,
    val description: String,
    val siteType: SiteType,
    @DrawableRes val logoRes: Int?,

    val accentColor: Color,
) {
    val category: SiteCategory get() = siteType.siteCategory()
}

val DefaultSiteSwitchOptions: List<SiteSwitchOption>
    get() = BuiltInSiteSwitchOptions + com.yenaly.han1meviewer.sites.SiteRegistry.switchOptions()

private val BuiltInSiteSwitchOptions: List<SiteSwitchOption> = listOf(
    SiteSwitchOption(
        name = "Hanime",
        description = applicationContext.getString(R.string.site_main_site_with_h_anime),
        siteType = SiteType.HANIME,
        logoRes = R.drawable.s_switch_han1me,
        accentColor = Color(0xFFE53935),
    ),
    SiteSwitchOption(
        name = "Javchu",
        description = applicationContext.getString(R.string.site_jav_library_fixed_url),
        siteType = SiteType.JAVCHU,
        logoRes = R.drawable.s_switch_javchu,
        accentColor = Color(0xFFFB8C00),
    ),
)

private const val SitesPerPage = 6
private val TileHeight = 112.dp
private val TileGap = 10.dp

private typealias CategoryFilter = SiteCategory?

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SiteSwitchDialog(
    currentSite: SiteType,
    onDismiss: () -> Unit,
    onSiteSelected: (SiteType) -> Unit,
    modifier: Modifier = Modifier,
    options: List<SiteSwitchOption> = DefaultSiteSwitchOptions,
    onExtensionsClick: () -> Unit = {},
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var disabled by remember { mutableStateOf(Preferences.disabledSites) }
    var pinned by remember { mutableStateOf(Preferences.pinnedSites) }
    var layout by remember { mutableStateOf(Preferences.siteSwitchLayout) }
    var menuFor by remember { mutableStateOf<SiteSwitchOption?>(null) }
    var pinTick by remember { mutableStateOf(0) }
    var showHidden by remember { mutableStateOf(false) }
    val currentSiteMessage = stringResource(R.string.site_visibility_current_site)

    val visible = options.filter { it.siteType == currentSite || it.siteType !in disabled }
    val groups = groupSitesByCategory(visible)
    val categoryOrdered = groups.flatMap { it.options }
    val ordered = pinned.mapNotNull { p -> categoryOrdered.firstOrNull { it.siteType == p } } +
            categoryOrdered.filter { it.siteType !in pinned }
    val currentOption = options.firstOrNull { it.siteType == currentSite }
    val hiddenOptions = options.filter { it.siteType in disabled && it.siteType != currentSite }

    val select: (SiteSwitchOption) -> Unit = { option ->
        if (option.siteType != currentSite) onSiteSelected(option.siteType)
        onDismiss()
    }

    ModalBottomSheet(
        modifier = modifier,
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = SpacingLarge),
            verticalArrangement = Arrangement.spacedBy(SpacingNormal),
        ) {
            SwitcherHeader(
                count = ordered.size,
                onCountClick = { showHidden = true },
                layout = layout,
                onToggleLayout = {
                    val next = if (layout == SiteSwitchLayout.GRID) SiteSwitchLayout.LIST else SiteSwitchLayout.GRID
                    Preferences.siteSwitchLayout = next
                    layout = next
                },
                modifier = Modifier.padding(horizontal = SpacingLarge),
            )
            if (currentOption != null) {
                CurrentSiteStrip(currentOption, Modifier.padding(horizontal = SpacingLarge))
            }
            when (layout) {
                SiteSwitchLayout.GRID -> GridSwitcher(
                    ordered = ordered,
                    groups = groups,
                    currentSite = currentSite,
                    pinned = pinned,
                    pinTick = pinTick,
                    onSelect = select,
                    onLongClick = { menuFor = it },
                )

                SiteSwitchLayout.LIST -> ListSwitcher(
                    groups = groups,
                    pinnedOptions = pinned.mapNotNull { p -> visible.firstOrNull { it.siteType == p } },
                    currentSite = currentSite,
                    pinned = pinned,
                    onSelect = select,
                    onLongClick = { menuFor = it },
                )
            }
            OutlinedButton(
                onClick = onExtensionsClick,
                modifier = Modifier.fillMaxWidth().padding(horizontal = SpacingLarge),
            ) {
                Text(stringResource(R.string.ext_title))
            }
        }
    }

    menuFor?.let { option ->
        val isPinned = option.siteType in pinned
        AlertDialog(
            onDismissRequest = { menuFor = null },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SiteOptionLogo(option, boxSize = 36.dp, logoSize = 28.dp)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(option.name)
                        SiteCategoryTag(option.category)
                    }
                }
            },
            text = {
                Column {
                    SiteMenuRow(
                        icon = Icons.Filled.PushPin,
                        label = stringResource(
                            if (isPinned) R.string.site_switch_unpin else R.string.site_switch_pin
                        ),
                        onClick = {
                            if (isPinned) Preferences.unpinSite(option.siteType)
                            else Preferences.pinSite(option.siteType)
                            pinned = Preferences.pinnedSites
                            menuFor = null
                            pinTick++
                        },
                    )
                    SiteMenuRow(
                        icon = Icons.Filled.VisibilityOff,
                        label = stringResource(R.string.site_switch_hide),
                        onClick = {
                            menuFor = null
                            if (Preferences.setSiteEnabled(option.siteType, false)) {
                                disabled = Preferences.disabledSites
                                pinned = Preferences.pinnedSites
                            } else {
                                GlobalToasts.show(
                                    currentSiteMessage,
                                    level = GlobalToasts.ToastLevel.WARNING,
                                )
                            }
                        },
                    )
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { menuFor = null }) { Text(stringResource(R.string.cancel)) } },
        )
    }
    if (showHidden) {
        HiddenSitesDialog(
            hidden = hiddenOptions,
            onEnable = { option ->
                Preferences.setSiteEnabled(option.siteType, true)
                disabled = Preferences.disabledSites
                pinTick++
            },
            onDismiss = { showHidden = false },
        )
    }
}

/**
 * Sites turned off for the switcher, grouped by category. Showing one puts it back in the
 * switcher and removes it from this list, so only still-hidden sites are ever listed.
 */
@Composable
private fun HiddenSitesDialog(
    hidden: List<SiteSwitchOption>,
    onEnable: (SiteSwitchOption) -> Unit,
    onDismiss: () -> Unit,
) {
    val groups = groupSitesByCategory(hidden)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(stringResource(R.string.site_visibility_hidden))
                Text(
                    text = "${hidden.size}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        text = {
            if (groups.isEmpty()) {
                Text(
                    text = stringResource(R.string.site_switch_hidden_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                LazyColumn(
                    modifier = Modifier.heightIn(max = 420.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    groups.forEach { group ->
                        item(key = "header-${group.category.name}") {
                            Row(
                                modifier = Modifier.padding(top = 8.dp, bottom = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                SiteCategoryTag(group.category)
                                Text(
                                    text = "${group.options.size}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        items(group.options, key = { it.siteType.name }) { option ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onEnable(option) }
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                SiteOptionLogo(option, boxSize = 36.dp, logoSize = 28.dp)
                                Text(
                                    text = option.name,
                                    style = MaterialTheme.typography.bodyLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                TextButton(onClick = { onEnable(option) }) {
                                    Text(stringResource(R.string.site_switch_show))
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.close)) }
        },
    )
}

@Composable
private fun SwitcherHeader(
    count: Int,
    onCountClick: () -> Unit,
    layout: SiteSwitchLayout,
    onToggleLayout: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(width = 4.dp, height = 22.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(
                            MaterialTheme.colorScheme.primary,
                            MaterialTheme.colorScheme.tertiary,
                        )
                    )
                ),
        )
        Spacer(Modifier.width(SpacingNormal))
        Column(Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.site_switch_site),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = stringResource(R.string.site_switch_hold_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Surface(
            onClick = onCountClick,
            shape = RoundedCornerShape(999.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHighest,
        ) {
            Text(
                text = "$count",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
            )
        }
        IconButton(onClick = onToggleLayout) {
            Icon(
                imageVector = if (layout == SiteSwitchLayout.GRID) Icons.AutoMirrored.Filled.ViewList
                else Icons.Filled.GridView,
                contentDescription = stringResource(R.string.site_switch_toggle_layout),
            )
        }
    }
}

@Composable
private fun CurrentSiteStrip(option: SiteSwitchOption, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = option.category.color.copy(alpha = 0.10f),
        border = BorderStroke(1.dp, option.category.color.copy(alpha = 0.35f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            SiteOptionLogo(option, boxSize = 34.dp, logoSize = 26.dp)
            Column(Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.site_current_site),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = option.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            SiteCategoryBadge(option.category, size = 22.dp)
            Text(
                text = stringResource(option.category.titleRes),
                style = MaterialTheme.typography.labelMedium,
                color = option.category.color,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun CategoryChipRow(
    groups: List<SiteCategoryGroup>,
    totalCount: Int,
    selected: CategoryFilter,
    onSelect: (CategoryFilter) -> Unit,
) {
    val rowState = rememberLazyListState()
    LaunchedEffect(selected) {
        val idx = if (selected == null) 0 else groups.indexOfFirst { it.category == selected } + 1
        if (idx >= 0) rowState.animateScrollToItem(idx.coerceAtLeast(0))
    }
    LazyRow(
        state = rowState,
        modifier = Modifier.fillMaxWidth(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = SpacingLarge),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            SiteCategoryChip(
                category = null,
                label = stringResource(R.string.site_switch_all),
                count = totalCount,
                selected = selected == null,
                onClick = { onSelect(null) },
            )
        }
        items(groups, key = { it.category.name }) { group ->
            SiteCategoryChip(
                category = group.category,
                label = stringResource(group.category.titleRes),
                count = group.options.size,
                selected = selected == group.category,
                onClick = { onSelect(group.category) },
            )
        }
    }
}

@Composable
private fun GridSwitcher(
    ordered: List<SiteSwitchOption>,
    groups: List<SiteCategoryGroup>,
    currentSite: SiteType,
    pinned: List<SiteType>,
    pinTick: Int,
    onSelect: (SiteSwitchOption) -> Unit,
    onLongClick: (SiteSwitchOption) -> Unit,
) {
    var selectedFilter by remember { mutableStateOf<CategoryFilter>(null) }
    val filter = selectedFilter?.takeIf { f -> groups.any { it.category == f } }

    CategoryChipRow(
        groups = groups,
        totalCount = ordered.size,
        selected = filter,
        onSelect = { selectedFilter = it },
    )

    val shown = if (filter == null) ordered else ordered.filter { it.category == filter }
    val pages = shown.chunked(SitesPerPage)

    key(filter) {
        val startPage = (shown.indexOfFirst { it.siteType == currentSite }.coerceAtLeast(0) / SitesPerPage)
            .coerceIn(0, (pages.size - 1).coerceAtLeast(0))
        val pagerState = rememberPagerState(
            initialPage = startPage,
            pageCount = { pages.size.coerceAtLeast(1) },
        )
        LaunchedEffect(pinTick) { if (pinTick > 0) pagerState.scrollToPage(0) }

        Column(
            modifier = Modifier.padding(horizontal = SpacingLarge),
            verticalArrangement = Arrangement.spacedBy(SpacingNormal),
        ) {
            GridPager(
                pages = pages,
                pagerState = pagerState,
                currentSite = currentSite,
                pinned = pinned,
                showCategoryTag = filter == null,
                onSelect = onSelect,
                onLongClick = onLongClick,
            )
            if (pages.size > 1) PageDots(pages.size, pagerState.currentPage)
        }
    }
}

@Composable
private fun GridPager(
    pages: List<List<SiteSwitchOption>>,
    pagerState: PagerState,
    currentSite: SiteType,
    pinned: List<SiteType>,
    showCategoryTag: Boolean,
    onSelect: (SiteSwitchOption) -> Unit,
    onLongClick: (SiteSwitchOption) -> Unit,
) {
    val scope = rememberCoroutineScope()
    Box(modifier = Modifier.fillMaxWidth()) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxWidth()
                .height(TileHeight * 3 + TileGap * 2),
            pageSpacing = 12.dp,
        ) { page ->
            val items = pages.getOrNull(page).orEmpty()
            Column(verticalArrangement = Arrangement.spacedBy(TileGap)) {
                for (row in 0 until 3) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(TileGap),
                    ) {
                        for (col in 0 until 2) {
                            val option = items.getOrNull(row * 2 + col)
                            if (option == null) {
                                Spacer(Modifier.weight(1f).height(TileHeight))
                            } else {
                                SiteTile(
                                    option = option,
                                    isCurrent = option.siteType == currentSite,
                                    isPinned = option.siteType in pinned,
                                    showCategoryTag = showCategoryTag,
                                    modifier = Modifier.weight(1f).height(TileHeight),
                                    onClick = { onSelect(option) },
                                    onLongClick = { onLongClick(option) },
                                )
                            }
                        }
                    }
                }
            }
        }
        if (pagerState.currentPage < pages.lastIndex) {
            PageArrow(
                forward = true,
                modifier = Modifier.align(Alignment.CenterEnd),
                onClick = {
                    scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                },
            )
        }
        if (pagerState.currentPage > 0) {
            PageArrow(
                forward = false,
                modifier = Modifier.align(Alignment.CenterStart),
                onClick = {
                    scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
                },
            )
        }
    }
}

@Composable
private fun PageDots(count: Int, current: Int) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
    ) {
        repeat(count) { i ->
            Box(
                modifier = Modifier
                    .padding(horizontal = 3.dp)
                    .size(if (i == current) 18.dp else 6.dp, 6.dp)
                    .clip(CircleShape)
                    .background(
                        if (i == current) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.outlineVariant
                    ),
            )
        }
    }
}

@Composable
private fun ListSwitcher(
    groups: List<SiteCategoryGroup>,
    pinnedOptions: List<SiteSwitchOption>,
    currentSite: SiteType,
    pinned: List<SiteType>,
    onSelect: (SiteSwitchOption) -> Unit,
    onLongClick: (SiteSwitchOption) -> Unit,
) {
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val pinnedOffset = if (pinnedOptions.isNotEmpty()) 1 else 0
    val total = groups.sumOf { it.options.size }
    val maxHeight = (LocalConfiguration.current.screenHeightDp * 0.62f).dp

    val visibleCategory by remember(groups, pinnedOffset) {
        derivedStateOf {
            val idx = listState.firstVisibleItemIndex - pinnedOffset
            if (idx < 0 || (listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0)) null
            else groups.getOrNull(idx)?.category
        }
    }

    LaunchedEffect(Unit) {
        val idx = groups.indexOfFirst { g -> g.options.any { it.siteType == currentSite } }
        if (idx > 0) listState.scrollToItem(idx + pinnedOffset)
    }

    CategoryChipRow(
        groups = groups,
        totalCount = total,
        selected = visibleCategory,
        onSelect = { category ->
            scope.launch {
                if (category == null) listState.animateScrollToItem(0)
                else {
                    val idx = groups.indexOfFirst { it.category == category }
                    if (idx >= 0) listState.animateScrollToItem(idx + pinnedOffset)
                }
            }
        },
    )

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = maxHeight),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = SpacingLarge),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (pinnedOptions.isNotEmpty()) {
            item(key = "pinned") {
                ListSection(
                    header = {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                Icons.Filled.PushPin,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    },
                    title = stringResource(R.string.site_switch_pinned),
                    count = pinnedOptions.size,
                    options = pinnedOptions,
                    currentSite = currentSite,
                    pinned = pinned,
                    showCategoryTag = true,
                    onSelect = onSelect,
                    onLongClick = onLongClick,
                )
            }
        }
        items(groups, key = { it.category.name }) { group ->
            ListSection(
                header = { SiteCategoryBadge(group.category, size = 28.dp) },
                title = stringResource(group.category.titleRes),
                count = group.options.size,
                options = group.options,
                currentSite = currentSite,
                pinned = pinned,
                showCategoryTag = false,
                onSelect = onSelect,
                onLongClick = onLongClick,
            )
        }
    }
}

@Composable
private fun ListSection(
    header: @Composable () -> Unit,
    title: String,
    count: Int,
    options: List<SiteSwitchOption>,
    currentSite: SiteType,
    pinned: List<SiteType>,
    showCategoryTag: Boolean,
    onSelect: (SiteSwitchOption) -> Unit,
    onLongClick: (SiteSwitchOption) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            header()
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = "$count",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.outline,
            )
        }
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
        ) {
            Column {
                options.forEachIndexed { i, option ->
                    if (i > 0) {
                        HorizontalDivider(
                            modifier = Modifier.padding(start = 70.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                        )
                    }
                    SiteListRow(
                        option = option,
                        isCurrent = option.siteType == currentSite,
                        isPinned = option.siteType in pinned,
                        showCategoryTag = showCategoryTag,
                        onClick = { onSelect(option) },
                        onLongClick = { onLongClick(option) },
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SiteListRow(
    option: SiteSwitchOption,
    isCurrent: Boolean,
    isPinned: Boolean,
    showCategoryTag: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .background(
                if (isCurrent) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                else Color.Transparent
            )
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SiteOptionLogo(option, boxSize = 46.dp, logoSize = 36.dp)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = option.name,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = option.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (showCategoryTag) SiteCategoryTag(option.category)
        }
        if (isPinned) {
            Icon(
                imageVector = Icons.Filled.PushPin,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp),
            )
        }
        if (isCurrent) {
            Icon(
                imageVector = Icons.Filled.CheckCircle,
                contentDescription = stringResource(R.string.site_current_site),
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun SiteMenuRow(icon: ImageVector, label: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Text(label, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun PageArrow(forward: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Surface(
        modifier = modifier.size(36.dp),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.92f),
        shadowElevation = 3.dp,
        onClick = onClick,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = if (forward) Icons.AutoMirrored.Filled.KeyboardArrowRight
                else Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SiteTile(
    option: SiteSwitchOption,
    isCurrent: Boolean,
    isPinned: Boolean,
    showCategoryTag: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(20.dp)
    Surface(
        modifier = modifier
            .clip(shape)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
        shape = shape,
        color = if (isCurrent) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
        else MaterialTheme.colorScheme.surfaceContainer,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = if (isCurrent) BorderStroke(1.5.dp, option.accentColor.copy(alpha = 0.7f)) else null,
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                SiteOptionLogo(option, boxSize = 48.dp, logoSize = 38.dp)
                Spacer(Modifier.height(5.dp))
                Text(
                    text = option.name,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
                if (showCategoryTag) {
                    Spacer(Modifier.height(3.dp))
                    SiteCategoryTag(option.category)
                }
            }
            if (isPinned) {
                Icon(
                    imageVector = Icons.Filled.PushPin,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .size(16.dp),
                )
            }
            if (isCurrent) {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = stringResource(R.string.site_current_site),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                        .size(16.dp),
                )
            }
        }
    }
}

@Composable
fun SiteOptionLogo(option: SiteSwitchOption, boxSize: Dp, logoSize: Dp) {
    Box(
        modifier = Modifier
            .size(boxSize)
            .clip(RoundedCornerShape(boxSize * 0.27f))
            .background(
                if (option.logoRes != null) MaterialTheme.colorScheme.surfaceContainerHigh
                else MaterialTheme.colorScheme.primaryContainer
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (option.logoRes != null) {
            Image(
                painter = painterResource(option.logoRes),
                contentDescription = option.name,
                modifier = Modifier
                    .size(logoSize)
                    .clip(RoundedCornerShape(logoSize * 0.2f)),
                contentScale = ContentScale.Fit,
            )
        } else {
            Text(
                text = option.name.take(1),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
    }
}

@Composable
fun SiteSwitchConfirmDialog(
    title: String,
    confirmText: String,
    dismissText: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {

    AlertDialog(
        modifier = modifier,
        onDismissRequest = onDismiss,
        title = { Text(text = title) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(confirmText)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(dismissText)
            }
        },
    )
}
