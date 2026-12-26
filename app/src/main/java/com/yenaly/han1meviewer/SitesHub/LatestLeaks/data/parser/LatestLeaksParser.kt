package com.yenaly.han1meviewer.SitesHub.LatestLeaks.data.parser

import com.yenaly.han1meviewer.SitesHub.LatestLeaks.common.LatestLeaksConstants
import com.yenaly.han1meviewer.SitesHub.LatestLeaks.data.model.LatestLeaksDetail
import com.yenaly.han1meviewer.SitesHub.LatestLeaks.data.model.LatestLeaksDownload
import com.yenaly.han1meviewer.SitesHub.LatestLeaks.data.model.LatestLeaksLink
import com.yenaly.han1meviewer.SitesHub.LatestLeaks.data.model.LatestLeaksListPage
import com.yenaly.han1meviewer.logic.model.HanimeInfo
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element

object LatestLeaksParser {

    private val FILE_SIZE_REGEX = Regex(
        """File\s*Size\s*:\s*([0-9]+(?:\.[0-9]+)?\s*[KMGT]?B)""",
        RegexOption.IGNORE_CASE,
    )
    private val RESOLUTION_REGEX = Regex(
        """(?:Video\s*)?Resolution\s*:\s*(\d{3,4})\s*[xX×]\s*(\d{3,4})""",
        RegexOption.IGNORE_CASE,
    )
    private val BITRATE_REGEX = Regex(
        """Bit\s*Rate\s*:\s*([0-9]+(?:\.[0-9]+)?\s*[KMG]?bps)""",
        RegexOption.IGNORE_CASE,
    )
    private val DURATION_REGEX = Regex(
        """Duration\s*:\s*(?:(\d{1,2}):)?(\d{1,3}):(\d{2})""",
        RegexOption.IGNORE_CASE,
    )
    private val PART_REGEX = Regex("""(?i)part(\d+)""")
    private val STREAMTAPE_HOSTS = listOf(
        "streamtape.com", "streamtape.net", "streamtape.to", "streamtape.cc",
    )
    private val DOWNLOAD_HOSTS = STREAMTAPE_HOSTS + listOf(
        "frdl.io", "rapidgator.net", "katfile.com",
    )
    private val STREAM_HOSTS = STREAMTAPE_HOSTS + listOf(
        "filemoon.sx", "filemoon.to", "filemoon.in", "filemoon.lv",
    )

    private fun hostOf(url: String): String =
        runCatching { java.net.URI(url).host }.getOrNull()
            .orEmpty().lowercase().removePrefix("www.")

    private fun matchesHost(host: String, allowed: List<String>): Boolean =
        allowed.any { host == it || host.endsWith(".$it") }

    private fun isStreamHost(host: String): Boolean = matchesHost(host, STREAM_HOSTS)

    internal fun normalizeImageUrl(raw: String): String {
        val url = raw.trim()
        val host = hostOf(url)
        val normalized = if (host == "pixhost.cc" || host.endsWith(".pixhost.cc") ||
            host == "pixhost.to" || host.endsWith(".pixhost.to")
        ) {
            url.replace("%20", "_", ignoreCase = true).replace(' ', '_')
        } else {
            url
        }
        return normalized.replace(" ", "%20")
    }

    private fun Element.realImageUrl(): String {
        for (name in listOf("data-src", "data-lazy-src", "data-original", "src")) {
            val raw = attr(name).trim()
            if (raw.isBlank() || raw.startsWith("data:")) continue
            val resolved = absUrl(name).ifBlank { raw }
            val url = when {
                resolved.startsWith("//") -> "https:$resolved"
                resolved.startsWith("http://") || resolved.startsWith("https://") -> resolved
                else -> continue
            }
            return normalizeImageUrl(url)
        }
        return ""
    }

    private fun hasNext(doc: Document): Boolean =
        doc.selectFirst("a.next.page-numbers[href], .navigation.pagination a.next[href], link[rel=next][href]") != null

