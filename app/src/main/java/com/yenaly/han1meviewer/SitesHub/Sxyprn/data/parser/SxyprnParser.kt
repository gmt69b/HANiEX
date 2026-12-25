package com.yenaly.han1meviewer.SitesHub.Sxyprn.data.parser

import com.yenaly.han1meviewer.SitesHub.Sxyprn.common.SxyprnConstants
import com.yenaly.han1meviewer.SitesHub.Sxyprn.data.model.SxyprnDetail
import com.yenaly.han1meviewer.SitesHub.Sxyprn.data.model.SxyprnSource
import com.yenaly.han1meviewer.logic.model.HanimeInfo
import org.json.JSONObject
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element

object SxyprnParser {

    private fun Element.coverOf(): String {
        val img = selectFirst("div.post_vid_thumb img") ?: return ""
        return listOf("src", "data-src")
            .map { img.absUrl(it) }
            .firstOrNull { it.isNotBlank() && !it.startsWith("data:") }
            .orEmpty()
    }

    internal fun parseVideoCard(el: Element): HanimeInfo? {
        val link = el.selectFirst("a.js-pop[href]") ?: return null
        val code = SxyprnConstants.codeFromUrl(link.absUrl("href")) ?: return null
        val title = el.selectFirst("div.post_text")?.text()?.trim().orEmpty()
        if (title.isBlank()) return null
        return HanimeInfo(
            title = title,
            coverUrl = el.coverOf(),
            videoCode = code,
            duration = el.selectFirst("[class*=duration]")?.text()?.trim()?.ifBlank { null },
            itemType = HanimeInfo.NORMAL,
            currentArtist = "",
        )
    }

    private fun parseVideoCards(doc: Document): List<HanimeInfo> =
        doc.select("div.main_content div.post_el_small").mapNotNull(::parseVideoCard)
            .distinctBy { it.videoCode }

    fun parseListPage(html: String): List<HanimeInfo> =
        parseVideoCards(Jsoup.parse(html, SxyprnConstants.BASE_URL))

    private fun digitSum(text: String): Long =
        text.filter { it in '0'..'9' }.sumOf { (it - '0').toLong() }

    /** Turns the path in `data-vnfo` into the real stream path. */
    internal fun decodeStreamPath(path: String): String? {
        val parts = path.split("/").toMutableList()
        if (parts.size < 8) return null
        parts[1] += "8"
        val number = parts[5].toLongOrNull() ?: return null
        parts[5] = (number - (digitSum(parts[6]) + digitSum(parts[7]))).toString()
        return parts.joinToString("/")
    }

    private fun parseSources(doc: Document): List<SxyprnSource> {
        val referer = SxyprnConstants.BASE_URL + "/"
        val vnfo = doc.selectFirst("span.vidsnfo")?.attr("data-vnfo").orEmpty()
        val fromInfo = runCatching {
            val json = JSONObject(vnfo)
            decodeStreamPath(json.getString(json.keys().next()))
        }.getOrNull()?.let { SxyprnConstants.absUrl(it) }
        val url = fromInfo
            ?: doc.selectFirst("video[src], video source[src]")?.absUrl("src")?.takeIf { it.isNotBlank() }
            ?: return emptyList()
        return listOf(SxyprnSource("Default", url, 0, referer))
    }

    fun parseDetail(html: String, code: String): SxyprnDetail? {
        val doc = Jsoup.parse(html, SxyprnConstants.BASE_URL)
        val title = doc.selectFirst("div.post_text")?.text()?.trim().orEmpty()
            .ifBlank { doc.selectFirst("meta[property=og:title]")?.attr("content").orEmpty() }
        if (title.isBlank()) return null
        return SxyprnDetail(
            code = code,
            title = title,
            coverUrl = doc.selectFirst("meta[property=og:image]")?.absUrl("content").orEmpty(),
            pageUrl = SxyprnConstants.videoUrl(code),
            date = "",
            durationSeconds = 0L,
            views = "",
            models = emptyList(),
            categories = emptyList(),
            tags = emptyList(),
            sources = parseSources(doc),
            related = parseVideoCards(doc).filter { it.videoCode != code },
        )
    }
}
