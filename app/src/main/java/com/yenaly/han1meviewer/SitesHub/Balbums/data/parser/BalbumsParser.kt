package com.yenaly.han1meviewer.SitesHub.Balbums.data.parser

import com.yenaly.han1meviewer.SitesHub.Balbums.common.BalbumsConstants
import com.yenaly.han1meviewer.SitesHub.Balbums.data.model.BalbumsAlbumPage
import com.yenaly.han1meviewer.SitesHub.Balbums.data.model.BalbumsFile
import com.yenaly.han1meviewer.SitesHub.Balbums.data.model.BalbumsFileKind
import com.yenaly.han1meviewer.SitesHub.Balbums.data.model.BalbumsFilePage
import com.yenaly.han1meviewer.SitesHub.Balbums.data.model.BalbumsListPage
import com.yenaly.han1meviewer.logic.model.HanimeInfo
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import org.jsoup.Jsoup
import org.jsoup.nodes.Element

object BalbumsParser {

    private val IMAGE_EXT = setOf("jpg", "jpeg", "png", "gif", "webp", "avif", "bmp", "heic")
    private val VIDEO_EXT = setOf("mp4", "webm", "mkv", "mov", "m4v", "avi", "ts", "flv", "wmv", "mpg", "mpeg")
    private val AUDIO_EXT = setOf("mp3", "m4a", "wav", "flac", "ogg", "aac", "opus")

