package com.yenaly.han1meviewer.SitesHub.PornHoarder.ui.settings

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SitesHub.PornHoarder.common.PornHoarderConstants
import com.yenaly.han1meviewer.SitesHub.PornHoarder.common.PornHoarderSettings
import com.yenaly.han1meviewer.SitesHub.PornHoarder.common.PornHoarderAuth
import com.yenaly.han1meviewer.ui.component.SiteSectionSettingsScreen
import com.yenaly.han1meviewer.ui.component.SiteSettingsLabels

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PornHoarderSettingsScreen(onBack: () -> Unit) {
    SiteSectionSettingsScreen(
        title = stringResource(R.string.site_settings_2, "PornHoarder"),
        onBack = onBack,
        labels = SiteSettingsLabels(
            sections = R.string.pornhoarder_home_sections,
            sectionsHint = R.string.pornhoarder_home_sections_hint,
            troubleshooting = R.string.pornhoarder_troubleshooting,
            clearCookies = R.string.pornhoarder_cf_clear,
            cookiesCleared = R.string.pornhoarder_cf_cleared,
            reset = R.string.pornhoarder_reset_defaults,
        ),
        sections = remember(PornHoarderConstants.BASE_URL) {
            PornHoarderConstants.SECTIONS.map { it.key to it.title }
        },
        readOrder = { PornHoarderSettings.sectionOrder },
        writeOrder = { PornHoarderSettings.sectionOrder = it },
        readHidden = { PornHoarderSettings.hiddenSections },
        writeHidden = { PornHoarderSettings.hiddenSections = it },
        onClearCookies = { PornHoarderAuth.logout() },
        onReset = { PornHoarderSettings.resetToDefaults() },
    )
}
