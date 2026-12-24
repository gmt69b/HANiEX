package com.yenaly.han1meviewer.SitesHub.Thotvid.ui.settings

import com.yenaly.han1meviewer.ui.component.SiteSettingsLabels
import com.yenaly.han1meviewer.ui.component.SiteSectionSettingsScreen
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.yenaly.han1meviewer.SitesHub.Thotvid.common.ThotvidConstants
import com.yenaly.han1meviewer.SitesHub.Thotvid.common.ThotvidSettings
import com.yenaly.han1meviewer.SitesHub.Thotvid.data.remote.ThotvidNetwork
import com.yenaly.han1meviewer.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThotvidSettingsScreen(onBack: () -> Unit) {
    SiteSectionSettingsScreen(
        title = stringResource(R.string.site_settings_2, "Thotvid"),
        onBack = onBack,
        labels = SiteSettingsLabels(
            sections = R.string.thotvid_home_sections,
            sectionsHint = R.string.thotvid_home_sections_hint,
            troubleshooting = R.string.thotvid_troubleshooting,
            clearCookies = R.string.thotvid_cf_clear,
            cookiesCleared = R.string.thotvid_cf_cleared,
            reset = R.string.thotvid_reset_defaults,
        ),
        sections = remember { ThotvidConstants.SECTIONS.map { it.key to it.title } },
        readOrder = { ThotvidSettings.sectionOrder },
        writeOrder = { ThotvidSettings.sectionOrder = it },
        readHidden = { ThotvidSettings.hiddenSections },
        writeHidden = { ThotvidSettings.hiddenSections = it },
        onClearCookies = { ThotvidNetwork.get().clearCookies() },
        onReset = { ThotvidSettings.resetToDefaults() },
    )
}
