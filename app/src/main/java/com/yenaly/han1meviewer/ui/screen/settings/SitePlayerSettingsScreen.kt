package com.yenaly.han1meviewer.ui.screen.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.ui.component.ChoiceDialog
import com.yenaly.han1meviewer.ui.component.GlobalToasts
import com.yenaly.han1meviewer.ui.component.SettingNavigationItem
import com.yenaly.han1meviewer.ui.component.SettingSectionHeader
import com.yenaly.han1meviewer.ui.component.SettingSliderItem
import com.yenaly.han1meviewer.ui.component.SettingSwitchItem
import com.yenaly.han1meviewer.ui.component.SiteBackButton
import com.yenaly.han1meviewer.ui.component.SiteCategoryBadge
import com.yenaly.han1meviewer.ui.component.SiteOptionLogo
import com.yenaly.han1meviewer.ui.component.SiteSwitchOption
import com.yenaly.han1meviewer.ui.component.SiteTopAppBar
import com.yenaly.han1meviewer.ui.component.DefaultSiteSwitchOptions
import com.yenaly.han1meviewer.ui.component.groupSitesByCategory
import com.yenaly.han1meviewer.ui.component.player.SitePlayerSettings

private fun specIcon(id: String): Int = when (id) {
    SitePlayerSettings.ID_DEFAULT_SPEED, SitePlayerSettings.ID_SHOW_SPEED_BUTTON -> R.drawable.baseline_speed_24
    SitePlayerSettings.ID_LONG_PRESS_SPEED -> R.drawable.baseline_speed2_24
    SitePlayerSettings.ID_SLIDE_SENSITIVITY -> R.drawable.ic_settings_tune_24
    SitePlayerSettings.ID_BOTTOM_PROGRESS -> R.drawable.ic_settings_linear_scale_24
    SitePlayerSettings.ID_DOUBLE_TAP_SEEK, SitePlayerSettings.ID_GESTURE_SEEK -> R.drawable.ic_settings_fast_forward_24
    SitePlayerSettings.ID_HIDE_DELAY, SitePlayerSettings.ID_AUTO_HIDE,
    SitePlayerSettings.ID_SHOW_REMAINING -> R.drawable.ic_settings_timer_24
    SitePlayerSettings.ID_GESTURES, SitePlayerSettings.ID_DOUBLE_TAP_ENABLED,
    SitePlayerSettings.ID_LONG_PRESS_ENABLED -> R.drawable.ic_settings_touch_app_24
    SitePlayerSettings.ID_RESUME -> R.drawable.ic_settings_replay_24
    SitePlayerSettings.ID_AUTO_PLAY -> R.drawable.ic_baseline_play_arrow_24
    SitePlayerSettings.ID_STRETCH, SitePlayerSettings.ID_SHOW_STRETCH_BUTTON -> R.drawable.ic_settings_aspect_ratio_24
    SitePlayerSettings.ID_DEFAULT_QUALITY, SitePlayerSettings.ID_SHOW_QUALITY_BUTTON -> R.drawable.ic_settings_hd_24
    SitePlayerSettings.ID_KEEP_SCREEN_ON, SitePlayerSettings.ID_GESTURE_BRIGHTNESS -> R.drawable.ic_settings_brightness_24
    SitePlayerSettings.ID_GESTURE_VOLUME -> R.drawable.ic_settings_volume_up_24
    SitePlayerSettings.ID_DOUBLE_TAP_CENTER_PAUSE -> R.drawable.ic_settings_pause_24
    SitePlayerSettings.ID_CONTROLS_OPACITY -> R.drawable.ic_settings_opacity_24
    SitePlayerSettings.ID_SHOW_TITLE -> R.drawable.ic_settings_title_24
    SitePlayerSettings.ID_SHOW_CLOCK -> R.drawable.ic_settings_schedule_24
    SitePlayerSettings.ID_SHOW_LOCK_BUTTON -> R.drawable.ic_settings_lock_24
    SitePlayerSettings.ID_SHOW_FULLSCREEN_BUTTON -> R.drawable.ic_settings_fullscreen_24
    SitePlayerSettings.ID_SHOW_SKIP_BUTTONS -> R.drawable.ic_settings_skip_next_24
    SitePlayerSettings.ID_AUTO_PIP -> R.drawable.ic_pip_mode
    SitePlayerSettings.ID_PINCH_ZOOM -> R.drawable.ic_settings_touch_app_24
    SitePlayerSettings.ID_SWIPE_UP_FULLSCREEN -> R.drawable.ic_settings_fullscreen_24
    SitePlayerSettings.ID_PIN_VIDEO -> R.drawable.ic_settings_aspect_ratio_24
    else -> R.drawable.ic_baseline_settings_24
}

