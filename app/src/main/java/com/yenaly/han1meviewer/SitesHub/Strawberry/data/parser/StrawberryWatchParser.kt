package com.yenaly.han1meviewer.SitesHub.Strawberry.data.parser

import com.yenaly.han1meviewer.util.logId

import android.util.Log
import com.yenaly.han1meviewer.SitesHub.Strawberry.common.StrawberryQuality
import com.yenaly.han1meviewer.SitesHub.Strawberry.common.StrawberryThumbCache
import com.yenaly.han1meviewer.SitesHub.Strawberry.data.model.StrawberryComment
import com.yenaly.han1meviewer.SitesHub.Strawberry.data.model.StrawberryCommentForm
import com.yenaly.han1meviewer.SitesHub.Strawberry.data.model.StrawberryVideoCard
import com.yenaly.han1meviewer.SitesHub.Strawberry.data.model.StrawberryVideoDetail
import com.yenaly.han1meviewer.SitesHub.Strawberry.data.model.StreamResult
import com.yenaly.han1meviewer.SitesHub.Strawberry.data.parser.StrawberryHtmlUtils.cleanText
import com.yenaly.han1meviewer.SitesHub.Strawberry.data.parser.StrawberryHtmlUtils.parseTrailingNumber
import com.yenaly.han1meviewer.SitesHub.Strawberry.data.parser.StrawberryHtmlUtils.parseViews
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element

object StrawberryWatchParser {

    private const val TAG = "StrawberryWatchParser"

    private val durationAttrRegex = Regex("""data-duration=["']([\d.]+)["']""")

    private val PLAYER_SELECTORS = listOf(
        "video.video_palyer", "video.video_player", "video#watch-video", "video",
    )

    private fun counterOf(el: Element?): Int? =
        el?.text()?.let { Regex("""\d[\d,]*""").find(it)?.value }
            ?.replace(",", "")?.toIntOrNull()

