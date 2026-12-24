package com.yenaly.han1meviewer.SitesHub.FullVideos.ui.settings

import com.yenaly.han1meviewer.ui.component.SiteSettingsLabels
import com.yenaly.han1meviewer.ui.component.SiteSectionSettingsScreen
import com.yenaly.han1meviewer.ui.component.SettingChoiceDialogItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.yenaly.han1meviewer.SitesHub.FullVideos.common.FullVideosConstants
import com.yenaly.han1meviewer.SitesHub.FullVideos.common.FullVideosSettings
import com.yenaly.han1meviewer.SitesHub.FullVideos.data.remote.FullVideosNetwork
import com.yenaly.han1meviewer.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FullVideosSettingsScreen(onBack: () -> Unit) {
    var quality by remember { mutableStateOf(FullVideosSettings.preferredQuality) }

    SiteSectionSettingsScreen(
        title = stringResource(R.string.site_settings_2, "FullVideos"),
        onBack = onBack,
        labels = SiteSettingsLabels(
            sections = R.string.fullvideos_home_sections,
            sectionsHint = R.string.fullvideos_home_sections_hint,
            troubleshooting = R.string.fullvideos_troubleshooting,
            clearCookies = R.string.fullvideos_cf_clear,
            cookiesCleared = R.string.fullvideos_cf_cleared,
            reset = R.string.fullvideos_reset_defaults,
        ),
        sections = remember { FullVideosConstants.SECTIONS.map { it.key to it.title } },
        readOrder = { FullVideosSettings.sectionOrder },
        writeOrder = { FullVideosSettings.sectionOrder = it },
        readHidden = { FullVideosSettings.hiddenSections },
        writeHidden = { FullVideosSettings.hiddenSections = it },
        onClearCookies = { FullVideosNetwork.get().clearCookies() },
        onReset = {
            FullVideosSettings.resetToDefaults()
            quality = FullVideosSettings.preferredQuality
        },
        middle = {
            item {
                SettingChoiceDialogItem(
                    title = stringResource(R.string.fullvideos_pref_quality),
                    dialogMessage = stringResource(R.string.fullvideos_pref_quality_hint),
                    options = FullVideosConstants.QUALITIES.map { it to it },
                    selectedValue = quality,
                    onSelect = {
                        quality = it
                        FullVideosSettings.preferredQuality = it
                    },
                )
            }
        },
    )
}