    private val ALBUM_TOTAL = Regex("""with\s+(\d+)\s+files?""", RegexOption.IGNORE_CASE)
    private val ALBUM_HEADER = Regex("""\(\s*([^)]+?)\s*\)\s*(\d+)\s+files?""", RegexOption.IGNORE_CASE)
    private val SIZE_TEXT = Regex("""\d+(?:[.,]\d+)?\s*(?:[KMGT]?B)\b""", RegexOption.IGNORE_CASE)
    private val JS_CDN = Regex("""var\s+jsCDN\s*=\s*"((?:[^"\\]|\\.)*)"""")
    private val JS_TYPE = Regex("""var\s+jsType\s*=\s*"((?:[^"\\]|\\.)*)"""")
    private val JS_COVER = Regex("""var\s+videoCoverUrl\s*=\s*"((?:[^"\\]|\\.)*)"""")
    private val JS_SIGN = Regex("""var\s+signUrl\s*=\s*"((?:[^"\\]|\\.)*)\"""")
    private val ALBUM_LINK = Regex("""/a/([^/"'?#\s]+)""")
    private val PAGE_PARAM = Regex("""[?&]page=(\d+)""")

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    fun kindOfName(name: String): BalbumsFileKind =
        when (name.substringAfterLast('.', "").lowercase()) {
            in IMAGE_EXT -> BalbumsFileKind.IMAGE
            in VIDEO_EXT -> BalbumsFileKind.VIDEO
            in AUDIO_EXT -> BalbumsFileKind.AUDIO
            else -> BalbumsFileKind.FILE
        }

    private fun kindOfMime(mime: String?): BalbumsFileKind? = when {
        mime == null -> null
        mime.startsWith("video/") || mime.contains("matroska", ignoreCase = true) ||
            mime.contains("mkv", ignoreCase = true) -> BalbumsFileKind.VIDEO
        mime.startsWith("image/") -> BalbumsFileKind.IMAGE
        mime.startsWith("audio/") -> BalbumsFileKind.AUDIO
        else -> null
    }

    private fun unescapeJs(raw: String): String {
        if ('\\' !in raw) return raw
        val sb = StringBuilder(raw.length)
        var i = 0
        while (i < raw.length) {
            val c = raw[i]
            if (c == '\\' && i + 1 < raw.length) {
                val n = raw[i + 1]
                if (n == 'u' && i + 5 < raw.length) {
                    val code = raw.substring(i + 2, i + 6).toIntOrNull(16)
                    if (code != null) {
                        sb.append(code.toChar())
                        i += 6
                        continue
                    }
                }
                sb.append(n)
                i += 2
            } else {
                sb.append(c)
                i++
            }
        }
        return sb.toString()
    }

    private fun cleanUrl(raw: String?): String = raw.orEmpty().trim()

    fun parseListPage(html: String): BalbumsListPage {
        val doc = Jsoup.parse(html, BalbumsConstants.BASE_URL + "/")
        val items = doc.select("main a[href]")
            .mapNotNull(::parseCard)
            .distinctBy { it.videoCode }
        val next = doc.select("a[href]")
            .firstOrNull { it.text().trim().startsWith("Next", ignoreCase = true) }
            ?.absUrl("href")
            ?.takeIf { it.isNotBlank() && !it.endsWith("#") }
        return BalbumsListPage(items = items, nextUrl = next)
    }

    private fun parseCard(el: Element): HanimeInfo? {
        val code = BalbumsConstants.codeFromUrl(el.absUrl("href")) ?: return null
        val heading = el.selectFirst("h3") ?: return null
        val img = el.selectFirst("img")
        val title = heading.text().trim().ifBlank { img?.attr("alt").orEmpty().trim() }
        if (title.isBlank()) return null
        val facts = el.select("span")
            .map { it.text().trim() }
            .filter { it.isNotBlank() && !it.startsWith("OPEN", ignoreCase = true) }
        return HanimeInfo(
            title = title,
            coverUrl = cleanUrl(img?.attr("src")),
            videoCode = code,
            duration = facts.getOrNull(0),
            genre = facts.getOrNull(1),
            itemType = HanimeInfo.NORMAL,
        )
    }

    fun parseLive(body: String): BalbumsListPage {
        val root = runCatching { json.parseToJsonElement(body).jsonObject }.getOrNull()
            ?: return BalbumsListPage(emptyList(), null)
        val albums = (root["albums"] as? JsonArray).orEmpty().mapNotNull { el ->
            val o = el as? JsonObject ?: return@mapNotNull null
            val id = o.str("identifier") ?: return@mapNotNull null
            HanimeInfo(
                title = o.str("name").orEmpty().ifBlank { id },
                coverUrl = cleanUrl(o.str("thumbnail")),
                videoCode = BalbumsConstants.albumCode(id),
                duration = null,
                genre = viewersLabel(o),
                itemType = HanimeInfo.NORMAL,
            )
        }
        val files = (root["files"] as? JsonArray).orEmpty().mapNotNull { el ->
            val o = el as? JsonObject ?: return@mapNotNull null
            val slug = o.str("slug") ?: return@mapNotNull null
            HanimeInfo(
                title = o.str("original").orEmpty().ifBlank { slug },
                coverUrl = cleanUrl(o.str("thumbnail")),
                videoCode = BalbumsConstants.fileCode(slug),
                duration = o.str("type")?.substringBefore('/')?.replaceFirstChar { it.uppercase() },
                genre = viewersLabel(o),
                itemType = HanimeInfo.NORMAL,
            )
        }
        return BalbumsListPage(items = (albums + files).distinctBy { it.videoCode }, nextUrl = null)
    }

    private fun JsonObject.str(key: String): String? =
        (this[key] as? kotlinx.serialization.json.JsonPrimitive)?.contentOrNull

    private fun viewersLabel(o: JsonObject): String? =
        (o["viewers"] as? kotlinx.serialization.json.JsonPrimitive)?.intOrNull?.let { "$it viewers" }

    fun parseAlbum(html: String, code: String, requestedPage: Int): BalbumsAlbumPage? {
        val doc = Jsoup.parse(html, BalbumsConstants.BUNKR_URL + "/")
        val title = doc.selectFirst("main h1")?.text()?.trim().orEmpty()
            .ifBlank { doc.title().substringBefore('|').trim() }
        val rows = doc.select("div.theItem")
        val files = rows.mapNotNull(::parseAlbumRow).distinctBy { it.slug }
        if (title.isBlank() && files.isEmpty()) return null

        val header = doc.selectFirst("p.visitors span.font-semibold")?.text().orEmpty()
        val headerMatch = ALBUM_HEADER.find(header)
        val ogDescription = doc.selectFirst("meta[property=og:description]")?.attr("content").orEmpty()
        val total = ALBUM_TOTAL.find(ogDescription)?.groupValues?.get(1)?.toIntOrNull()
            ?: headerMatch?.groupValues?.get(2)?.toIntOrNull()

        var totalPages = requestedPage
        var hasNext = false
        doc.select("nav.pagination a[href]").forEach { a ->
            val n = a.text().trim().toIntOrNull()
                ?: PAGE_PARAM.find(a.attr("href"))?.groupValues?.get(1)?.toIntOrNull()
            if (n != null && a.text().trim().all { it.isDigit() }) totalPages = maxOf(totalPages, n)
            else hasNext = true
        }
        if (hasNext && totalPages <= requestedPage) totalPages = requestedPage + 1

        return BalbumsAlbumPage(
            code = code,
            title = title,
            pageUrl = BalbumsConstants.albumUrl(code),
            coverUrl = cleanUrl(doc.selectFirst("meta[property=og:image]")?.attr("content"))
                .ifBlank { files.firstOrNull { it.thumbUrl.isNotBlank() }?.thumbUrl.orEmpty() },
            fileCount = total,
            sizeText = headerMatch?.groupValues?.get(1),
            page = requestedPage,
            totalPages = totalPages,
            files = files,
        )
    }

    private fun parseAlbumRow(row: Element): BalbumsFile? {
        val href = row.selectFirst("a[href*=\"/f/\"]")?.attr("href") ?: return null
        val slug = href.substringAfter("/f/").substringBefore('?').substringBefore('#').trim('/')
        if (slug.isBlank()) return null
        val name = row.selectFirst(".theName")?.text()?.trim()
            ?: row.attr("title").trim()
        val typeClass = row.select("span[class*=type-]")
            .firstNotNullOfOrNull { span ->
                span.classNames().firstOrNull { it.startsWith("type-") }?.removePrefix("type-")
            }
        val byName = kindOfName(name)
        val kind = when (typeClass) {
            "Image" -> BalbumsFileKind.IMAGE
            "Video" -> BalbumsFileKind.VIDEO
            "Audio" -> BalbumsFileKind.AUDIO
            // Bunkr tags containers it does not preview (mkv, avi, ts...) as plain "File" although
            // they stream fine; without this they never reached the player.
            "File" -> byName
            else -> byName
        }
        val thumb = cleanUrl(row.selectFirst("img.grid-images_box-img")?.attr("src"))
        return BalbumsFile(
            slug = slug,
            name = name.ifBlank { slug },
            sizeText = row.selectFirst(".theSize")?.text()?.trim().orEmpty(),
            kind = kind,
            thumbUrl = thumb,
            dateText = row.selectFirst(".theDate")?.text()?.trim().orEmpty(),
        )
    }

    fun parseFilePage(html: String, slug: String): BalbumsFilePage? {
        val doc = Jsoup.parse(html, BalbumsConstants.BUNKR_URL + "/")
        val cdn = JS_CDN.find(html)?.groupValues?.get(1)?.let(::unescapeJs)?.takeIf { it.isNotBlank() }
        val mime = JS_TYPE.find(html)?.groupValues?.get(1)?.let(::unescapeJs)?.takeIf { it.isNotBlank() }
        val name = doc.selectFirst("main h1")?.text()?.trim().orEmpty()
            .ifBlank { doc.title().substringBefore('|').trim() }
        if (name.isBlank() && cdn == null) return null
        val hasImage = doc.selectFirst("#img-main") != null
        val kind = kindOfMime(mime)
            ?: (if (hasImage) BalbumsFileKind.IMAGE else kindOfName(name))
                .let { if (it == BalbumsFileKind.FILE) kindOfName(name) else it }
        val size = doc.selectFirst("main p.text-xs")?.text().orEmpty()
            .let { SIZE_TEXT.find(it)?.value }.orEmpty()
        val albumCode = doc.select("a[href*=\"/a/\"]")
            .firstNotNullOfOrNull { ALBUM_LINK.find(it.attr("href"))?.groupValues?.get(1) }
            ?.let(BalbumsConstants::albumCode)
        val download = doc.select("a[href]")
            .firstOrNull { it.text().trim().equals("Download", ignoreCase = true) }
            ?.absUrl("href")?.takeIf { it.isNotBlank() }
        return BalbumsFilePage(
            slug = slug,
            name = name.ifBlank { slug },
            sizeText = size,
            kind = kind,
            cdnUrl = cdn,
            mime = mime,
            posterUrl = JS_COVER.find(html)?.groupValues?.get(1)?.let(::unescapeJs)?.takeIf { it.isNotBlank() },
            albumCode = albumCode,
            downloadUrl = download,
            // The signing host changes from time to time, so follow the one the page itself uses.
            signUrl = JS_SIGN.find(html)?.groupValues?.get(1)?.let(::unescapeJs)?.takeIf { it.isNotBlank() },
        )
    }
}
