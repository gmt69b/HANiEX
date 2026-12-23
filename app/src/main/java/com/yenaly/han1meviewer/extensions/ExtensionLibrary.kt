package com.yenaly.han1meviewer.extensions

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil3.ImageLoader
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.ui.component.shorts.*
import java.io.File
import java.text.DateFormat
import java.util.Date
import kotlinx.coroutines.*
import kotlinx.serialization.json.*
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request

/** Extension downloads: one folder per item, described by its info.json. */
internal object ExtensionLibrary {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    val running = mutableStateMapOf<String, String>()
    var version by mutableIntStateOf(0)
        private set

    private fun root(context: Context) =
        File(context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: context.filesDir, "extensions")

    fun items(context: Context): List<Pair<File, JsonObject>> =
        root(context).listFiles().orEmpty().mapNotNull { dir ->
            runCatching { dir to ParkJson.parseToJsonElement(File(dir, "info.json").readText()).obj()!! }.getOrNull()
        }.sortedByDescending { it.first.name }

    fun delete(dir: File) {
        dir.deleteRecursively()
        version++
    }

    /** Runs [fill] in a new folder and records it only when everything arrived. */
    private fun save(
        context: Context, source: ExtensionSource, type: String, title: String, page: String,
        fill: suspend (File, (String) -> Unit) -> JsonObject,
    ) {
        val id = System.currentTimeMillis().toString()
        val dir = File(root(context), id)
        running[id] = title
        scope.launch {
            try {
                dir.mkdirs()
                val extra = fill(dir) { running[id] = "$title · $it" }
                val info = mapOf(
                    "title" to title, "site" to source.displayName(), "extension" to source.key,
                    "type" to type, "url" to page, "downloaded" to DateFormat.getDateTimeInstance().format(Date()),
                ).mapValues { JsonPrimitive(it.value) }
                File(dir, "info.json").writeText(JsonObject(info + extra).toString())
                running.remove(id)
                version++
            } catch (e: Exception) {
                dir.deleteRecursively()
                running[id] = "$title · failed: ${e.message ?: e.javaClass.simpleName}"
            }
        }
    }

    private fun fetch(client: OkHttpClient, url: String, headers: Map<String, String>, to: File) {
        if (!UrlPolicy.isPublicHttps(url)) throw ParkException("BLOCKED", "")
        val request = Request.Builder().url(url).apply { headers.forEach { (k, v) -> header(k, v) } }.build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw ParkException("HTTP", "HTTP ${response.code}")
            to.outputStream().use { out -> response.body!!.byteStream().copyTo(out) }
        }
    }

    fun saveVideo(context: Context, net: ExtensionNet, source: ExtensionSource, stream: JsonObject, title: String) {
        val url = stream.str("url")
        val hls = stream.str("format") == "hls" || stream.obj("hls") != null || ".m3u8" in url
        save(context, source, "video", title, url) { dir, progress ->
            val client = net.mediaClient(stream)
            val headers = net.mediaHeaders(stream)
            val name = if (hls) "index.m3u8" else "video.mp4"
            if (hls) saveHls(client, headers, url, dir, progress) else fetch(client, url, headers, File(dir, name))
            JsonObject(mapOf("file" to JsonPrimitive(name)))
        }
    }

    /** Copies the best variant's segments and keys, and points the playlist at them. */
    private fun saveHls(
        client: OkHttpClient, headers: Map<String, String>, url: String, dir: File, progress: (String) -> Unit,
    ) {
        val list = File(dir, "index.m3u8")
        fetch(client, url, headers, list)
        var base = url.toHttpUrl()
        var lines = list.readLines()
        if (lines.any { it.startsWith("#EXT-X-STREAM-INF") }) {
            if (lines.any { it.startsWith("#EXT-X-MEDIA") && "TYPE=AUDIO" in it && "URI=" in it }) {
                throw ParkException("UNSUPPORTED", "separate audio track")
            }
            val best = lines.indices.filter { lines[it].startsWith("#EXT-X-STREAM-INF") }.maxBy {
                Regex("[:,]BANDWIDTH=(\\d+)").find(lines[it])?.groupValues?.get(1)?.toLong() ?: 0L
            }
            base = base.resolve(lines.drop(best + 1).first { it.isNotBlank() && !it.startsWith("#") })!!
            fetch(client, base.toString(), headers, list)
            lines = list.readLines()
        }
        if (lines.none { it == "#EXT-X-ENDLIST" }) throw ParkException("UNSUPPORTED", "live stream")
        if (lines.any { it.startsWith("#EXT-X-BYTERANGE") }) throw ParkException("UNSUPPORTED", "byte ranges")
        val total = lines.count { it.isNotBlank() && !it.startsWith("#") }
        var count = 0
        var done = 0
        fun local(address: String): String {
            val name = "part${count++}"
            fetch(client, base.resolve(address)!!.toString(), headers, File(dir, name))
            return name
        }
        val uri = Regex("URI=\"([^\"]+)\"")
        list.writeText(lines.joinToString("\n") { line ->
            when {
                line.startsWith("#") -> uri.replace(line) { "URI=\"${local(it.groupValues[1])}\"" }
                line.isBlank() -> line
                else -> local(line).also { progress("${++done * 100 / total}%") }
            }
        })
    }

    /** Saves the chapter that is open in the reader, pictures or text. */
    fun saveChapter(context: Context, model: ExtensionViewModel, screen: Screen.Reader) {
        val data = screen.data.value ?: return
        val page = screen.detail.str("url")
        save(context, model.source, if (screen.text) "text" else "images", data.title, page) { dir, progress ->
            if (screen.text) {
                return@save JsonObject(mapOf("paragraphs" to JsonArray(data.paragraphs.map(::JsonPrimitive))))
            }
            val client = model.net.imageClient()
            val saved = data.pages.mapIndexed { index, raw ->
                val current = if (raw.str("url").isNotBlank()) raw else withContext(Dispatchers.Main) {
                    model.resolvePage(screen, index, raw.str("token"), 0)
                }
                val file = File(dir, "page$index")
                val url = current.str("url")
                if (url.startsWith("data:image/")) {
                    file.writeBytes(java.util.Base64.getDecoder().decode(url.substringAfter(',')))
                } else {
                    fetch(client, url, raw.stringMap("headers") + current.stringMap("headers"), file)
                }
                progress("${index + 1}/${data.pages.size}")
                val transform = current["transform"]?.let { mapOf("transform" to it) }.orEmpty()
                JsonObject(mapOf("url" to JsonPrimitive(Uri.fromFile(file).toString())) + transform)
            }
            JsonObject(mapOf("pages" to JsonArray(saved)))
        }
    }
}

