package com.yenaly.han1meviewer.SitesHub.XXXParodyHD.data.parser

import com.yenaly.han1meviewer.SitesHub.XXXParodyHD.common.XXXParodyHDConstants
import com.yenaly.han1meviewer.SitesHub.XXXParodyHD.data.model.XXXParodyHDDetail
import com.yenaly.han1meviewer.SitesHub.XXXParodyHD.data.model.XXXParodyHDDownload
import com.yenaly.han1meviewer.SitesHub.XXXParodyHD.data.model.XXXParodyHDEmbed
import com.yenaly.han1meviewer.SitesHub.XXXParodyHD.data.model.XXXParodyHDLink
import com.yenaly.han1meviewer.SitesHub.XXXParodyHD.data.model.XXXParodyHDListPage
import com.yenaly.han1meviewer.SitesHub.XXXParodyHD.data.model.XXXParodyHDTerm
import com.yenaly.han1meviewer.SitesHub.XXXParodyHD.data.model.XXXParodyHDTermOption
import com.yenaly.han1meviewer.SitesHub.XXXParodyHD.data.model.XXXParodyHDTermsPage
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
            val obj = runCatching { JSONObject(el.data().trim()) }.getOrNull() ?: continue
            if (obj.has("@graph")) {
                val graph = obj.optJSONArray("@graph") ?: continue
                for (i in 0 until graph.length()) {
                    val node = graph.optJSONObject(i) ?: continue
                    if (node.optString("@type") == "VideoObject") return node
                }
            }
            if (obj.optString("@type") == "VideoObject") return obj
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

    private fun termOptions(selector: String, root: Element): List<XXXParodyHDTermOption> =
        root.select(selector).mapNotNull { a ->
            val title = a.text().trim()
            val url = a.absUrl("href").ifBlank { a.attr("href") }
            if (title.isBlank() || !url.startsWith("http")) null
            else XXXParodyHDTermOption(title, url, a.hasClass("on") || a.hasAttr("aria-current"))
        }.distinctBy { it.title }

    /** Parses the term directories (studios, genres, directors, pornstars, years, A-Z). */
    fun parseTermsPage(html: String): XXXParodyHDTermsPage {
        val doc = Jsoup.parse(html, XXXParodyHDConstants.BASE_URL)
        val termsArticle = doc.selectFirst("article.page-c--terms")
        if (termsArticle != null) {
            val title = termsArticle.selectFirst(".page-c__t")?.text()?.trim().orEmpty()
                .ifBlank { "Directory" }
            val terms = LinkedHashSet<XXXParodyHDTerm>()
            termsArticle.select(".tgrid a.tcard").forEach { a ->
                val url = a.absUrl("href").ifBlank { a.attr("href") }
                if (!url.startsWith("http")) return@forEach
                val name = a.selectFirst("b")?.text()?.trim().orEmpty()
                    .ifBlank { a.selectFirst("img")?.attr("alt")?.trim().orEmpty() }
                if (name.isBlank()) return@forEach
                terms += XXXParodyHDTerm(
                    title = name,
                    url = url,
                    count = a.selectFirst("small")?.text()?.trim().orEmpty(),
                    coverUrl = a.selectFirst("img")?.realImageUrl().orEmpty(),
                )
            }
            termsArticle.select(".chips--lg a.chip").forEach { a ->
                val url = a.absUrl("href").ifBlank { a.attr("href") }
                if (!url.startsWith("http")) return@forEach
                val count = a.selectFirst("small")?.text()?.trim().orEmpty()
                val name = a.text().trim().removeSuffix(count).trim()
                if (name.isBlank()) return@forEach
                terms += XXXParodyHDTerm(title = name, url = url, count = count)
            }
            return XXXParodyHDTermsPage(
                title = title,
                terms = terms.toList(),
                letters = termOptions("nav.az a[href]", termsArticle),
                sorts = termOptions(".tabs a[href]", termsArticle),
                hasSearch = termsArticle.selectFirst("form.tsearch") != null,
            )
        }
        val azb = doc.selectFirst("nav.azb--big")
        if (azb != null) {
            val terms = azb.select("a[href]").mapNotNull { a ->
                val url = a.absUrl("href").ifBlank { a.attr("href") }
                val name = a.selectFirst("b")?.text()?.trim().orEmpty()
                if (!url.startsWith("http") || name.isBlank()) null
                else XXXParodyHDTerm(
                    title = name,
                    url = url,
                    count = a.selectFirst("small")?.text()?.trim().orEmpty(),
                )
            }.distinctBy { it.url }
            return XXXParodyHDTermsPage(title = "Parody Titles A-Z", terms = terms)
        }
        return XXXParodyHDTermsPage(title = "Directory", terms = emptyList())
    }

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
        val category = linksInRow(info, "Category")
        val genres = linksInRow(info, "Genres")
        val categories = (category + genres).distinctBy { it.url }
        val tags = linksInRow(info, "Pornstars")
        val studio = linksInRow(info, "Studio").firstOrNull()?.title.orEmpty()
        val director = linksInRow(info, "Director")
        val releaseYear = linksInRow(info, "Release Year")
        val year = doc.selectFirst(".st--year")?.text()?.trim().orEmpty()
            .ifBlank { releaseYear.firstOrNull()?.title.orEmpty() }
        val postId = doc.selectFirst(".vote[data-id]")?.attr("data-id")?.trim().orEmpty()
            .ifBlank {
                doc.selectFirst("article.vid[class*=post-]")?.classNames()
                    ?.firstOrNull { it.matches(Regex("""post-\d+""")) }
                    ?.removePrefix("post-").orEmpty()
            }
        val views = doc.selectFirst(".st--views [data-views], .st--views b")?.text()?.trim().orEmpty()
            .ifBlank {
                doc.selectFirst(".st--views")?.text()?.trim()
                    ?.replace(Regex("""(?i)\s*views?$"""), "").orEmpty()
            }
        val vote = doc.selectFirst(".vote")
        val likes = vote?.selectFirst("[data-c=up]")?.text()?.trim().orEmpty()
        val dislikes = vote?.selectFirst("[data-c=down]")?.text()?.trim().orEmpty()
        val ratingPercent = vote?.selectFirst("[data-c=pct]")?.text()?.trim()
            ?.removeSuffix("%").orEmpty()
            .takeIf { it.toIntOrNull() != null }.orEmpty()
        val description = doc.selectFirst("meta[name=description]")?.attr("content")?.trim().orEmpty()
            .ifBlank { doc.selectFirst("meta[property=og:description]")?.attr("content")?.trim().orEmpty() }
        val embedUrl = doc.selectFirst(".embx[data-u]")?.attr("data-u")?.trim().orEmpty()
        val embedCode = doc.selectFirst(".embx__code")?.wholeText()?.trim().orEmpty()
        val recentSearches = doc.select("section.rs--single .rs__l a.chip[href]").mapNotNull { a ->
            val url = a.absUrl("href").ifBlank { a.attr("href") }
            val q = runCatching {
                java.net.URLDecoder.decode(java.net.URI(url).query.orEmpty(), "UTF-8")
                    .substringAfter("s=", "").replace('+', ' ')
            }.getOrDefault("")
            val title = q.ifBlank { a.text().trim() }
            if (title.isBlank() || !url.startsWith("http")) null else XXXParodyHDLink(title, url)
        }.distinctBy { it.url }

        return XXXParodyHDDetail(
            code = code,
            title = title,
            coverUrl = cover,
            pageUrl = XXXParodyHDConstants.videoUrl(code),
            date = date,
            durationSeconds = durationSeconds,
            resolution = resolution,
            studio = studio,
            postId = postId,
            views = views,
            year = year,
            description = description,
            likes = likes,
            dislikes = dislikes,
            ratingPercent = ratingPercent,
            embedUrl = embedUrl,
            embedCode = embedCode,
            category = category,
            genres = genres,
            director = director,
            releaseYear = releaseYear,
            recentSearches = recentSearches,
            categories = categories,
            tags = tags,
            downloads = parseDownloads(doc),
            embeds = parseEmbeds(doc),
            sources = emptyList(),
            related = parseRelated(doc, code),
        )
    }
}
