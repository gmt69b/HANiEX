package com.yenaly.han1meviewer.SitesHub.XXXParodyHD.ui.settings

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SitesHub.XXXParodyHD.common.XXXParodyHDConstants
import com.yenaly.han1meviewer.SitesHub.XXXParodyHD.common.XXXParodyHDSettings
import com.yenaly.han1meviewer.SitesHub.XXXParodyHD.data.remote.XXXParodyHDNetwork
import com.yenaly.han1meviewer.ui.component.SiteSectionSettingsScreen
import com.yenaly.han1meviewer.ui.component.SiteSettingsLabels

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun XXXParodyHDSettingsScreen(onBack: () -> Unit) {
    SiteSectionSettingsScreen(
        title = stringResource(R.string.site_settings_2, "XXXParodyHD"),
        onBack = onBack,
        labels = SiteSettingsLabels(
            sections = R.string.xxxparodyhd_home_sections,
            sectionsHint = R.string.xxxparodyhd_home_sections_hint,
            troubleshooting = R.string.xxxparodyhd_troubleshooting,
            clearCookies = R.string.xxxparodyhd_cf_clear,
            cookiesCleared = R.string.xxxparodyhd_cf_cleared,
            reset = R.string.xxxparodyhd_reset_defaults,
        ),
        sections = remember { XXXParodyHDConstants.SECTIONS.map { it.key to it.title } },
        readOrder = { XXXParodyHDSettings.sectionOrder },
        writeOrder = { XXXParodyHDSettings.sectionOrder = it },
        readHidden = { XXXParodyHDSettings.hiddenSections },
        writeHidden = { XXXParodyHDSettings.hiddenSections = it },
        onClearCookies = { XXXParodyHDNetwork.get().clearCookies() },
        onReset = { XXXParodyHDSettings.resetToDefaults() },
    )
}
