package com.yenaly.han1meviewer.SitesHub.RouVideo.ui.settings

import com.yenaly.han1meviewer.ui.component.SiteSettingsScaffold
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SitesHub.RouVideo.common.RouVideoConstants
import com.yenaly.han1meviewer.SitesHub.RouVideo.common.RouVideoSettings
import com.yenaly.han1meviewer.SitesHub.RouVideo.data.remote.RouVideoNetwork
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Restore
import com.yenaly.han1meviewer.ui.component.SettingChoiceDialogItem
import com.yenaly.han1meviewer.ui.component.SettingActionItem
import com.yenaly.han1meviewer.ui.component.SettingHintText
import com.yenaly.han1meviewer.ui.component.SettingNavigationItem
import com.yenaly.han1meviewer.ui.component.SettingRadioItem
import com.yenaly.han1meviewer.ui.component.SettingSectionHeader
import com.yenaly.han1meviewer.ui.component.SettingSwitchItem
import com.yenaly.han1meviewer.ui.component.PawSwitch

@Composable
fun RouVideoSettingsScreen(onBack: () -> Unit) {
    var order by remember { mutableStateOf(RouVideoSettings.tabOrder) }
    var hidden by remember { mutableStateOf(RouVideoSettings.hiddenTabs) }
    var language by remember { mutableStateOf(RouVideoSettings.titleLanguage) }
    var reportPlays by remember { mutableStateOf(RouVideoSettings.reportPlays) }
    var cookiesCleared by remember { mutableStateOf(false) }
    val tabs = remember { RouVideoConstants.DEFAULT_TABS.associateBy { it.key } }

    SiteSettingsScaffold(title = stringResource(R.string.site_settings_2, stringResource(R.string.site_rouvideo_name)), onBack = onBack) {
        item { SectionHeader(stringResource(R.string.rouvideo_home_tabs)) }
        item { HintText(stringResource(R.string.rouvideo_home_tabs_hint)) }
        order.forEachIndexed { index, key ->
            val tab = tabs[key] ?: return@forEachIndexed
            item(key = "tab_$key") {
                TabRow(
                    title = tab.title,
                    enabled = key !in hidden,
                    canMoveUp = index > 0,
                    canMoveDown = index < order.lastIndex,
                    onToggle = { on ->
                        hidden = if (on) hidden - key else hidden + key
                        RouVideoSettings.hiddenTabs = hidden
                    },
                    onMoveUp = {
                        order = order.toMutableList().apply { add(index - 1, removeAt(index)) }
                        RouVideoSettings.tabOrder = order
                    },
                    onMoveDown = {
                        order = order.toMutableList().apply { add(index + 1, removeAt(index)) }
                        RouVideoSettings.tabOrder = order
                    },
                )
            }
        }

        item {
            SettingChoiceDialogItem(
                title = stringResource(R.string.rouvideo_title_language),
                dialogMessage = stringResource(R.string.rouvideo_title_language_hint),
                options = listOf(
                    stringResource(R.string.rouvideo_lang_traditional) to RouVideoSettings.LANG_TRADITIONAL,
                    stringResource(R.string.rouvideo_lang_simplified) to RouVideoSettings.LANG_SIMPLIFIED,
                ),
                selectedValue = language,
                onSelect = {
                    language = it
                    RouVideoSettings.titleLanguage = it
                },
            )
        }

        item { SectionHeader(stringResource(R.string.rouvideo_playback)) }
        item {
            SwitchRow(
                title = stringResource(R.string.rouvideo_report_plays),
                subtitle = stringResource(R.string.rouvideo_report_plays_summary),
                checked = reportPlays,
                onChange = {
                    reportPlays = it
                    RouVideoSettings.reportPlays = it
                },
            )
        }

        item { SectionHeader(stringResource(R.string.rouvideo_troubleshooting)) }
        item {
            SettingNavigationItem(
                title = if (cookiesCleared) stringResource(R.string.rouvideo_cf_cleared)
                else stringResource(R.string.rouvideo_cf_clear),
                icon = Icons.Filled.CleaningServices,
                onClick = {
                    RouVideoNetwork.get().clearCookies()
                    cookiesCleared = true
                },
            )
        }
        item {
            SettingNavigationItem(
                title = stringResource(R.string.rouvideo_reset_defaults),
                icon = Icons.Filled.Restore,
                onClick = {
                    RouVideoSettings.resetToDefaults()
                    order = RouVideoSettings.tabOrder
                    hidden = RouVideoSettings.hiddenTabs
                    language = RouVideoSettings.titleLanguage
                    reportPlays = RouVideoSettings.reportPlays
                },
            )
        }
    }
}

@Composable
private fun SectionHeader(text: String) {
    SettingSectionHeader(text)
}

@Composable
private fun HintText(text: String) {
    SettingHintText(text)
}

@Composable
private fun RadioRow(title: String, selected: Boolean, onClick: () -> Unit) {
    SettingRadioItem(title = title, selected = selected, onClick = onClick)
}

@Composable
private fun SwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
) {
    SettingSwitchItem(
        title = title,
        summary = subtitle,
        checked = checked,
        onCheckedChange = onChange,
    )
}

@Composable
private fun TabRow(
    title: String,
    enabled: Boolean,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onToggle: (Boolean) -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
) {
    SettingActionItem(title = title) {
        IconButton(onClick = onMoveUp, enabled = canMoveUp) {
            Icon(Icons.Filled.ArrowUpward, contentDescription = null)
        }
        IconButton(onClick = onMoveDown, enabled = canMoveDown) {
            Icon(Icons.Filled.ArrowDownward, contentDescription = null)
        }
        PawSwitch(
            checked = enabled,
            onCheckedChange = onToggle,
            modifier = Modifier.padding(start = 4.dp, end = 8.dp),
        )
    }
}
