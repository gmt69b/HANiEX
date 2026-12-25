package com.yenaly.han1meviewer.SitesHub.PimpBunny.data.parser

import com.yenaly.han1meviewer.SitesHub.PimpBunny.common.PimpBunnyConstants
import com.yenaly.han1meviewer.SitesHub.PimpBunny.data.model.PimpBunnyDetail
import com.yenaly.han1meviewer.SitesHub.PimpBunny.data.model.PimpBunnyLink
import com.yenaly.han1meviewer.SitesHub.PimpBunny.data.model.PimpBunnyListPage
import com.yenaly.han1meviewer.SitesHub.PimpBunny.data.model.PimpBunnySource
import com.yenaly.han1meviewer.logic.model.HanimeInfo
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element

object PimpBunnyParser {

    private val ASTRO_SOURCE = Regex(
        """"name"\s*:\s*\[\s*0\s*,\s*"([^"]+)"\s*][\s\S]*?"src"\s*:\s*\[\s*0\s*,\s*"([^"]+)"""",
    )
    private val MEDIA_URL = Regex("""\.(mp4|m3u8)(/|\?|$)""", RegexOption.IGNORE_CASE)
    private val HEIGHT = Regex("""\b(2160|1440|1080|720|480|360|240)p?\b""")
    private val CONTENT_URL = Regex(""""contentUrl"\s*:\s*"([^"]+)"""")
    private val UPLOAD_DATE = Regex(""""uploadDate"\s*:\s*"([^"]+)"""")
    private val ISO_DURATION = Regex(""""duration"\s*:\s*"PT(?:(\d+)H)?(?:(\d+)M)?(?:(\d+)S)?"""")
    private val TITLE_SUFFIX = Regex("""\s*[-–|]\s*PimpBunny.*$""", RegexOption.IGNORE_CASE)

    private fun nextUrl(doc: Document): String? {
        val current = doc.selectFirst("[data-pagination] li > span")?.text()?.trim()?.toIntOrNull() ?: 1
        val next = (current + 1).toString()
        return doc.select("[data-pagination] a[href]").firstOrNull {
            it.attr("href").substringBefore('?').trimEnd('/').substringAfterLast('/') == next
        }?.absUrl("href")?.takeIf { it.isNotBlank() }
    }

    private fun Element.coverOf(): String {
        val img = selectFirst("img") ?: return ""
        return listOf("data-original", "data-src", "src")
            .map { img.absUrl(it) }
            .firstOrNull { it.isNotBlank() && !it.startsWith("data:") }
            .orEmpty()
    }

    internal fun parseVideoCard(el: Element): HanimeInfo? {
        val link = if (el.tagName() == "a") el else el.selectFirst("a[href*=/videos/]") ?: return null
        val code = PimpBunnyConstants.codeFromUrl(link.absUrl("href")) ?: return null
        val title = el.selectFirst("[class*=ui-card-title], [class*=_title_]")
            ?.let { it.attr("title").ifBlank { it.text() } }.orEmpty()
            .ifBlank { el.selectFirst("img")?.attr("alt").orEmpty() }
            .trim()
        if (title.isBlank()) return null
        return HanimeInfo(
            title = title,
            coverUrl = el.coverOf(),
            videoCode = code,
            duration = el.selectFirst("[class*=duration]")?.text()?.trim()?.ifBlank { null },
            views = el.selectFirst("[class*=views]")?.text()?.trim()?.ifBlank { null },
            itemType = HanimeInfo.NORMAL,
            currentArtist = "",
        )
    }

    private fun parseVideoCards(doc: Document): List<HanimeInfo> {
        val cards = doc.select(".b6m-video").mapNotNull(::parseVideoCard)
        val found = cards.ifEmpty { doc.select("a[href*=/videos/]:has(img)").mapNotNull(::parseVideoCard) }
        return found.distinctBy { it.videoCode }
    }

    fun parseListPage(html: String): PimpBunnyListPage {
        val doc = Jsoup.parse(html, PimpBunnyConstants.BASE_URL)
        return PimpBunnyListPage(items = parseVideoCards(doc), nextUrl = nextUrl(doc))
    }

    private fun source(url: String, label: String): PimpBunnySource? {
        val u = url.replace("\\/", "/").trim()
        if (!u.startsWith("http") || u.contains("_preview.mp4", ignoreCase = true)) return null
        val height = HEIGHT.find("$label $u")?.groupValues?.get(1)?.toIntOrNull() ?: 0
        val name = if (height > 0) "${height}p" else label.ifBlank { "Default" }
        return PimpBunnySource(name, u, height, PimpBunnyConstants.BASE_URL + "/")
    }

    private fun parseSources(doc: Document, html: String): List<PimpBunnySource> {
        val decoded = html.replace("&quot;", "\"").replace("&#34;", "\"").replace("&amp;", "&")
        val astro = ASTRO_SOURCE.findAll(decoded)
            .filter { MEDIA_URL.containsMatchIn(it.groupValues[2].replace("\\/", "/")) }
            .mapNotNull { source(it.groupValues[2], it.groupValues[1]) }
            .toList()
        val tags = doc.select("video source[src], source[type=video/mp4]")
            .mapNotNull { source(it.absUrl("src"), it.attr("label").ifBlank { it.attr("title") }) }
        val found = astro.ifEmpty { tags }.ifEmpty {
            val meta = doc.selectFirst("meta[property=og:video]")?.attr("content")
                ?: CONTENT_URL.find(html)?.groupValues?.get(1)
            listOfNotNull(meta?.let { source(it, "") })
        }
        return found.distinctBy { it.url }.distinctBy { it.label }
    }

    private fun Document.meta(property: String): String =
        selectFirst("meta[property=$property]")?.attr("content").orEmpty()

    private fun links(scope: List<Element>, segment: String): List<PimpBunnyLink> =
        scope.flatMap { it.select("a[href*=/$segment/]") }
            .filter { a -> a.parents().none { it.tagName() in setOf("header", "nav", "footer") } }
            .mapNotNull { a ->
                val url = a.absUrl("href")
                val path = runCatching { java.net.URI(url).path }.getOrNull().orEmpty()
                val name = a.selectFirst("span[title]")?.attr("title")?.ifBlank { null } ?: a.text()
                if (path.trim('/').split('/').size != 2 || name.isBlank()) null
                else PimpBunnyLink(name.trim(), url)
            }
            .distinctBy { it.url }

    fun parseDetail(html: String, code: String): PimpBunnyDetail? {
        val doc = Jsoup.parse(html, PimpBunnyConstants.BASE_URL)
        val title = doc.meta("og:title").ifBlank { doc.selectFirst("h1")?.text().orEmpty() }
            .replace(TITLE_SUFFIX, "").trim()
        if (title.isBlank()) return null
        val modelBlock = doc.select("[class*=_models_]").toList()
        val duration = ISO_DURATION.find(html)?.groupValues?.let { g ->
            (g[1].toLongOrNull() ?: 0L) * 3600 + (g[2].toLongOrNull() ?: 0L) * 60 + (g[3].toLongOrNull() ?: 0L)
        } ?: 0L
        return PimpBunnyDetail(
            code = code,
            title = title,
            coverUrl = doc.meta("og:image"),
            pageUrl = PimpBunnyConstants.videoUrl(code),
            date = UPLOAD_DATE.find(html)?.groupValues?.get(1).orEmpty().substringBefore('T'),
            durationSeconds = duration,
            views = "",
            models = (links(modelBlock, "models") + links(modelBlock, "onlyfans-creators")),
            categories = links(listOf(doc.body()), "categories"),
            tags = links(listOf(doc.body()), "tags"),
            sources = parseSources(doc, html),
            related = parseVideoCards(doc).filter { it.videoCode != code },
        )
    }
}
