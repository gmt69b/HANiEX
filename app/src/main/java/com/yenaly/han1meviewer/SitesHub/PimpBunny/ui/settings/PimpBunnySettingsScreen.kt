package com.yenaly.han1meviewer.SitesHub.PimpBunny.ui.settings

import com.yenaly.han1meviewer.ui.component.SiteSettingsLabels
import com.yenaly.han1meviewer.ui.component.SiteSectionSettingsScreen
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.yenaly.han1meviewer.SitesHub.PimpBunny.common.PimpBunnyConstants
import com.yenaly.han1meviewer.SitesHub.PimpBunny.common.PimpBunnySettings
import com.yenaly.han1meviewer.SitesHub.PimpBunny.data.remote.PimpBunnyNetwork
import com.yenaly.han1meviewer.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PimpBunnySettingsScreen(onBack: () -> Unit) {
    SiteSectionSettingsScreen(
        title = stringResource(R.string.site_settings_2, "PimpBunny"),
        onBack = onBack,
        labels = SiteSettingsLabels(
            sections = R.string.pimpbunny_home_sections,
            sectionsHint = R.string.pimpbunny_home_sections_hint,
            troubleshooting = R.string.pimpbunny_troubleshooting,
            clearCookies = R.string.pimpbunny_cf_clear,
            cookiesCleared = R.string.pimpbunny_cf_cleared,
            reset = R.string.pimpbunny_reset_defaults,
        ),
        sections = remember { PimpBunnyConstants.SECTIONS.map { it.key to it.title } },
        readOrder = { PimpBunnySettings.sectionOrder },
        writeOrder = { PimpBunnySettings.sectionOrder = it },
        readHidden = { PimpBunnySettings.hiddenSections },
        writeHidden = { PimpBunnySettings.hiddenSections = it },
        onClearCookies = { PimpBunnyNetwork.get().clearCookies() },
        onReset = { PimpBunnySettings.resetToDefaults() },
    )
}
