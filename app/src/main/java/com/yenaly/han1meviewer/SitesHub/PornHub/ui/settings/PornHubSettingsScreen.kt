package com.yenaly.han1meviewer.SitesHub.PornHub.ui.settings

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.ui.unit.dp
import com.yenaly.han1meviewer.ui.component.SettingActionItem
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.yenaly.han1meviewer.SitesHub.PornHub.common.PornHubConstants
import com.yenaly.han1meviewer.SitesHub.PornHub.common.PornHubSettings
import com.yenaly.han1meviewer.SitesHub.PornHub.data.remote.PornHubNetwork
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.ui.component.SettingHintText
import com.yenaly.han1meviewer.ui.component.SettingNavigationItem
import com.yenaly.han1meviewer.ui.component.SettingRadioItem
import com.yenaly.han1meviewer.ui.component.SettingSectionHeader
import com.yenaly.han1meviewer.ui.component.SiteBackButton
import com.yenaly.han1meviewer.ui.component.SiteTopAppBar
import com.yenaly.han1meviewer.ui.component.PawSwitch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PornHubSettingsScreen(onBack: () -> Unit) {
    var cookiesCleared by remember { mutableStateOf(false) }
    var order by remember { mutableStateOf(PornHubSettings.sectionOrder) }
    var hidden by remember { mutableStateOf(PornHubSettings.hiddenSections) }
    var country by remember { mutableStateOf(PornHubSettings.country) }
    val sectionsByKey = remember { PornHubConstants.SECTIONS.associateBy { it.key } }

    Scaffold(
        topBar = {
            SiteTopAppBar(
                title = { Text(stringResource(R.string.site_settings_2, "Pornhub")) },
                navigationIcon = { SiteBackButton(onClick = onBack) },
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            item { SettingSectionHeader(stringResource(R.string.pornhub_home_sections)) }
            item { SettingHintText(stringResource(R.string.pornhub_home_sections_hint)) }
            order.forEachIndexed { index, key ->
                val section = sectionsByKey[key] ?: return@forEachIndexed
                item(key = "section_$key") {
                    SettingActionItem(title = section.title) {
                        IconButton(
                            onClick = {
                                order = order.toMutableList().apply { add(index - 1, removeAt(index)) }
                                PornHubSettings.sectionOrder = order
                            },
                            enabled = index > 0,
                        ) { Icon(Icons.Filled.ArrowUpward, contentDescription = null) }
                        IconButton(
                            onClick = {
                                order = order.toMutableList().apply { add(index + 1, removeAt(index)) }
                                PornHubSettings.sectionOrder = order
                            },
                            enabled = index < order.lastIndex,
                        ) { Icon(Icons.Filled.ArrowDownward, contentDescription = null) }
                        PawSwitch(
                            checked = key !in hidden,
                            onCheckedChange = { on ->
                                hidden = if (on) hidden - key else hidden + key
                                PornHubSettings.hiddenSections = hidden
                            },
                            modifier = Modifier.padding(start = 4.dp, end = 8.dp),
                        )
                    }
                }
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

            item { SettingSectionHeader(stringResource(R.string.pornhub_troubleshooting)) }
            item {
                SettingNavigationItem(
                    title = if (cookiesCleared) stringResource(R.string.pornhub_cookies_cleared)
                    else stringResource(R.string.pornhub_clear_cookies),
                    icon = Icons.Filled.CleaningServices,
                    onClick = {
                        com.yenaly.han1meviewer.SitesHub.PornHub.common.PornHubAuth.signOut()
                        PornHubNetwork.get().ensureCookies()
                        cookiesCleared = true
                    },
                )
            }
            item {
                SettingNavigationItem(
                    title = stringResource(R.string.pornhub_reset_defaults),
                    icon = Icons.Filled.Restore,
                    onClick = {
                        PornHubSettings.resetToDefaults()
                        order = PornHubSettings.sectionOrder
                        hidden = PornHubSettings.hiddenSections
                    },
                )
            }
        }
    }
}
