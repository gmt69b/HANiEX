package com.yenaly.han1meviewer.SitesHub.CandidShiny.data.parser

import com.yenaly.han1meviewer.SitesHub.CandidShiny.common.CandidShinyConstants
import com.yenaly.han1meviewer.SitesHub.CandidShiny.data.model.CandidShinyCategory
import com.yenaly.han1meviewer.SitesHub.CandidShiny.data.model.CandidShinyDetail
import com.yenaly.han1meviewer.SitesHub.CandidShiny.data.model.CandidShinyLink
import com.yenaly.han1meviewer.SitesHub.CandidShiny.data.model.CandidShinyListPage
import com.yenaly.han1meviewer.logic.model.HanimeInfo
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element

object CandidShinyParser {

    private val SITE_TITLE_SUFFIX =
        Regex("""\s*[-–|]\s*candid\s*shiny.*$""", RegexOption.IGNORE_CASE)
    private val COUNT_SUFFIX = Regex(""":\s*[\d,.]+\s*videos?\s*$""", RegexOption.IGNORE_CASE)

    private fun hasNext(doc: Document): Boolean =
        doc.select("ul.paginator a:has(i.icon-angle-right)").any { it.attr("href").isNotBlank() }

    fun parseListPage(html: String): CandidShinyListPage {
        val doc = Jsoup.parse(html, CandidShinyConstants.BASE_URL)
        return CandidShinyListPage(
            items = parseCards(doc),
            hasNext = hasNext(doc),
        )
    }

    private fun parseCards(root: Element): List<HanimeInfo> =
        root.select("div.thumbs > div.th").mapNotNull(::parseCard).distinctBy { it.videoCode }

    internal fun parseCard(el: Element): HanimeInfo? {
        val link = el.selectFirst("div.th-image a[href]") ?: el.selectFirst("a[href]") ?: return null
        val code = CandidShinyConstants.codeFromUrl(link.absUrl("href")) ?: return null
        val img = link.selectFirst("img[data-tn]") ?: el.selectFirst("img[data-tn]")
        val tn = img?.attr("data-tn").orEmpty().ifBlank { CandidShinyConstants.idOf(code) }
        return HanimeInfo(
            title = CandidShinyConstants.fallbackTitle(code),
            coverUrl = CandidShinyConstants.coverFromTn(tn),
            videoCode = code,
            itemType = HanimeInfo.NORMAL,
        )
    }

    fun parseCategories(html: String): List<CandidShinyCategory> {
        val doc = Jsoup.parse(html, CandidShinyConstants.BASE_URL)
        val fromCards = doc.select("div.thumbs > div.th").mapNotNull { el ->
            val a = el.selectFirst("div.th-image a[href]") ?: return@mapNotNull null
            val path = categoryPathOf(a.absUrl("href")) ?: return@mapNotNull null
            val name = el.selectFirst("a.th-title")?.text().orEmpty().trim()
                .ifBlank { a.attr("title").replace(COUNT_SUFFIX, "").trim() }
                .ifBlank { CandidShinyConstants.prettyCategory(path.trim('/')) }
            CandidShinyCategory(
                name = name,
                path = path,
                count = a.selectFirst("span.th-videos")?.text().orEmpty().trim(),
                coverUrl = CandidShinyConstants.coverFromTn(
                    a.selectFirst("img[data-tn]")?.attr("data-tn").orEmpty()
                ),
            )
        }
        if (fromCards.isNotEmpty()) return fromCards.distinctBy { it.path }

        return doc.select("ul.categories li:not(.categories-letter) > a[href]").mapNotNull { a ->
            val path = categoryPathOf(a.absUrl("href")) ?: return@mapNotNull null
            val name = a.attr("title").replace(COUNT_SUFFIX, "").trim()
                .ifBlank { a.ownText().trim() }
                .ifBlank { CandidShinyConstants.prettyCategory(path.trim('/')) }
            CandidShinyCategory(
                name = name,
                path = path,
                count = a.selectFirst("span")?.text().orEmpty().trim(),
                coverUrl = "",
            )
        }.distinctBy { it.path }
    }

    private fun categoryPathOf(url: String): String? {
        val path = runCatching { java.net.URI(url).path }.getOrNull().orEmpty()
        val seg = path.trim('/')
        if (seg.isEmpty() || '/' in seg || !Regex("^[a-z0-9]+$").matches(seg)) return null
        return CandidShinyConstants.categoryPath(seg)
    }

    fun parseDetail(html: String, code: String, finalUrl: String = ""): CandidShinyDetail? {
        if (html.isBlank() &&
            CandidShinyConstants.streamIdOf(finalUrl) == null &&
            !CandidShinyConstants.isExternalEmbedUrl(finalUrl)
        ) return null
        val doc = Jsoup.parse(html, CandidShinyConstants.BASE_URL)

        val embeds = LinkedHashSet<String>()
        CandidShinyConstants.streamIdOf(finalUrl)?.let { embeds.add(CandidShinyConstants.embedUrl(it)) }
        embeds.addAll(CandidShinyConstants.findEmbedUrls(html))
        doc.select("iframe[src]").forEach { f ->
            val src = f.absUrl("src")
            if (CandidShinyConstants.findEmbedUrls(src).isNotEmpty()) embeds.add(src)
        }

        val external = LinkedHashSet<String>()
        if (CandidShinyConstants.isExternalEmbedUrl(finalUrl)) external.add(finalUrl)
        doc.select("iframe[src], div.player a[href], div.player-container a[href], .player a[href]")
            .forEach { el ->
                val url = if (el.tagName() == "iframe") el.absUrl("src") else el.absUrl("href")
                if (CandidShinyConstants.isExternalEmbedUrl(url)) external.add(url)
            }
        embeds.addAll(external)
        // Players the page links to without an iframe (Dood-style hosts, meta/JS redirects).
        CandidShinyConstants.findExternalEmbedUrls(html).forEach { url ->
            embeds.add(url)
            external.add(url)
        }

        val title = doc.selectFirst("h1")?.text().orEmpty().trim()
            .ifBlank {
                doc.selectFirst("meta[property=og:title]")?.attr("content").orEmpty()
                    .replace(SITE_TITLE_SUFFIX, "").trim()
            }
            .ifBlank { CandidShinyConstants.fallbackTitle(code) }

        val cover = doc.selectFirst("meta[property=og:image]")?.absUrl("content").orEmpty()
            .ifBlank { CandidShinyConstants.coverFromTn(CandidShinyConstants.idOf(code)) }

        val slug = CandidShinyConstants.categoryOf(code)
        val categories = if (slug.isEmpty()) emptyList() else listOf(
            CandidShinyLink(
                CandidShinyConstants.prettyCategory(slug),
                CandidShinyConstants.BASE_URL + CandidShinyConstants.categoryPath(slug),
            )
        )

        val related = parseCards(doc).filter { it.videoCode != code }

        return CandidShinyDetail(
            code = code,
            title = title,
            coverUrl = cover,
            pageUrl = CandidShinyConstants.videoUrl(code),
            date = "",
            durationSeconds = 0L,
            categories = categories,
            tags = emptyList(),
            embeds = embeds.toList(),
            mirrors = external.map { CandidShinyLink(CandidShinyConstants.hostOf(it), it) },
            sources = emptyList(),
            related = related,
        )
    }
}
