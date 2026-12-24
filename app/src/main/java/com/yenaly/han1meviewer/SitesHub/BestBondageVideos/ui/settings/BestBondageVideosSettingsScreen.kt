package com.yenaly.han1meviewer.SitesHub.BestBondageVideos.ui.settings

import com.yenaly.han1meviewer.ui.component.SiteSettingsLabels
import com.yenaly.han1meviewer.ui.component.SiteSectionSettingsScreen
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.yenaly.han1meviewer.SitesHub.BestBondageVideos.common.BestBondageVideosConstants
import com.yenaly.han1meviewer.SitesHub.BestBondageVideos.common.BestBondageVideosSettings
import com.yenaly.han1meviewer.SitesHub.BestBondageVideos.data.remote.BestBondageVideosNetwork
import com.yenaly.han1meviewer.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BestBondageVideosSettingsScreen(onBack: () -> Unit) {
    SiteSectionSettingsScreen(
        title = stringResource(R.string.site_settings_2, "BestBondageVideos"),
        onBack = onBack,
        labels = SiteSettingsLabels(
            sections = R.string.bestbondagevideos_home_sections,
            sectionsHint = R.string.bestbondagevideos_home_sections_hint,
            troubleshooting = R.string.bestbondagevideos_troubleshooting,
            clearCookies = R.string.bestbondagevideos_cf_clear,
            cookiesCleared = R.string.bestbondagevideos_cf_cleared,
            reset = R.string.bestbondagevideos_reset_defaults,
        ),
        sections = remember { BestBondageVideosConstants.SECTIONS.map { it.key to it.title } },
        readOrder = { BestBondageVideosSettings.sectionOrder },
        writeOrder = { BestBondageVideosSettings.sectionOrder = it },
        readHidden = { BestBondageVideosSettings.hiddenSections },
        writeHidden = { BestBondageVideosSettings.hiddenSections = it },
        onClearCookies = { BestBondageVideosNetwork.get().clearCookies() },
        onReset = { BestBondageVideosSettings.resetToDefaults() },
    )
}
