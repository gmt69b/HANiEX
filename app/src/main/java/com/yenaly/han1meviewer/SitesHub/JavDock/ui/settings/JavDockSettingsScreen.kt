package com.yenaly.han1meviewer.SitesHub.JavDock.ui.settings

import com.yenaly.han1meviewer.ui.component.SiteSettingsLabels
import com.yenaly.han1meviewer.ui.component.SiteSectionSettingsScreen
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.yenaly.han1meviewer.SitesHub.JavDock.common.JavDockConstants
import com.yenaly.han1meviewer.SitesHub.JavDock.common.JavDockSettings
import com.yenaly.han1meviewer.SitesHub.JavDock.data.remote.JavDockNetwork
import com.yenaly.han1meviewer.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JavDockSettingsScreen(onBack: () -> Unit) {
    SiteSectionSettingsScreen(
        title = stringResource(R.string.site_settings_2, "X-X-X.tube"),
        onBack = onBack,
        labels = SiteSettingsLabels(
            sections = R.string.javdock_home_sections,
            sectionsHint = R.string.javdock_home_sections_hint,
            troubleshooting = R.string.javdock_troubleshooting,
            clearCookies = R.string.javdock_cf_clear,
            cookiesCleared = R.string.javdock_cf_cleared,
            reset = R.string.javdock_reset_defaults,
        ),
        sections = remember { JavDockConstants.SECTIONS.map { it.key to it.title } },
        readOrder = { JavDockSettings.sectionOrder },
        writeOrder = { JavDockSettings.sectionOrder = it },
        readHidden = { JavDockSettings.hiddenSections },
        writeHidden = { JavDockSettings.hiddenSections = it },
        onClearCookies = { JavDockNetwork.get().clearCookies() },
        onReset = { JavDockSettings.resetToDefaults() },
    )
}
