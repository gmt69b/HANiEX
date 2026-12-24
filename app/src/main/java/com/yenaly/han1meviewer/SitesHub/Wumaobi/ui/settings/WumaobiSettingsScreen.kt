package com.yenaly.han1meviewer.SitesHub.Wumaobi.ui.settings

import com.yenaly.han1meviewer.ui.component.SiteSettingsLabels
import com.yenaly.han1meviewer.ui.component.SiteSectionSettingsScreen
import com.yenaly.han1meviewer.ui.component.SettingChoiceDialogItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.yenaly.han1meviewer.SitesHub.Wumaobi.common.WumaobiConstants
import com.yenaly.han1meviewer.SitesHub.Wumaobi.common.WumaobiSettings
import com.yenaly.han1meviewer.SitesHub.Wumaobi.data.remote.WumaobiNetwork
import com.yenaly.han1meviewer.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WumaobiSettingsScreen(onBack: () -> Unit) {
    var quality by remember { mutableStateOf(WumaobiSettings.preferredQuality) }

    SiteSectionSettingsScreen(
        title = stringResource(R.string.site_settings_2, "Wumaobi"),
        onBack = onBack,
        labels = SiteSettingsLabels(
            sections = R.string.wumaobi_home_sections,
            sectionsHint = R.string.wumaobi_home_sections_hint,
            troubleshooting = R.string.wumaobi_troubleshooting,
            clearCookies = R.string.wumaobi_cf_clear,
            cookiesCleared = R.string.wumaobi_cf_cleared,
            reset = R.string.wumaobi_reset_defaults,
        ),
        sections = remember { WumaobiConstants.SECTIONS.map { it.key to it.title } },
        readOrder = { WumaobiSettings.sectionOrder },
        writeOrder = { WumaobiSettings.sectionOrder = it },
        readHidden = { WumaobiSettings.hiddenSections },
        writeHidden = { WumaobiSettings.hiddenSections = it },
        onClearCookies = { WumaobiNetwork.get().clearCookies() },
        onReset = {
            WumaobiSettings.resetToDefaults()
            quality = WumaobiSettings.preferredQuality
        },
        middle = {
            item {
                SettingChoiceDialogItem(
                    title = stringResource(R.string.wumaobi_pref_quality),
                    dialogMessage = stringResource(R.string.wumaobi_pref_quality_hint),
                    options = WumaobiConstants.QUALITIES.map { it to it },
                    selectedValue = quality,
                    onSelect = {
                        quality = it
                        WumaobiSettings.preferredQuality = it
                    },
                )
            }
        },
    )
}
