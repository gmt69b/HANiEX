package com.yenaly.han1meviewer.SitesHub.JavMost.ui.settings

import com.yenaly.han1meviewer.ui.component.SiteSettingsScaffold
import com.yenaly.han1meviewer.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TextButton
import com.yenaly.han1meviewer.SitesHub.MissAV.ui.home.MissAvSubtitleSettingsRepo
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.yenaly.han1meviewer.SitesHub.JavMost.common.JavMostConstants
import com.yenaly.han1meviewer.SitesHub.JavMost.common.JavMostSettings
import com.yenaly.han1meviewer.SitesHub.JavMost.data.remote.JavMostNetwork
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Restore
import com.yenaly.han1meviewer.ui.component.SettingChoiceDialogItem
import com.yenaly.han1meviewer.ui.component.SettingHintText
import com.yenaly.han1meviewer.ui.component.SettingNavigationItem
import com.yenaly.han1meviewer.ui.component.SettingRadioItem
import com.yenaly.han1meviewer.ui.component.SettingSectionHeader
import com.yenaly.han1meviewer.ui.component.SettingSwitchItem

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JavMostSettingsScreen(onBack: () -> Unit) {
    var quality by remember { mutableStateOf(JavMostSettings.preferredQuality) }
    var fallback by remember { mutableStateOf(JavMostSettings.autoFallback) }
    var cookiesCleared by remember { mutableStateOf(false) }
    var subSource by remember { mutableStateOf(JavMostSettings.subtitleSource) }
    var subLanguage by remember { mutableStateOf(JavMostSettings.subtitleLanguage) }
    var subTranslate by remember { mutableStateOf(JavMostSettings.subtitleTranslate) }
    var showLanguageDialog by remember { mutableStateOf(false) }

    if (showLanguageDialog) {
        AlertDialog(
            onDismissRequest = { showLanguageDialog = false },
            title = { Text(stringResource(R.string.javmost_subtitle_language)) },
            text = {
                LazyColumn {
                    items(MissAvSubtitleSettingsRepo.subtitleCatLanguages, key = { it.code }) { lang ->
                        RadioRow(
                            title = lang.label,
                            selected = subLanguage == lang.code,
                            onClick = {
                                subLanguage = lang.code
                                JavMostSettings.subtitleLanguage = lang.code
                                showLanguageDialog = false
                            },
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showLanguageDialog = false }) { Text(stringResource(R.string.close)) }
            },
        )
    }

    SiteSettingsScaffold(title = stringResource(R.string.site_settings_2, "JavMost"), onBack = onBack) {
        item {
            SettingChoiceDialogItem(
                title = stringResource(R.string.javmost_pref_quality),
                dialogMessage = stringResource(R.string.javmost_pref_quality_hint),
                options = JavMostConstants.QUALITIES.map { it to it },
                selectedValue = quality,
                onSelect = {
                    quality = it
                    JavMostSettings.preferredQuality = it
                },
            )
        }

        item {
            SwitchRow(
                title = stringResource(R.string.javmost_auto_fallback),
                subtitle = stringResource(R.string.javmost_auto_fallback_summary),
                checked = fallback,
                onChange = {
                    fallback = it
                    JavMostSettings.autoFallback = it
                },
            )
        }

        item { SectionHeader(stringResource(R.string.javmost_subtitles)) }
        item {
            HintText(
                stringResource(R.string.javmost_subtitles_hint)
            )
        }
        MissAvSubtitleSettingsRepo.sources.forEach { source ->
            item(key = "subsource_${source.value}") {
                Column {
                    RadioRow(
                        title = source.label,
                        selected = subSource == source.value,
                        onClick = {
                            subSource = source.value
                            JavMostSettings.subtitleSource = source.value
                        },
                    )
                    HintText(source.description)
                }
            }
        }
        if (subSource == MissAvSubtitleSettingsRepo.SOURCE_SUBTITLECAT) {
            item(key = "sublang") {
                SettingNavigationItem(
                    title = stringResource(R.string.javmost_subtitle_language),
                    valueText = MissAvSubtitleSettingsRepo.languageName(subLanguage),
                    onClick = { showLanguageDialog = true },
                )
            }
            item(key = "subtranslate") {
                SwitchRow(
                    title = stringResource(R.string.javmost_subtitle_translate),
                    subtitle = stringResource(R.string.javmost_subtitle_translate_summary),
                    checked = subTranslate,
                    onChange = {
                        subTranslate = it
                        JavMostSettings.subtitleTranslate = it
                    },
                )
            }
        }

        item { SectionHeader(stringResource(R.string.javmost_troubleshooting)) }
        item {
            SettingNavigationItem(
                title = if (cookiesCleared) stringResource(R.string.javmost_cf_cleared)
                else stringResource(R.string.javmost_cf_clear),
                icon = Icons.Filled.CleaningServices,
                onClick = {
                    JavMostNetwork.get().clearCookies()
                    cookiesCleared = true
                },
            )
        }
        item {
            SettingNavigationItem(
                title = stringResource(R.string.javmost_reset_defaults),
                icon = Icons.Filled.Restore,
                onClick = {
                    JavMostSettings.resetToDefaults()
                    quality = JavMostSettings.preferredQuality
                    fallback = JavMostSettings.autoFallback
                    subSource = JavMostSettings.subtitleSource
                    subLanguage = JavMostSettings.subtitleLanguage
                    subTranslate = JavMostSettings.subtitleTranslate
                },
            )
        }
    }
}

@Composable
private fun SectionHeader(text: String) {
    SettingSectionHeader(text)
}

@Composable
private fun HintText(text: String) {
    SettingHintText(text)
}

@Composable
private fun RadioRow(title: String, selected: Boolean, onClick: () -> Unit) {
    SettingRadioItem(title = title, selected = selected, onClick = onClick)
}

@Composable
private fun SwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
) {
    SettingSwitchItem(
        title = title,
        summary = subtitle,
        checked = checked,
        onCheckedChange = onChange,
    )
}
