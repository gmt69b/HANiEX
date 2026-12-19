package com.yenaly.han1meviewer.SitesHub.PornHub.data.parser

import com.yenaly.han1meviewer.SitesHub.PornHub.common.PornHubConstants
import com.yenaly.han1meviewer.SitesHub.MissAV.ui.video.SubtitleCue
import com.yenaly.han1meviewer.SitesHub.PornHub.data.model.PornHubCategory
import com.yenaly.han1meviewer.SitesHub.PornHub.data.model.PornHubChapter
import com.yenaly.han1meviewer.SitesHub.PornHub.data.model.PornHubComment
import com.yenaly.han1meviewer.SitesHub.PornHub.data.model.PornHubDetail
import com.yenaly.han1meviewer.SitesHub.PornHub.data.model.PornHubProfile
import com.yenaly.han1meviewer.SitesHub.PornHub.data.model.PornHubLink
import com.yenaly.han1meviewer.SitesHub.PornHub.data.model.PornHubListPage
import com.yenaly.han1meviewer.SitesHub.PornHub.data.model.PornHubSource
import com.yenaly.han1meviewer.logic.model.HanimeInfo
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element

object PornHubParser {

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    private val LD_UPLOAD_DATE = Regex(""""uploadDate"\s*:\s*"([^"]+)"""")
    private val VIEW_COUNT = Regex("""class="count"[^>]*>\s*([\d,.]+[KMB]?)\s*</span>""", RegexOption.IGNORE_CASE)
    private val COMMENT_TOKEN = Regex("""/comment/show\?id=(\d+)[^"']*?[&;]token=([^"'&\s]+)""")
    private val CATEGORY_HREF = Regex("""^/video\?c=(\d+)$""")
    private val MENU_IDS = setOf("headerMainMenu", "hottestMenuSection", "recommMenuSection", "playListHeaderSection")
    private val COMMENT_TAG = Regex("""commentTag([A-Za-z0-9_-]+)""")
    private val SIGNED_INT = Regex("""[+-]?\d+""")
    private val PROFILE_TITLE_TAIL = Regex("""\s+(?:Porn\s+)?Videos.*$""", RegexOption.IGNORE_CASE)
    private val WHITESPACE = Regex("""\s+""")
    private val CUE_TIME = Regex(
        """((?:\d{1,2}:)?\d{2}:\d{2}[.,]\d{3})\s*-->\s*((?:\d{1,2}:)?\d{2}:\d{2}[.,]\d{3})"""
    )
    private val TITLE_SUFFIX = Regex("""\s*[-–|]\s*Pornhub.*$""", RegexOption.IGNORE_CASE)

    /** Smallest page that still looks like a full listing; used when no "next" link is found. */
    private const val FULL_PAGE_HINT = 24

    // ---- listings -------------------------------------------------------------------------

    fun parseListPage(html: String, currentUrl: String): PornHubListPage {
        val doc = Jsoup.parse(html, PornHubConstants.BASE_URL)
        val scope: Element = doc.selectFirst("ul#videoCategory, ul#videoSearchResult") ?: doc.body()
        val items = parseCards(scope).ifEmpty { parseCards(doc.body()) }.ifEmpty { parseLooseCards(doc) }
        val hasNextLink = doc.selectFirst("li.page_next, a.orangeButton.page_next, .pagination3 .page_next") != null
        val hasNext = items.isNotEmpty() && (hasNextLink || items.size >= FULL_PAGE_HINT)
        val next = if (hasNext) {
            PornHubConstants.withPage(currentUrl, PornHubConstants.pageOf(currentUrl) + 1)
        } else null
        val urlPath = "/" + currentUrl.substringAfter("://").substringAfter('/', "")
        val profile = if (PornHubConstants.isProfilePath(urlPath)) parseProfile(doc) else null
        return PornHubListPage(items = items, nextUrl = next, profile = profile)
    }

    private fun parseCards(scope: Element): List<HanimeInfo> =
        scope.select("li[data-video-vkey], div[data-video-vkey], article[data-video-vkey]")
            .filter { el -> el.parents().none { it.id() in MENU_IDS } }
            .mapNotNull(::parseCard)
            .distinctBy { it.videoCode }

    internal fun parseCard(el: Element): HanimeInfo? {
        val code = el.attr("data-video-vkey").trim()
        if (code.isBlank()) return null
        val link = el.selectFirst("a[title]")
        val title = link?.attr("title").orEmpty().trim()
            .ifBlank { el.selectFirst("img[alt]")?.attr("alt").orEmpty().trim() }
            .ifBlank { el.selectFirst("span.title a, a.linkVideoThumb")?.text().orEmpty().trim() }
        if (title.isBlank()) return null
        return HanimeInfo(
            title = title,
            coverUrl = coverOf(el),
            videoCode = code,
            duration = el.selectFirst("var.duration")?.text()?.trim()?.ifBlank { null },
            views = el.selectFirst("span.views var")?.text()?.trim()?.ifBlank { null },
            uploadTime = el.selectFirst("var.added")?.text()?.trim()?.ifBlank { null },
            itemType = HanimeInfo.NORMAL,
            currentArtist = el.selectFirst(".usernameWrap")?.text()?.trim().orEmpty(),
        )
    }

    /**
     * Last resort when the site's card markup changes: build cards from the watch-page links
     * themselves (`/view_video.php?viewkey=...`) and the image next to them.
     */
    private fun parseLooseCards(doc: Document): List<HanimeInfo> =
        doc.select("a[href*=\"view_video.php?viewkey=\"]").mapNotNull { a ->
            val code = Regex("""viewkey=([A-Za-z0-9]{6,32})""").find(a.attr("href"))
                ?.groupValues?.get(1) ?: return@mapNotNull null
            if (a.parents().any { it.id() in MENU_IDS }) return@mapNotNull null
            val holder = a.parents().firstOrNull { it.selectFirst("img") != null } ?: a
            val title = a.attr("title").trim()
                .ifBlank { a.selectFirst("img[alt]")?.attr("alt").orEmpty().trim() }
                .ifBlank { a.text().trim() }
            if (title.isBlank()) return@mapNotNull null
            HanimeInfo(
                title = title,
                coverUrl = coverOf(holder),
                videoCode = code,
                duration = holder.selectFirst("var.duration, .duration")?.text()?.trim()?.ifBlank { null },
                views = holder.selectFirst("span.views var")?.text()?.trim()?.ifBlank { null },
                uploadTime = holder.selectFirst("var.added")?.text()?.trim()?.ifBlank { null },
                itemType = HanimeInfo.NORMAL,
                currentArtist = holder.selectFirst(".usernameWrap")?.text()?.trim().orEmpty(),
            )
        }.distinctBy { it.videoCode }

    /**
     * Describes why a response is a gate rather than a real page, or null when it looks fine.
     * Pornhub answers with an age check or a bot check in some regions instead of content.
     */
    fun detectBlock(html: String, finalUrl: String): String? {
        val url = finalUrl.lowercase()
        if ("age-verification" in url || "ageverification" in url || "age_verification" in url) {
            return "Pornhub is asking for age verification for your region, which the app cannot complete. " +
                "Try another mirror or region in the site settings."
        }
        val head = html.take(4000)
        if (head.contains("<title>Just a moment", ignoreCase = true) ||
            head.contains("<title>Attention Required", ignoreCase = true) ||
            head.contains("cf-browser-verification", ignoreCase = true)
        ) {
            return "Pornhub showed a security check instead of the page. Wait a moment and retry, " +
                "or switch mirror in the site settings."
        }
        return null
    }

    /** Elements that exist on a real listing page even when it holds no videos. */
    private const val LISTING_MARKERS =
        "ul.videoList, ul#videoCategory, ul#videoSearchResult, ul#videosListSection, ul.nf-videos, " +
            "#videoSearchResult, #videoCategory, .noVideosFound, .noResultsFound, #noResultsFound"

    /**
     * Called when a listing page produced no cards. Returns null when the page is a genuine empty
     * listing (a search without results, an empty favourites list), otherwise a message that says
     * what the page was, so the screen shows an error with a retry instead of "Nothing here".
     */
    fun explainEmpty(html: String): String? {
        val doc = Jsoup.parse(html, PornHubConstants.BASE_URL)
        if (doc.selectFirst(LISTING_MARKERS) != null) return null
        val title = doc.title().trim()
        val text = (title + " " + doc.body().text().take(4000)).lowercase()
        return when {
            "age verification" in text || "verify your age" in text || "verify you are" in text ->
                "Pornhub is asking for age verification for your region, which the app cannot " +
                    "complete. Try another mirror or region in the site settings."
            doc.selectFirst("input[type=password]") != null ->
                "Pornhub is asking you to sign in to see this page. Sign in from the site's " +
                    "account settings, then pull down to retry."
            else ->
                "Pornhub answered with a page that has no videos" +
                    (if (title.isNotBlank()) " (\"$title\")" else "") +
                    ". It may be a region or age check. Pull down to retry, or sign in again."
        }
    }

    private fun coverOf(el: Element): String {
        val img = el.selectFirst("img")
        if (img != null) {
            for (attr in listOf("data-mediumthumb", "data-thumb_url", "data-image", "data-src", "data-path", "src")) {
                val v = img.absUrl(attr)
                if (v.isNotBlank() && !v.startsWith("data:")) return v
            }
        }
        // Lazy thumbnails keep a placeholder in `src`; the link carries the real poster.
        val poster = el.selectFirst("a[data-poster]")?.absUrl("data-poster").orEmpty()
        return if (poster.isNotBlank() && !poster.startsWith("data:")) poster else ""
    }

    // ---- watch page -----------------------------------------------------------------------

    /** Pulls the `flashvars_<id>` JSON object out of the page script (no regex backtracking). */
    internal fun extractFlashvars(html: String): JsonObject? {
        var from = html.indexOf("var flashvars_")
        if (from == -1) from = html.indexOf("flashvars_")
        if (from == -1) return null
        val eq = html.indexOf('=', from)
        if (eq == -1) return null
        val start = html.indexOf('{', eq)
        if (start == -1) return null
        var depth = 0
        var inString = false
        var escaped = false
        var i = start
        while (i < html.length) {
            val c = html[i]
            if (inString) {
                if (escaped) escaped = false
                else if (c == '\\') escaped = true
                else if (c == '"') inString = false
            } else when (c) {
                '"' -> inString = true
                '{' -> depth++
                '}' -> {
                    depth--
                    if (depth == 0) {
                        return runCatching {
                            json.parseToJsonElement(html.substring(start, i + 1)) as? JsonObject
                        }.getOrNull()
                    }
                }
            }
            i++
        }
        return null
    }

    private fun JsonElement?.str(): String = (this as? JsonPrimitive)?.contentOrNull.orEmpty()

    private fun qualitiesOf(el: JsonElement?): List<Int> = when (el) {
        is JsonArray -> el.mapNotNull { (it as? JsonPrimitive)?.contentOrNull?.toIntOrNull() }
        is JsonPrimitive -> listOfNotNull(el.intOrNull ?: el.contentOrNull?.toIntOrNull())
        else -> emptyList()
    }

    class Definitions(val sources: List<PornHubSource>, val remoteUrls: List<String>)

    /** Reads a `mediaDefinitions` array, or the JSON array returned by a `get_media` endpoint. */
    fun parseDefinitions(defs: JsonArray, referer: String): Definitions {
        val sources = mutableListOf<PornHubSource>()
        val masters = mutableListOf<PornHubSource>()
        val remote = mutableListOf<String>()
        for (item in defs) {
            val obj = item as? JsonObject ?: continue
            val url = obj["videoUrl"].str()
            if (url.isBlank()) continue
            val format = obj["format"].str().lowercase()
            val isRemote = (obj["remote"] as? JsonPrimitive)?.contentOrNull == "true" || "get_media" in url
            if (isRemote) {
                if (url !in remote) remote += url
                continue
            }
            val qs = qualitiesOf(obj["quality"]).ifEmpty { qualitiesOf(obj["height"]) }
            when (format) {
                "hls" -> {
                    if (qs.size == 1 && qs[0] > 0) {
                        sources += PornHubSource("${qs[0]}p", url, qs[0], isHls = true, referer = referer)
                    } else {
                        val best = qs.maxOrNull() ?: 0
                        masters += PornHubSource("Auto", url, best, isHls = true, referer = referer)
                    }
                }
                "mp4" -> if (qs.size == 1 && qs[0] > 0) {
                    sources += PornHubSource("${qs[0]}p", url, qs[0], isHls = false, referer = referer)
                }
            }
        }
        if (sources.none { it.isHls } && masters.isNotEmpty()) sources += masters
        return Definitions(sources, remote)
    }

    /** One entry per quality. MP4 beats HLS at the same height (seekable, downloadable). */
    fun mergeSources(all: List<PornHubSource>): List<PornHubSource> =
        all.sortedWith(compareByDescending<PornHubSource> { it.height }.thenBy { it.isHls })
            .distinctBy { if (it.height > 0) it.height.toString() else it.url }

    private fun linksIn(doc: Document, selector: String): List<PornHubLink> =
        doc.select(selector).asSequence()
            .map { it.text().trim() to it.absUrl("href") }
            .filter { (t, _) ->
                t.isNotBlank() && !t.equals("suggest", ignoreCase = true) && !t.startsWith("+")
            }
            .map { (t, u) -> PornHubLink(t, u, PornHubConstants.sanitizeProfilePath(u)) }
            .distinctBy { it.title.lowercase() }
            .toList()

    fun parseDetail(html: String, code: String): PornHubDetail? {
        val doc = Jsoup.parse(html, PornHubConstants.BASE_URL)
        val fv = extractFlashvars(html)
        val referer = PornHubConstants.BASE_URL + "/"

        val title = fv?.get("video_title").str().trim()
            .ifBlank { doc.selectFirst("h1.title span.inlineFree, h1.title")?.text().orEmpty().trim() }
            .ifBlank {
                doc.selectFirst("meta[property=og:title]")?.attr("content").orEmpty()
                    .replace(TITLE_SUFFIX, "").trim()
            }
        if (title.isBlank()) return null

        val defs = (fv?.get("mediaDefinitions") as? JsonArray)
            ?.let { parseDefinitions(it, referer) }
            ?: Definitions(emptyList(), emptyList())

        val cover = fv?.get("image_url").str()
            .ifBlank { doc.selectFirst("meta[property=og:image]")?.attr("content").orEmpty() }

        val duration = (fv?.get("video_duration") as? JsonPrimitive)
            ?.let { it.intOrNull ?: it.contentOrNull?.toIntOrNull() }?.toLong() ?: 0L

        val relatedScope = doc.selectFirst("ul#relatedVideosListing")
            ?: doc.selectFirst("ul#recommendedVideosListing")
        val related = relatedScope?.let(::parseCards).orEmpty()
            .filter { it.videoCode != code }

        val hotspots = (fv?.get("hotspots") as? JsonArray)
            ?.mapNotNull { (it as? JsonPrimitive)?.let { p -> p.intOrNull ?: p.contentOrNull?.toIntOrNull() } }
            .orEmpty()
        val chapters = parseChapters(fv?.get("actionTags").str())
            .ifEmpty { computePeaks(hotspots, duration) }

        val captionsPath = fv?.get("closedCaptionsFile").str()
        val captionsUrl = if (captionsPath.isBlank()) "" else
            runCatching { java.net.URI(PornHubConstants.BASE_URL + "/").resolve(captionsPath).toString() }
                .getOrDefault("")

        val tokenMatch = COMMENT_TOKEN.find(html)

        val uploaderLink = doc.select(".userInfoBlock a[href], a[data-event=video_underplayer][href]")
            .firstNotNullOfOrNull { a ->
                val path = PornHubConstants.sanitizeProfilePath(a.attr("href"))
                val name = a.text().trim()
                if (path.isNotEmpty() && name.isNotBlank()) PornHubLink(name, a.absUrl("href"), path) else null
            }

        return PornHubDetail(
            code = code,
            title = title,
            coverUrl = cover,
            pageUrl = PornHubConstants.videoUrl(code),
            date = LD_UPLOAD_DATE.find(html)?.groupValues?.get(1).orEmpty().substringBefore('T'),
            durationSeconds = duration,
            views = VIEW_COUNT.find(html)?.groupValues?.get(1).orEmpty(),
            uploader = uploaderLink,
            models = linksIn(doc, ".pornstarsWrapper a[href]"),
            categories = linksIn(doc, ".categoriesWrapper a[href]"),
            tags = linksIn(doc, ".tagsWrapper a[href]"),
            sources = mergeSources(defs.sources),
            remoteMediaUrls = defs.remoteUrls,
            hotspots = hotspots,
            chapters = chapters,
            captionsUrl = captionsUrl,
            commentId = tokenMatch?.groupValues?.get(1).orEmpty(),
            commentToken = tokenMatch?.groupValues?.get(2)
                ?.let { org.jsoup.parser.Parser.unescapeEntities(it, false) }.orEmpty(),
            comments = parseComments(doc),
            related = related,
        )
    }

    // ---- profile / categories ---------------------------------------------------------------

    fun parseProfile(doc: Document): PornHubProfile? {
        val rawName = doc.selectFirst("h1")?.text().orEmpty()
        val name = rawName.replace(PROFILE_TITLE_TAIL, "").trim()
        if (name.isBlank()) return null
        val avatar = (doc.selectFirst("img#getAvatar") ?: doc.selectFirst(".previewAvatarPicture img"))
            ?.let { img ->
                listOf("src", "data-src").map { img.absUrl(it) }
                    .firstOrNull { it.isNotBlank() && !it.startsWith("data:") }
            }.orEmpty()
        val stats = doc.select(".infoPiece").map { it.text().replace(WHITESPACE, " ").trim() }
            .filter { it.isNotBlank() && it.length < 48 }.distinct().take(4)
        return PornHubProfile(name, avatar, stats)
    }

    fun parseCategories(html: String): List<PornHubCategory> {
        val doc = Jsoup.parse(html, PornHubConstants.BASE_URL)
        return doc.select("a[href]").mapNotNull { a ->
            val href = a.attr("href")
            val id = CATEGORY_HREF.find(href)?.groupValues?.get(1) ?: return@mapNotNull null
            val img = a.selectFirst("img")
            val title = a.attr("title").trim()
                .ifBlank { img?.attr("alt").orEmpty().trim() }
                .ifBlank { a.text().trim() }
            if (title.isBlank()) return@mapNotNull null
            val cover = img?.let { i ->
                listOf("data-src", "data-thumb_url", "src").map { i.absUrl(it) }
                    .firstOrNull { it.isNotBlank() && !it.startsWith("data:") }
            }.orEmpty()
            PornHubCategory(title, cover, "/video?c=$id")
        }.distinctBy { it.path }
    }

    // ---- chapters / replay curve ----------------------------------------------------------------

    /** `actionTags` looks like `label:12,label:340`. */
    fun parseChapters(raw: String): List<PornHubChapter> =
        raw.split(',').mapNotNull { part ->
            val i = part.lastIndexOf(':')
            if (i <= 0) return@mapNotNull null
            val sec = part.substring(i + 1).trim().toDoubleOrNull()?.toInt() ?: return@mapNotNull null
            val label = part.substring(0, i).trim()
            if (label.isBlank() || sec < 0) null else PornHubChapter(label, sec)
        }.distinctBy { it.seconds }.sortedBy { it.seconds }

    /** Local maxima of the replay curve, used when a video has no chapters. */
    fun computePeaks(hotspots: List<Int>, durationSeconds: Long, maxPeaks: Int = 4): List<PornHubChapter> {
        val n = hotspots.size
        if (n < 10 || durationSeconds < 45) return emptyList()
        val smoothed = List(n) { i ->
            val lo = maxOf(0, i - 1)
            val hi = minOf(n, i + 2)
            hotspots.subList(lo, hi).sum().toDouble() / (hi - lo)
        }
        val start = maxOf(2, (n * 0.06).toInt())
        val end = minOf(n - 2, (n * 0.96).toInt())
        if (start >= end) return emptyList()
        val candidates = (start until end)
            .filter { smoothed[it] >= smoothed[it - 1] && smoothed[it] >= smoothed[it + 1] }
            .sortedByDescending { smoothed[it] }
        val minGap = maxOf(3, (n * 0.14).toInt())
        val chosen = mutableListOf<Int>()
        for (idx in candidates) {
            if (chosen.all { kotlin.math.abs(idx - it) >= minGap }) {
                chosen += idx
                if (chosen.size >= maxPeaks) break
            }
        }
        return chosen.sorted().mapIndexed { rank, idx ->
            val sec = Math.round(idx.toDouble() / maxOf(1, n - 1) * durationSeconds).toInt()
            PornHubChapter("Peak #${rank + 1}", sec, isPeak = true)
        }
    }

    // ---- comments / captions ----------------------------------------------------------------------

    /** Works on a full watch page or on the HTML fragment returned by `/comment/show`. */
    fun parseComments(doc: Document): List<PornHubComment> {
        val seen = HashSet<String>()
        return doc.select("div.commentBlock").mapNotNull { block ->
            val cls = block.className()
            if ("[[" in cls) return@mapNotNull null
            val id = COMMENT_TAG.find(cls)?.groupValues?.get(1)
                ?: "c${block.siblingIndex()}-${block.text().hashCode()}"
            if (!seen.add(id)) return@mapNotNull null
            val user = (block.selectFirst(".usernameLink") ?: block.selectFirst("span.username"))
                ?.text()?.trim()
                ?: block.selectFirst("img.commentAvatarImg")?.attr("alt")?.trim()
                ?: "Anonymous"
            if (user.isBlank() || "[[" in user) return@mapNotNull null
            val text = block.selectFirst(".commentMessage")?.let { msg ->
                msg.select("br").forEach { it.after("\n") }
                (msg.selectFirst("span") ?: msg).wholeText().trim()
            }.orEmpty()
            if (text.isBlank()) return@mapNotNull null
            val avatar = block.selectFirst("img.commentAvatarImg")?.let { img ->
                listOf("src", "data-src").map { img.absUrl(it) }
                    .firstOrNull { it.isNotBlank() && !it.startsWith("data:") && "[[" !in it }
            }.orEmpty()
            val votes = block.selectFirst("[class*=thumbsUpVote]")?.text()
                ?.let { SIGNED_INT.find(it)?.value?.toIntOrNull() } ?: 0
            PornHubComment(
                id = id,
                username = user,
                avatarUrl = avatar,
                date = block.selectFirst("div.date")?.text()?.trim().orEmpty(),
                text = text,
                upvotes = votes,
                isReply = block.parents().any {
                    it.className().contains("nestedBlock") || it.className().contains("childrenOf")
                },
            )
        }
    }

    fun parseCommentsHtml(html: String): List<PornHubComment> =
        parseComments(Jsoup.parse(html, PornHubConstants.BASE_URL))

    private fun cueMillis(t: String): Long {
        val parts = t.replace(',', '.').split(':')
        val secs = parts.last().toDoubleOrNull() ?: return 0L
        val mins = parts.getOrNull(parts.size - 2)?.toLongOrNull() ?: 0L
        val hours = if (parts.size >= 3) parts[0].toLongOrNull() ?: 0L else 0L
        return hours * 3_600_000L + mins * 60_000L + Math.round(secs * 1000)
    }

    /** SRT or WebVTT text to cues. */
    fun parseCaptions(raw: String): List<SubtitleCue> {
        val cues = mutableListOf<SubtitleCue>()
        val lines = raw.replace("\r", "").lines()
        var i = 0
        while (i < lines.size) {
            val m = CUE_TIME.find(lines[i])
            if (m == null) {
                i++
                continue
            }
            i++
            val text = mutableListOf<String>()
            while (i < lines.size && lines[i].isNotBlank()) {
                text += lines[i].replace(Regex("<[^>]+>"), "").trim()
                i++
            }
            if (text.isNotEmpty()) {
                cues += SubtitleCue(
                    cueMillis(m.groupValues[1]),
                    cueMillis(m.groupValues[2]),
                    text.joinToString("\n"),
                )
            }
        }
        return cues.sortedBy { it.startTime }
    }
}