    fun parseWatchPage(html: String, baseUrl: String): StrawberryVideoDetail? {
        val doc = Jsoup.parse(html, baseUrl)
        val fileBlock = doc.selectFirst(".file_block")
        val videoEl = mainVideo(doc)
        val sourceSrc = videoEl?.select("source")?.firstNotNullOfOrNull { source ->
            source.attr("src").takeIf { it.isNotBlank() }
                ?: source.attr("data-savepage-src").takeIf { it.isNotBlank() }
        } ?: videoEl?.attr("src")?.takeIf { it.isNotBlank() }
        val downloadHref = doc.selectFirst("a.file_load[href*=load_files_load.php]")
            ?.absUrl("href")?.takeIf { it.isNotBlank() }

        if (fileBlock == null && videoEl == null) return null

        val titleElement = fileBlock?.selectFirst("h1, h2")
            ?: doc.selectFirst("h1.watch-title, h1.h1, h1")
        val title = cleanText(titleElement?.text())
            .ifBlank { cleanText(doc.title()) }
        if (title.isBlank()) {
            Log.w(TAG, "Strawberry file page missing title")
            return null
        }

        val videoId = extractVideoId(doc, baseUrl)
        val lockedMarker = fileBlock?.selectFirst(
            ".file_locked, .file_premium, .file_paid, img[src*=locked]"
        ) != null
        val resolvedSource = sourceSrc?.let { normalizePlaybackUrl(it, baseUrl) }
        val isLocked = lockedMarker || resolvedSource == null

        val fileUser = doc.selectFirst(".file_user")
        val uploaderAnchor = fileUser?.selectFirst("a.file_login") ?: fileUser?.selectFirst("a[href*=/id]")
        val uploaderName = uploaderAnchor?.text()?.let(::cleanText)?.takeIf { it.isNotBlank() }
        val uploaderUrl = uploaderAnchor?.absUrl("href")?.takeIf { it.isNotBlank() }
        val verified = fileUser?.selectFirst(
            "img[src*=verif], img[src*=check], [class*=verif], [class*=check]"
        ) != null

        val uploadedAt = doc.selectFirst(".file_time")?.text()?.let(::cleanText)?.takeIf { it.isNotBlank() }
        val fileSize = doc.selectFirst(".file_size")?.text()?.let(::cleanText)?.takeIf { it.isNotBlank() }

        val infoRows = doc.select(".file_info_eye")
        var viewsRaw: String? = null
        var downloads: Int? = null
        val unclassified = mutableListOf<String>()
        for (row in infoRows) {
            val count = row.selectFirst(".file_info_count")?.text()?.let(::cleanText)
                ?.takeIf { it.isNotBlank() } ?: continue
            val marker = (row.html()).lowercase()
            when {
                marker.contains("icon_eye") || marker.contains("view") -> viewsRaw = count
                marker.contains("icon_load") || marker.contains("download") ->
                    downloads = count.replace(",", "").toIntOrNull()
                else -> unclassified += count
            }
        }
        if (viewsRaw == null) viewsRaw = unclassified.getOrNull(0)
        if (downloads == null) downloads = unclassified.getOrNull(1)?.replace(",", "")?.toIntOrNull()
        val views = parseViews(viewsRaw)

        val categoryAnchor = doc.select(".file_info_param a[href]")
            .firstOrNull { Regex("""folder\d+""").containsMatchIn(it.attr("href")) }
            ?: doc.select("a[href*=/folder]").firstOrNull()
        val categoryId = categoryAnchor?.attr("href")
            ?.let { Regex("""folder(\d+)""").find(it)?.groupValues?.getOrNull(1) }
        val categoryName = categoryAnchor?.text()?.let(::cleanText)?.takeIf { it.isNotBlank() }

        val likeUrl = doc.selectFirst("a.file_like")?.absUrl("href")?.takeIf { it.isNotBlank() }
        val dislikeUrl = doc.selectFirst("a.file_dlike")?.absUrl("href")?.takeIf { it.isNotBlank() }
        val bookAnchor = doc.selectFirst("a.file_book")
        val bookmarkUrl = bookAnchor?.absUrl("href")?.takeIf { it.isNotBlank() }
        val tokenUrl = doc.selectFirst("a.file_token")?.absUrl("href")?.takeIf { it.isNotBlank() }
        val favoriteCount = counterOf(bookAnchor)
        val isFavorited = bookAnchor?.className()?.lowercase()?.contains("active") == true

        val streamUrl = resolvedSource
        val mediaType = videoEl?.select("source")?.firstOrNull()?.attr("type")
            ?.takeIf { it.isNotBlank() } ?: streamUrl?.let(::guessMime)
        val streams = linkedMapOf<String, String>()
        if (streamUrl != null) streams[StrawberryQuality.ORIGINAL] = streamUrl

        val posterRaw = videoEl?.attr("poster")?.takeIf { it.isNotBlank() }
        val coverUrl = resolveCover(posterRaw, baseUrl)
            ?: resolveCoverUrl(doc, baseUrl, videoId)

        val formEl = doc.selectFirst(".form_upload form") ?: doc.selectFirst("form.form_upload")
            ?: doc.select("form").firstOrNull { it.attr("action").contains("add_comm") }
        val commentForm = formEl?.let { f ->
            val action = f.absUrl("action").takeIf { it.isNotBlank() } ?: return@let null
            val answer = f.selectFirst("input[name=answer]")?.attr("value").orEmpty()
            val submit = f.selectFirst("input[name=submit]")
            StrawberryCommentForm(
                actionUrl = action,
                answerToken = answer,
                textField = f.selectFirst("textarea[name]")?.attr("name") ?: "text",
                submitField = submit?.attr("name") ?: "submit",
                submitValue = submit?.attr("value")?.takeIf { it.isNotBlank() } ?: "Add",
            )
        }
        val comments = doc.select(".comm_all").firstOrNull()?.children()?.mapNotNull { c ->
            val author = c.selectFirst("a[href*=/id]") ?: return@mapNotNull null
            val clone = c.clone()
            clone.select("a[href*=/id]").remove()
            val body = cleanText(clone.text())
            if (body.isBlank()) return@mapNotNull null
            StrawberryComment(
                author = cleanText(author.text()).takeIf { it.isNotBlank() },
                authorUrl = author.absUrl("href").takeIf { it.isNotBlank() },
                time = null,
                body = body,
            )
        }.orEmpty()

        val notice = doc.selectFirst(".info_notif")?.text()?.let(::cleanText)?.takeIf { it.isNotBlank() }

        val recommended = parseRecommended(doc, baseUrl).filter { it.videoId != videoId }

        Log.d(
            TAG,
            "parseWatchPage: id=${videoId.logId()} locked=$isLocked " +
                "hasSource=${streamUrl != null} type=$mediaType",
        )

        return StrawberryVideoDetail(
            videoId = videoId,
            title = title,
            uploaderName = uploaderName,
            uploaderUrl = uploaderUrl,
            views = views,
            viewsRaw = viewsRaw,
            duration = null,
            fileSize = fileSize,
            favoriteCount = favoriteCount,
            isFavorited = isFavorited,
            tags = emptyList(),
            qualityLinks = emptyList(),
            qualityLinksByQuality = emptyMap(),
            streamUrlByQuality = streams,
            currentQuality = StrawberryQuality.ORIGINAL,
            currentMediaType = mediaType,
            recommendedVideos = recommended,
            coverUrl = coverUrl,
            downloadUrl = downloadHref,
            uploadedAt = uploadedAt,
            downloadCount = downloads,
            categoryName = categoryName,
            categoryId = categoryId,
            isVerifiedUploader = verified,
            likeUrl = likeUrl,
            dislikeUrl = dislikeUrl,
            bookmarkUrl = bookmarkUrl,
            sendTokensUrl = tokenUrl,
            premiumNotice = notice,
            comments = comments,
            commentForm = commentForm,
            isLocked = isLocked,
        )
    }

