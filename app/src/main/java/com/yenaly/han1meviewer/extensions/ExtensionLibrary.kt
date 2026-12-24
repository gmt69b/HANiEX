package com.yenaly.han1meviewer.extensions

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.graphics.Rect
import android.graphics.Canvas
import android.graphics.BitmapFactory
import android.graphics.Bitmap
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil3.ImageLoader
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.logic.DatabaseRepo
import com.yenaly.han1meviewer.logic.entity.download.HanimeDownloadEntity
import com.yenaly.han1meviewer.logic.state.DownloadState
import com.yenaly.han1meviewer.ui.component.GlobalToasts
import com.yenaly.han1meviewer.ui.component.shorts.*
import com.yenaly.han1meviewer.util.DownloadFolderRegistry
import com.yenaly.han1meviewer.util.DownloadLayout
import com.yenaly.han1meviewer.util.offline.OfflineFs
import com.yenaly.han1meviewer.util.offline.OfflineKind
import com.yenaly.han1meviewer.util.offline.OfflineRepository
import com.yenaly.han1meviewer.worker.HlsDownloader
import java.io.ByteArrayOutputStream
import java.io.FilterOutputStream
import java.io.IOException
import java.io.OutputStream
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
                    "category" to source.category, "type" to type, "url" to page, "downloaded" to DateFormat.getDateTimeInstance().format(Date()),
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

    /**
     * Videos go to the Videos section, short videos to Shorts / gifs, both under
     * `<Videos|Shorts>/Extensions/<site>/<title>`, like the built-in sites' downloads.
     */
    fun saveVideo(
        context: Context, net: ExtensionNet, source: ExtensionSource, stream: JsonObject, title: String,
        cover: String = "", page: String = "", short: Boolean = source.category == "shortvideo",
    ) {
        val kind = if (short) OfflineKind.SHORTS.folder else DownloadLayout.VIDEOS_FOLDER
        export(context, source, kind, title) { segments, site, progress ->
            val base = segments.last()
            val video = writeVideo(context, net, stream, segments, base, progress)
            val coverUri = if (cover.isBlank()) null else runCatching {
                val (bytes, ext) = picture(download(net.imageClient(), cover, emptyMap()), null)
                write(context, segments, "$base.$ext", bytes)
            }.getOrNull()
            val quality = stream.str("quality").replace('_', ' ').trim().ifBlank { "default" }
            recordVideo(context, source, site, segments, short, title, page, cover, coverUri, quality, video)
        }
    }

    /** A post attachment whose bytes arrive through [fill]. */
    fun saveAttachment(
        context: Context, source: ExtensionSource, video: Boolean, fill: suspend (OutputStream) -> Unit,
    ) {
        val title = "attachment_" + System.currentTimeMillis()
        val short = video && source.category == "shortvideo"
        val kind = when {
            !video -> OfflineKind.PHOTOS.folder
            short -> OfflineKind.SHORTS.folder
            else -> DownloadLayout.VIDEOS_FOLDER
        }
        export(context, source, kind, title) { segments, site, _ ->
            if (video) {
                val name = "${segments.last()}.mp4"
                val (out, uri) = open(context, segments, name)
                val counter = CountingStream(out)
                counter.use { fill(it) }
                recordVideo(context, source, site, segments, short, title, "", "", null, "default", Saved(name, uri, counter.count))
            } else {
                val buffer = ByteArrayOutputStream()
                fill(buffer)
                val (bytes, ext) = picture(buffer.toByteArray(), null)
                val name = "$title.$ext"
                write(context, segments, name, bytes)
                writePhotoInfo(context, source, site, segments, title, title, "", listOf(name))
            }
        }
    }

    private class Saved(val name: String, val uri: String, val size: Long)

    private class CountingStream(out: OutputStream) : FilterOutputStream(out) {
        var count = 0L
            private set

        override fun write(b: Int) {
            out.write(b)
            count++
        }

        override fun write(b: ByteArray, off: Int, len: Int) {
            out.write(b, off, len)
            count += len
        }
    }

    private val reserved = HashSet<String>()

    private fun reserve(context: Context, kind: String, site: String, title: String): List<String> =
        synchronized(reserved) {
            val base = DownloadLayout.sanitize(title)
            var name = base
            var number = 1
            while (true) {
                val segments = listOf(kind, DownloadLayout.EXTENSIONS_FOLDER, site, name)
                val path = segments.joinToString("/")
                if (path !in reserved && OfflineFs.instance().find(context, segments) == null) {
                    reserved += path
                    return@synchronized segments
                }
                name = "$base (${++number})"
            }
            @Suppress("UNREACHABLE_CODE")
            error("unreachable")
        }

    /** Runs [fill] in a new folder of the user's download location and removes it if anything fails. */
    private fun export(
        context: Context, source: ExtensionSource, kind: String, title: String,
        fill: suspend (List<String>, String, (String) -> Unit) -> Unit,
    ) {
        val id = System.currentTimeMillis().toString()
        running[id] = title
        scope.launch {
            val fs = OfflineFs.instance()
            var segments: List<String>? = null
            try {
                if (!fs.isReady(context)) throw ParkException("STORAGE", "Choose a download folder first.")
                val site = DownloadLayout.sanitize(source.displayName(), source.key)
                val dir = reserve(context, kind, site, title)
                segments = dir
                if (!fs.ensureDir(context, dir)) throw IOException("Can't create the download folder.")
                fill(dir, site) { running[id] = "$title · $it" }
                running.remove(id)
                version++
                toast("Downloaded: $title", GlobalToasts.ToastLevel.SUCCESS)
            } catch (e: Exception) {
                segments?.let { fs.deleteDir(context, it) }
                val reason = e.message ?: e.javaClass.simpleName
                running[id] = "$title · failed: $reason"
                toast("Download failed: $reason", GlobalToasts.ToastLevel.WARNING)
            } finally {
                segments?.let { synchronized(reserved) { reserved -= it.joinToString("/") } }
            }
        }
    }

    private suspend fun toast(text: String, level: GlobalToasts.ToastLevel) =
        withContext(Dispatchers.Main) { GlobalToasts.show(text, level = level) }

    private fun open(context: Context, segments: List<String>, name: String): Pair<OutputStream, String> =
        OfflineFs.instance().openOutput(context, segments, name) ?: throw IOException("Can't write $name")

    private fun write(context: Context, segments: List<String>, name: String, bytes: ByteArray): String {
        val (out, uri) = open(context, segments, name)
        out.use { it.write(bytes) }
        return uri
    }

    private fun infoJson(
        source: ExtensionSource, site: String, title: String, page: String, extra: Map<String, JsonElement>,
    ): ByteArray = JsonObject(
        mapOf(
            "version" to JsonPrimitive(3),
            "title" to JsonPrimitive(title),
            "site" to JsonPrimitive(site),
            "extension" to JsonPrimitive(source.key),
            "category" to JsonPrimitive(source.category),
            "sourceUrl" to JsonPrimitive(page),
            "addedAt" to JsonPrimitive(System.currentTimeMillis()),
        ) + extra,
    ).toString().toByteArray()

    private fun writePhotoInfo(
        context: Context, source: ExtensionSource, site: String, segments: List<String>,
        title: String, work: String, page: String, names: List<String>,
    ) {
        val extra = mapOf(
            "kind" to JsonPrimitive("photos"),
            "channel" to JsonPrimitive(work),
            "count" to JsonPrimitive(names.size),
            "photos" to JsonArray(names.map(::JsonPrimitive)),
        )
        write(context, segments, OfflineRepository.INFO_JSON, infoJson(source, site, title, page, extra))
    }

    private suspend fun recordVideo(
        context: Context, source: ExtensionSource, site: String, segments: List<String>, short: Boolean,
        title: String, page: String, coverUrl: String, coverUri: String?, quality: String, video: Saved,
    ) {
        val extra = mutableMapOf<String, JsonElement>(
            "videoFile" to JsonPrimitive(video.name),
            "quality" to JsonPrimitive(quality),
            "coverUrl" to JsonPrimitive(coverUrl),
        )
        if (short) {
            extra["kind"] = JsonPrimitive("shorts")
            extra["channel"] = JsonPrimitive(site)
            extra["pageUrl"] = JsonPrimitive(page)
            write(context, segments, "${segments.last()}.json", infoJson(source, site, title, page, extra))
            return
        }
        val code = DownloadLayout.EXTENSION_CODE_PREFIX +
            source.key.replace(Regex("[^A-Za-z0-9-]"), "-") + "-" + System.currentTimeMillis()
        val added = System.currentTimeMillis()
        extra["kind"] = JsonPrimitive("video")
        extra["videoCode"] = JsonPrimitive(code)
        extra["addDate"] = JsonPrimitive(added)
        write(context, segments, OfflineRepository.INFO_JSON, infoJson(source, site, title, page, extra))
        DownloadFolderRegistry.set(code, segments)
        // The Videos section lists database rows, grouped here by site.
        val group = DownloadLayout.extensionLabel(site)
        val groupId = DatabaseRepo.HanimeDownload.findGroupByName(group)?.id
            ?: DatabaseRepo.HanimeDownload.createNewGroup(group).toInt()
        DatabaseRepo.HanimeDownload.insert(
            HanimeDownloadEntity(
                groupId = groupId, coverUrl = coverUrl, coverUri = coverUri, title = title, addDate = added,
                videoCode = code, videoUri = video.uri, quality = quality, videoUrl = "",
                length = video.size, downloadedLength = video.size, state = DownloadState.Finished,
            ),
        )
    }

    private fun request(url: String, headers: Map<String, String>): Request {
        if (!UrlPolicy.isPublicHttps(url)) throw ParkException("BLOCKED", "Blocked URL")
        return Request.Builder().url(url).apply { headers.forEach { (k, v) -> header(k, v) } }.build()
    }

    private fun download(client: OkHttpClient, url: String, headers: Map<String, String>): ByteArray =
        client.newCall(request(url, headers)).execute().use { response ->
            if (!response.isSuccessful) throw ParkException("HTTP", "HTTP ${response.code}")
            response.body.bytes()
        }

    /** HLS is joined into one playable file; a plain stream is copied as it is. */
    private suspend fun writeVideo(
        context: Context, net: ExtensionNet, stream: JsonObject, segments: List<String>, base: String,
        progress: (String) -> Unit,
    ): Saved {
        val url = stream.str("url")
        val client = net.mediaClient(stream)
        val headers = net.mediaHeaders(stream)
        if (stream.str("format") == "hls" || stream.obj("hls") != null || ".m3u8" in url) {
            checkHls(client, headers, url)
            val downloader = HlsDownloader(client, headers)
            val playlist = downloader.resolvePlaylist(url)
            val name = base + if (playlist.initSegmentUrl != null) ".mp4" else ".ts"
            val (out, uri) = open(context, segments, name)
            val size = out.use {
                downloader.download(playlist, it) { done, total, _ -> progress("${done * 100 / total}%") }
            }
            return Saved(name, uri, size)
        }
        return client.newCall(request(url, headers)).execute().use { response ->
            if (!response.isSuccessful) throw ParkException("HTTP", "HTTP ${response.code}")
            val name = "$base.mp4"
            val (out, uri) = open(context, segments, name)
            val size = out.use { response.body.byteStream().copyTo(it) }
            Saved(name, uri, size)
        }
    }

    /** Rejects what joining the segments would silently break. */
    private fun checkHls(client: OkHttpClient, headers: Map<String, String>, url: String) {
        fun lines(address: String) = String(download(client, address, headers)).lines().map { it.trim() }
        var list = lines(url)
        if (list.any { it.startsWith("#EXT-X-STREAM-INF") }) {
            if (list.any { it.startsWith("#EXT-X-MEDIA") && "TYPE=AUDIO" in it && "URI=" in it }) {
                throw ParkException("UNSUPPORTED", "separate audio track")
            }
            val best = list.indices.filter { list[it].startsWith("#EXT-X-STREAM-INF") }.maxBy {
                Regex("[:,]BANDWIDTH=(\\d+)").find(list[it])?.groupValues?.get(1)?.toLong() ?: 0L
            }
            val next = list.drop(best + 1).first { it.isNotBlank() && !it.startsWith("#") }
            list = lines(url.toHttpUrl().resolve(next)!!.toString())
        }
        if (list.none { it == "#EXT-X-ENDLIST" }) throw ParkException("UNSUPPORTED", "live stream")
        if (list.any { it.startsWith("#EXT-X-BYTERANGE") }) throw ParkException("UNSUPPORTED", "byte ranges")
    }

    /** Keeps jpg/png/gif/webp bytes; unscrambles strips and converts other formats to jpg. */
    private fun picture(bytes: ByteArray, transform: JsonObject?): Pair<ByteArray, String> {
        fun starts(text: String, at: Int = 0) =
            bytes.size >= at + text.length && text.indices.all { bytes[at + it] == text[it].code.toByte() }
        val type = when {
            starts("GIF8") -> "gif"
            starts("PNG", 1) -> "png"
            starts("RIFF") && starts("WEBP", 8) -> "webp"
            bytes.size > 2 && bytes[0] == 0xFF.toByte() && bytes[1] == 0xD8.toByte() -> "jpg"
            else -> null
        }
        val strips = if (transform?.str("type") == "unscramble-strips") {
            transform.str("segments").toIntOrNull() ?: 0
        } else 0
        if (strips < 2 && type != null) return bytes to type
        var bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            ?: throw ParkException("PARSE", "Not a picture")
        if (strips in 2..minOf(4096, bitmap.height)) {
            val source = bitmap
            val output = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(output)
            ImageCodec.strips(source.height, strips).forEach {
                canvas.drawBitmap(
                    source,
                    Rect(0, it.sourceY, source.width, it.sourceY + it.height),
                    Rect(0, it.targetY, source.width, it.targetY + it.height),
                    null,
                )
            }
            bitmap = output
        }
        val out = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, 95, out)
        return out.toByteArray() to "jpg"
    }

    /** Saves the open chapter: pictures go to the Photos section, text stays in the Extensions tab. */
    fun saveChapter(context: Context, model: ExtensionViewModel, screen: Screen.Reader) {
        val data = screen.data.value ?: return
        val page = screen.detail.str("url")
        if (screen.text) {
            save(context, model.source, "text", data.title, page) { _, _ ->
                JsonObject(mapOf("paragraphs" to JsonArray(data.paragraphs.map(::JsonPrimitive))))
            }
            return
        }
        val work = screen.detail.str("title").ifBlank { data.title }
        val title = if (work == data.title) work else "$work - ${data.title}"
        export(context, model.source, OfflineKind.PHOTOS.folder, title) { segments, site, progress ->
            val client = model.net.imageClient()
            val pad = data.pages.size.toString().length.coerceAtLeast(3)
            val names = data.pages.mapIndexed { index, raw ->
                val current = if (raw.str("url").isNotBlank()) raw else withContext(Dispatchers.Main) {
                    model.resolvePage(screen, index, raw.str("token"), 0)
                }
                val url = current.str("url")
                val bytes = if (url.startsWith("data:image/")) {
                    java.util.Base64.getDecoder().decode(url.substringAfter(','))
                } else {
                    download(client, url, raw.stringMap("headers") + current.stringMap("headers"))
                }
                val (saved, ext) = picture(bytes, current.obj("transform"))
                val name = "page_" + (index + 1).toString().padStart(pad, '0') + ".$ext"
                write(context, segments, name, saved)
                progress("${index + 1}/${data.pages.size}")
                name
            }
            if (names.isEmpty()) throw ParkException("PARSE", "No pictures")
            writePhotoInfo(context, model.source, site, segments, title, work, page, names)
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

/** Saved videos of other categories open in the normal player. */
private fun playSaved(context: Context, dir: File, json: JsonObject) {
    val key = json.str("extension")
    val file = File(dir, json.str("file"))
    val stream = JsonObject(
        mapOf(
            "url" to JsonPrimitive(Uri.fromFile(file).toString()),
            "format" to JsonPrimitive(if (file.extension == "m3u8") "hls" else ""),
        ),
    )
    ExtensionMediaPlayerActivity.start(
        context,
        PlayRequest(json.str("title"), listOf(stream), ExtensionNet(ExtensionStore.dataDir(context, key)), key),
    )
}

/** One extension download kept in the app's own folder, shown in the Downloaded list. */
internal class SavedExtension(val dir: File, val json: JsonObject, val thumb: String?, val video: String?) {
    val title: String get() = json.str("title")
    val site: String get() = json.str("site")
}

internal class SavedExtensionsState {
    var items by mutableStateOf<List<SavedExtension>>(emptyList())
    var shorts by mutableStateOf<List<SavedExtension>>(emptyList())
    var playing by mutableStateOf<String?>(null)
    var info by mutableStateOf<SavedExtension?>(null)
    var reading by mutableStateOf<JsonObject?>(null)

    fun open(context: Context, item: SavedExtension) {
        val json = item.json
        when {
            item in shorts -> playing = item.dir.name
            json.str("type") == "video" -> playSaved(context, item.dir, json)
            json.str("type") == "text" -> reading = json
            else -> context.startActivity(
                Intent(context, ExtensionBrowserActivity::class.java)
                    .putExtra(ExtensionBrowserActivity.EXTRA_KEY, json.str("extension"))
                    .putExtra(EXTRA_OFFLINE, item.dir.absolutePath),
            )
        }
    }
}

private val PICTURES = setOf("jpg", "jpeg", "png", "webp", "gif")

private fun savedExtension(dir: File, json: JsonObject): SavedExtension {
    val pictures = dir.walkTopDown().filter { it.isFile && it.extension.lowercase() in PICTURES }
        .sortedBy { it.name }.toList()
    val picture = pictures.firstOrNull { it.nameWithoutExtension.equals("cover", true) } ?: pictures.firstOrNull()
    val video = json.str("file").takeIf { json.str("type") == "video" && it.isNotBlank() }
        ?.let { Uri.fromFile(File(dir, it)).toString() }
    val thumb = picture?.let { Uri.fromFile(it).toString() } ?: json.str("cover").ifBlank { null }
    return SavedExtension(dir, json, thumb, video)
}

@Composable
internal fun rememberSavedExtensions(query: String, visible: Boolean): SavedExtensionsState {
    val context = LocalContext.current
    val state = remember { SavedExtensionsState() }
    val version = ExtensionLibrary.version
    val all = remember(version) { ExtensionLibrary.items(context).map { savedExtension(it.first, it.second) } }
    // Downloads saved before "category" was recorded look it up from the installed extension.
    val categories = remember(version) { ExtensionStore.installed(context).associate { it.key to it.category } }
    state.shorts = remember(all, categories) {
        all.filter {
            it.json.str("type") == "video" && it.json.str("category")
                .ifBlank { categories[it.json.str("extension")].orEmpty() } == "shortvideo"
        }
    }
    state.items = remember(all, query, visible) {
        if (!visible) emptyList()
        else all.filter { it.title.contains(query, ignoreCase = true) || it.site.contains(query, ignoreCase = true) }
    }
    return state
}

/** Downloads still running or failed. */
@Composable
internal fun RunningExtensionDownloads() {
    ExtensionLibrary.running.toList().forEach { (id, label) ->
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
            if (" · failed" in label) TextButton({ ExtensionLibrary.running.remove(id) }) { Text("✕") }
        }
    }
}

/** Info, reader and shorts player for the cards of [rememberSavedExtensions]. */
@Composable
internal fun SavedExtensionOverlays(state: SavedExtensionsState) {
    val context = LocalContext.current
    state.playing?.let { start ->
        val videos = state.shorts
        val files = videos.associate {
            val uri = it.video.orEmpty()
            // The player recognises a playlist by its name and then does not cache it.
            it.dir.name to if (uri.endsWith(".m3u8")) "$uri#.m3u8" else uri
        }
        SiteShortsPlayer(
            source = remember(files) { OfflineShorts(files) },
            items = videos.map {
                SiteShort(id = it.dir.name, title = it.title, pageUrl = it.json.str("url"), videoUrl = "", coverUrl = "")
            },
            initialIndex = videos.indexOfFirst { it.dir.name == start }.coerceAtLeast(0),
            onDismiss = { state.playing = null },
        )
    }
    state.info?.let { item ->
        AlertDialog(
            onDismissRequest = { state.info = null },
            title = { Text(item.title) },
            text = {
                SelectionContainer {
                    val shown = item.json.keys.filter { it !in setOf("title", "pages", "paragraphs") }
                    Text(
                        shown.joinToString("\n\n") { "$it: ${item.json.str(it)}" },
                        Modifier.verticalScroll(rememberScrollState()),
                    )
                }
            },
            confirmButton = {
                TextButton({ state.info = null; state.open(context, item) }) {
                    Text(stringResource(R.string.ext_open))
                }
            },
            dismissButton = {
                TextButton({ ExtensionLibrary.delete(item.dir); state.info = null }) {
                    Text(stringResource(R.string.delete))
                }
            },
        )
    }
    state.reading?.let { json ->
        AlertDialog(
            onDismissRequest = { state.reading = null },
            title = { Text(json.str("title")) },
            text = { Text(json.strings("paragraphs").joinToString("\n\n"), Modifier.verticalScroll(rememberScrollState())) },
            confirmButton = { TextButton({ state.reading = null }) { Text("OK") } },
        )
    }
}

internal const val EXTRA_OFFLINE = "offline_dir"
