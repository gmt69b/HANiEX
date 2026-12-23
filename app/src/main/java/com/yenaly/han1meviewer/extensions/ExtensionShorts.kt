package com.yenaly.han1meviewer.extensions

import android.content.Context
import coil3.ImageLoader
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.ui.component.shorts.SiteShort
import com.yenaly.han1meviewer.ui.component.shorts.SiteShortComment
import com.yenaly.han1meviewer.ui.component.shorts.SiteShortCommentsPage
import com.yenaly.han1meviewer.ui.component.shorts.SiteShortMeta
import com.yenaly.han1meviewer.ui.component.shorts.SiteShortsSource
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import okhttp3.Call
import okhttp3.Request

/** Same rule as Hentai-Park: short video sources, and post sources that opt in. */
internal fun ExtensionViewModel.hasShorts() =
    (source.category == "shortvideo" || manifest.value.flag("postShortVideos")) && can("videos")

internal fun JsonObject.toShort() = SiteShort(
    id = this.str("id"),
    title = this.str("title"),
    pageUrl = this.str("url"),
    videoUrl = "",
    coverUrl = this.str("cover"),
)

/** Feeds an extension into the app's shorts player. */
internal class ExtensionShortsSource(private val model: ExtensionViewModel) : SiteShortsSource {
    // Only borrowed for player preferences; history and cache are kept apart below.
    override val site = SiteType.REDGIFS
    override val historyEnabled = false
    override val cacheNamespace = "ext_${model.source.key}"

    private val streams = ConcurrentHashMap<String, JsonObject>()
    private val clients = ConcurrentHashMap<String, Call.Factory>()
    private val fallback by lazy { ExtensionNet.publicClient() }

    @Volatile
    private var lastUrl = ""

    /** Each request gets the headers and client of the stream it belongs to. */
    override val streamCallFactory = object : Call.Factory {
        override fun newCall(request: Request): Call {
            val url = request.url.newBuilder().fragment(null).build()
            val key = url.toString().takeIf { streams.containsKey(it) }?.also { lastUrl = it }
                ?: streams.keys.firstOrNull { it.substringAfter("://").substringBefore('/') == url.host }
                ?: lastUrl
            val stream = streams[key] ?: return fallback.newCall(request)
            val builder = request.newBuilder().url(url)
            model.net.mediaHeaders(stream).forEach { (name, value) -> builder.header(name, value) }
            return clients.getOrPut(key) { model.net.mediaClient(stream) }.newCall(builder.build())
        }
    }

    override fun imageLoader(context: Context): ImageLoader = model.imageLoader

    override val supportsRating get() = model.can("interaction")
    override val supportsFavorite get() = model.can("interaction")
    override val supportsComments get() = model.can("comments")
    override val supportsDislike = false
    override val supportsDownload = true

    private suspend fun <T> attempt(block: suspend () -> T): Result<T> = try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    private suspend fun videos(id: String): List<JsonObject> =
        model.call("videos", str(id), str("_")).arr().mapNotNull { it.obj() }
            .filter { UrlPolicy.isPublicHttps(it.str("url")) }
            .sortedByDescending { it.flag("preferred") }

    private suspend fun meta(short: SiteShort): SiteShortMeta {
        val stream = videos(short.id).first()
        var url = stream.str("url")
        streams[url] = stream
        // The player detects HLS by name; the fragment is removed before the request.
        if (stream.str("format") == "hls" && ".m3u8" !in url) url += "#.m3u8"
        val states = if (!model.can("interaction")) emptyList() else attempt {
            model.call("interaction", str(short.id), JsonObject(emptyMap())).arr().mapNotNull { it.obj() }
        }.getOrDefault(emptyList())
        fun on(type: String) = states.any { it.str("type") == type && it.flag("value") }
        return SiteShortMeta(streamUrl = url, liked = on("like"), favorite = on("favorite"))
    }

    override suspend fun loadMetas(shorts: List<SiteShort>): Result<Map<String, SiteShortMeta>> = attempt {
        coroutineScope {
            shorts.map { short -> async { attempt { short.id to meta(short) }.getOrNull() } }
                .awaitAll().filterNotNull().toMap()
        }
    }

    private suspend fun write(short: SiteShort, type: String, value: Boolean): Result<Unit> = attempt {
        model.call(
            "interaction", str(short.id),
            jsonOf("type" to str(type), "value" to JsonPrimitive(value)),
        )
        Unit
    }

    override suspend fun rate(short: SiteShort, like: Boolean) = write(short, "like", like)
    override suspend fun undoRate(short: SiteShort) = write(short, "like", false)
    override suspend fun setFavorite(short: SiteShort, favorite: Boolean) = write(short, "favorite", favorite)

    override suspend fun downloadShort(context: Context, short: SiteShort, creator: String?): Result<Unit> = attempt {
        val stream = videos(short.id).first { ExtensionDownloader.canDownload(it) }
        ExtensionLibrary.saveVideo(context, model.net, model.source, stream, short.title.ifBlank { short.id })
        Unit
    }

    override suspend fun comments(short: SiteShort, cursor: String?): Result<SiteShortCommentsPage> = attempt {
        val page = cursor?.substringBefore('|')?.toIntOrNull() ?: 1
        val next = cursor?.substringAfter('|')?.takeIf { it.isNotBlank() }
        val result = model.call(
            "comments", str(short.id),
            jsonOf(
                "page" to JsonPrimitive(page), "cursor" to next?.let(::str), "parentId" to null,
                "sort" to str("default"), "context" to jsonOf("url" to str(short.pageUrl)),
            ),
        ).obj()

        fun read(o: JsonObject, reply: Boolean): List<SiteShortComment> = listOf(
            SiteShortComment(
                id = o.str("id"),
                author = o.obj("author").str("name"),
                avatarUrl = o.obj("author").str("avatar").ifBlank { null },
                text = o.objects("body").joinToString("\n") { it.str("text").ifBlank { it.str("url") } },
                likes = 0L,
                createdSeconds = null,
                isReply = reply,
            ),
        ) + o.objects("replies").flatMap { read(it, true) }

        SiteShortCommentsPage(
            items = result.objects("items").flatMap { read(it, false) },
            nextCursor = if (result.flag("hasNext")) "${page + 1}|${result.str("cursor")}" else null,
        )
    }
}