    internal fun parseCard(el: Element): HanimeInfo? {
        val link = el.selectFirst("h2.entry-title a[href], .entry-title a[href]") ?: return null
        val url = link.absUrl("href").ifBlank { link.attr("href") }
        val code = LatestLeaksConstants.codeFromUrl(url) ?: return null
        val title = link.text().trim()
            .ifBlank { el.selectFirst("img")?.attr("alt").orEmpty().trim() }
        if (title.isBlank()) return null
        val date = el.selectFirst("time.entry-date[datetime], time[datetime]")
            ?.attr("datetime").orEmpty().substringBefore('T').ifBlank { null }
        return HanimeInfo(
            title = title,
            coverUrl = el.selectFirst(".post-thumbnail img, img")?.realImageUrl().orEmpty(),
            videoCode = code,
            uploadTime = date,
            itemType = HanimeInfo.NORMAL,
        )
    }

    fun parseListPage(html: String): LatestLeaksListPage {
        val doc = Jsoup.parse(html, LatestLeaksConstants.BASE_URL)
        val cards = doc.select("article.bam-entry").ifEmpty { doc.select("article.grid-entry") }
        val items = cards.mapNotNull(::parseCard).distinctBy { it.videoCode }
        return LatestLeaksListPage(
            items = items,
            hasNext = items.isNotEmpty() && hasNext(doc),
        )
    }

    private fun categoryTitle(slug: String): String = when (slug.lowercase()) {
        "hd-clips" -> "HD Clips"
        "onlyfans" -> "OnlyFans"
        "4k" -> "4K"
        else -> slug.split('-').filter { it.isNotEmpty() }.joinToString(" ") { part ->
            part.replaceFirstChar { c -> if (c.isLowerCase()) c.titlecase() else c.toString() }
        }
    }

    private fun parseCategories(doc: Document, article: Element?): List<LatestLeaksLink> {
        val links = doc.select(".cat-links a[href], a[rel=category tag][href]")
            .map { LatestLeaksLink(it.text().trim(), it.absUrl("href")) }
            .filter { it.title.isNotBlank() && it.url.isNotBlank() }
            .distinctBy { it.url }
        if (links.isNotEmpty()) return links
        return article?.classNames().orEmpty()
            .filter { it.startsWith("category-") && it.length > "category-".length }
            .map { cls ->
                val slug = cls.removePrefix("category-")
                LatestLeaksLink(categoryTitle(slug), "${LatestLeaksConstants.BASE_URL}/category/$slug/")
            }
            .distinctBy { it.url }
    }

    private fun parseTags(doc: Document): List<LatestLeaksLink> =
        doc.select(".tags-links a[href], a[rel=tag][href]")
            .map { LatestLeaksLink(it.text().trim().removePrefix("#"), it.absUrl("href")) }
            .filter { it.title.isNotBlank() && it.url.isNotBlank() }
            .distinctBy { it.url }

    private fun downloadHostLabel(host: String): String = when {
        host == "frdl.io" || host.endsWith(".frdl.io") -> "Frdl.io"
        host == "rapidgator.net" || host.endsWith(".rapidgator.net") -> "Rapidgator"
        host == "katfile.com" || host.endsWith(".katfile.com") -> "Katfile"
        matchesHost(host, STREAMTAPE_HOSTS) -> "Streamtape"
        else -> host.substringAfterLast('.').replaceFirstChar { it.titlecase() }
    }

    private fun downloadLabel(anchorText: String, url: String, host: String, index: Int): String {
        val filename = runCatching { java.net.URI(url).path }.getOrNull()
            .orEmpty().substringAfterLast('/')
        val part = PART_REGEX.find(filename)?.groupValues?.get(1)
        val text = anchorText.trim().replace(Regex("""\s+"""), " ")
        val hostLabel = downloadHostLabel(host)
        return when {
            text.isNotBlank() && !text.startsWith("http", ignoreCase = true) && text.length <= 40 ->
                if (part != null && !text.contains(part, ignoreCase = true)) "$text (Part $part)" else text
            part != null -> "$hostLabel Part $part"
            hostLabel.isNotBlank() -> hostLabel
            else -> "Download ${index + 1}"
        }
    }

    private fun parseDownloads(content: Element?): List<LatestLeaksDownload> {
        val downloads = mutableListOf<LatestLeaksDownload>()
        content?.select("a[href]").orEmpty().forEach { a ->
            val url = a.absUrl("href").ifBlank { a.attr("href") }.trim()
            if (url.isBlank()) return@forEach
            val host = hostOf(url)
            if (!matchesHost(host, DOWNLOAD_HOSTS)) return@forEach
            downloads.add(LatestLeaksDownload(downloadLabel(a.text(), url, host, downloads.size), url))
        }
        return downloads.distinctBy { it.url }
    }