/** Saved videos in the app's shorts player: swipe between them. */
private class OfflineShorts(private val files: Map<String, String>) : SiteShortsSource {
    override val site = SiteType.REDGIFS // player preferences only
    override val historyEnabled = false
    override val cacheNamespace = "ext_offline"
    override val supportsDownload = false
    override fun imageLoader(context: Context) = ImageLoader.Builder(context).build()
    override suspend fun loadMetas(shorts: List<SiteShort>) = Result.success(
        shorts.associate { it.id to SiteShortMeta(streamUrl = files.getValue(it.id)) },
    )
}

/** The "Extensions" tab of the Downloads screen. */
@Composable
fun ExtensionDownloadsTab() {
    val context = LocalContext.current
    val version = ExtensionLibrary.version
    val items = remember(version) { ExtensionLibrary.items(context) }
    var playing by remember { mutableStateOf<String?>(null) }
    var info by remember { mutableStateOf<Pair<File, JsonObject>?>(null) }
    var reading by remember { mutableStateOf<JsonObject?>(null) }
    val videos = items.filter { it.second.str("type") == "video" }

    LazyColumn(Modifier.fillMaxSize()) {
        items(ExtensionLibrary.running.toList()) { (id, label) ->
            ListItem(
                headlineContent = { Text(label) },
                trailingContent = {
                    if (" · failed" in label) TextButton({ ExtensionLibrary.running.remove(id) }) { Text("✕") }
                },
            )
        }
        items(items, key = { it.first.name }) { entry ->
            val (dir, json) = entry
            ListItem(
                headlineContent = { Text(json.str("title")) },
                supportingContent = { Text("${json.str("site")} · ${json.str("type")} · ${json.str("downloaded")}") },
                trailingContent = { TextButton({ info = entry }) { Text("Info") } },
                modifier = Modifier.clickable {
                    when (json.str("type")) {
                        "video" -> playing = dir.name
                        "text" -> reading = json
                        else -> context.startActivity(
                            Intent(context, ExtensionBrowserActivity::class.java)
                                .putExtra(ExtensionBrowserActivity.EXTRA_KEY, json.str("extension"))
                                .putExtra(EXTRA_OFFLINE, dir.absolutePath),
                        )
                    }
                },
            )
        }
    }
    playing?.let { start ->
        val files = videos.associate { (dir, json) ->
            val uri = Uri.fromFile(File(dir, json.str("file"))).toString()
            // The player recognises a playlist by its name and then does not cache it.
            dir.name to if (uri.endsWith(".m3u8")) "$uri#.m3u8" else uri
        }
        SiteShortsPlayer(
            source = remember(files) { OfflineShorts(files) },
            items = videos.map { (dir, json) ->
                SiteShort(id = dir.name, title = json.str("title"), pageUrl = json.str("url"), videoUrl = "", coverUrl = "")
            },
            initialIndex = videos.indexOfFirst { it.first.name == start }.coerceAtLeast(0),
            onDismiss = { playing = null },
        )
    }
    info?.let { (dir, json) ->
        AlertDialog(
            onDismissRequest = { info = null },
            text = {
                SelectionContainer {
                    val shown = json.filterKeys { it != "pages" && it != "paragraphs" }
                    Text(shown.entries.joinToString("\n\n") { "${it.key}: ${json.str(it.key)}" },
                        Modifier.verticalScroll(rememberScrollState()))
                }
            },
            confirmButton = { TextButton({ info = null }) { Text("OK") } },
            dismissButton = { TextButton({ ExtensionLibrary.delete(dir); info = null }) { Text("Delete") } },
        )
    }
    reading?.let { json ->
        AlertDialog(
            onDismissRequest = { reading = null },
            title = { Text(json.str("title")) },
            text = { Text(json.strings("paragraphs").joinToString("\n\n"), Modifier.verticalScroll(rememberScrollState())) },
            confirmButton = { TextButton({ reading = null }) { Text("OK") } },
        )
    }
}

internal const val EXTRA_OFFLINE = "offline_dir"