private const val APP_LABEL = "Hanime1 / Javchu"
private const val DEFAULT_COLLAPSED = "gestures,tap_hold,controls,buttons"

private fun groupIcon(key: String): Int = when (key) {
    "playback" -> R.drawable.ic_baseline_play_arrow_24
    "display" -> R.drawable.ic_settings_aspect_ratio_24
    "gestures" -> R.drawable.ic_settings_touch_app_24
    "tap_hold" -> R.drawable.ic_settings_fast_forward_24
    "controls" -> R.drawable.ic_settings_linear_scale_24
    "buttons" -> R.drawable.ic_settings_tune_24
    else -> R.drawable.ic_baseline_settings_24
}

private fun isAppSite(site: SiteType) = site == SiteType.HANIME || site == SiteType.JAVCHU

private fun isCustom(site: SiteType) = !isAppSite(site) && !SitePlayerSettings.isSynced(site)

private fun optionFor(site: SiteType): SiteSwitchOption {
    val found = DefaultSiteSwitchOptions.firstOrNull { it.siteType == site }
    val base = found ?: SiteSwitchOption(
        name = SitePlayerSettings.label(site),
        description = "",
        siteType = site,
        logoRes = null,
        accentColor = Color.Gray,
    )
    return if (isAppSite(site)) base.copy(name = APP_LABEL) else base
}

@Composable
private fun statusText(site: SiteType): String = when {
    isAppSite(site) -> stringResource(R.string.site_player_status_builtin)
    SitePlayerSettings.isSynced(site) -> stringResource(R.string.site_player_status_follows_app)
    else -> stringResource(R.string.site_player_status_custom)
}

@Composable
private fun StatusDot(site: SiteType) {
    val color = when {
        isAppSite(site) -> MaterialTheme.colorScheme.primary
        SitePlayerSettings.isSynced(site) -> MaterialTheme.colorScheme.outline
        else -> MaterialTheme.colorScheme.tertiary
    }
    Box(
        modifier = Modifier
            .size(8.dp)
            .background(color, CircleShape),
    )
}

@Composable
fun PlayerSiteSelector(
    selected: SiteType,
    onSelect: (SiteType) -> Unit,
    modifier: Modifier = Modifier,
) {
    @Suppress("UNUSED_VARIABLE") val rev = SitePlayerSettings.revision
    var showPicker by rememberSaveable { mutableStateOf(false) }
    val shown = if (selected == SiteType.JAVCHU) SiteType.HANIME else selected
    val sites = listOf(SiteType.HANIME) + SitePlayerSettings.configurableSites
    val customCount = SitePlayerSettings.customizedSites().size
    val option = optionFor(shown)

    if (showPicker) {
        SitePickerDialog(
            title = stringResource(R.string.site_player_site_picker_title),
            sites = sites,
            initial = setOf(shown),
            multiSelect = false,
            confirmText = { "" },
            onDismiss = { showPicker = false },
            onConfirm = { picked ->
                showPicker = false
                picked.firstOrNull()?.let(onSelect)
            },
        )
    }

    SettingSectionHeader(stringResource(R.string.site_player_section_site))
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(20.dp))
                .clickable { showPicker = true }
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SiteOptionLogo(option, boxSize = 44.dp, logoSize = 34.dp)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = option.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    StatusDot(shown)
                    Text(
                        text = statusText(shown),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Icon(Icons.Filled.ArrowDropDown, contentDescription = null)
        }
    }
    if (customCount > 0) {
        Text(
            text = stringResource(R.string.site_player_custom_count, customCount),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 2.dp),
        )
    }
}

