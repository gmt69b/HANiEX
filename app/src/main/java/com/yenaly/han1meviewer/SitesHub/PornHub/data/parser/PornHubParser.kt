package com.yenaly.han1meviewer.SitesHub.PornHub.data.parser

import com.yenaly.han1meviewer.SitesHub.PornHub.common.PornHubConstants
import com.yenaly.han1meviewer.SitesHub.MissAV.ui.video.SubtitleCue
import com.yenaly.han1meviewer.SitesHub.PornHub.data.model.PornHubCategory
import com.yenaly.han1meviewer.SitesHub.PornHub.data.model.PornHubChapter
import com.yenaly.han1meviewer.SitesHub.PornHub.data.model.PornHubComment
import com.yenaly.han1meviewer.SitesHub.PornHub.data.model.PornHubDetail
import com.yenaly.han1meviewer.SitesHub.PornHub.data.model.PornHubChannel
import com.yenaly.han1meviewer.SitesHub.PornHub.data.model.PornHubProfile
import com.yenaly.han1meviewer.SitesHub.PornHub.data.model.PornHubProfileDetail
import com.yenaly.han1meviewer.SitesHub.PornHub.data.model.PornHubGif
import com.yenaly.han1meviewer.SitesHub.PornHub.data.model.PornHubGifPage
import com.yenaly.han1meviewer.SitesHub.PornHub.data.model.PornHubPerformer
import com.yenaly.han1meviewer.SitesHub.PornHub.data.model.PornHubPerformerPage
import com.yenaly.han1meviewer.SitesHub.PornHub.data.model.PornHubLink
import com.yenaly.han1meviewer.SitesHub.PornHub.data.model.PornHubListPage
import com.yenaly.han1meviewer.SitesHub.PornHub.data.model.PornHubPlaylist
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
    /** Leading number of a count label such as `93.3K Subscribers`. */
    private val COUNT_TOKEN = Regex("""^\d[\d.,]*(?:\s?[KkMmBb](?![A-Za-z]))?""")
    private val CUE_TIME = Regex(
        """((?:\d{1,2}:)?\d{2}:\d{2}[.,]\d{3})\s*-->\s*((?:\d{1,2}:)?\d{2}:\d{2}[.,]\d{3})"""
    )
    private val PAGE_TOKEN = Regex("""\btoken\s*=\s*"([A-Za-z0-9_.\-]{20,})"""")
    private val VIDEO_ID = Regex("""data-video-id="(\d{5,})"|"videoId"\s*:\s*"?(\d{5,})""")
    private val PLAYLIST_HREF = Regex("""^/playlist/(\d+)""")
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

    private val DURATION_TEXT = Regex("""\d{1,2}:\d{2}(?::\d{2})?""")
    private val COUNT_PREFIX = Regex("""^[\d.,]+\s?[KkMmBb]?""")

    private fun durationOf(el: Element): String? =
        el.selectFirst("var.duration, .duration .time, .duration")?.text()?.trim()
            ?.let { DURATION_TEXT.find(it)?.value }

    private fun viewsOf(el: Element): String? =
        // `div.videoViews` is the home / related / performer layout, `div.views` the channel one.
        el.selectFirst("span.views var, div.videoViews, div.views, .views")?.text()?.trim()
            ?.let { COUNT_PREFIX.find(it)?.value?.trim() }?.ifBlank { null }

    /** Share of positive votes, e.g. `92%`; only the search / category layouts carry it. */
    private fun ratingOf(el: Element): String? =
        el.selectFirst(".rating-container .value, .rating-container var.value, div.value")?.text()?.trim()
            ?.takeIf { it.endsWith("%") }

    /** Spoken language badge on the thumbnail (`ES`, `PT-BR`, ...). */
    private fun languageOf(el: Element): String? =
        el.selectFirst(".languageType")?.text()?.trim()?.ifBlank { null }

    private val UPLOAD_PATH = Regex("""/videos/(\d{4})(\d{2})/(\d{2})/""")

    /**
     * Upload date of a card. Search pages print it (`var.added`); the other layouts do not, but
     * every thumbnail lives in a folder named after the upload day (`/videos/202411/21/<id>/`),
     * so the date is read from there as `2024-11-21`.
     */
    private fun addedOf(el: Element): String? {
        el.selectFirst("var.added, .added")?.text()?.trim()?.ifBlank { null }?.let { return it }
        val sources = el.select("img, a[data-poster], a[data-webm], [data-mediabook]").flatMap { node ->
            listOf(
                "data-path", "data-mediumthumb", "data-thumb_url", "data-src", "src",
                "data-poster", "data-webm", "data-mediabook",
            ).map { node.attr(it) }
        }
        for (src in sources) {
            val m = UPLOAD_PATH.find(src) ?: continue
            val (year, month, day) = m.destructured
            if (year.toInt() in 2005..2100 && month.toInt() in 1..12 && day.toInt() in 1..31) {
                return "$year-$month-$day"
            }
        }
        return null
    }

    /**
     * Channel / performer that uploaded a card. Older markup has `.usernameWrap`; the current
     * layout only keeps it in the `data-more-action` JSON of the kebab menu.
     */
    internal fun channelOf(el: Element): PornHubLink? {
        el.selectFirst(".usernameWrap a[href], .videoUploaderBlock a[href], a.uploaderLink[href], a.userLink[href]")?.let { a ->
            val name = a.text().trim()
            if (name.isNotBlank()) {
                return PornHubLink(name, a.absUrl("href"), PornHubConstants.sanitizeProfilePath(a.attr("href")))
            }
        }
        el.selectFirst(".usernameWrap")?.text()?.trim()?.takeIf { it.isNotBlank() }
            ?.let { return PornHubLink(it) }
        val raw = el.selectFirst("[data-more-action]")?.attr("data-more-action") ?: return null
        val obj = runCatching { json.parseToJsonElement(raw) as? JsonObject }.getOrNull() ?: return null
        val name = obj["title"].str().trim()
        if (name.isBlank()) return null
        val path = PornHubConstants.sanitizeProfilePath(obj["performerUrl"].str())
        return PornHubLink(name, if (path.isEmpty()) "" else PornHubConstants.absUrl(path), path)
    }

    internal fun parseCard(el: Element): HanimeInfo? {
        val code = el.attr("data-video-vkey").trim()
        if (code.isBlank()) return null
        val link = el.selectFirst("a[title]")
        val title = link?.attr("title").orEmpty().trim()
            .ifBlank { el.selectFirst("img[alt]")?.attr("alt").orEmpty().trim() }
            .ifBlank { el.selectFirst("span.title a, div.title a, a.linkVideoThumb")?.text().orEmpty().trim() }
        if (title.isBlank()) return null
        val channel = channelOf(el)
        return HanimeInfo(
            title = title,
            coverUrl = coverOf(el),
            videoCode = code,
            duration = durationOf(el),
            views = viewsOf(el),
            uploadTime = addedOf(el),
            genre = languageOf(el),
            itemType = HanimeInfo.NORMAL,
            reviews = ratingOf(el).orEmpty(),
            currentArtist = channel?.title.orEmpty(),
            artistPath = channel?.profilePath?.takeIf { it.isNotBlank() },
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
            val channel = channelOf(holder)
            HanimeInfo(
                title = title,
                coverUrl = coverOf(holder),
                videoCode = code,
                duration = durationOf(holder),
                views = viewsOf(holder),
                uploadTime = addedOf(holder),
                genre = languageOf(holder),
                itemType = HanimeInfo.NORMAL,
                reviews = ratingOf(holder).orEmpty(),
                currentArtist = channel?.title.orEmpty(),
                artistPath = channel?.profilePath?.takeIf { it.isNotBlank() },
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

        // Desktop pages call the lists `...Listing`, the mobile layout `relatedVideos` / `recommendedVideos`.
        val related = doc.selectFirst("ul#relatedVideosListing, ul#relatedVideos")
            ?.let(::parseCards).orEmpty()
            .filter { it.videoCode != code }
        val recommended = doc.selectFirst("ul#recommendedVideosListing, ul#recommendedVideos")
            ?.let(::parseCards).orEmpty()
            .filter { rec -> rec.videoCode != code && related.none { it.videoCode == rec.videoCode } }

        // `var VIDEO_SHOW = {...}` carries everything the account actions need.
        val show = extractObject(html, "var VIDEO_SHOW")
        val videoId = show?.get("videoId").str().ifBlank { show?.get("video_id").str() }
            .ifBlank {
                VIDEO_ID.find(html)?.groupValues?.drop(1)?.firstOrNull { it.isNotBlank() }.orEmpty()
            }
        val pageToken = show?.get("token").str().ifBlank { PAGE_TOKEN.find(html)?.groupValues?.get(1).orEmpty() }
        fun JsonElement?.truthy(): Boolean = str().let { it == "1" || it.equals("true", true) }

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

        // The box under the player (`.userBoxWrapper`) is the current layout; the other two
        // selectors are older ones.
        val uploaderLink = doc.select(
            ".userBoxWrapper .usernameWrapper a[href], .userInfoBlock a[href], " +
                "a[data-event=video_underplayer][href]"
        ).firstNotNullOfOrNull { a ->
            val path = PornHubConstants.sanitizeProfilePath(a.attr("href"))
            val name = a.text().trim()
            if (path.isNotEmpty() && name.isNotBlank()) PornHubLink(name, a.absUrl("href"), path) else null
        }
        val channel = parseChannel(doc, uploaderLink)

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
            recommended = recommended,
            videoId = videoId,
            token = pageToken,
            likes = show?.get("currentUp").str().toIntOrNull() ?: 0,
            dislikes = show?.get("currentDown").str().toIntOrNull() ?: 0,
            userVote = show?.get("userVotedVideoDetail").str().toIntOrNull() ?: -1,
            isFavourite = show?.get("isFavourite").truthy(),
            isLoggedIn = show?.get("isUserLogged").truthy() || show?.get("liu").truthy(),
            channel = channel,
        )
    }

    /**
     * The uploader box under the player: name, avatar, counts and the subscribe button
     * (`button[data-subscribe-url]`, which carries the id, the state and both endpoint URLs).
     */
    internal fun parseChannel(doc: Document, uploader: PornHubLink?): PornHubChannel? {
        val box = doc.selectFirst(".userBoxWrapper")
        val nameLink = box?.selectFirst(".usernameWrapper a[href]")
        val name = nameLink?.text()?.trim().orEmpty().ifBlank { uploader?.title.orEmpty() }
        val path = nameLink?.let { PornHubConstants.sanitizeProfilePath(it.attr("href")) }.orEmpty()
            .ifBlank { uploader?.profilePath.orEmpty() }
        if (name.isBlank()) return null

        val avatar = box?.selectFirst("img.userAvatar, .imageContainer img")?.let { img ->
            listOf("src", "data-src").map { img.absUrl(it) }
                .firstOrNull { it.isNotBlank() && !it.startsWith("data:") }
        }.orEmpty()
        fun count(selector: String): String =
            box?.selectFirst(selector)?.text()?.trim().orEmpty().let { text ->
                COUNT_TOKEN.find(text)?.value?.trim() ?: text
            }

        // Prefer the button of the uploader box; any other subscribe button is the fallback.
        val button = doc.selectFirst(".videoSubscribeButton button[data-subscribe-url][data-id]")
            ?: doc.selectFirst("button[data-subscribe-url][data-id]")
        return PornHubChannel(
            name = name,
            profilePath = path,
            avatarUrl = avatar,
            subscribers = count(".subscribersCount"),
            videoCount = count(".videosCount"),
            subscribeId = button?.attr("data-id")?.trim().orEmpty(),
            isSubscribed = button?.attr("data-subscribed") == "1",
            subscribeUrl = button?.absUrl("data-subscribe-url").orEmpty(),
            unsubscribeUrl = button?.absUrl("data-unsubscribe-url").orEmpty(),
        )
    }

    /** Reads the JSON object assigned right after [marker], e.g. `var VIDEO_SHOW = {...}`. */
    internal fun extractObject(html: String, marker: String): JsonObject? {
        val from = html.indexOf(marker)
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

    /** The playlists listed on `/users/<name>/playlists` (id = the number in `/playlist/<id>`). */
    fun parsePlaylists(html: String): List<PornHubPlaylist> {
        val doc = Jsoup.parse(html, PornHubConstants.BASE_URL)
        return doc.select("a[href^=/playlist/]").mapNotNull { a ->
            val id = PLAYLIST_HREF.find(a.attr("href"))?.groupValues?.get(1) ?: return@mapNotNull null
            val title = a.attr("title").trim()
                .ifBlank { a.selectFirst(".title, .playlistTitle")?.text().orEmpty().trim() }
                .ifBlank { a.text().trim() }
            if (title.isBlank()) null else PornHubPlaylist(id, title)
        }.distinctBy { it.id }
    }

    // ---- profile / categories ---------------------------------------------------------------

    private val PROFILE_TAB = Regex("""^/(?:model|pornstar|channels|users)/[^/]+/([a-z-]+)/?$""")

    private fun imgUrl(img: Element?): String =
        img?.let { i ->
            listOf("src", "data-src", "data-thumb_url").map { i.absUrl(it) }
                .firstOrNull { it.isNotBlank() && !it.startsWith("data:") }
        }.orEmpty()

    fun parseProfile(doc: Document): PornHubProfile? {
        val root = doc.selectFirst("#communityProfileWrapper, .topProfileHeader") ?: doc
        val h1 = root.selectFirst("h1") ?: doc.selectFirst("h1")
        val rawName = h1?.selectFirst(".title, [itemprop=name]")?.text().orEmpty()
            .ifBlank { h1?.text().orEmpty() }
        val name = rawName.replace(PROFILE_TITLE_TAIL, "").replace(WHITESPACE, " ").trim()
        if (name.isBlank()) return null
        val avatar = imgUrl(
            root.selectFirst("img#getAvatar, .avatarWrapper img, .previewAvatarPicture img")
                ?: doc.selectFirst("img#getAvatar, .previewAvatarPicture img")
        )
        val cover = imgUrl(root.selectFirst(".imageWrapper > img"))
        val counts = root.select(".mobileRanks .rankInfo").mapNotNull { info ->
            val parts = info.select("span").map { it.text().replace(WHITESPACE, " ").trim() }
                .filter { it.isNotBlank() }
            if (parts.size >= 2) parts[0] to parts[1] else null
        }
        val stats = counts.map { "${it.first} ${it.second}" }.ifEmpty {
            doc.select(".infoPiece").map { it.text().replace(WHITESPACE, " ").trim() }
                .filter { it.isNotBlank() && it.length < 48 }.distinct().take(4)
        }
        val bio = (doc.selectFirst(".readMoreDrawerContentText") ?: doc.selectFirst(".profileReadMoreExcerpt"))
            ?.text()?.replace(WHITESPACE, " ")?.trim().orEmpty()
        val ranks = doc.select(".readMoreDrawerContentRanks li").mapNotNull { li ->
            val v = li.selectFirst(".big")?.text()?.trim().orEmpty()
            val l = li.selectFirst(".title")?.text()?.trim().orEmpty()
            if (v.isNotBlank() && l.isNotBlank()) PornHubProfileDetail("$l rank", v) else null
        }
        val info = doc.select(".infoBlock").mapNotNull { row ->
            val spans = row.select("span")
            val label = spans.firstOrNull()?.text()?.trim()?.trimEnd(':')?.trim().orEmpty()
            val value = row.selectFirst(".smallInfo")?.text()?.replace(WHITESPACE, " ")?.trim().orEmpty()
            if (label.isBlank() || value.isBlank()) null else PornHubProfileDetail(label, value)
        }
        val tabs = doc.select("a[href]").mapNotNull { a ->
            PROFILE_TAB.find(a.attr("href").substringBefore('?'))?.groupValues?.get(1)
        }.toSet()
        val button = root.selectFirst(".subscribeButton button[data-subscribe-url][data-id]")
            ?: doc.selectFirst(".profileHeader button[data-subscribe-url][data-id]")
        val path = doc.selectFirst("link[rel=canonical]")?.attr("href")
            ?.let { PornHubConstants.sanitizeProfilePath(it) }.orEmpty()
        val channel = button?.let {
            PornHubChannel(
                name = name,
                profilePath = path,
                avatarUrl = avatar,
                subscribers = counts.firstOrNull { c -> c.second.startsWith("Subscriber", true) }?.first.orEmpty(),
                subscribeId = it.attr("data-id").trim(),
                isSubscribed = it.attr("data-subscribed") == "1",
                subscribeUrl = it.absUrl("data-subscribe-url"),
                unsubscribeUrl = it.absUrl("data-unsubscribe-url"),
            )
        }
        return PornHubProfile(
            name = name,
            avatarUrl = avatar,
            stats = stats,
            coverUrl = cover,
            bio = bio,
            verified = root.selectFirst("h1 .verified-icon") != null,
            counts = counts,
            details = ranks + info,
            channel = channel,
            tabs = tabs,
        )
    }

    // ---- gifs / performers ------------------------------------------------------------------

    private fun hasNextPage(doc: Document, itemCount: Int, hint: Int): Boolean =
        itemCount > 0 && (doc.selectFirst("li.page_next, a.page_next, .pagination3 .page_next") != null ||
            itemCount >= hint)

    fun parseGifPage(html: String, currentUrl: String): PornHubGifPage {
        val doc = Jsoup.parse(html, PornHubConstants.BASE_URL)
        val items = doc.select("li[id^=gif]").mapNotNull { li ->
            val a = li.selectFirst("a[href*=/gif/]") ?: return@mapNotNull null
            val id = Regex("""/gif/(\d+)""").find(a.attr("href"))?.groupValues?.get(1) ?: return@mapNotNull null
            val wrap = li.selectFirst(".gifPreviewWrapper")
            val img = li.selectFirst("img")
            val mp4 = wrap?.attr("data-mp4").orEmpty().ifBlank { wrap?.attr("data-fallback").orEmpty() }
            val webm = wrap?.attr("data-webm").orEmpty()
            val gif = wrap?.attr("data-gif").orEmpty().ifBlank { img?.attr("data-gif-url").orEmpty() }
            if (mp4.isBlank() && webm.isBlank() && gif.isBlank()) return@mapNotNull null
            val still = wrap?.attr("data-jpg").orEmpty()
                .ifBlank { img?.attr("data-static-url").orEmpty() }
                .ifBlank { imgUrl(img) }
            PornHubGif(
                id = id,
                title = li.selectFirst(".gifTitle")?.text()?.trim().orEmpty()
                    .ifBlank { a.attr("title").trim() },
                pageUrl = a.absUrl("href"),
                mp4Url = mp4,
                webmUrl = webm,
                gifUrl = gif,
                stillUrl = still,
            )
        }.distinctBy { it.id }
        val next = if (hasNextPage(doc, items.size, 30)) {
            PornHubConstants.withPage(currentUrl, PornHubConstants.pageOf(currentUrl) + 1)
        } else null
        return PornHubGifPage(items, next)
    }

    fun parsePerformerPage(html: String, currentUrl: String): PornHubPerformerPage {
        val doc = Jsoup.parse(html, PornHubConstants.BASE_URL)
        val items = doc.select(".performerCard").mapNotNull { card ->
            val a = card.selectFirst("a.pornstarLink[href], a[href]") ?: return@mapNotNull null
            val path = PornHubConstants.sanitizeProfilePath(a.attr("href"))
            if (path.isEmpty()) return@mapNotNull null
            val img = card.selectFirst("img")
            val name = card.selectFirst(".performerNameInfo")?.text()?.replace(WHITESPACE, " ")?.trim().orEmpty()
                .ifBlank { img?.attr("alt").orEmpty().trim() }
            if (name.isBlank()) return@mapNotNull null
            PornHubPerformer(
                name = name,
                path = path,
                avatarUrl = listOf("data-thumb_url", "src").map { img?.absUrl(it).orEmpty() }
                    .firstOrNull { it.isNotBlank() && !it.startsWith("data:") }.orEmpty(),
                rank = card.selectFirst(".rank_number")?.text()?.trim().orEmpty(),
                videos = card.selectFirst(".videos")?.text()?.trim().orEmpty().removeSuffix("Videos").trim(),
                views = card.selectFirst(".views")?.text()?.trim().orEmpty().removeSuffix("Views").trim(),
                verified = card.selectFirst(".verified-icon") != null,
            )
        }.distinctBy { it.path }
        val next = if (hasNextPage(doc, items.size, 40)) {
            PornHubConstants.withPage(currentUrl, PornHubConstants.pageOf(currentUrl) + 1)
        } else null
        return PornHubPerformerPage(items, next)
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
