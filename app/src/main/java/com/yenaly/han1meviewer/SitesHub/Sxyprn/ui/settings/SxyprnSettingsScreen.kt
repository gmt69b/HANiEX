package com.yenaly.han1meviewer.SitesHub.Sxyprn.ui.settings

import com.yenaly.han1meviewer.ui.component.SiteSettingsLabels
import com.yenaly.han1meviewer.ui.component.SiteSectionSettingsScreen
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.yenaly.han1meviewer.SitesHub.Sxyprn.common.SxyprnConstants
import com.yenaly.han1meviewer.SitesHub.Sxyprn.common.SxyprnSettings
import com.yenaly.han1meviewer.SitesHub.Sxyprn.data.remote.SxyprnNetwork
import com.yenaly.han1meviewer.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SxyprnSettingsScreen(onBack: () -> Unit) {
    SiteSectionSettingsScreen(
        title = stringResource(R.string.site_settings_2, "Sxyprn"),
        onBack = onBack,
        labels = SiteSettingsLabels(
            sections = R.string.sxyprn_home_sections,
            sectionsHint = R.string.sxyprn_home_sections_hint,
            troubleshooting = R.string.sxyprn_troubleshooting,
            clearCookies = R.string.sxyprn_cf_clear,
            cookiesCleared = R.string.sxyprn_cf_cleared,
            reset = R.string.sxyprn_reset_defaults,
        ),
        sections = remember { SxyprnConstants.SECTIONS.map { it.key to it.title } },
        readOrder = { SxyprnSettings.sectionOrder },
        writeOrder = { SxyprnSettings.sectionOrder = it },
        readHidden = { SxyprnSettings.hiddenSections },
        writeHidden = { SxyprnSettings.hiddenSections = it },
        onClearCookies = { SxyprnNetwork.get().clearCookies() },
        onReset = { SxyprnSettings.resetToDefaults() },
    )
}
