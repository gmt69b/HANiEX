package com.yenaly.han1meviewer.ui.component

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp

/** The frame of a site settings page: title, back button and a scrolling list. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SiteSettingsScaffold(
    title: String,
    onBack: () -> Unit,
    content: LazyListScope.() -> Unit,
) {
    Scaffold(
        topBar = {
            SiteTopAppBar(
                title = { Text(title) },
                navigationIcon = { SiteBackButton(onClick = onBack) },
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            content = content,
        )
    }
}

/** The texts that each site words for itself. */
class SiteSettingsLabels(
    @StringRes val sections: Int,
    @StringRes val sectionsHint: Int,
    @StringRes val troubleshooting: Int,
    @StringRes val clearCookies: Int,
    @StringRes val cookiesCleared: Int,
    @StringRes val reset: Int,
)

/**
 * Settings of a site whose home sections can be reordered and hidden. A site adds its own
 * rows above ([top]), between sections and troubleshooting ([middle]) or at the end ([bottom]).
 */
@Composable
fun SiteSectionSettingsScreen(
    title: String,
    onBack: () -> Unit,
    labels: SiteSettingsLabels,
    sections: List<Pair<String, String>>,
    readOrder: () -> List<String>,
    writeOrder: (List<String>) -> Unit,
    readHidden: () -> Set<String>,
    writeHidden: (Set<String>) -> Unit,
    onClearCookies: () -> Unit,
    onReset: () -> Unit,
    top: LazyListScope.() -> Unit = {},
    middle: LazyListScope.() -> Unit = {},
    bottom: LazyListScope.() -> Unit = {},
) {
    var cookiesCleared by remember { mutableStateOf(false) }
    var order by remember { mutableStateOf(readOrder()) }
    var hidden by remember { mutableStateOf(readHidden()) }
    val titles = remember(sections) { sections.toMap() }

    fun move(from: Int, to: Int) {
        order = order.toMutableList().apply { add(to, removeAt(from)) }
        writeOrder(order)
    }

    SiteSettingsScaffold(title = title, onBack = onBack) {
        top()
        item { SettingSectionHeader(stringResource(labels.sections)) }
        item { SettingHintText(stringResource(labels.sectionsHint)) }
        order.forEachIndexed { index, key ->
            val name = titles[key] ?: return@forEachIndexed
            item(key = "section_$key") {
                SettingActionItem(title = name) {
                    IconButton(onClick = { move(index, index - 1) }, enabled = index > 0) {
                        Icon(Icons.Filled.ArrowUpward, contentDescription = null)
                    }
                    IconButton(onClick = { move(index, index + 1) }, enabled = index < order.lastIndex) {
                        Icon(Icons.Filled.ArrowDownward, contentDescription = null)
                    }
                    PawSwitch(
                        checked = key !in hidden,
                        onCheckedChange = { on ->
                            hidden = if (on) hidden - key else hidden + key
                            writeHidden(hidden)
                        },
                        modifier = Modifier.padding(start = 4.dp, end = 8.dp),
                    )
                }
            }
        }
        middle()
        item { SettingSectionHeader(stringResource(labels.troubleshooting)) }
        item {
            SettingNavigationItem(
                title = stringResource(if (cookiesCleared) labels.cookiesCleared else labels.clearCookies),
                icon = Icons.Filled.CleaningServices,
                onClick = {
                    onClearCookies()
                    cookiesCleared = true
                },
            )
        }
        item {
            SettingNavigationItem(
                title = stringResource(labels.reset),
                icon = Icons.Filled.Restore,
                onClick = {
                    onReset()
                    order = readOrder()
                    hidden = readHidden()
                },
            )
        }
        bottom()
    }
}