    private fun parseEmbeds(content: Element?): List<String> {
        if (content == null) return emptyList()
        val urls = mutableListOf<String>()
        content.select("a[href]").forEach { a ->
            val url = a.absUrl("href").ifBlank { a.attr("href") }.trim()
            if (url.startsWith("http") && isStreamHost(hostOf(url))) urls.add(url)
        }
        content.select("iframe[src]").forEach { iframe ->
            val url = iframe.absUrl("src").ifBlank { iframe.attr("src") }.trim()
            if (url.startsWith("http")) urls.add(url)
        }
        return urls.distinct()
    }

    private fun parseRelated(doc: Document, currentCode: String): List<HanimeInfo> =
        doc.select("a.crp_link[href]").mapNotNull { a ->
            val href = a.absUrl("href").ifBlank { a.attr("href") }
            val code = LatestLeaksConstants.codeFromUrl(href) ?: return@mapNotNull null
            if (code == currentCode) return@mapNotNull null
            val img = a.selectFirst("img")
            val imgTitle = img?.attr("alt").orEmpty().trim()
                .ifBlank { img?.attr("title").orEmpty().trim() }
            val title = imgTitle.ifBlank {
                a.selectFirst(".crp_title")?.text().orEmpty().trim().removeSuffix("…")
            }.ifBlank { code }
            HanimeInfo(
                title = title,
                coverUrl = img?.realImageUrl().orEmpty(),
                videoCode = code,
                itemType = HanimeInfo.NORMAL,
            )
        }.distinctBy { it.videoCode }

    fun parseDetail(html: String, code: String): LatestLeaksDetail? {
        val doc = Jsoup.parse(html, LatestLeaksConstants.BASE_URL)
        val article = doc.selectFirst("article.bam-single-post") ?: doc.selectFirst("article")
        val title = (doc.selectFirst("h1.entry-title")?.text()
            ?: article?.selectFirst(".entry-title")?.text()
            ?: doc.selectFirst("meta[property=og:title]")?.attr("content"))
            ?.trim().orEmpty()
        if (title.isBlank()) return null

        val content = doc.selectFirst(".entry-content")
        val ogCover = doc.selectFirst("meta[property=og:image]")
            ?.attr("content").orEmpty().trim()
            .takeIf { it.startsWith("http") }
            ?.let { normalizeImageUrl(it) }
        val contentCover = content?.select("img").orEmpty()
            .firstNotNullOfOrNull { img -> img.realImageUrl().takeIf { it.isNotBlank() } }
        val cover = ogCover ?: contentCover
            ?: article?.selectFirst("img")?.realImageUrl().orEmpty()

        val date = doc.selectFirst("time.entry-date[datetime], .entry-meta time[datetime], time[datetime]")
            ?.attr("datetime").orEmpty().substringBefore('T')

        val contentText = content?.text().orEmpty().replace('\u00A0', ' ')
        val fileSize = FILE_SIZE_REGEX.find(contentText)?.groupValues?.get(1)?.trim().orEmpty()
        val resolution = RESOLUTION_REGEX.find(contentText)?.let {
            "${it.groupValues[1]}×${it.groupValues[2]}"
        }.orEmpty()
        val bitrate = BITRATE_REGEX.find(contentText)?.groupValues?.get(1)?.trim().orEmpty()
        val durationSeconds = DURATION_REGEX.find(contentText)?.let { m ->
            val h = m.groupValues[1].toLongOrNull() ?: 0L
            val min = m.groupValues[2].toLongOrNull() ?: 0L
            val s = m.groupValues[3].toLongOrNull() ?: 0L
            h * 3600 + min * 60 + s
        } ?: 0L

        val embeds = parseEmbeds(content)

        return LatestLeaksDetail(
            code = code,
            title = title,
            coverUrl = cover,
            pageUrl = LatestLeaksConstants.videoUrl(code),
            date = date,
            durationSeconds = durationSeconds,
            fileSize = fileSize,
            resolution = resolution,
            bitrate = bitrate,
            categories = parseCategories(doc, article),
            tags = parseTags(doc),
            downloads = parseDownloads(content),
            embeds = embeds,
            sources = emptyList(),
            related = parseRelated(doc, code),
        )
    }
}
