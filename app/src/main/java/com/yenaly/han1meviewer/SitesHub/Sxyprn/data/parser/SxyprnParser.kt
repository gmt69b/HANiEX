package com.yenaly.han1meviewer.SitesHub.Sxyprn.data.parser

import com.yenaly.han1meviewer.SitesHub.Sxyprn.common.SxyprnConstants
import com.yenaly.han1meviewer.SitesHub.Sxyprn.data.model.SxyprnDetail
import com.yenaly.han1meviewer.SitesHub.Sxyprn.data.model.SxyprnLink
import com.yenaly.han1meviewer.SitesHub.Sxyprn.data.model.SxyprnSource
import com.yenaly.han1meviewer.logic.model.HanimeInfo
import okhttp3.HttpUrl.Companion.toHttpUrl
import okio.ByteString.Companion.encodeUtf8
import org.json.JSONObject
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element

object SxyprnParser {

    private val URL_TEXT = Regex("""(?:->\s*)?https?://\S+""")
    private val HASHTAG = Regex("""#[\p{L}\p{N}_]+""")
    private val SPACES = Regex("""\s+""")
    private val ISO_DURATION = Regex("""PT(?:(\d+)H)?(?:(\d+)M)?(?:(\d+)S)?""")

    /** Post texts carry mirror links and hashtags; keep only the readable part. */
    private fun cleanTitle(raw: String): String =
        raw.replace(URL_TEXT, " ").replace(HASHTAG, " ").replace("FULL VIDEO", " ")
            .replace(SPACES, " ").trim()
            .ifBlank { raw.trim() }

    private fun Element.coverOf(): String {
        val img = selectFirst("div.post_el_small_mob_ls img, div.post_vid_thumb img") ?: return ""
        return listOf("data-src", "src")
            .map { img.absUrl(it) }
            .firstOrNull { it.isNotBlank() && !it.startsWith("data:") }
            .orEmpty()
    }

    private fun Element.textOf(query: String): String? =
        selectFirst(query)?.text()?.trim()?.ifBlank { null }

    /** `el` is the card link (mobile layout) or the card box (desktop layout). */
    internal fun parseVideoCard(el: Element): HanimeInfo? {
        val link = if (el.tagName() == "a") el else el.selectFirst("a.js-pop[href]") ?: return null
        val code = SxyprnConstants.codeFromUrl(link.absUrl("href")) ?: return null
        val titleBox = el.selectFirst("div.post_el_small_mob_title, div.post_text")?.clone()
        titleBox?.select("b.post_b_text_el")?.remove()
        val title = cleanTitle(titleBox?.text().orEmpty())
        if (title.isBlank()) return null
        return HanimeInfo(
            title = title,
            coverUrl = el.coverOf(),
            videoCode = code,
            duration = el.textOf("[class*=duration]"),
            views = el.textOf("span.tm_topviewed"),
            reviews = el.textOf("span.vid_like_blog_hl"),
            itemType = HanimeInfo.NORMAL,
            currentArtist = el.selectFirst("div.post_el_small_mob_author")?.ownText()?.trim().orEmpty(),
        )
    }

    /** The site serves phones an `a.js-pop` card and desktops a `div.post_el_small` box. */
    private fun parseVideoCards(doc: Document): List<HanimeInfo> =
        doc.select("div.main_content a.js-pop:has(div.post_el_small_mob)")
            .ifEmpty { doc.select("div.main_content div.post_el_small") }
            .mapNotNull(::parseVideoCard)
            .distinctBy { it.videoCode }

    fun parseListPage(html: String): List<HanimeInfo> =
        parseVideoCards(Jsoup.parse(html, SxyprnConstants.BASE_URL))

    private fun digitSum(text: String): Long =
        text.filter { it in '0'..'9' }.sumOf { (it - '0').toLong() }

    /** The extra path segment the site's script builds from the two digit sums and its host. */
    private fun hostToken(first: Long, second: Long, host: String): String =
        "$first-$host-$second".encodeUtf8().base64()
            .replace('+', '-').replace('/', '_').replace('=', '.')

    /** Turns the path in `data-vnfo` into the real stream path (`getvsrc` in main2.js). */
    internal fun decodeStreamPath(path: String, host: String): String? {
        val parts = path.split("/").toMutableList()
        if (parts.size < 8) return null
        val number = parts[5].toLongOrNull() ?: return null
        val first = digitSum(parts[6])
        val second = digitSum(parts[7])
        parts[1] += "8/" + hostToken(first, second, host)
        parts[5] = (number - (first + second)).toString()
        return parts.joinToString("/")
    }

    private fun parseSources(doc: Document, referer: String): List<SxyprnSource> {
        val host = SxyprnConstants.BASE_URL.toHttpUrl().host
        val vnfo = doc.selectFirst("span.vidsnfo")?.attr("data-vnfo").orEmpty()
        val fromInfo = runCatching {
            val json = JSONObject(vnfo)
            decodeStreamPath(json.getString(json.keys().next()), host)
        }.getOrNull()?.let { SxyprnConstants.absUrl(it) }
        val url = fromInfo
            ?: doc.selectFirst("video[src], video source[src]")?.absUrl("src")?.takeIf { it.isNotBlank() }
            ?: return emptyList()
        return listOf(SxyprnSource("Default", url, 0, referer))
    }

    private fun Document.meta(query: String): String =
        selectFirst("meta[$query]")?.attr("content").orEmpty()

    private fun durationSeconds(iso: String): Long {
        val (h, m, s) = ISO_DURATION.matchEntire(iso)?.destructured ?: return 0L
        return (h.toLongOrNull() ?: 0L) * 3600 + (m.toLongOrNull() ?: 0L) * 60 + (s.toLongOrNull() ?: 0L)
    }

    private fun links(root: Element?, query: String): List<SxyprnLink> =
        root?.select(query).orEmpty()
            .map { SxyprnLink(it.text().trim().removePrefix("#"), it.absUrl("href")) }
            .filter { it.title.isNotBlank() }
            .distinctBy { it.title.lowercase() }

    fun parseDetail(html: String, code: String): SxyprnDetail? {
        val doc = Jsoup.parse(html, SxyprnConstants.BASE_URL)
        // The post itself; everything after it is other people's cards.
        val post = doc.selectFirst("div.post_el_post")
        val text = (post?.selectFirst("div.post_text") ?: doc.selectFirst("div.post_text"))?.clone()
        text?.select("b.post_b_text_blog, span.sub_el, a.extlink, a.hash_link")?.remove()
        val title = cleanTitle(
            text?.text().orEmpty().ifBlank { doc.meta("property=og:title") },
        )
        if (title.isBlank()) return null
        val pageUrl = SxyprnConstants.videoUrl(code)
        return SxyprnDetail(
            code = code,
            title = title,
            coverUrl = doc.selectFirst("meta[property=og:image]")?.absUrl("content").orEmpty(),
            pageUrl = pageUrl,
            date = doc.meta("itemprop=uploadDate").substringBefore('T'),
            durationSeconds = durationSeconds(doc.meta("itemprop=duration")),
            views = post?.selectFirst("div.post_control_time")?.ownText()
                ?.substringBefore("view")?.trim().orEmpty(),
            models = links(post, "div.post_text a.ps_link"),
            categories = emptyList(),
            tags = links(post, "div.post_text a.hash_link"),
            sources = parseSources(doc, pageUrl),
            related = parseVideoCards(doc).filter { it.videoCode != code },
        )
    }
}
