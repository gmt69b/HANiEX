package com.yenaly.han1meviewer.SitesHub.FuckingSession.ui.settings

import com.yenaly.han1meviewer.ui.component.SiteSettingsLabels
import com.yenaly.han1meviewer.ui.component.SiteSectionSettingsScreen
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.yenaly.han1meviewer.SitesHub.FuckingSession.common.FuckingSessionConstants
import com.yenaly.han1meviewer.SitesHub.FuckingSession.common.FuckingSessionHosts
import com.yenaly.han1meviewer.SitesHub.FuckingSession.common.FuckingSessionSettings
import com.yenaly.han1meviewer.SitesHub.FuckingSession.data.remote.FuckingSessionNetwork
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.ui.component.SettingHintText
import com.yenaly.han1meviewer.ui.component.SettingRadioItem
import com.yenaly.han1meviewer.ui.component.SettingSectionHeader

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FuckingSessionSettingsScreen(onBack: () -> Unit) {
    var server by remember { mutableStateOf(FuckingSessionSettings.preferredServer) }

    SiteSectionSettingsScreen(
        title = stringResource(R.string.site_settings_2, "FuckingSession"),
        onBack = onBack,
        labels = SiteSettingsLabels(
            sections = R.string.fuckingsession_home_sections,
            sectionsHint = R.string.fuckingsession_home_sections_hint,
            troubleshooting = R.string.fuckingsession_troubleshooting,
            clearCookies = R.string.fuckingsession_cf_clear,
            cookiesCleared = R.string.fuckingsession_cf_cleared,
            reset = R.string.fuckingsession_reset_defaults,
        ),
        sections = remember { FuckingSessionConstants.SECTIONS.map { it.key to it.title } },
        readOrder = { FuckingSessionSettings.sectionOrder },
        writeOrder = { FuckingSessionSettings.sectionOrder = it },
        readHidden = { FuckingSessionSettings.hiddenSections },
        writeHidden = { FuckingSessionSettings.hiddenSections = it },
        onClearCookies = { FuckingSessionNetwork.get().clearCookies() },
        onReset = {
            FuckingSessionSettings.resetToDefaults()
            server = FuckingSessionSettings.preferredServer
        },
        top = {
            item { SettingSectionHeader(stringResource(R.string.fuckingsession_default_server)) }
            item { SettingHintText(stringResource(R.string.fuckingsession_default_server_hint)) }
            item(key = "server_auto") {
                SettingRadioItem(
                    title = stringResource(R.string.fuckingsession_server_auto),
                    selected = server == FuckingSessionHosts.AUTO,
                    onClick = {
                        server = FuckingSessionHosts.AUTO
                        FuckingSessionSettings.preferredServer = server
                    },
                )
            }
            FuckingSessionHosts.ALL.forEach { host ->
                item(key = "server_${host.id}") {
                    SettingRadioItem(
                        title = host.title,
                        selected = server == host.id,
                        onClick = {
                            server = host.id
                            FuckingSessionSettings.preferredServer = server
                        },
                    )
                }
            }
        },
    )
}