@Composable
private fun SitePickerDialog(
    title: String,
    sites: List<SiteType>,
    initial: Set<SiteType>,
    multiSelect: Boolean,
    confirmText: (Int) -> String,
    onDismiss: () -> Unit,
    onConfirm: (Set<SiteType>) -> Unit,
) {
    @Suppress("UNUSED_VARIABLE") val rev = SitePlayerSettings.revision
    var query by rememberSaveable { mutableStateOf("") }
    var customOnly by rememberSaveable { mutableStateOf(false) }
    var picked by remember { mutableStateOf(initial) }
    val options = remember(sites) { sites.map { optionFor(it) } }
    val needle = query.trim()
    val filtered = options.filter { o ->
        (needle.isEmpty() || o.name.contains(needle, ignoreCase = true)) &&
                (!customOnly || isCustom(o.siteType))
    }
    val grouped = groupSitesByCategory(filtered)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .fillMaxHeight(0.86f),
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 8.dp, top = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = null)
                    }
                }
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    placeholder = { Text(stringResource(R.string.site_player_search_sites)) },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        selected = customOnly,
                        onClick = { customOnly = !customOnly },
                        label = { Text(stringResource(R.string.site_player_customized_only)) },
                    )
                    Spacer(Modifier.weight(1f))
                    if (multiSelect) {
                        TextButton(onClick = {
                            picked = picked + filtered.map { it.siteType }
                        }) { Text(stringResource(R.string.site_player_select_all)) }
                        TextButton(onClick = {
                            picked = picked - filtered.map { it.siteType }.toSet()
                        }) { Text(stringResource(R.string.site_player_select_none)) }
                    }
                }
                HorizontalDivider()
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(vertical = 4.dp),
                ) {
                    if (grouped.isEmpty()) {
                        item(key = "empty") {
                            Text(
                                text = stringResource(R.string.site_player_no_sites),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                            )
                        }
                    }
                    grouped.forEach { g ->
                        item(key = "h_" + g.category.name) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 20.dp, end = 16.dp, top = 12.dp, bottom = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                SiteCategoryBadge(g.category, size = 20.dp)
                                Text(
                                    text = stringResource(g.category.titleRes),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                        items(g.options, key = { "s_" + it.siteType.name }) { option ->
                            val site = option.siteType
                            val isPicked = site in picked
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (multiSelect) {
                                            picked = if (isPicked) picked - site else picked + site
                                        } else {
                                            onConfirm(setOf(site))
                                        }
                                    }
                                    .padding(horizontal = 20.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                SiteOptionLogo(option, boxSize = 36.dp, logoSize = 28.dp)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = option.name,
                                        style = MaterialTheme.typography.bodyLarge,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        StatusDot(site)
                                        Text(
                                            text = statusText(site),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                if (multiSelect) {
                                    Checkbox(checked = isPicked, onCheckedChange = null)
                                } else if (isPicked) {
                                    Icon(
                                        Icons.Filled.Check,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                        }
                    }
                }
                if (multiSelect) {
                    HorizontalDivider()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                    ) {
                        TextButton(onClick = onDismiss) {
                            Text(stringResource(android.R.string.cancel))
                        }
                        Button(
                            enabled = picked.isNotEmpty(),
                            onClick = { onConfirm(picked) },
                        ) { Text(confirmText(picked.size)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun SiteSyncCard(
    site: SiteType,
    synced: Boolean,
    onSyncChange: (Boolean) -> Unit,
    onCopyFrom: () -> Unit,
    onApplyTo: () -> Unit,
    onEnableAll: () -> Unit,
    onDisableAll: () -> Unit,
    onCustomize: () -> Unit,
    onExpandAll: () -> Unit,
    onCollapseAll: () -> Unit,
    onReset: () -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }
    val container = if (synced) MaterialTheme.colorScheme.primaryContainer
    else MaterialTheme.colorScheme.secondaryContainer
    val content = if (synced) MaterialTheme.colorScheme.onPrimaryContainer
    else MaterialTheme.colorScheme.onSecondaryContainer
    val label = SitePlayerSettings.label(site)

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = container,
        contentColor = content,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        Column(modifier = Modifier.padding(start = 18.dp, end = 8.dp, top = 12.dp, bottom = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = if (synced) {
                            stringResource(R.string.site_follows_the_hanime1_javchu_player_sett, label)
                        } else {
                            stringResource(R.string.site_keeps_its_own_player_settings, label)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
                Box {
                    IconButton(onClick = { menuOpen = true }) {
                        Icon(Icons.Filled.MoreVert, contentDescription = null)
                    }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.site_player_menu_copy_from)) },
                            onClick = { menuOpen = false; onCopyFrom() },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.site_player_menu_apply_to)) },
                            enabled = !synced,
                            onClick = { menuOpen = false; onApplyTo() },
                        )
                        HorizontalDivider()
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.ui_site_enable_all)) },
                            onClick = { menuOpen = false; onEnableAll() },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.ui_site_disable_all)) },
                            onClick = { menuOpen = false; onDisableAll() },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.site_customize_settings_2)) },
                            onClick = { menuOpen = false; onCustomize() },
                        )
                        HorizontalDivider()
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.site_player_menu_expand_all)) },
                            onClick = { menuOpen = false; onExpandAll() },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.site_player_menu_collapse_all)) },
                            onClick = { menuOpen = false; onCollapseAll() },
                        )
                        HorizontalDivider()
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.site_reset_to_in_app_player_settings)) },
                            enabled = !synced,
                            onClick = { menuOpen = false; onReset() },
                        )
                    }
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 10.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.site_use_in_app_player_settings),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f),
                )
                Switch(checked = synced, onCheckedChange = onSyncChange)
            }
        }
    }
}

