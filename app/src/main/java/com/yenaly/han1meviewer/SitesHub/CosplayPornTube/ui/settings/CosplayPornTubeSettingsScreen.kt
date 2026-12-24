package com.yenaly.han1meviewer.SitesHub.CosplayPornTube.ui.settings

import com.yenaly.han1meviewer.ui.component.SiteSettingsLabels
import com.yenaly.han1meviewer.ui.component.SiteSectionSettingsScreen
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.yenaly.han1meviewer.SitesHub.CosplayPornTube.common.CosplayPornTubeConstants
import com.yenaly.han1meviewer.SitesHub.CosplayPornTube.common.CosplayPornTubeSettings
import com.yenaly.han1meviewer.SitesHub.CosplayPornTube.data.remote.CosplayPornTubeNetwork
import com.yenaly.han1meviewer.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CosplayPornTubeSettingsScreen(onBack: () -> Unit) {
    SiteSectionSettingsScreen(
        title = stringResource(R.string.site_settings_2, "CosplayPornTube"),
        onBack = onBack,
        labels = SiteSettingsLabels(
            sections = R.string.cosplayporntube_home_sections,
            sectionsHint = R.string.cosplayporntube_home_sections_hint,
            troubleshooting = R.string.cosplayporntube_troubleshooting,
            clearCookies = R.string.cosplayporntube_cf_clear,
            cookiesCleared = R.string.cosplayporntube_cf_cleared,
            reset = R.string.cosplayporntube_reset_defaults,
        ),
        sections = remember { CosplayPornTubeConstants.SECTIONS.map { it.key to it.title } },
        readOrder = { CosplayPornTubeSettings.sectionOrder },
        writeOrder = { CosplayPornTubeSettings.sectionOrder = it },
        readHidden = { CosplayPornTubeSettings.hiddenSections },
        writeHidden = { CosplayPornTubeSettings.hiddenSections = it },
        onClearCookies = { CosplayPornTubeNetwork.get().clearCookies() },
        onReset = { CosplayPornTubeSettings.resetToDefaults() },
    )
}
