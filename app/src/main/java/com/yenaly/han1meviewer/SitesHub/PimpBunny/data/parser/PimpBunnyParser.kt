package com.yenaly.han1meviewer.SitesHub.PimpBunny.data.parser

import com.yenaly.han1meviewer.SitesHub.PimpBunny.common.PimpBunnyConstants
import com.yenaly.han1meviewer.SitesHub.PimpBunny.data.model.PimpBunnyDetail
import com.yenaly.han1meviewer.SitesHub.PimpBunny.data.model.PimpBunnyEntity
import com.yenaly.han1meviewer.SitesHub.PimpBunny.data.model.PimpBunnyEntityPage
import com.yenaly.han1meviewer.SitesHub.PimpBunny.data.model.PimpBunnyProfile
import com.yenaly.han1meviewer.SitesHub.PimpBunny.data.model.PimpBunnyLink
import com.yenaly.han1meviewer.SitesHub.PimpBunny.data.model.PimpBunnyListPage
import com.yenaly.han1meviewer.SitesHub.PimpBunny.data.model.PimpBunnySource
import com.yenaly.han1meviewer.SitesHub.PimpBunny.data.model.PimpBunnyUser
import com.yenaly.han1meviewer.SitesHub.PimpBunny.data.model.PimpBunnySubscription
import com.yenaly.han1meviewer.logic.model.HanimeInfo
import org.json.JSONObject
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element

object PimpBunnyParser {

    private val HEIGHT = Regex("""\b(2160|1440|1080|720|480|360|240)p?\b""")
    private val TITLE_SUFFIX = Regex("""\s*[-–|]\s*PimpBunny.*$""", RegexOption.IGNORE_CASE)

    private fun nextUrl(doc: Document): String? =
        doc.selectFirst("a[aria-label=Next page][href]")?.absUrl("href")?.takeIf { it.isNotBlank() }

    /** Images are requested as AVIF; drop that so older devices can decode them. */
    private fun Element.imageUrl(): String {
        val img = selectFirst("img") ?: return ""
        return listOf("data-original", "data-src", "src")
            .map { img.absUrl(it) }
            .firstOrNull { it.isNotBlank() && !it.startsWith("data:") }
            .orEmpty()
            .substringBefore("?format=")
    }

    private fun pathOf(url: String): String =
        runCatching { java.net.URI(url.replace(" ", "%20")).path }.getOrNull().orEmpty()

    private fun Element.stat(icon: String): String? =
        select("[class*=_stats_] > div").firstOrNull { it.selectFirst("use[href$=#$icon]") != null }
            ?.text()?.trim()?.ifBlank { null }

    /** `el` is the thumbnail link; model, views and likes sit next to it in the parent. */
    internal fun parseVideoCard(el: Element): HanimeInfo? {
        val code = PimpBunnyConstants.codeFromUrl(el.absUrl("href")) ?: return null
        val title = el.selectFirst("[class*=_title_], [class*=ui-card-title]")
            ?.let { it.attr("title").ifBlank { it.text() } }.orEmpty()
            .ifBlank { el.selectFirst("img")?.attr("alt").orEmpty() }
            .trim()
        if (title.isBlank()) return null
        val card = el.parent() ?: el
        val model = card.selectFirst("[class*=_models_] a[href]")
        val length = el.selectFirst("[class*=_duration_]")
        return HanimeInfo(
            title = title,
            coverUrl = el.imageUrl(),
            videoCode = code,
            duration = length?.ownText()?.trim()?.ifBlank { null },
            views = card.stat("Views"),
            reviews = card.stat("Heart"),
            uploadTime = card.select("[class*=_stats_] > div")
                .lastOrNull { it.selectFirst("svg") == null }?.text()?.trim()?.ifBlank { null },
            itemType = HanimeInfo.NORMAL,
            currentArtist = model?.text()?.trim().orEmpty(),
            artistPath = model?.let { pathOf(it.absUrl("href")) }?.ifBlank { null },
        )
    }

    private fun parseVideoCards(doc: Document): List<HanimeInfo> =
        doc.select("a.b6m-video[href]").mapNotNull(::parseVideoCard).distinctBy { it.videoCode }

    private fun parseProfile(doc: Document): PimpBunnyProfile? {
        val heading = doc.selectFirst("[class*=_title_] > h1") ?: return null
        val header = heading.parent()?.parent()?.parent() ?: return null
        val stats = header.select("[class*=_label_]").associate {
            it.text().trim() to it.previousElementSibling()?.text().orEmpty()
        }
        if (stats.isEmpty()) return null
        val island = header.selectFirst("astro-island[component-export=ExpandingText]")
        val bio = runCatching {
            JSONObject(island!!.attr("props")).getJSONArray("text").getString(1)
        }.getOrDefault("")
        return PimpBunnyProfile(
            name = heading.text().trim(),
            avatarUrl = header.imageUrl(),
            subscribers = stats["Subscribers"].orEmpty(),
            videos = stats["Videos"].orEmpty(),
            views = stats["Views"].orEmpty(),
            bio = bio,
            subscription = parseProfileSubscription(doc),
        )
    }

