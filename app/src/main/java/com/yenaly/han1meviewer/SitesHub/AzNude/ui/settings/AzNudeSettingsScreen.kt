package com.yenaly.han1meviewer.SitesHub.AzNude.ui.settings

import com.yenaly.han1meviewer.ui.component.SiteSettingsLabels
import com.yenaly.han1meviewer.ui.component.SiteSectionSettingsScreen
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.yenaly.han1meviewer.SitesHub.AzNude.common.AzNudeConstants
import com.yenaly.han1meviewer.SitesHub.AzNude.common.AzNudeSettings
import com.yenaly.han1meviewer.SitesHub.AzNude.data.remote.AzNudeNetwork
import com.yenaly.han1meviewer.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AzNudeSettingsScreen(onBack: () -> Unit) {
    SiteSectionSettingsScreen(
        title = stringResource(R.string.site_settings_2, "AzNude"),
        onBack = onBack,
        labels = SiteSettingsLabels(
            sections = R.string.aznude_home_sections,
            sectionsHint = R.string.aznude_home_sections_hint,
            troubleshooting = R.string.aznude_troubleshooting,
            clearCookies = R.string.aznude_cf_clear,
            cookiesCleared = R.string.aznude_cf_cleared,
            reset = R.string.aznude_reset_defaults,
        ),
        sections = remember { AzNudeConstants.SECTIONS.map { it.key to it.title } },
        readOrder = { AzNudeSettings.sectionOrder },
        writeOrder = { AzNudeSettings.sectionOrder = it },
        readHidden = { AzNudeSettings.hiddenSections },
        writeHidden = { AzNudeSettings.hiddenSections = it },
        onClearCookies = { AzNudeNetwork.get().clearCookies() },
        onReset = { AzNudeSettings.resetToDefaults() },
    )
}
