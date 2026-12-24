package com.yenaly.han1meviewer.SitesHub.XXXTube.ui.settings

import com.yenaly.han1meviewer.ui.component.SiteSettingsLabels
import com.yenaly.han1meviewer.ui.component.SiteSectionSettingsScreen
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.yenaly.han1meviewer.SitesHub.XXXTube.common.XXXTubeConstants
import com.yenaly.han1meviewer.SitesHub.XXXTube.common.XXXTubeSettings
import com.yenaly.han1meviewer.SitesHub.XXXTube.data.remote.XXXTubeNetwork
import com.yenaly.han1meviewer.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun XXXTubeSettingsScreen(onBack: () -> Unit) {
    SiteSectionSettingsScreen(
        title = stringResource(R.string.site_settings_2, "X-X-X.tube"),
        onBack = onBack,
        labels = SiteSettingsLabels(
            sections = R.string.xxxtube_home_sections,
            sectionsHint = R.string.xxxtube_home_sections_hint,
            troubleshooting = R.string.xxxtube_troubleshooting,
            clearCookies = R.string.xxxtube_cf_clear,
            cookiesCleared = R.string.xxxtube_cf_cleared,
            reset = R.string.xxxtube_reset_defaults,
        ),
        sections = remember { XXXTubeConstants.SECTIONS.map { it.key to it.title } },
        readOrder = { XXXTubeSettings.sectionOrder },
        writeOrder = { XXXTubeSettings.sectionOrder = it },
        readHidden = { XXXTubeSettings.hiddenSections },
        writeHidden = { XXXTubeSettings.hiddenSections = it },
        onClearCookies = { XXXTubeNetwork.get().clearCookies() },
        onReset = { XXXTubeSettings.resetToDefaults() },
    )
}
