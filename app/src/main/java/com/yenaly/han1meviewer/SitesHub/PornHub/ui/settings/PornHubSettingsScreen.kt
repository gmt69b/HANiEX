package com.yenaly.han1meviewer.SitesHub.PornHub.ui.settings

import com.yenaly.han1meviewer.ui.component.SiteSettingsLabels
import com.yenaly.han1meviewer.ui.component.SiteSectionSettingsScreen
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.yenaly.han1meviewer.SitesHub.PornHub.common.PornHubConstants
import com.yenaly.han1meviewer.SitesHub.PornHub.common.PornHubSettings
import com.yenaly.han1meviewer.SitesHub.PornHub.data.remote.PornHubNetwork
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.ui.component.SettingHintText
import com.yenaly.han1meviewer.ui.component.SettingRadioItem
import com.yenaly.han1meviewer.ui.component.SettingSwitchItem
import com.yenaly.han1meviewer.ui.component.SettingSectionHeader

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PornHubSettingsScreen(onBack: () -> Unit) {
    var country by remember { mutableStateOf(PornHubSettings.country) }
    var showMostReplayed by remember { mutableStateOf(PornHubSettings.showMostReplayed) }
    var showChapters by remember { mutableStateOf(PornHubSettings.showChapters) }
    var showSubtitles by remember { mutableStateOf(PornHubSettings.showSubtitles) }
    var showComments by remember { mutableStateOf(PornHubSettings.showComments) }
    var showRelated by remember { mutableStateOf(PornHubSettings.showRelated) }

    SiteSectionSettingsScreen(
        title = stringResource(R.string.site_settings_2, "Pornhub"),
        onBack = onBack,
        labels = SiteSettingsLabels(
            sections = R.string.pornhub_home_sections,
            sectionsHint = R.string.pornhub_home_sections_hint,
            troubleshooting = R.string.pornhub_troubleshooting,
            clearCookies = R.string.pornhub_clear_cookies,
            cookiesCleared = R.string.pornhub_cookies_cleared,
            reset = R.string.pornhub_reset_defaults,
        ),
        sections = remember { PornHubConstants.SECTIONS.map { it.key to it.title } },
        readOrder = { PornHubSettings.sectionOrder },
        writeOrder = { PornHubSettings.sectionOrder = it },
        readHidden = { PornHubSettings.hiddenSections },
        writeHidden = { PornHubSettings.hiddenSections = it },
        onClearCookies = {
            com.yenaly.han1meviewer.SitesHub.PornHub.common.PornHubAuth.signOut()
            PornHubNetwork.get().ensureCookies()
        },
        onReset = {
            PornHubSettings.resetToDefaults()
            showMostReplayed = PornHubSettings.showMostReplayed
            showChapters = PornHubSettings.showChapters
            showSubtitles = PornHubSettings.showSubtitles
            showComments = PornHubSettings.showComments
            showRelated = PornHubSettings.showRelated
        },
        middle = {
            item { SettingSectionHeader(stringResource(R.string.pornhub_video_page_title)) }
            item { SettingHintText(stringResource(R.string.pornhub_video_page_hint)) }
            item {
                SettingSwitchItem(
                    title = stringResource(R.string.pornhub_show_most_replayed),
                    summary = stringResource(R.string.pornhub_show_most_replayed_summary),
                    checked = showMostReplayed,
                    onCheckedChange = {
                        showMostReplayed = it
                        PornHubSettings.showMostReplayed = it
                    },
                )
            }
            item {
                SettingSwitchItem(
                    title = stringResource(R.string.pornhub_show_chapters),
                    summary = stringResource(R.string.pornhub_show_chapters_summary),
                    checked = showChapters,
                    onCheckedChange = {
                        showChapters = it
                        PornHubSettings.showChapters = it
                    },
                )
            }
            item {
                SettingSwitchItem(
                    title = stringResource(R.string.pornhub_show_subtitles),
                    checked = showSubtitles,
                    onCheckedChange = {
                        showSubtitles = it
                        PornHubSettings.showSubtitles = it
                    },
                )
            }
            item {
                SettingSwitchItem(
                    title = stringResource(R.string.pornhub_show_comments),
                    checked = showComments,
                    onCheckedChange = {
                        showComments = it
                        PornHubSettings.showComments = it
                    },
                )
            }
            item {
                SettingSwitchItem(
                    title = stringResource(R.string.pornhub_show_related),
                    checked = showRelated,
                    onCheckedChange = {
                        showRelated = it
                        PornHubSettings.showRelated = it
                    },
                )
            }
            item { SettingSectionHeader(stringResource(R.string.pornhub_country_title)) }
            item { SettingHintText(stringResource(R.string.pornhub_country_hint)) }
            PornHubConstants.COUNTRIES.forEach { (code, name) ->
                item(key = "country_$code") {
                    SettingRadioItem(
                        title = name,
                        selected = country == code,
                        onClick = {
                            country = code
                            com.yenaly.han1meviewer.SitesHub.PornHub.data.remote.PornHubNetwork.get().applyCountry(code)
                        },
                    )
                }
            }
        },
    )
}