    private fun resolveCoverUrl(doc: Document, baseUrl: String, videoId: String): String {
        val poster = listOf("video.video_palyer", "video[poster]")
            .firstNotNullOfOrNull { sel ->
                doc.selectFirst(sel)?.attr("poster")?.takeIf { it.isNotBlank() }
            }
        resolveCover(poster, baseUrl)?.let { return it }

        StrawberryThumbCache.instance().get(videoId)?.let { return it }

        val meta = listOf(
            "meta[property=og:image]" to "content",
            "meta[name=twitter:image]" to "content",
            "link[rel=image_src]" to "href",
        ).firstNotNullOfOrNull { (sel, attr) ->
            doc.selectFirst(sel)?.attr(attr)?.takeIf { it.isNotBlank() }
        }
        return resolveCover(meta, baseUrl).orEmpty()
    }

    private fun resolveCover(raw: String?, baseUrl: String): String? {
        val value = raw?.trim()?.takeIf { it.isNotBlank() && !it.startsWith("data:") } ?: return null
        return resolveUrl(value, baseUrl)
    }

    fun parseStreamFromPage(
        html: String,
        baseUrl: String,
        quality: String,
    ): StreamResult? {
        val doc = Jsoup.parse(html, baseUrl)
        if (quality == StrawberryQuality.HLS) return parseHlsFromDoc(doc, baseUrl)

        return parseCurrentStreamFromDoc(doc, baseUrl, quality)
    }

    private fun parseCurrentStreamFromDoc(
        doc: Document,
        baseUrl: String,
        quality: String,
    ): StreamResult? {
        val videoEl = mainVideo(doc) ?: return null

        val hlsAttr = videoEl.attr("data-hls-src").takeIf { it.isNotBlank() }

        val sources = videoEl.select("source")
        for (source in sources) {
            val raw = source.attr("src").takeIf { it.isNotBlank() }
                ?: source.attr("data-savepage-src").takeIf { it.isNotBlank() }
                ?: continue
            val abs = normalizePlaybackUrl(raw, baseUrl) ?: continue
            val fromUrl = qualityOfStreamUrl(abs)
            if (fromUrl == quality || (quality == "original" && fromUrl == null)) {
                val mime = source.attr("type").takeIf { it.isNotBlank() }
                    ?: guessMime(abs)
                return StreamResult(
                    quality = quality,
                    url = abs,
                    mediaType = mime,
                    isHls = abs.contains(".m3u8"),
                )
            }
        }

        if (hlsAttr != null && quality == "original") {
            val abs = resolveUrl(hlsAttr, baseUrl) ?: return null
            return StreamResult(
                quality = quality,
                url = abs,
                mediaType = "application/vnd.apple.mpegurl",
                isHls = true,
            )
        }

        return null
    }

    private fun mainVideo(doc: Document): Element? =
        PLAYER_SELECTORS.firstNotNullOfOrNull { doc.selectFirst(it) }

