package com.yenaly.han1meviewer.SitesHub.LatestLeaks.ui.settings

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SitesHub.LatestLeaks.common.LatestLeaksConstants
import com.yenaly.han1meviewer.SitesHub.LatestLeaks.common.LatestLeaksSettings
import com.yenaly.han1meviewer.SitesHub.LatestLeaks.data.remote.LatestLeaksNetwork
import com.yenaly.han1meviewer.ui.component.SiteSectionSettingsScreen
import com.yenaly.han1meviewer.ui.component.SiteSettingsLabels

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LatestLeaksSettingsScreen(onBack: () -> Unit) {
    SiteSectionSettingsScreen(
        title = stringResource(R.string.site_settings_2, "LatestLeaks"),
        onBack = onBack,
        labels = SiteSettingsLabels(
            sections = R.string.latestleaks_home_sections,
            sectionsHint = R.string.latestleaks_home_sections_hint,
            troubleshooting = R.string.latestleaks_troubleshooting,
            clearCookies = R.string.latestleaks_cf_clear,
            cookiesCleared = R.string.latestleaks_cf_cleared,
            reset = R.string.latestleaks_reset_defaults,
        ),
        sections = remember { LatestLeaksConstants.SECTIONS.map { it.key to it.title } },
        readOrder = { LatestLeaksSettings.sectionOrder },
        writeOrder = { LatestLeaksSettings.sectionOrder = it },
        readHidden = { LatestLeaksSettings.hiddenSections },
        writeHidden = { LatestLeaksSettings.hiddenSections = it },
        onClearCookies = { LatestLeaksNetwork.get().clearCookies() },
        onReset = { LatestLeaksSettings.resetToDefaults() },
    )
}
