package com.yenaly.han1meviewer.SitesHub.XXXParodyHD.data.parser

import com.yenaly.han1meviewer.SitesHub.XXXParodyHD.common.XXXParodyHDConstants
import com.yenaly.han1meviewer.SitesHub.XXXParodyHD.data.model.XXXParodyHDDetail
import com.yenaly.han1meviewer.SitesHub.XXXParodyHD.data.model.XXXParodyHDDownload
import com.yenaly.han1meviewer.SitesHub.XXXParodyHD.data.model.XXXParodyHDEmbed
import com.yenaly.han1meviewer.SitesHub.XXXParodyHD.data.model.XXXParodyHDLink
import com.yenaly.han1meviewer.SitesHub.XXXParodyHD.data.model.XXXParodyHDListPage
import com.yenaly.han1meviewer.logic.model.HanimeInfo
import org.json.JSONArray
import org.json.JSONObject
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element

object XXXParodyHDParser {

    private val CLOCK_DURATION_REGEX = Regex("""(?:(\d{1,2}):)?(\d{1,2}):(\d{2})""")
    private val ISO_DURATION_REGEX = Regex(
        """PT(?:(\d+)H)?(?:(\d+)M)?(?:(\d+)S)?""",
        RegexOption.IGNORE_CASE,
    )

    private fun hostOf(url: String): String =
        runCatching { java.net.URI(url).host }.getOrNull()
            .orEmpty().lowercase().removePrefix("www.")

    internal fun normalizeImageUrl(raw: String): String {
        val url = raw.trim()
        if (url.isBlank() || url.startsWith("data:")) return ""
        val resolved = when {
            url.startsWith("//") -> "https:$url"
            url.startsWith("http://") || url.startsWith("https://") -> url
            else -> XXXParodyHDConstants.absUrl(url)
        }
        return resolved.replace(" ", "%20")
    }

    private fun Element.realImageUrl(): String {
        for (name in listOf("data-src", "data-lazy-src", "data-original", "src")) {
            val raw = attr(name).trim()
            if (raw.isBlank() || raw.startsWith("data:")) continue
            val url = normalizeImageUrl(absUrl(name))
            if (url.startsWith("http")) return url
        }
        return ""
    }

    private fun hasNext(doc: Document): Boolean =
        doc.selectFirst(".pgb a[rel=next][href], a.next.page-numbers[href], link[rel=next][href]") != null

    internal fun parseCard(el: Element): HanimeInfo? {
        val link = el.selectFirst("h3.card__t a[href], h2.card__t a[href]") ?: return null
        val url = link.absUrl("href").ifBlank { link.attr("href") }
        val code = XXXParodyHDConstants.codeFromUrl(url) ?: return null
        val title = link.text().trim()
            .ifBlank { el.selectFirst("img.card__img")?.attr("alt").orEmpty().trim() }
        if (title.isBlank()) return null
        val img = el.selectFirst("img.card__img, img")
        val year = el.selectFirst(".card__q")?.text()?.trim().orEmpty()
        val duration = el.selectFirst(".card__dur")?.text()?.trim()
        val views = el.selectFirst(".m-v")?.text()?.trim()
            ?.replace(Regex("""\s+"""), " ")
        return HanimeInfo(
            title = title,
            coverUrl = img?.realImageUrl().orEmpty(),
            videoCode = code,
            duration = duration?.takeIf { it.isNotBlank() },
            views = views?.takeIf { it.isNotBlank() },
            uploadTime = year.ifBlank { null },
            currentArtist = el.selectFirst(".card__by")?.text()?.trim()?.takeIf { it.isNotBlank() },
            itemType = HanimeInfo.NORMAL,
        )
    }

    fun parseListPage(html: String): XXXParodyHDListPage {
        val doc = Jsoup.parse(html, XXXParodyHDConstants.BASE_URL)
        val items = doc.select("article.card").mapNotNull(::parseCard).distinctBy { it.videoCode }
        return XXXParodyHDListPage(
            items = items,
            hasNext = items.isNotEmpty() && hasNext(doc),
        )
    }

    private fun parseJsonLd(doc: Document): JSONObject? {
        for (el in doc.select("""script[type="application/ld+json"]""")) {
            val raw = el.data().trim()
            runCatching {
                val obj = JSONObject(raw)
                if (obj.has("@graph")) {
                    val graph = obj.optJSONArray("@graph") ?: return@runCatching null
                    for (i in 0 until graph.length()) {
                        val node = graph.optJSONObject(i) ?: continue
                        if (node.optString("@type") == "VideoObject") return node
                    }
                }
                if (obj.optString("@type") == "VideoObject") return obj
            }.getOrNull()?.let { return it }
        }
        return null
    }

    private fun parseIsoDuration(raw: String): Long {
        val m = ISO_DURATION_REGEX.find(raw.trim()) ?: return 0L
        val h = m.groupValues[1].toLongOrNull() ?: 0L
        val min = m.groupValues[2].toLongOrNull() ?: 0L
        val s = m.groupValues[3].toLongOrNull() ?: 0L
        return h * 3600 + min * 60 + s
    }

    private fun parseClockDuration(raw: String): Long {
        val m = CLOCK_DURATION_REGEX.find(raw.trim()) ?: return 0L
        val h = m.groupValues[1].toLongOrNull() ?: 0L
        val min = m.groupValues[2].toLongOrNull() ?: 0L
        val s = m.groupValues[3].toLongOrNull() ?: 0L
        return h * 3600 + min * 60 + s
    }

