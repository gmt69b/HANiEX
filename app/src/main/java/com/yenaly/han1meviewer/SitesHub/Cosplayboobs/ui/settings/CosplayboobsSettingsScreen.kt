package com.yenaly.han1meviewer.SitesHub.Cosplayboobs.ui.settings

import com.yenaly.han1meviewer.ui.component.SiteSettingsScaffold
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.yenaly.han1meviewer.SitesHub.Cosplayboobs.common.CosplayboobsConstants
import com.yenaly.han1meviewer.SitesHub.Cosplayboobs.common.CosplayboobsSettings
import com.yenaly.han1meviewer.SitesHub.Cosplayboobs.data.remote.CosplayboobsNetwork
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
fun CosplayboobsSettingsScreen(onBack: () -> Unit) {
    var quality by remember { mutableStateOf(CosplayboobsSettings.preferredQuality) }
    var columns by remember { mutableIntStateOf(CosplayboobsSettings.photoColumns) }
    var tapFlip by remember { mutableStateOf(CosplayboobsSettings.viewerTapToFlip) }
    var cookiesCleared by remember { mutableStateOf(false) }

    SiteSettingsScaffold(title = stringResource(R.string.site_settings_2, "Cosplayboobs"), onBack = onBack) {
        item {
            SettingChoiceDialogItem(
                title = stringResource(R.string.cosplayboobs_pref_quality),
                dialogMessage = stringResource(R.string.cosplayboobs_pref_quality_hint),
                options = CosplayboobsConstants.QUALITIES.map { it to it },
                selectedValue = quality,
                onSelect = {
                    quality = it
                    CosplayboobsSettings.preferredQuality = it
                },
            )
        }

        item {
            SettingChoiceDialogItem(
                title = stringResource(R.string.cosplayboobs_photo_columns),
                dialogMessage = stringResource(R.string.cosplayboobs_photo_columns_hint),
                options = CosplayboobsConstants.PHOTO_COLUMN_OPTIONS.map { it.toString() to it.toString() },
                selectedValue = columns.toString(),
                onSelect = { picked ->
                    picked.toIntOrNull()?.let {
                        columns = it
                        CosplayboobsSettings.photoColumns = it
                    }
                },
            )
        }
        item {
            SwitchRow(
                stringResource(R.string.cosplayboobs_viewer_tap),
                stringResource(R.string.cosplayboobs_viewer_tap_summary),
                tapFlip,
            ) {
                tapFlip = it
                CosplayboobsSettings.viewerTapToFlip = it
            }
        }

        item { Header(stringResource(R.string.cosplayboobs_troubleshooting)) }
        item {
            SettingNavigationItem(
                title = stringResource(
                    if (cookiesCleared) R.string.cosplayboobs_cf_cleared else R.string.cosplayboobs_cf_clear
                ),
                icon = Icons.Filled.CleaningServices,
                onClick = {
                    CosplayboobsNetwork.get().clearCookies()
                    cookiesCleared = true
                },
            )
        }
        item {
            SettingNavigationItem(
                title = stringResource(R.string.cosplayboobs_reset_defaults),
                icon = Icons.Filled.Restore,
                onClick = {
                    CosplayboobsSettings.resetToDefaults()
                    quality = CosplayboobsSettings.preferredQuality
                    columns = CosplayboobsSettings.photoColumns
                    tapFlip = CosplayboobsSettings.viewerTapToFlip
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
