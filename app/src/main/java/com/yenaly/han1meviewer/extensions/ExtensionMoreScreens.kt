package com.yenaly.han1meviewer.extensions

import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Icon
import androidx.compose.material3.Button
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.yenaly.han1meviewer.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

private fun openLink(context: Context, url: String) {
    val scheme = url.substringBefore(':').lowercase()
    if (scheme !in listOf("http", "https", "ftp", "magnet", "ed2k", "thunder")) return
    val _ = runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
}

/** OptionEditor plus `dynamic` choices, reloaded when a parent selection changes. */
@Composable
internal fun FilterEditor(
    model: ExtensionViewModel,
    definitions: List<JsonObject>,
    values: MutableMap<String, JsonElement>,
    searching: Boolean,
) {
    val loaded = remember { mutableStateMapOf<String, JsonArray>() }
    definitions.filter { it.flag("dynamic") }.forEach { definition ->
        val key = definition.str("key")
        val parents = definition.strings("dependsOn").mapNotNull { parent ->
            val value = values[parent]
                ?: definitions.firstOrNull { it.str("key") == parent }?.get("default")
            value?.takeIf { it.text().isNotBlank() }?.let { parent to it }
        }.toMap()
        val word = if (definition.flag("keywordDependent")) model.keyword else ""
        LaunchedEffect(key, parents, word) {
            loaded.remove(key)
            if (parents.size < definition.strings("dependsOn").size) return@LaunchedEffect
            val choices = model.filterChoices(key, JsonObject(parents), searching) ?: return@LaunchedEffect
            loaded[key] = choices
            val current = values[key]
            if (current != null && choices.none { it.obj()?.get("value") == current }) values.remove(key)
        }
    }
    OptionEditor(
        definitions.map { d -> loaded[d.str("key")]?.let { JsonObject(d + ("values" to it)) } ?: d },
        values,
        model::tr,
    )
}

@Composable
internal fun Suggestions(model: ExtensionViewModel, onPick: () -> Unit) {
    var found by remember { mutableStateOf<List<JsonObject>>(emptyList()) }
    var picked by remember { mutableStateOf("") }
    LaunchedEffect(model.keyword) {
        found = emptyList()
        val word = model.keyword
        if (!model.can("searchSuggestions") || word.isBlank() || word == picked) return@LaunchedEffect
        delay(400)
        found = model.suggestions(word)
    }
    if (found.isNotEmpty()) LazyRow(
        contentPadding = PaddingValues(horizontal = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(found.take(20)) { item ->
            SuggestionChip(
                onClick = {
                    picked = item.str("keyword")
                    model.keyword = picked
                    found = emptyList()
                    onPick()
                },
                label = { Text(translated(item.str("label").ifBlank { item.str("keyword") }, "title")) },
            )
        }
    }
}

/** Metadata-only sources: facts, preview images and magnet links. No playback. */
@Composable
internal fun InfoScreen(model: ExtensionViewModel, screen: Screen.Info) {
    val context = LocalContext.current
    val data = screen.data.value
    if (data == null) {
        StateMessage(screen.data.loading, screen.data.error, false, { model.loadInfo(screen) })
        return
    }
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            AsyncImage(
                model = data.str("cover").ifBlank { null }, contentDescription = data.str("title"),
                imageLoader = model.imageLoader, modifier = Modifier.fillMaxWidth().heightIn(max = 320.dp),
            )
            Text(translated(data.str("title"), "title"), style = MaterialTheme.typography.titleLarge)
            SelectionContainer {
                Text(
                    listOf("code", "releaseDate", "duration", "director", "studio", "publisher", "series", "rating")
                        .map { data.str(it) }.plus(data.strings("actors").joinToString())
                        .plus(data.strings("tags").joinToString())
                        .filter { it.isNotBlank() }.joinToString("\n"),
                )
            }
            Text(translated(data.str("description"), "desc"))
        }
        items(data.arr("images")) { image ->
            val url = image.obj()?.str("url") ?: image.text()
            if (UrlPolicy.isPublicHttps(url)) AsyncImage(
                model = url, contentDescription = null, imageLoader = model.imageLoader,
                modifier = Modifier.fillMaxWidth().heightIn(max = 320.dp),
            )
        }
        items(screen.magnets.value) { magnet ->
            ListItem(
                content = { Text(translated(magnet.str("name"), "title")) },
                supportingContent = {
                    Text(listOf(magnet.str("size"), magnet.str("date")).filter { it.isNotBlank() }.joinToString(" · "))
                },
                modifier = Modifier.clickable {
                    val url = magnet.str("url")
                    if (url.startsWith("magnet:")) openLink(context, url)
                },
            )
        }
        item { StateMessage(screen.magnets.loading, screen.magnets.error, false, { model.loadMagnets(screen) }) }
    }
}

/** Game downloads and HTML online games. */
@Composable
internal fun GameActions(model: ExtensionViewModel, detail: JsonObject) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val id = detail.str("id")
    var resources by remember(id) { mutableStateOf<List<JsonObject>>(emptyList()) }
    var result by remember(id) { mutableStateOf<JsonObject?>(null) }
    var confirm by remember(id) { mutableStateOf<Triple<String, String, String>?>(null) }

    fun resolve(resource: String, channel: String) = scope.launch {
        val found = model.resolveResource(id, resource, channel) ?: return@launch
        if (found.str("kind") == "direct") model.downloadFile(context.applicationContext, found)
        result = found
    }

    Column {
        if (model.can("onlineGame")) Button(
            onClick = { model.playGame(id) },
            enabled = !model.resolving,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(Icons.Default.PlayArrow, null)
            Text(stringResource(R.string.ext_play_game))
        }
        if (model.can("gameResources")) TextButton(onClick = {
            scope.launch { resources = model.gameResources(id) }
        }) { Text(stringResource(R.string.ext_resources)) }
        resources.forEach { resource ->
            resource.objects("channels").forEach { channel ->
                val label = listOf(
                    resource.str("title"), resource.str("version"),
                    channel.str("label"), channel.str("size"),
                ).filter { it.isNotBlank() }.joinToString(" · ")
                TextButton(
                    enabled = resource.str("status") != "expired" && channel.str("status") != "expired",
                    onClick = {
                        // Posting a reply needs the user's consent first.
                        if (channel.flag("requiresReply")) {
                            confirm = Triple(channel.str("replyText"), resource.str("id"), channel.str("id"))
                        } else resolve(resource.str("id"), channel.str("id"))
                    },
                ) { Text(label) }
            }
        }
    }
    confirm?.let { (text, resource, channel) ->
        ConfirmDialog(stringResource(R.string.ext_reply_title), text, { resolve(resource, channel) }, { confirm = null })
    }
    result?.let { found ->
        val links = found.strings("urls").ifEmpty { listOf(found.str("url")) }
        AlertDialog(
            onDismissRequest = { result = null },
            confirmButton = { TextButton(onClick = { result = null }) { Text(stringResource(android.R.string.ok)) } },
            text = {
                SelectionContainer {
                    Column(Modifier.verticalScroll(rememberScrollState()).padding(4.dp)) {
                        Text(found.str("filename"))
                        (found.strings("extractionCodes") + found.str("extractionCode") + found.str("archivePassword"))
                            .filter { it.isNotBlank() }.distinct().forEach { Text(it) }
                        if (found.str("kind") == "external") links.forEach { url ->
                            Text(url, Modifier.clickable { openLink(context, url) }.padding(vertical = 8.dp))
                        } else Text(stringResource(R.string.ext_download_started))
                    }
                }
            },
        )
    }
}