    /** A model page's button. Its props differ from the video page's: the state is `isSubscribed`. */
    private fun parseProfileSubscription(doc: Document): PimpBunnySubscription? =
        doc.select("astro-island[component-url*=UserActionButtons]").firstNotNullOfOrNull { island ->
            val json = runCatching { JSONObject(island.attr("props")) }.getOrNull() ?: return@firstNotNullOfOrNull null
            if (!json.has("isSubscribed")) return@firstNotNullOfOrNull null
            val id = json.optJSONArray("id")?.optLong(1)?.takeIf { it > 0L } ?: return@firstNotNullOfOrNull null
            PimpBunnySubscription(
                id = id,
                name = json.optJSONArray("name")?.optString(1).orEmpty(),
                subscribed = json.optJSONArray("isSubscribed")?.optBoolean(1) == true,
            )
        }

    fun parseListPage(html: String): PimpBunnyListPage {
        val doc = Jsoup.parse(html, PimpBunnyConstants.BASE_URL)
        return PimpBunnyListPage(
            items = parseVideoCards(doc),
            nextUrl = nextUrl(doc),
            profile = parseProfile(doc),
        )
    }

    /** Models and categories: a picture link with a title, counts in the next block. */
    fun parseEntityPage(html: String, kind: PimpBunnyConstants.EntityKind): PimpBunnyEntityPage {
        val doc = Jsoup.parse(html, PimpBunnyConstants.BASE_URL)
        val segment = kind.listPath.trim('/')
        val items = doc.select("a[href*=/$segment/]:has(img):has([class*=_title_])").mapNotNull { a ->
            val path = pathOf(a.absUrl("href"))
            val title = a.selectFirst("[class*=_title_]")?.text()?.trim().orEmpty()
            if (path.trim('/').split('/').size != 2 || title.isBlank()) return@mapNotNull null
            val info = a.parent()?.selectFirst("[class*=_info_]")
            val parts = info?.children()?.map { it.text().trim() }.orEmpty()
            PimpBunnyEntity(
                title = title,
                coverUrl = a.imageUrl(),
                path = path,
                videos = parts.firstOrNull() ?: info?.text()?.trim().orEmpty(),
                views = parts.getOrNull(1).orEmpty(),
            )
        }
        return PimpBunnyEntityPage(items.distinctBy { it.path }, nextUrl(doc))
    }

    private fun source(url: String, label: String, referer: String): PimpBunnySource? {
        val u = url.replace("\\/", "/").trim()
        if (!u.startsWith("http") || u.contains("_preview.mp4", ignoreCase = true)) return null
        val height = HEIGHT.find("$label $u")?.groupValues?.get(1)?.toIntOrNull() ?: 0
        val name = if (height > 0) "${height}p" else label.ifBlank { "Default" }
        return PimpBunnySource(name, u, height, referer)
    }

    private fun props(doc: Document, component: String): JSONObject? = runCatching {
        JSONObject(doc.selectFirst("astro-island[component-url*=$component]")!!.attr("props"))
    }.getOrNull()

    /** The player keeps its sources in the island props: `sources: [1, [[0, {name, src}]]]`. */
    private fun parseSources(doc: Document, referer: String): List<PimpBunnySource> {
        val player = props(doc, "OpenPlayer") ?: return emptyList()
        val list = player.optJSONArray("sources")?.optJSONArray(1)
        val initial = player.optJSONArray("initialSource")?.optString(1).orEmpty()
        val found = (0 until (list?.length() ?: 0)).mapNotNull { i ->
            val item = list?.optJSONArray(i)?.optJSONObject(1) ?: return@mapNotNull null
            source(
                item.optJSONArray("src")?.optString(1).orEmpty(),
                item.optJSONArray("name")?.optString(1).orEmpty(),
                referer,
            )
        }.ifEmpty {
            listOfNotNull(source(initial, "", referer))
        }
        return found.distinctBy { it.url }.distinctBy { it.label }
            .map { it.copy(isDefault = it.url == initial) }
    }

    private fun Document.meta(property: String): String =
        selectFirst("meta[property=$property]")?.attr("content").orEmpty()

    /** The "Categories" or "Tags" list under the player. */
    private fun titledLinks(doc: Document, segment: String): List<PimpBunnyLink> =
        doc.select("[class*=_list_] > a[href^=/$segment/]")
            .map { PimpBunnyLink(it.text().trim(), it.absUrl("href")) }
            .filter { it.title.isNotBlank() }
            .distinctBy { it.url }

