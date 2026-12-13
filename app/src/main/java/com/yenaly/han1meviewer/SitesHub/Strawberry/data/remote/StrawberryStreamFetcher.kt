package com.yenaly.han1meviewer.SitesHub.Strawberry.data.remote

import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteObjectsEntryPoint
import com.yenaly.han1meviewer.util.applicationContext
import com.yenaly.han1meviewer.util.logId
import com.yenaly.han1meviewer.util.logHost

import android.util.Log
import com.yenaly.han1meviewer.SitesHub.Strawberry.common.StrawberryQuality
import com.yenaly.han1meviewer.SitesHub.Strawberry.data.model.StreamResult
import com.yenaly.han1meviewer.SitesHub.Strawberry.data.parser.StrawberryWatchParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import org.jsoup.Jsoup
import dagger.Lazy

@Singleton
class StrawberryStreamFetcher @Inject constructor(
    private val strawberryCookieManager: Lazy<StrawberryCookieManager>,
    private val strawberryDailyViewLimit: Lazy<StrawberryDailyViewLimit>,
    private val strawberryNetwork: Lazy<StrawberryNetwork>,
) {

    private val streamQualityRegex = Regex("""/streamq/\d+/(\d+)""")
    private val hlsQualityRegex = Regex("""/hls/\d+/master\.m3u8""", RegexOption.IGNORE_CASE)
    private val originalStreamRegex =
        Regex("""/stream/[a-f0-9]{16,}(?:\.\w+)?(?:\?|$)""", RegexOption.IGNORE_CASE)

    suspend fun fetch(videoId: String, quality: String): StreamResult? {
        if (videoId.isBlank() || quality.isBlank()) return null

        val first = fetchOnce(videoId, quality)
        if (first != null) return first
        Log.w(TAG, "all sources dead for ${videoId.logId()}/$quality, retrying with fresh token")
        return fetchOnce(videoId, quality)
    }

    private suspend fun fetchOnce(videoId: String, quality: String): StreamResult? {
        return try {
            val pageQuality = StrawberryQuality.pageQuality(quality)
            val response = strawberryNetwork.get().service.getWatchPage(
                videoId = videoId,
                quality = pageQuality,
            )
            if (response.code() == 404) return null
            val html = response.body()?.string().orEmpty()
            if (html.isBlank()) return null
            if (strawberryDailyViewLimit.get().isLimitPage(html)) {
                Log.w(TAG, "daily 15-view limit page returned for ${videoId.logId()}; stopping stream extraction")
                throw StrawberryDailyViewLimitException()
            }

            val base = strawberryNetwork.get().baseUrl
            val watchUrl = base.trimEnd('/') + "/file" + videoId +
                    "?quality=" + pageQuality

            val doc = Jsoup.parse(html, watchUrl)

            if (quality == StrawberryQuality.HLS) {
                val hls = StrawberryWatchParser.parseHlsFromDoc(doc, watchUrl)
                if (hls != null && probeMediaUrl(hls.url)) return hls
                Log.w(TAG, "no usable HLS master for ${videoId.logId()}")
                return null
            }
            val videoEl = doc.selectFirst("video.video_palyer")
                ?: doc.selectFirst("video.video_player")
                ?: doc.selectFirst("video")

            if (videoEl != null) {
                val sources = videoEl.select("source")
                for (source in sources) {
                    val raw = source.attr("src").takeIf { it.isNotBlank() }
                        ?: source.attr("data-savepage-src").takeIf { it.isNotBlank() }
                        ?: continue

                    val fromUrl = qualityOf(raw)
                    val matches = when (quality) {
                        "original" -> fromUrl == null || fromUrl == "original"
                        else -> fromUrl == quality
                    }
                    if (!matches) continue

                    val abs = resolve(raw, base) ?: continue
                    val isHls = abs.contains(".m3u8", ignoreCase = true) ||
                            abs.contains("/hls/", ignoreCase = true)

                    if (!probeMediaUrl(abs)) {
                        Log.w(TAG, "source failed validation — skipping: ${abs.logHost()}")
                        continue
                    }

                    val mime = source.attr("type").takeIf { it.isNotBlank() }
                        ?: guessMime(abs)
                    Log.d(TAG, "quality=$quality source: ${abs.logHost()} (hls=$isHls)")
                    return StreamResult(
                        quality = quality,
                        url = abs,
                        mediaType = mime,
                        isHls = isHls,
                    )
                }
            }

            if (quality == "original" && videoEl != null) {
                val hlsAttr = videoEl.attr("data-hls-src").takeIf { it.isNotBlank() }
                if (hlsAttr != null) {
                    val abs = resolve(hlsAttr, base)
                    if (abs != null && probeMediaUrl(abs)) {
                        Log.d(TAG, "original HLS fallback: ${abs.logHost()}")
                        return StreamResult(
                            quality = "original",
                            url = abs,
                            mediaType = "application/vnd.apple.mpegurl",
                            isHls = true,
                        )
                    } else {
                        Log.w(TAG, "original HLS fallback rejected: ${(abs ?: hlsAttr).logHost()}")
                    }
                }
            }

            val parsed = StrawberryWatchParser.parseStreamFromPage(html, watchUrl, quality)
            if (parsed != null && (parsed.mediaType == "application/octet-stream" || probeMediaUrl(parsed.url))) {
                return parsed
            }
            null
        } catch (e: StrawberryDailyViewLimitException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "fetchOnce(${videoId.logId()}, $quality) failed", e)
            null
        }
    }

    private suspend fun probeMediaUrl(url: String): Boolean = withContext(Dispatchers.IO) {

        if (url.contains("/streamq/", ignoreCase = true) ||
            url.contains("load_files_load.php", ignoreCase = true) ||
            Regex("""/load_files/?(?:\?|$)""", RegexOption.IGNORE_CASE).containsMatchIn(url)
        ) {
            return@withContext true
        }
        runCatching {
            val base = strawberryNetwork.get().baseUrl
            val cookie = strawberryCookieManager.get().cookiesRaw
            val req = Request.Builder()
                .url(url)
                .get()
                .header("Range", "bytes=0-15")
                .header("Referer", base)
                .header("Origin", base.trimEnd('/'))
                .header(
                    "User-Agent",
                    "Mozilla/5.0 (Linux; Android 10; K) AppleWebKit/537.36 " +
                            "(KHTML, like Gecko) Chrome/137.0.0.0 Mobile Safari/537.36",
                )
                .apply { if (cookie.isNotBlank()) header("Cookie", cookie) }
                .build()
            strawberryNetwork.get().sharedOkHttpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use false

                val ctype = resp.header("Content-Type").orEmpty().lowercase()
                val ctypeLooksLikeMedia = ctype.startsWith("video/") ||
                        ctype.startsWith("audio/") ||
                        ctype.contains("mpegurl") ||
                        ctype.contains("octet-stream") ||
                        ctype.contains("dash+xml") ||
                        ctype.isBlank()

                if (!ctypeLooksLikeMedia) {
                    Log.w(TAG, "probe reject: unexpected Content-Type '$ctype' for ${url.logHost()}")
                    return@use false
                }

                val body = resp.body
                val bytes = runCatching {
                    val source = body.source()
                    val buffer = okio.Buffer()
                    source.read(buffer, 16L)
                    buffer.readByteArray()
                }.getOrNull()

                if (bytes == null || bytes.isEmpty()) return@use false

                if (bytes[0] == '<'.code.toByte()) {
                    Log.w(TAG, "probe reject: HTML body at ${url.logHost()}")
                    return@use false
                }

                val isHlsText = bytes.size >= 7 &&
                        bytes.copyOfRange(0, 7).toString(Charsets.US_ASCII) == "#EXTM3U"
                if (isHlsText) return@use true

                run {
                    val mp4 = bytes[4].toInt() == 'f'.code ||
                            (bytes.size >= 8 &&
                                    bytes.copyOfRange(4, 8).toString(Charsets.US_ASCII) == "ftyp")
                    if (mp4) return@use true

                    if (bytes[0] == 0x1A.toByte() && bytes[1] == 0x45.toByte() &&
                        bytes[2] == 0xDF.toByte() && bytes[3] == 0xA3.toByte()
                    ) return@use true
                }

                true
            }
        }.getOrDefault(false)
    }

    private fun qualityOf(url: String): String? {
        streamQualityRegex.find(url)?.let { return it.groupValues[1] }
        if (url.contains("load_files_load.php", ignoreCase = true) ||
            Regex("""/load_files/?(?:\?|$)""", RegexOption.IGNORE_CASE).containsMatchIn(url)
        ) return "original"
        if (originalStreamRegex.containsMatchIn(url)) return "original"
        if (hlsQualityRegex.containsMatchIn(url) ||
            url.contains(".m3u8", ignoreCase = true)
        ) {
            return "original"
        }
        return null
    }

    private fun resolve(raw: String, base: String): String? =
        StrawberryWatchParser.normalizePlaybackUrl(raw, base)

    private fun guessMime(url: String): String? = when {
        url.contains(".webm", ignoreCase = true) -> "video/webm"
        url.contains(".m3u8", ignoreCase = true) -> "application/vnd.apple.mpegurl"
        url.contains(".mp4", ignoreCase = true) -> "video/mp4"
        url.contains("/streamq/", ignoreCase = true) -> "video/mp4"
        url.contains("load_files_load.php", ignoreCase = true) ||
                Regex("""/load_files/?(?:\?|$)""", RegexOption.IGNORE_CASE).containsMatchIn(url) -> "video/mp4"
        else -> null
    }

    companion object {
        private const val TAG = "StrawberryStreamFetcher"

        fun instance(): StrawberryStreamFetcher = SiteObjectsEntryPoint.get(applicationContext).strawberryStreamFetcher()
    }
}