@Composable
private fun SettingsGroupCard(
    group: SitePlayerSettings.Group,
    rows: List<SitePlayerSettings.Spec>,
    collapsed: Boolean,
    onToggle: () -> Unit,
    rowContent: @Composable (SitePlayerSettings.Spec) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp),
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggle)
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Icon(
                    painter = painterResource(groupIcon(group.key)),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = group.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = stringResource(R.string.site_player_settings_count, rows.size),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Icon(
                    imageVector = if (collapsed) Icons.Filled.ExpandMore else Icons.Filled.ExpandLess,
                    contentDescription = null,
                )
            }
            AnimatedVisibility(visible = !collapsed) {
                Column(modifier = Modifier.padding(bottom = 6.dp)) {
                    rows.forEach { spec -> rowContent(spec) }
                }
            }
        }
    }
}

@Composable
fun SitePlayerSettingsScreen(
    site: SiteType,
    modifier: Modifier = Modifier,
    header: @Composable () -> Unit = {},
) {

    @Suppress("UNUSED_VARIABLE") val rev = SitePlayerSettings.revision
    val context = LocalContext.current
    val synced = SitePlayerSettings.isSynced(site)
    var dialogSpec by rememberSaveable { mutableStateOf<String?>(null) }
    var showCustomize by rememberSaveable { mutableStateOf(false) }
    var showCopyFrom by rememberSaveable { mutableStateOf(false) }
    var showApplyTo by rememberSaveable { mutableStateOf(false) }
    var collapsedRaw by rememberSaveable { mutableStateOf(DEFAULT_COLLAPSED) }
    val collapsed = collapsedRaw.split(',').filter { it.isNotEmpty() }.toSet()
    val categories = SitePlayerSettings.categories

    val pipToggle = com.yenaly.han1meviewer.ui.component.player.rememberPipEnableHandler {
        SitePlayerSettings.setString(site, SitePlayerSettings.ID_AUTO_PIP, it.toString())
    }

    val choiceSpec = dialogSpec?.let { SitePlayerSettings.spec(it) } as? SitePlayerSettings.Spec.Choice
    if (choiceSpec != null) {
        ChoiceDialog(
            title = choiceSpec.title,
            options = choiceSpec.options,
            selectedValue = SitePlayerSettings.getString(site, choiceSpec.id),
            onDismiss = { dialogSpec = null },
            onSelect = {
                SitePlayerSettings.setString(site, choiceSpec.id, it)
                dialogSpec = null
            },
        )
    }

    if (showCustomize) {
        AlertDialog(
            onDismissRequest = { showCustomize = false },
            title = { Text(stringResource(R.string.site_customize_settings, SitePlayerSettings.label(site))) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text(
                        stringResource(R.string.site_choose_which_settings_are_listed_hidde),
                        style = MaterialTheme.typography.bodySmall,
                    )
                    val available = SitePlayerSettings.specsFor(site).associateBy { it.id }
                    categories.forEach { group ->
                        val specs = group.ids.mapNotNull { available[it] }
                        if (specs.isEmpty()) return@forEach
                        Text(
                            text = group.title,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 12.dp, bottom = 2.dp),
                        )
                        specs.forEach { spec ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Checkbox(
                                    checked = SitePlayerSettings.isListed(site, spec.id),
                                    onCheckedChange = { SitePlayerSettings.setListed(site, spec.id, it) },
                                )
                                Text(spec.title, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showCustomize = false }) { Text(stringResource(R.string.site_done)) } },
        )
    }

    if (showCopyFrom) {
        SitePickerDialog(
            title = stringResource(R.string.site_player_copy_from_title),
            sites = (listOf(SiteType.HANIME) + SitePlayerSettings.configurableSites).filter { it != site },
            initial = emptySet(),
            multiSelect = false,
            confirmText = { "" },
            onDismiss = { showCopyFrom = false },
            onConfirm = { picked ->
                showCopyFrom = false
                picked.firstOrNull()?.let { SitePlayerSettings.copySettings(it, site) }
            },
        )
    }

    if (showApplyTo) {
        SitePickerDialog(
            title = stringResource(R.string.site_player_apply_to_title),
            sites = SitePlayerSettings.configurableSites.filter { it != site },
            initial = emptySet(),
            multiSelect = true,
            confirmText = { context.getString(R.string.site_player_apply_count, it) },
            onDismiss = { showApplyTo = false },
            onConfirm = { picked ->
                showApplyTo = false
                SitePlayerSettings.applyTo(site, picked)
                GlobalToasts.show(
                    context.getString(R.string.site_player_applied_to, picked.size),
                    level = GlobalToasts.ToastLevel.SUCCESS,
                )
            },
        )
    }

    val listedSpecs = SitePlayerSettings.specsFor(site)
        .filter { SitePlayerSettings.isListed(site, it.id) }
        .associateBy { it.id }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp),
    ) {
        item(key = "header") { header() }
        item(key = "sync") {
            SiteSyncCard(
                site = site,
                synced = synced,
                onSyncChange = { on ->
                    if (on) SitePlayerSettings.resetToApp(site) else SitePlayerSettings.separate(site)
                },
                onCopyFrom = { showCopyFrom = true },
                onApplyTo = { showApplyTo = true },
                onEnableAll = { SitePlayerSettings.setAllSwitches(site, true) },
                onDisableAll = { SitePlayerSettings.setAllSwitches(site, false) },
                onCustomize = { showCustomize = true },
                onExpandAll = { collapsedRaw = "" },
                onCollapseAll = { collapsedRaw = categories.joinToString(",") { it.key } },
                onReset = { SitePlayerSettings.resetToApp(site) },
            )
        }
        categories.forEach { group ->
            val rows = group.ids.mapNotNull { listedSpecs[it] }
            if (rows.isEmpty()) return@forEach
            item(key = "group_" + group.key) {
                SettingsGroupCard(
                    group = group,
                    rows = rows,
                    collapsed = group.key in collapsed,
                    onToggle = {
                        collapsedRaw = if (group.key in collapsed) {
                            (collapsed - group.key).joinToString(",")
                        } else {
                            (collapsed + group.key).joinToString(",")
                        }
                    },
                ) { spec ->
                    SiteSpecRow(
                        site = site,
                        spec = spec,
                        onOpenChoice = { dialogSpec = it },
                        onPipToggle = pipToggle,
                    )
                }
            }
        }
    }
}

