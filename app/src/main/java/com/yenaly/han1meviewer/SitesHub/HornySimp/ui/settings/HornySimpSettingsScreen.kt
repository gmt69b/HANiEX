package com.yenaly.han1meviewer.SitesHub.HornySimp.ui.settings

import com.yenaly.han1meviewer.ui.component.SiteSettingsLabels
import com.yenaly.han1meviewer.ui.component.SiteSectionSettingsScreen
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.yenaly.han1meviewer.SitesHub.HornySimp.common.HornySimpConstants
import com.yenaly.han1meviewer.SitesHub.HornySimp.common.HornySimpSettings
import com.yenaly.han1meviewer.SitesHub.HornySimp.data.remote.HornySimpNetwork
import com.yenaly.han1meviewer.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HornySimpSettingsScreen(onBack: () -> Unit) {
    SiteSectionSettingsScreen(
        title = stringResource(R.string.site_settings_2, "HornySimp"),
        onBack = onBack,
        labels = SiteSettingsLabels(
            sections = R.string.hornysimp_home_sections,
            sectionsHint = R.string.hornysimp_home_sections_hint,
            troubleshooting = R.string.hornysimp_troubleshooting,
            clearCookies = R.string.hornysimp_cf_clear,
            cookiesCleared = R.string.hornysimp_cf_cleared,
            reset = R.string.hornysimp_reset_defaults,
        ),
        sections = remember { HornySimpConstants.SECTIONS.map { it.key to it.title } },
        readOrder = { HornySimpSettings.sectionOrder },
        writeOrder = { HornySimpSettings.sectionOrder = it },
        readHidden = { HornySimpSettings.hiddenSections },
        writeHidden = { HornySimpSettings.hiddenSections = it },
        onClearCookies = { HornySimpNetwork.get().clearCookies() },
        onReset = { HornySimpSettings.resetToDefaults() },
    )
}