    private fun linksInRow(info: Element?, label: String): List<XXXParodyHDLink> {
        if (info == null) return emptyList()
        val row = info.select(".row").firstOrNull { row ->
            row.selectFirst("b")?.text()?.trim()?.equals(label, ignoreCase = true) == true
        } ?: return emptyList()
        return row.select("a[href]").mapNotNull { a ->
            val title = a.text().trim().ifBlank { a.attr("title").trim() }
            val url = a.absUrl("href").ifBlank { a.attr("href") }
            if (title.isBlank() || !url.startsWith("http")) null
            else XXXParodyHDLink(title, url)
        }.distinctBy { it.url }
    }

    private fun parseEmbeds(doc: Document): List<XXXParodyHDEmbed> {
        val hlm = doc.selectFirst("section.hlm[data-servers]") ?: return emptyList()
        val raw = hlm.attr("data-servers").trim()
        if (raw.isBlank()) return emptyList()
        val array = runCatching { JSONArray(raw) }.getOrNull() ?: return emptyList()
        val embeds = mutableListOf<XXXParodyHDEmbed>()
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val url = obj.optString("u").trim()
            if (!url.startsWith("http")) continue
            val label = obj.optString("l").trim().ifBlank { hostOf(url) }
            embeds += XXXParodyHDEmbed(
                label = label,
                url = url,
                key = obj.optString("x").trim(),
                group = obj.optString("g").trim(),
            )
        }
        if (embeds.isNotEmpty()) return embeds.distinctBy { it.url }
        return doc.select(".hlm-row--stream button.hlm-btn[data-hash]").mapNotNull { btn ->
            val url = btn.attr("data-u").trim()
            if (!url.startsWith("http")) null
            else XXXParodyHDEmbed(
                label = btn.selectFirst(".hlm-btn__label")?.text()?.trim().orEmpty().ifBlank { "Server" },
                url = url,
            )
        }.distinctBy { it.url }
    }

    private fun parseDownloads(doc: Document): List<XXXParodyHDDownload> =
        doc.select(".hlm-row--download a.hlm-btn[href]").mapNotNull { a ->
            val url = a.absUrl("href").ifBlank { a.attr("href") }.trim()
            if (!url.startsWith("http")) return@mapNotNull null
            val label = a.selectFirst(".hlm-btn__label")?.text()?.trim()
                .orEmpty().ifBlank { a.attr("title").trim().substringAfterLast('-').trim() }
                .ifBlank { hostOf(url).substringBeforeLast('.').replaceFirstChar { it.titlecase() } }
            XXXParodyHDDownload(label, url)
        }.distinctBy { it.url }

    private fun parseRelated(doc: Document, currentCode: String): List<HanimeInfo> =
        doc.select("section.sec article.card").mapNotNull(::parseCard)
            .filter { it.videoCode != currentCode }
            .distinctBy { it.videoCode }

    fun parseDetail(html: String, code: String): XXXParodyHDDetail? {
        val doc = Jsoup.parse(html, XXXParodyHDConstants.BASE_URL)
        val ld = parseJsonLd(doc)
        val title = doc.selectFirst("h1.vid__t")?.text()?.trim()
            ?: ld?.optString("name")?.trim()
            ?: doc.selectFirst("meta[property=og:title]")?.attr("content")?.trim()
        if (title.isNullOrBlank()) return null

        val ldCover = runCatching {
            val raw = ld?.opt("thumbnailUrl")
            when (raw) {
                is org.json.JSONArray -> raw.optString(0)
                else -> raw?.toString().orEmpty()
            }
        }.getOrDefault("").ifBlank { ld?.optString("contentUrl").orEmpty() }
        val cover = normalizeImageUrl(
            doc.selectFirst(".hlm-screen__poster")?.absUrl("src").orEmpty().ifBlank {
                ldCover.ifBlank {
                    doc.selectFirst("meta[property=og:image]")?.attr("content").orEmpty()
                }
            }
        )

        val date = doc.selectFirst(".vid__bar time[datetime]")?.attr("datetime")
            ?.substringBefore('T').orEmpty().ifBlank {
                ld?.optString("uploadDate")?.substringBefore('T').orEmpty()
            }

        val durationSeconds = parseClockDuration(doc.selectFirst(".st--duration")?.text().orEmpty())
            .takeIf { it > 0 }
            ?: parseIsoDuration(ld?.optString("duration").orEmpty())

        val resolution = doc.selectFirst(".vid__k")?.text()?.trim().orEmpty()
        val info = doc.selectFirst(".info")
        val categories = listOf(
            linksInRow(info, "Category"),
            linksInRow(info, "Genres"),
        ).flatten().distinctBy { it.url }
        val tags = linksInRow(info, "Pornstars")
        val studio = linksInRow(info, "Studio").firstOrNull()?.title.orEmpty()

        return XXXParodyHDDetail(
            code = code,
            title = title,
            coverUrl = cover,
            pageUrl = XXXParodyHDConstants.videoUrl(code),
            date = date,
            durationSeconds = durationSeconds,
            resolution = resolution,
            studio = studio,
            categories = categories,
            tags = tags,
            downloads = parseDownloads(doc),
            embeds = parseEmbeds(doc),
            sources = emptyList(),
            related = parseRelated(doc, code),
        )
    }
}
