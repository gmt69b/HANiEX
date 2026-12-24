package com.yenaly.han1meviewer.SitesHub.Coomer.ui.settings

import com.yenaly.han1meviewer.ui.component.SiteSettingsScaffold
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.yenaly.han1meviewer.SitesHub.Coomer.common.CoomerConstants
import com.yenaly.han1meviewer.SitesHub.Coomer.common.CoomerSettings
import com.yenaly.han1meviewer.SitesHub.Coomer.data.remote.CoomerNetwork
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
fun CoomerSettingsScreen(onBack: () -> Unit) {
    var columns by remember { mutableIntStateOf(CoomerSettings.photoColumns) }
    var tapFlip by remember { mutableStateOf(CoomerSettings.viewerTapToFlip) }
    var cookiesCleared by remember { mutableStateOf(false) }

    SiteSettingsScaffold(title = stringResource(R.string.site_settings_2, "Coomer"), onBack = onBack) {
        item {
            SettingChoiceDialogItem(
                title = stringResource(R.string.coomer_photo_columns),
                dialogMessage = stringResource(R.string.coomer_photo_columns_hint),
                options = CoomerConstants.PHOTO_COLUMN_OPTIONS.map { it.toString() to it.toString() },
                selectedValue = columns.toString(),
                onSelect = { picked ->
                    picked.toIntOrNull()?.let {
                        columns = it
                        CoomerSettings.photoColumns = it
                    }
                },
            )
        }
        item {
            SwitchRow(
                stringResource(R.string.coomer_viewer_tap),
                stringResource(R.string.coomer_viewer_tap_summary),
                tapFlip,
            ) {
                tapFlip = it
                CoomerSettings.viewerTapToFlip = it
            }
        }

        item { Header(stringResource(R.string.coomer_troubleshooting)) }
        item {
            SettingNavigationItem(
                title = stringResource(
                    if (cookiesCleared) R.string.coomer_cookies_cleared else R.string.coomer_cookies_clear
                ),
                icon = Icons.Filled.CleaningServices,
                onClick = {
                    CoomerNetwork.get().clearCookies()
                    cookiesCleared = true
                },
            )
        }
        item {
            SettingNavigationItem(
                title = stringResource(R.string.coomer_reset_defaults),
                icon = Icons.Filled.Restore,
                onClick = {
                    CoomerSettings.resetToDefaults()
                    columns = CoomerSettings.photoColumns
                    tapFlip = CoomerSettings.viewerTapToFlip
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
