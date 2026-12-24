package com.yenaly.han1meviewer.SitesHub.PornOne.ui.settings

import com.yenaly.han1meviewer.ui.component.SiteSettingsLabels
import com.yenaly.han1meviewer.ui.component.SiteSectionSettingsScreen
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.yenaly.han1meviewer.SitesHub.PornOne.common.PornOneConstants
import com.yenaly.han1meviewer.SitesHub.PornOne.common.PornOneSettings
import com.yenaly.han1meviewer.SitesHub.PornOne.data.remote.PornOneNetwork
import com.yenaly.han1meviewer.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PornOneSettingsScreen(onBack: () -> Unit) {
    SiteSectionSettingsScreen(
        title = stringResource(R.string.site_settings_2, "PornOne"),
        onBack = onBack,
        labels = SiteSettingsLabels(
            sections = R.string.pornone_home_sections,
            sectionsHint = R.string.pornone_home_sections_hint,
            troubleshooting = R.string.pornone_troubleshooting,
            clearCookies = R.string.pornone_cf_clear,
            cookiesCleared = R.string.pornone_cf_cleared,
            reset = R.string.pornone_reset_defaults,
        ),
        sections = remember { PornOneConstants.SECTIONS.map { it.key to it.title } },
        readOrder = { PornOneSettings.sectionOrder },
        writeOrder = { PornOneSettings.sectionOrder = it },
        readHidden = { PornOneSettings.hiddenSections },
        writeHidden = { PornOneSettings.hiddenSections = it },
        onClearCookies = { PornOneNetwork.get().clearCookies() },
        onReset = { PornOneSettings.resetToDefaults() },
    )
}
