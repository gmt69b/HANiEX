package com.yenaly.han1meviewer.SitesHub.PerverZija.data.parser

import com.yenaly.han1meviewer.SitesHub.PerverZija.common.PerverZijaConstants
import com.yenaly.han1meviewer.SitesHub.PerverZija.data.model.PerverZijaDetail
import com.yenaly.han1meviewer.SitesHub.PerverZija.data.model.PerverZijaEntity
import com.yenaly.han1meviewer.SitesHub.PerverZija.data.model.PerverZijaEntityPage
import com.yenaly.han1meviewer.SitesHub.PerverZija.data.model.PerverZijaLink
import com.yenaly.han1meviewer.SitesHub.PerverZija.data.model.PerverZijaListPage
import com.yenaly.han1meviewer.logic.model.HanimeInfo
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element

object PerverZijaParser {

    private val PLAYER_URL_REGEX = Regex(
        """(?:https?:)?//[A-Za-z0-9.\-]+\.xtremestream\.xyz/player/index\.php\?data=[0-9A-Za-z]+"""
    )
    private val ISO_DURATION = Regex("""PT(?:(\d+)H)?(?:(\d+)M)?(?:(\d+)S)?""")
    private val DATE_PUBLISHED = Regex(""""datePublished"\s*:\s*"([^"]+)"""")
    private val TRAILING_COUNT = Regex("""\s*\((\d[\d,.]*)\)\s*$""")
    private val JSON_DURATION = Regex(""""duration"\s*:\s*"(PT[^"]+)"""")

    private val WIDGET_HOSTS = listOf(
        "discord.com", "discordapp.com", "youtube.com", "youtu.be", "facebook.com",
        "twitter.com", "x.com", "instagram.com", "telegram.org", "t.me", "podbean.com",
        "spotify.com",
    )

    private fun hasNext(doc: Document): Boolean =
        doc.selectFirst("link[rel=next], .wp-pagenavi a.nextpostslink, a[rel=next]") != null

    fun parseListPage(html: String): PerverZijaListPage {
        val doc = Jsoup.parse(html, PerverZijaConstants.BASE_URL)
        var cards = doc.select("section.video-listing div.video-item")
        if (cards.isEmpty()) cards = doc.select("div.col-md-3:not(#sidebar) div.video-item")
        val items = cards.mapNotNull(::parseCard)
        return PerverZijaListPage(items = items.distinctBy { it.videoCode }, hasNext = hasNext(doc))
    }

    /** Reads a home page carousel, whose videos are a JSON array inside a script tag. */
    fun parseRail(html: String, dataId: String): List<HanimeInfo> {
        val json = Jsoup.parse(html).selectFirst("script#$dataId")?.data() ?: return emptyList()
        val array = runCatching { org.json.JSONArray(json) }.getOrNull() ?: return emptyList()
        return (0 until array.length()).mapNotNull { i ->
            val o = array.optJSONObject(i) ?: return@mapNotNull null
            val code = PerverZijaConstants.codeFromUrl(o.optString("url")) ?: return@mapNotNull null
            val title = o.optString("title").trim().ifBlank { return@mapNotNull null }
            HanimeInfo(
                title = title,
                coverUrl = o.optString("thumb"),
                videoCode = code,
                duration = o.optString("d").ifBlank { null },
                uploadTime = o.optString("rd").ifBlank { null },
                // "so" looks like ['Studio', 'https://...']
                genre = o.optString("so").substringAfter('\'', "").substringBefore('\'').ifBlank { null },
                itemType = HanimeInfo.NORMAL,
            )
        }.distinctBy { it.videoCode }
    }

    internal fun parseCard(el: Element): HanimeInfo? {
        val link = el.selectFirst("div.item-head h2 a[href], h2 a[href]")
            ?: el.selectFirst("div.item-thumbnail a[href]")
            ?: el.selectFirst("a[href]")
            ?: return null
        val code = PerverZijaConstants.codeFromUrl(link.absUrl("href")) ?: return null
        val img = el.selectFirst("div.item-thumbnail img, img")
        val title = link.text().trim()
            .ifBlank { link.attr("title").trim() }
            .ifBlank { img?.attr("title").orEmpty().trim() }
            .ifBlank { img?.attr("alt").orEmpty().trim() }
        if (title.isBlank()) return null
        val duration = el.selectFirst("span.time_dur")?.text()?.trim()?.ifBlank { null }
        val date = el.selectFirst("span.item-date")?.text()?.trim()?.ifBlank { null }
        val studio = el.select("div.item-info span a[rel~=category]").firstOrNull()
            ?.text()?.trim()?.ifBlank { null }
        return HanimeInfo(
            title = title,
            coverUrl = coverOf(img),
            videoCode = code,
            duration = duration,
            uploadTime = date,
            genre = studio,
            itemType = HanimeInfo.NORMAL,
        )
    }

    private fun coverOf(img: Element?): String {
        if (img == null) return ""
        for (attr in listOf("data-src", "data-original", "src")) {
            val v = img.absUrl(attr)
            if (v.isNotBlank() && !v.startsWith("data:")) return v
        }
        return ""
    }

    private fun entityPath(href: String): String =
        runCatching { java.net.URI(href).path }.getOrNull().orEmpty().trimEnd('/')

    fun parseEntities(html: String, kind: PerverZijaConstants.EntityKind): PerverZijaEntityPage {
        val doc = Jsoup.parse(html, PerverZijaConstants.BASE_URL)
        val prefix = when (kind) {
            PerverZijaConstants.EntityKind.STUDIOS -> "/studio/"
            PerverZijaConstants.EntityKind.STARS -> "/stars/"
            PerverZijaConstants.EntityKind.TAGS -> "/tag/"
        }
        val maxDepth = if (kind == PerverZijaConstants.EntityKind.STUDIOS) 2 else 1

        fun collect(scope: Element): List<PerverZijaEntity> =
            scope.select("a[href]").mapNotNull { a ->
                val path = entityPath(a.absUrl("href"))
                if (!path.startsWith(prefix)) return@mapNotNull null
                val rest = path.removePrefix(prefix)
                val segs = rest.split('/').filter { it.isNotBlank() }
                if (segs.isEmpty() || segs.size > maxDepth || segs.first() == "page") return@mapNotNull null
                val img = a.selectFirst("img")
                val name = a.ownText().trim()
                    .ifBlank { a.text().trim() }
                    .ifBlank { a.attr("title").trim() }
                    .ifBlank { img?.attr("alt").orEmpty().trim() }
                if (name.isBlank()) return@mapNotNull null
                // Studios and stars write the count after the name: "Name (12)".
                val count = a.selectFirst("span.count, small, em")?.text()?.trim().orEmpty()
                    .ifBlank { TRAILING_COUNT.find(name)?.groupValues?.get(1).orEmpty() }
                PerverZijaEntity(
                    name = name.replace(TRAILING_COUNT, ""),
                    path = path,
                    imageUrl = coverOf(img),
                    subtitle = count,
                )
            }.distinctBy { it.path }

        if (kind == PerverZijaConstants.EntityKind.TAGS) {
            parseTagDirectory(doc).takeIf { it.isNotEmpty() }
                ?.let { return PerverZijaEntityPage(items = it, hasNext = false) }
        }

        val main = doc.selectFirst("#content, div#body") ?: doc
        main.select("#sidebar").remove()
        var items = collect(main)
        if (items.isEmpty()) items = collect(Jsoup.parse(html, PerverZijaConstants.BASE_URL))
        return PerverZijaEntityPage(items = items, hasNext = hasNext(doc))
    }

    /**
     * The tags page: picture cards for the popular tags, then an A-Z list of every tag.
     * Cards come first so their pictures are kept when the list repeats a tag.
     */
    private fun parseTagDirectory(doc: Document): List<PerverZijaEntity> {
        fun tag(a: Element?, name: String, count: String, image: String): PerverZijaEntity? {
            val path = entityPath(a?.absUrl("href").orEmpty())
            if (!path.startsWith("/tag/") || name.isBlank()) return null
            return PerverZijaEntity(name = name, path = path, imageUrl = image, subtitle = count)
        }

        val cards = doc.select(".pgt-card").mapNotNull { card ->
            tag(
                a = card.selectFirst("a.pgt-link"),
                name = card.selectFirst(".pgt-name")?.text()?.trim().orEmpty(),
                count = card.selectFirst(".pgt-num")?.text()?.trim().orEmpty(),
                // Covers are written as http:// links, which Android blocks by default.
                image = coverOf(card.selectFirst("img")).replaceFirst("http://", "https://"),
            )
        }
        val all = doc.select(".pgt-blk li > a").mapNotNull { a ->
            tag(
                a = a,
                name = a.selectFirst("span:not(.pgt-n)")?.text()?.trim().orEmpty(),
                count = a.selectFirst("span.pgt-n")?.text()?.trim().orEmpty(),
                image = "",
            )
        }
        return (cards + all).distinctBy { it.path }
    }

    private fun link(a: Element) = PerverZijaLink(a.text().trim(), a.absUrl("href"))

    fun parseDetail(html: String, code: String): PerverZijaDetail? {
        val doc = Jsoup.parse(html, PerverZijaConstants.BASE_URL)
        val title = doc.selectFirst("h1")?.text()?.trim().orEmpty()
            .ifBlank { doc.selectFirst("meta[property=og:title]")?.attr("content").orEmpty().trim() }
        if (title.isBlank()) return null

        val cover = doc.selectFirst("meta[property=og:image]")?.absUrl("content").orEmpty()
        val description = doc.selectFirst("meta[property=og:description]")?.attr("content")
            .orEmpty().trim()

        val ld = doc.select("script[type=application/ld+json]").joinToString("\n") { it.data() }
        val date = DATE_PUBLISHED.find(ld)?.groupValues?.get(1)?.substringBefore('T').orEmpty()
        val seconds = JSON_DURATION.find(ld)?.groupValues?.get(1)?.let(::isoSeconds) ?: 0L

        val taxLinks = doc.select("div.item-tax-list a[href], div.f-tr-tags a[href]")
        fun byPath(part: String) = taxLinks.filter { entityPath(it.absUrl("href")).startsWith(part) }
            .map(::link).filter { it.title.isNotBlank() }.distinctBy { it.url }

        val related = doc.select("div.xs-related-item").mapNotNull { item ->
            val a = item.selectFirst("a[href]") ?: return@mapNotNull null
            val relCode = PerverZijaConstants.codeFromUrl(a.absUrl("href")) ?: return@mapNotNull null
            val relTitle = item.selectFirst("div.xs-related-title a")?.text()?.trim().orEmpty()
                .ifBlank { a.attr("title").trim() }
            if (relTitle.isBlank()) return@mapNotNull null
            HanimeInfo(
                title = relTitle,
                coverUrl = coverOf(item.selectFirst("a img")),
                videoCode = relCode,
                itemType = HanimeInfo.NORMAL,
            )
        }.filter { it.videoCode != code }.distinctBy { it.videoCode }

        return PerverZijaDetail(
            code = code,
            title = title,
            coverUrl = cover,
            pageUrl = PerverZijaConstants.videoUrl(code),
            description = description,
            date = date,
            durationSeconds = seconds,
            playerUrl = playerEmbed(doc, html).orEmpty(),
            studios = byPath("/studio/"),
            stars = byPath("/stars/"),
            tags = byPath("/tag/"),
            related = related,
        )
    }

    private fun isoSeconds(iso: String): Long {
        val m = ISO_DURATION.matchEntire(iso.trim()) ?: return 0L
        val (h, mi, s) = m.destructured
        return (h.toLongOrNull() ?: 0L) * 3600 + (mi.toLongOrNull() ?: 0L) * 60 + (s.toLongOrNull() ?: 0L)
    }

    fun playerEmbed(doc: Document, rawHtml: String = ""): String? {
        val srcs = doc.select("iframe[src]").map { it.attr("src").trim() }
            .filter { it.isNotEmpty() }
            .map { if (it.startsWith("//")) "https:$it" else it }
        srcs.firstOrNull { it.contains(PerverZijaConstants.PLAYER_DOMAIN) }?.let { return it }
        srcs.firstOrNull(::isPlayerEmbedUrl)?.let { return it }
        val fromBlob = PLAYER_URL_REGEX.find(rawHtml.ifEmpty { doc.html() })?.value
        return fromBlob?.let { if (it.startsWith("//")) "https:$it" else it }
    }

    private fun isPlayerEmbedUrl(url: String): Boolean {
        if (!url.startsWith("http://") && !url.startsWith("https://")) return false
        val host = url.substringAfter("://").substringBefore('/').substringBefore(':').lowercase()
        return host.isNotEmpty() && WIDGET_HOSTS.none { host == it || host.endsWith(".$it") }
    }
}
