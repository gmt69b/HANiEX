package com.yenaly.han1meviewer.SitesHub.Coser.ui.settings

import com.yenaly.han1meviewer.ui.component.SiteSettingsScaffold
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.yenaly.han1meviewer.SitesHub.Coser.common.CoserConstants
import com.yenaly.han1meviewer.SitesHub.Coser.common.CoserSettings
import com.yenaly.han1meviewer.SitesHub.Coser.data.remote.CoserNetwork
import com.yenaly.han1meviewer.R
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Restore
import com.yenaly.han1meviewer.ui.component.SettingChoiceDialogItem
import com.yenaly.han1meviewer.ui.component.SettingHintText
import com.yenaly.han1meviewer.ui.component.SettingNavigationItem
import com.yenaly.han1meviewer.ui.component.SettingRadioItem
import com.yenaly.han1meviewer.ui.component.SettingSectionHeader
import com.yenaly.han1meviewer.ui.component.SettingSwitchItem

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CoserSettingsScreen(onBack: () -> Unit) {
    var quality by remember { mutableStateOf(CoserSettings.preferredQuality) }
    var columns by remember { mutableIntStateOf(CoserSettings.photoColumns) }
    var tapFlip by remember { mutableStateOf(CoserSettings.viewerTapToFlip) }
    var cookiesCleared by remember { mutableStateOf(false) }

    SiteSettingsScaffold(title = stringResource(R.string.site_settings_2, "Coser"), onBack = onBack) {
        item {
            SettingChoiceDialogItem(
                title = stringResource(R.string.coser_pref_quality),
                dialogMessage = stringResource(R.string.coser_pref_quality_hint),
                options = CoserConstants.QUALITIES.map { it to it },
                selectedValue = quality,
                onSelect = {
                    quality = it
                    CoserSettings.preferredQuality = it
                },
            )
        }

        item {
            SettingChoiceDialogItem(
                title = stringResource(R.string.coser_photo_columns),
                dialogMessage = stringResource(R.string.coser_photo_columns_hint),
                options = CoserConstants.PHOTO_COLUMN_OPTIONS.map { it.toString() to it.toString() },
                selectedValue = columns.toString(),
                onSelect = { picked ->
                    picked.toIntOrNull()?.let {
                        columns = it
                        CoserSettings.photoColumns = it
                    }
                },
            )
        }
        item {
            SwitchRow(
                stringResource(R.string.coser_viewer_tap),
                stringResource(R.string.coser_viewer_tap_summary),
                tapFlip,
            ) {
                tapFlip = it
                CoserSettings.viewerTapToFlip = it
            }
        }

        item { Header(stringResource(R.string.coser_troubleshooting)) }
        item {
            SettingNavigationItem(
                title = stringResource(
                    if (cookiesCleared) R.string.coser_cf_cleared else R.string.coser_cf_clear
                ),
                icon = Icons.Filled.CleaningServices,
                onClick = {
                    CoserNetwork.get().clearCookies()
                    cookiesCleared = true
                },
            )
        }
        item {
            SettingNavigationItem(
                title = stringResource(R.string.coser_reset_defaults),
                icon = Icons.Filled.Restore,
                onClick = {
                    CoserSettings.resetToDefaults()
                    quality = CoserSettings.preferredQuality
                    columns = CoserSettings.photoColumns
                    tapFlip = CoserSettings.viewerTapToFlip
                },
            )
        }
    }
}

@Composable
private fun Header(text: String) {
    SettingSectionHeader(text)
}

@Composable
private fun Hint(text: String) {
    SettingHintText(text)
}

@Composable
private fun RadioRow(title: String, selected: Boolean, onClick: () -> Unit) {
    SettingRadioItem(title = title, selected = selected, onClick = onClick)
}

@Composable
private fun SwitchRow(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    SettingSwitchItem(
        title = title,
        summary = subtitle,
        checked = checked,
        onCheckedChange = onChange,
    )
}
