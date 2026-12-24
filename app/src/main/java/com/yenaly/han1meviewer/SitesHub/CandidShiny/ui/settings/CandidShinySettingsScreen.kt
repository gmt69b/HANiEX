package com.yenaly.han1meviewer.SitesHub.CandidShiny.ui.settings

import com.yenaly.han1meviewer.ui.component.SiteSettingsLabels
import com.yenaly.han1meviewer.ui.component.SiteSectionSettingsScreen
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.yenaly.han1meviewer.SitesHub.CandidShiny.common.CandidShinyConstants
import com.yenaly.han1meviewer.SitesHub.CandidShiny.common.CandidShinySettings
import com.yenaly.han1meviewer.SitesHub.CandidShiny.data.remote.CandidShinyNetwork
import com.yenaly.han1meviewer.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CandidShinySettingsScreen(onBack: () -> Unit) {
    SiteSectionSettingsScreen(
        title = stringResource(R.string.site_settings_2, "CandidShiny"),
        onBack = onBack,
        labels = SiteSettingsLabels(
            sections = R.string.candidshiny_home_sections,
            sectionsHint = R.string.candidshiny_home_sections_hint,
            troubleshooting = R.string.candidshiny_troubleshooting,
            clearCookies = R.string.candidshiny_cf_clear,
            cookiesCleared = R.string.candidshiny_cf_cleared,
            reset = R.string.candidshiny_reset_defaults,
        ),
        sections = remember { CandidShinyConstants.SECTIONS.map { it.key to it.title } },
        readOrder = { CandidShinySettings.sectionOrder },
        writeOrder = { CandidShinySettings.sectionOrder = it },
        readHidden = { CandidShinySettings.hiddenSections },
        writeHidden = { CandidShinySettings.hiddenSections = it },
        onClearCookies = { CandidShinyNetwork.get().clearCookies() },
        onReset = { CandidShinySettings.resetToDefaults() },
    )
}
