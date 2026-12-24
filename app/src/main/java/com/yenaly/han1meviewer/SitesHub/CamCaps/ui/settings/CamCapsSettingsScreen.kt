package com.yenaly.han1meviewer.SitesHub.CamCaps.ui.settings

import com.yenaly.han1meviewer.ui.component.SiteSettingsLabels
import com.yenaly.han1meviewer.ui.component.SiteSectionSettingsScreen
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.yenaly.han1meviewer.SitesHub.CamCaps.common.CamCapsConstants
import com.yenaly.han1meviewer.SitesHub.CamCaps.common.CamCapsSettings
import com.yenaly.han1meviewer.SitesHub.CamCaps.data.remote.CamCapsNetwork
import com.yenaly.han1meviewer.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CamCapsSettingsScreen(onBack: () -> Unit) {
    SiteSectionSettingsScreen(
        title = stringResource(R.string.site_settings_2, "CamCaps"),
        onBack = onBack,
        labels = SiteSettingsLabels(
            sections = R.string.camcaps_home_sections,
            sectionsHint = R.string.camcaps_home_sections_hint,
            troubleshooting = R.string.camcaps_troubleshooting,
            clearCookies = R.string.camcaps_cf_clear,
            cookiesCleared = R.string.camcaps_cf_cleared,
            reset = R.string.camcaps_reset_defaults,
        ),
        sections = remember { CamCapsConstants.SECTIONS.map { it.key to it.title } },
        readOrder = { CamCapsSettings.sectionOrder },
        writeOrder = { CamCapsSettings.sectionOrder = it },
        readHidden = { CamCapsSettings.hiddenSections },
        writeHidden = { CamCapsSettings.hiddenSections = it },
        onClearCookies = { CamCapsNetwork.get().clearCookies() },
        onReset = { CamCapsSettings.resetToDefaults() },
    )
}
