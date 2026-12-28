package com.yenaly.han1meviewer.SitesHub.LeakGallery.ui.settings

import com.yenaly.han1meviewer.ui.component.SiteSettingsScaffold
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.yenaly.han1meviewer.SitesHub.LeakGallery.common.LeakGalleryConstants
import com.yenaly.han1meviewer.SitesHub.LeakGallery.common.LeakGallerySettings
import com.yenaly.han1meviewer.SitesHub.LeakGallery.data.remote.LeakGalleryAuth
import com.yenaly.han1meviewer.SitesHub.LeakGallery.data.remote.LeakGalleryNetwork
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
fun LeakGallerySettingsScreen(onBack: () -> Unit) {
    var columns by remember { mutableIntStateOf(LeakGallerySettings.photoColumns) }
    var tapFlip by remember { mutableStateOf(LeakGallerySettings.viewerTapToFlip) }
    var cookiesCleared by remember { mutableStateOf(false) }
    var defaultSection by remember { mutableStateOf(LeakGallerySettings.defaultSection) }

    SiteSettingsScaffold(title = stringResource(R.string.site_settings_2, "LeakGallery"), onBack = onBack) {
        item {
            SettingChoiceDialogItem(
                title = stringResource(R.string.leakgallery_default_section),
                dialogMessage = stringResource(R.string.leakgallery_default_section_hint),
                options = LeakGalleryConstants.HOME_SECTIONS.map { it.title to it.key },
                selectedValue = defaultSection,
                onSelect = {
                    defaultSection = it
                    LeakGallerySettings.defaultSection = it
                },
            )
        }
        item {
            SettingChoiceDialogItem(
                title = stringResource(R.string.leakgallery_photo_columns),
                dialogMessage = stringResource(R.string.leakgallery_photo_columns_hint),
                options = LeakGalleryConstants.PHOTO_COLUMN_OPTIONS.map { it.toString() to it.toString() },
                selectedValue = columns.toString(),
                onSelect = { picked ->
                    picked.toIntOrNull()?.let {
                        columns = it
                        LeakGallerySettings.photoColumns = it
                    }
                },
            )
        }
        item {
            SwitchRow(
                stringResource(R.string.leakgallery_viewer_tap),
                stringResource(R.string.leakgallery_viewer_tap_summary),
                tapFlip,
            ) {
                tapFlip = it
                LeakGallerySettings.viewerTapToFlip = it
            }
        }

        item { Header(stringResource(R.string.leakgallery_troubleshooting)) }
        item {
            SettingNavigationItem(
                title = stringResource(
                    if (cookiesCleared) R.string.leakgallery_cookies_cleared else R.string.leakgallery_cookies_clear
                ),
                icon = Icons.Filled.CleaningServices,
                onClick = {
                    LeakGalleryAuth.instance().clear()
                    LeakGalleryNetwork.get().clearCookies()
                    cookiesCleared = true
                },
            )
        }
        item {
            SettingNavigationItem(
                title = stringResource(R.string.leakgallery_reset_defaults),
                icon = Icons.Filled.Restore,
                onClick = {
                    LeakGallerySettings.resetToDefaults()
                    columns = LeakGallerySettings.photoColumns
                    defaultSection = LeakGallerySettings.defaultSection
                    tapFlip = LeakGallerySettings.viewerTapToFlip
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
