package com.yenaly.han1meviewer.SitesHub.XFetish.ui.settings

import com.yenaly.han1meviewer.ui.component.SiteSettingsLabels
import com.yenaly.han1meviewer.ui.component.SiteSectionSettingsScreen
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.yenaly.han1meviewer.SitesHub.XFetish.common.XFetishConstants
import com.yenaly.han1meviewer.SitesHub.XFetish.common.XFetishSettings
import com.yenaly.han1meviewer.SitesHub.XFetish.data.remote.XFetishNetwork
import com.yenaly.han1meviewer.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun XFetishSettingsScreen(onBack: () -> Unit) {
    SiteSectionSettingsScreen(
        title = stringResource(R.string.site_settings_2, "X-Fetish"),
        onBack = onBack,
        labels = SiteSettingsLabels(
            sections = R.string.xfetish_home_sections,
            sectionsHint = R.string.xfetish_home_sections_hint,
            troubleshooting = R.string.xfetish_troubleshooting,
            clearCookies = R.string.xfetish_cf_clear,
            cookiesCleared = R.string.xfetish_cf_cleared,
            reset = R.string.xfetish_reset_defaults,
        ),
        sections = remember { XFetishConstants.SECTIONS.map { it.key to it.title } },
        readOrder = { XFetishSettings.sectionOrder },
        writeOrder = { XFetishSettings.sectionOrder = it },
        readHidden = { XFetishSettings.hiddenSections },
        writeHidden = { XFetishSettings.hiddenSections = it },
        onClearCookies = { XFetishNetwork.get().clearCookies() },
        onReset = { XFetishSettings.resetToDefaults() },
    )
}