    private fun parseModels(doc: Document): List<PimpBunnyLink> =
        doc.select("div:has(> [class*=_thumbnail_]):has(a[class*=_name_])").mapNotNull { card ->
            val name = card.selectFirst("a[class*=_name_][href]") ?: return@mapNotNull null
            PimpBunnyLink(name.text().trim(), name.absUrl("href"), card.imageUrl())
        }.distinctBy { it.url }

    private fun parseSubscribeButtons(doc: Document): List<PimpBunnySubscription> =
        doc.select("astro-island[component-url*=ActionButtons]").mapNotNull { island ->
            val json = runCatching { JSONObject(island.attr("props")) }.getOrNull() ?: return@mapNotNull null
            if (!json.has("subscribed")) return@mapNotNull null
            val id = json.optJSONArray("id")?.optLong(1) ?: return@mapNotNull null
            PimpBunnySubscription(
                id = id,
                name = json.optJSONArray("name")?.optString(1).orEmpty(),
                subscribed = json.optJSONArray("subscribed")?.optBoolean(1) == true,
            )
        }.distinctBy { it.id }

    /** The signed-in user from the page header, or null for a guest. */
    fun parseUser(html: String): PimpBunnyUser? {
        val doc = Jsoup.parse(html, PimpBunnyConstants.BASE_URL)
        return doc.select("astro-island[props*=username]").firstNotNullOfOrNull { island ->
            val user = runCatching {
                JSONObject(island.attr("props")).getJSONArray("user").getJSONObject(1)
            }.getOrNull() ?: return@firstNotNullOfOrNull null
            val id = user.optJSONArray("id")?.optLong(1) ?: 0L
            val name = user.optJSONArray("username")?.optString(1).orEmpty()
            if (id <= 0L || name.isBlank()) return@firstNotNullOfOrNull null
            PimpBunnyUser(
                id = id,
                name = name,
                avatarUrl = user.optJSONArray("avatarUrl")?.optString(1).orEmpty().substringBefore("?format="),
            )
        }
    }

    /** Model links on the subscriptions page. */
    fun parseSubscriptions(html: String): List<PimpBunnyLink> {
        val doc = Jsoup.parse(html, PimpBunnyConstants.BASE_URL)
        return doc.select("main a[href*=/onlyfans-creators/], main a[href*=/models/]").mapNotNull { a ->
            val path = pathOf(a.absUrl("href"))
            if (path.trim('/').split('/').size != 2) return@mapNotNull null
            val name = a.selectFirst("[class*=_title_], [class*=_name_]")?.text()?.trim()
                .orEmpty().ifBlank { a.selectFirst("img")?.attr("alt").orEmpty() }.ifBlank { a.text().trim() }
            if (name.isBlank()) null else PimpBunnyLink(name, a.absUrl("href"), a.imageUrl())
        }.distinctBy { it.url }
    }

    fun parseDetail(html: String, code: String): PimpBunnyDetail? {
        val doc = Jsoup.parse(html, PimpBunnyConstants.BASE_URL)
        val title = doc.meta("og:title").ifBlank { doc.selectFirst("#video-title")?.text().orEmpty() }
            .replace(TITLE_SUFFIX, "").trim()
        if (title.isBlank()) return null
        val counts = doc.selectFirst("astro-island[component-export=RatingBar]")?.attr("props")
            ?.let { runCatching { JSONObject(it) }.getOrNull() }
        return PimpBunnyDetail(
            code = code,
            title = title,
            coverUrl = doc.meta("og:image"),
            pageUrl = PimpBunnyConstants.videoUrl(code),
            date = doc.meta("video:release_date").substringBefore('T'),
            durationSeconds = doc.meta("video:duration").toLongOrNull() ?: 0L,
            views = doc.selectFirst("[class*=_info_] > [class*=_views_]")?.text()?.trim().orEmpty(),
            models = parseModels(doc),
            categories = titledLinks(doc, "categories"),
            tags = titledLinks(doc, "tags"),
            sources = parseSources(doc, PimpBunnyConstants.videoUrl(code)),
            related = parseVideoCards(doc).filter { it.videoCode != code },
            description = doc.meta("og:description"),
            likes = counts?.optJSONArray("likes")?.optInt(1) ?: 0,
            dislikes = counts?.optJSONArray("dislikes")?.optInt(1) ?: 0,
            uploader = doc.selectFirst("[class*=_uploader_] a")?.text()?.trim().orEmpty(),
            videoId = props(doc, "OpenPlayer")?.optJSONArray("videoId")?.optLong(1) ?: 0L,
            subscriptions = parseSubscribeButtons(doc),
        )
    }
}