@Composable
private fun SiteSpecRow(
    site: SiteType,
    spec: SitePlayerSettings.Spec,
    onOpenChoice: (String) -> Unit,
    onPipToggle: (Boolean) -> Unit,
) {
    val enabled = SitePlayerSettings.isEnabled(site, spec.id)
    val rowModifier = if (SitePlayerSettings.isChild(spec.id)) Modifier.padding(start = 20.dp) else Modifier
    when (spec) {
        is SitePlayerSettings.Spec.Switch -> SettingSwitchItem(
            modifier = rowModifier,
            title = spec.title,
            summary = spec.summary,
            iconRes = specIcon(spec.id),
            checked = SitePlayerSettings.getString(site, spec.id).toBooleanStrictOrNull() ?: true,
            enabled = enabled,
            onCheckedChange = {
                if (spec.id == SitePlayerSettings.ID_AUTO_PIP) {
                    onPipToggle(it)
                } else {
                    SitePlayerSettings.setString(site, spec.id, it.toString())
                }
            },
        )

        is SitePlayerSettings.Spec.Choice -> {
            val value = SitePlayerSettings.getString(site, spec.id)
            SettingNavigationItem(
                modifier = rowModifier,
                title = spec.title,
                summary = spec.summary,
                valueText = spec.options.firstOrNull { it.second == value }?.first ?: value,
                iconRes = specIcon(spec.id),
                enabled = enabled,
                onClick = { onOpenChoice(spec.id) },
            )
        }

        is SitePlayerSettings.Spec.Slider -> {
            val value = SitePlayerSettings.getString(site, spec.id).toIntOrNull()
                ?: spec.range.first
            Box(modifier = rowModifier.alpha(if (enabled) 1f else 0.38f)) {
                SettingSliderItem(
                    title = spec.title,
                    summary = (spec.summary?.plus(" · ") ?: "") + value + spec.unit,
                    iconRes = specIcon(spec.id),
                    value = value,
                    valueRange = spec.range,
                    onValueChange = { SitePlayerSettings.setString(site, spec.id, it.toString()) },
                )
                if (!enabled) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .pointerInput(Unit) {
                                awaitPointerEventScope {
                                    while (true) awaitPointerEvent().changes.forEach { it.consume() }
                                }
                            },
                    )
                }
            }
        }
    }
}

@Composable
fun SitePlayerSettingsPage(site: SiteType, onBack: () -> Unit) {
    Scaffold(
        topBar = {
            SiteTopAppBar(
                title = { Text("${SitePlayerSettings.label(site)} · ${stringResource(R.string.player_settings)}") },
                navigationIcon = { SiteBackButton(onClick = onBack) },
            )
        },
    ) { padding ->
        SitePlayerSettingsScreen(site = site, modifier = Modifier.padding(padding))
    }
}