    fun parseHlsFromDoc(doc: Document, baseUrl: String): StreamResult? {
        val videoEl = mainVideo(doc) ?: return null
        val raw = videoEl.attr("data-hls-src").takeIf { it.isNotBlank() }
            ?: videoEl.select("source").firstNotNullOfOrNull { s ->
                (s.attr("src").takeIf { it.isNotBlank() }
                    ?: s.attr("data-savepage-src").takeIf { it.isNotBlank() })
                    ?.takeIf { it.contains(".m3u8", true) || it.contains("/hls/", true) }
            } ?: return null
        val abs = resolveUrl(raw, baseUrl) ?: return null
        return StreamResult(
            quality = StrawberryQuality.HLS,
            url = abs,
            mediaType = "application/vnd.apple.mpegurl",
            isHls = true,
        )
    }

    /**
     * The current site exposes the player source as /files/load_files_load.php?load=…,
     * but the browser's actual media request uses the same token at /load_files/?load=….
     * Keep the opaque token untouched and normalize only the endpoint path.
     */
    fun normalizePlaybackUrl(raw: String, baseUrl: String): String? {
        val resolved = resolveUrl(raw, baseUrl) ?: return null
        return resolved.replace(
            Regex("""/files/load_files_load\.php(?=\?|$)""", RegexOption.IGNORE_CASE),
            "/load_files/",
        )
    }

    fun qualityOfStreamUrl(url: String): String? {
        val streamq = Regex("""/streamq/\d+/(\d+)""", RegexOption.IGNORE_CASE).find(url)
        if (streamq != null) return streamq.groupValues[1]

        if (url.contains("load_files_load.php", ignoreCase = true) ||
            Regex("""/load_files/?(?:\?|$)""", RegexOption.IGNORE_CASE).containsMatchIn(url)
        ) return "original"
        if (url.contains("/hls/", ignoreCase = true) ||
            url.contains(".m3u8", ignoreCase = true) ||
            Regex("""/stream/[a-f0-9]{16,}""", RegexOption.IGNORE_CASE).containsMatchIn(url)
        ) {
            return "original"
        }
        return null
    }

    private fun guessMime(url: String): String? = when {
        url.contains(".webm", ignoreCase = true) -> "video/webm"
        url.contains(".m3u8", ignoreCase = true) -> "application/vnd.apple.mpegurl"
        url.contains(".mp4", ignoreCase = true) -> "video/mp4"
        else -> null
    }

    private fun resolveUrl(raw: String, baseUrl: String): String? {
        if (raw.isBlank()) return null
        if (raw.startsWith("http://") || raw.startsWith("https://")) return raw
        if (raw.startsWith("//")) return "http:$raw"

        return runCatching { java.net.URI(baseUrl).resolve(raw).toString() }.getOrNull()
            ?: runCatching {
                val u = java.net.URI(baseUrl)
                if (raw.startsWith("/")) "${u.scheme}://${u.authority}$raw" else null
            }.getOrNull()
            ?: if (raw.startsWith("/")) baseUrl.trimEnd('/') + raw
            else baseUrl.trimEnd('/') + "/" + raw
    }

    private fun extractVideoId(doc: Document, baseUrl: String): String {
        val canonical = doc.selectFirst("link[rel=canonical]")?.attr("href")
            ?.takeIf { it.isNotBlank() }
        val fromCanonical = canonical?.let(StrawberryHtmlUtils::extractVideoId)
        if (fromCanonical != null) return fromCanonical

        val ogUrl = doc.selectFirst("meta[property=og:url]")?.attr("content")
            ?.takeIf { it.isNotBlank() }
        val fromOg = ogUrl?.let(StrawberryHtmlUtils::extractVideoId)
        if (fromOg != null) return fromOg

        val fromBase = StrawberryHtmlUtils.extractVideoId(baseUrl)
        if (fromBase != null) return fromBase

        val segment = StrawberryHtmlUtils.extractPathSegment(baseUrl)
        if (segment != null && segment.all(Char::isDigit)) return segment

        return ""
    }

    private fun parseRecommended(doc: Document, baseUrl: String): List<StrawberryVideoCard> =
        StrawberryListingParser.parseVideoCards(doc, baseUrl)

    fun parseDataDurationSeconds(html: String): Long? {
        val match = durationAttrRegex.find(html) ?: return null
        return match.groupValues[1].toDoubleOrNull()?.toLong()
    }
}
