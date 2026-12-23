package com.yenaly.han1meviewer.extensions

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.util.translation.AppTranslation
import com.yenaly.han1meviewer.ui.navigation.CrossSiteNavigator

private data class Row1(val source: String, val text: String, val time: Long, val kind: String, val from: String, val delete: () -> Unit, val edit: (String) -> Unit)

/** One history for extensions and every site, filtered by origin and kind. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TranslationHistoryDialog(site: String? = null, onClose: () -> Unit) {
    var editing by remember { mutableStateOf<Row1?>(null) }
    var draft by remember { mutableStateOf("") }
    val context = LocalContext.current
    ExtensionTranslation.init(context)
    var query by remember { mutableStateOf("") }
    var from by remember { mutableStateOf("") }
    var kind by remember { mutableStateOf("") }
    val extensions = stringResource(R.string.ext_title)
    val all = stringResource(R.string.rouvideo_tr_filter_all)
    val kindNames = mapOf(
        "" to all,
        "tag" to stringResource(R.string.rouvideo_tr_tags),
        "title" to stringResource(R.string.rouvideo_tr_titles),
        "desc" to stringResource(R.string.rouvideo_tr_descriptions),
        "comment" to stringResource(R.string.rouvideo_tr_comments),
    )
    val own = ExtensionTranslation.history.filter { site == null || site in it.sites }.map { e ->
        Row1(
            e.source, e.text, e.time, e.kind, extensions,
            { ExtensionTranslation.delete(e.source) }, { ExtensionTranslation.edit(e.source, it) },
        )
    }
    // Inside an extension only its own entries are listed.
    val entries = own + if (site != null) emptyList() else AppTranslation.SUPPORTED_SITES.flatMap { siteType ->
        val label = CrossSiteNavigator.instance().siteLabel(siteType)
        AppTranslation.instance().snapshot(siteType).map { e ->
            Row1(
                e.source, e.text, e.time, e.kind.name.lowercase(), label,
                { AppTranslation.instance().delete(e) }, { AppTranslation.instance().edit(e, it) },
            )
        }
    }
    val origins = entries.map { it.from }.distinct().sorted()
    val rows = entries.filter {
        (from.isEmpty() || it.from == from) && (kind.isEmpty() || it.kind == kind) &&
            (it.source.contains(query, true) || it.text.contains(query, true))
    }.sortedByDescending { it.time }

    Dialog(onClose, DialogProperties(usePlatformDefaultWidth = false)) {
        editing?.let { row ->
            AlertDialog(
                onDismissRequest = { editing = null },
                title = { Text(row.from) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(row.source, style = MaterialTheme.typography.bodySmall)
                        OutlinedTextField(draft, { draft = it }, Modifier.fillMaxWidth())
                    }
                },
                confirmButton = {
                    TextButton(onClick = { row.edit(draft); editing = null }, enabled = draft.isNotBlank()) {
                        Text(stringResource(R.string.ext_save))
                    }
                },
                dismissButton = { TextButton(onClick = { editing = null }) { Text(stringResource(R.string.ext_done)) } },
            )
        }
        Scaffold(topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.ext_translate_history)) },
                navigationIcon = { IconButton(onClose) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.ext_back)) } },
            )
        }) { padding ->
            Column(Modifier.fillMaxSize().padding(padding)) {
                OutlinedTextField(
                    query, { query = it }, Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    placeholder = { Text(stringResource(R.string.ext_search)) }, singleLine = true,
                    shape = MaterialTheme.shapes.extraLarge,
                    trailingIcon = { if (query.isNotEmpty()) IconButton({ query = "" }) { Icon(Icons.Default.Close, null) } },
                )
                if (site == null) LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(listOf("") + origins) {
                        FilterChip(from == it, { from = it }, { Text(it.ifEmpty { all }) })
                    }
                }
                LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(kindNames.keys.toList()) {
                        FilterChip(kind == it, { kind = it }, { Text(kindNames.getValue(it)) })
                    }
                }
                HorizontalDivider()
                if (rows.isEmpty()) Text(stringResource(R.string.ext_empty), Modifier.padding(24.dp))
                LazyColumn(Modifier.weight(1f)) {
                    items(rows) { row ->
                        ListItem(
                            content = { Text(row.text) },
                            supportingContent = { Text("${row.source}\n${row.from} · ${kindNames[row.kind].orEmpty()}") },
                            trailingContent = {
                                IconButton(row.delete) { Icon(Icons.Default.Delete, stringResource(R.string.ext_clear_history)) }
                            },
                            modifier = Modifier.clickable { editing = row; draft = row.text },
                        )
                        HorizontalDivider()
                    }
                }
            }
        }
    }
}
