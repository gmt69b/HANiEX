package com.yenaly.han1meviewer.extensions

import android.content.Context
import android.util.AtomicFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import okhttp3.Request
import java.io.File

data class ExtensionHistory(
    val id: String,
    val title: String,
    val cover: String,
    val at: Long,
    val chapterId: String = "",
    val chapterTitle: String = "",
)

/**
 * All extension data lives under files/installed_extensions, apart from built-in site state.
 * Updates keep `data/<key>`; uninstall removes it together with the script and image cache.
 */
object ExtensionStore {
    const val OFFICIAL_INDEX =
        "https://raw.githubusercontent.com/twobirdsfly/Hentai-Park/main/assets/sources/index.json"
    private const val MAX_DOWNLOAD = 8L * 1024 * 1024
    private val mutex = Mutex()
    private val client by lazy { ExtensionNet.publicClient() }

    private fun root(context: Context) = File(context.filesDir, "installed_extensions").apply { mkdirs() }
    fun dataDir(context: Context, key: String): File {
        require(ExtensionIndex.isValidKey(key))
        return File(root(context), "data/$key").apply { mkdirs() }
    }

    fun imageCacheDir(context: Context, key: String) = File(context.cacheDir, "extension_images/$key")
    fun scriptFile(context: Context, key: String): File {
        require(ExtensionIndex.isValidKey(key))
        return File(root(context), "$key.js")
    }

    @Synchronized
    fun read(file: File): String? = runCatching { AtomicFile(file).readFully().decodeToString() }.getOrNull()

    @Synchronized
    fun write(file: File, text: String) {
        file.parentFile?.mkdirs()
        val atomic = AtomicFile(file)
        val out = atomic.startWrite()
        try {
            out.write(text.toByteArray())
            atomic.finishWrite(out)
        } catch (e: Throwable) {
            atomic.failWrite(out)
            throw e
        }
    }

    private fun readJson(file: File): JsonElement? =
        read(file)?.let { runCatching { ParkJson.parseToJsonElement(it) }.getOrNull() }

    fun readObject(file: File): JsonObject = readJson(file).obj() ?: JsonObject(emptyMap())

    fun installed(context: Context): List<ExtensionSource> =
        readJson(File(root(context), "installed.json")).arr()
            .mapNotNull { it.obj() }
            .map(ExtensionSource::fromJson)
            .filter { ExtensionIndex.isValidKey(it.key) && scriptFile(context, it.key).exists() }

    internal fun saveInstalled(context: Context, list: List<ExtensionSource>) =
        write(File(root(context), "installed.json"), JsonArray(list.map { it.toJson() }).toString())

    private fun download(url: String): ByteArray {
        val safe = ExtensionIndex.rawGithubUrl(url)
        val request = Request.Builder().url(safe).header("User-Agent", "HANiEX-Extensions").build()
        return client.newCall(request).execute().use { response ->
            check(response.isSuccessful) { "HTTP ${response.code}" }
            val source = response.body.source()
            check(!source.request(MAX_DOWNLOAD + 1)) { "File is too large" }
            source.readByteArray()
        }
    }

    /** Second value is true when the network failed and the cached copy is returned. */
    /** Hentai-Park's Chinese to English table, published next to its index. Empty if unavailable. */
    suspend fun english(context: Context, indexUrl: String): Map<String, String> = withContext(Dispatchers.IO) {
        val cache = File(context.cacheDir, "ext_en_${ExtensionIndex.sha256(indexUrl.toByteArray())}.json")
        runCatching {
            val url = java.net.URI(ExtensionIndex.rawGithubUrl(indexUrl)).resolve("../i18n/en.json").toString()
            val body = runCatching { download(url).decodeToString().also { cache.writeText(it) } }
                .getOrElse { cache.readText() }
            ParkJson.parseToJsonElement(body).obj()?.mapValues { it.value.text() }.orEmpty()
        }.getOrDefault(emptyMap())
    }

    suspend fun fetchIndex(context: Context, url: String): Pair<List<ExtensionSource>, Boolean> =
        withContext(Dispatchers.IO) {
            val cache = File(root(context), "index_cache_${ExtensionIndex.sha256(url.toByteArray())}.json")
            try {
                val body = download(url).decodeToString()
                val list = ExtensionIndex.parse(body, url)
                write(cache, body)
                list to false
            } catch (e: Exception) {
                val body = read(cache) ?: throw e
                ExtensionIndex.parse(body, url) to true
            }
        }

    /** The new script is validated before it replaces the installed one. */
    suspend fun install(context: Context, source: ExtensionSource) = mutex.withLock {
        val bytes = withContext(Dispatchers.IO) { download(source.url) }
        if (source.sha256.isNotBlank()) {
            check(ExtensionIndex.sha256(bytes).equals(source.sha256, true)) { "SHA-256 mismatch" }
        }
        val script = bytes.decodeToString()
        ParkEngine.validate(context, source.key, script)
        withContext(Dispatchers.IO) {
            write(scriptFile(context, source.key), script)
            saveInstalled(context, installed(context).filterNot { it.key == source.key } + source)
        }
    }

    suspend fun remove(context: Context, key: String) = mutex.withLock {
        withContext(Dispatchers.IO) {
            saveInstalled(context, installed(context).filterNot { it.key == key })
            scriptFile(context, key).delete()
            dataDir(context, key).deleteRecursively()
            imageCacheDir(context, key).deleteRecursively()
        }
    }

    fun history(context: Context, key: String): List<ExtensionHistory> =
        readJson(File(dataDir(context, key), "history.json")).arr().mapNotNull { it.obj() }.map {
            ExtensionHistory(
                it.str("id"), it.str("title"), it.str("cover"), it.str("at").toLongOrNull() ?: 0L,
                it.str("chapterId"), it.str("chapterTitle"),
            )
        }

    private fun saveHistory(context: Context, key: String, list: List<ExtensionHistory>) {
        val json = list.take(200).map { h ->
            JsonObject(
                mapOf(
                    "id" to h.id, "title" to h.title, "cover" to h.cover, "at" to h.at.toString(),
                    "chapterId" to h.chapterId, "chapterTitle" to h.chapterTitle,
                ).mapValues { JsonPrimitive(it.value) },
            )
        }
        write(File(dataDir(context, key), "history.json"), JsonArray(json).toString())
    }

    @Synchronized
    fun addHistory(context: Context, key: String, entry: ExtensionHistory) =
        saveHistory(context, key, listOf(entry) + history(context, key).filterNot { it.id == entry.id })

    /** A null id clears the whole history of this extension. */
    @Synchronized
    fun removeHistory(context: Context, key: String, id: String?) = saveHistory(
        context, key, if (id == null) emptyList() else history(context, key).filterNot { it.id == id },
    )
}
