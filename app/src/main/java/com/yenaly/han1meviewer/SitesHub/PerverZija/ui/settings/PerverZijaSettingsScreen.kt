package com.yenaly.han1meviewer.SitesHub.PerverZija.ui.settings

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
import com.yenaly.han1meviewer.SitesHub.PerverZija.common.PerverZijaConstants
import com.yenaly.han1meviewer.SitesHub.PerverZija.common.PerverZijaSettings
import com.yenaly.han1meviewer.SitesHub.PerverZija.data.remote.PerverZijaNetwork
import com.yenaly.han1meviewer.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PerverZijaSettingsScreen(onBack: () -> Unit) {
    var quality by remember { mutableStateOf(PerverZijaSettings.preferredQuality) }

    SiteSectionSettingsScreen(
        title = stringResource(R.string.site_settings_2, "PerverZija"),
        onBack = onBack,
        labels = SiteSettingsLabels(
            sections = R.string.perverzija_home_sections,
            sectionsHint = R.string.perverzija_home_sections_hint,
            troubleshooting = R.string.perverzija_troubleshooting,
            clearCookies = R.string.perverzija_cf_clear,
            cookiesCleared = R.string.perverzija_cf_cleared,
            reset = R.string.perverzija_reset_defaults,
        ),
        sections = remember { PerverZijaConstants.SECTIONS.map { it.key to it.title } },
        readOrder = { PerverZijaSettings.sectionOrder },
        writeOrder = { PerverZijaSettings.sectionOrder = it },
        readHidden = { PerverZijaSettings.hiddenSections },
        writeHidden = { PerverZijaSettings.hiddenSections = it },
        onClearCookies = { PerverZijaNetwork.get().clearCookies() },
        onReset = {
            PerverZijaSettings.resetToDefaults()
            quality = PerverZijaSettings.preferredQuality
        },
        middle = {
            item {
                SettingChoiceDialogItem(
                    title = stringResource(R.string.perverzija_pref_quality),
                    dialogMessage = stringResource(R.string.perverzija_pref_quality_hint),
                    options = PerverZijaConstants.QUALITIES.map { it to it },
                    selectedValue = quality,
                    onSelect = {
                        quality = it
                        PerverZijaSettings.preferredQuality = it
                    },
                )
            }
        },
    )
}
