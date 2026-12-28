package com.yenaly.han1meviewer.SitesHub.PornHoarder.data.parser

import com.yenaly.han1meviewer.SitesHub.PornHoarder.common.PornHoarderConstants
import com.yenaly.han1meviewer.SitesHub.PornHoarder.data.model.PornHoarderAccountSettings
import com.yenaly.han1meviewer.SitesHub.PornHoarder.data.model.PornHoarderAjaxResult
import com.yenaly.han1meviewer.SitesHub.PornHoarder.data.model.PornHoarderCardActions
import com.yenaly.han1meviewer.SitesHub.PornHoarder.data.model.PornHoarderChannel
import com.yenaly.han1meviewer.SitesHub.PornHoarder.data.model.PornHoarderChannelKind
import com.yenaly.han1meviewer.SitesHub.PornHoarder.data.model.PornHoarderChannelTab
import com.yenaly.han1meviewer.SitesHub.PornHoarder.data.model.PornHoarderDetail
import com.yenaly.han1meviewer.SitesHub.PornHoarder.data.model.PornHoarderDetailActions
import com.yenaly.han1meviewer.SitesHub.PornHoarder.data.model.PornHoarderDownload
import com.yenaly.han1meviewer.SitesHub.PornHoarder.data.model.PornHoarderLink
import com.yenaly.han1meviewer.SitesHub.PornHoarder.data.model.PornHoarderListPage
import com.yenaly.han1meviewer.SitesHub.PornHoarder.data.model.PornHoarderServer
import com.yenaly.han1meviewer.SitesHub.PornHoarder.data.model.PornHoarderTerm
import com.yenaly.han1meviewer.SitesHub.PornHoarder.data.model.PornHoarderTermsPage
import com.yenaly.han1meviewer.logic.model.HanimeInfo
import org.json.JSONArray
import org.json.JSONObject
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element
import java.net.URLDecoder

object PornHoarderParser {

    private val CLOCK_DURATION_REGEX = Regex("""(?:(\d{1,2}):)?(\d{1,2}):(\d{2})""")
    private val ISO_DURATION_REGEX = Regex(
        """P?T(?:(\d+)H)?(?:(\d+)M)?(?:(\d+)S)?""",
        RegexOption.IGNORE_CASE,
    )
    private val HOST_EXTRACT_REGEX = Regex("""hosted on\s+(.+)$""", RegexOption.IGNORE_CASE)
    private val AGE_EXTRACT_REGEX = Regex("""found\s+(.+)$""", RegexOption.IGNORE_CASE)
    private val SIZE_EXTRACT_REGEX = Regex("""video size is\s+(.+)$""", RegexOption.IGNORE_CASE)
    private val DURATION_EXTRACT_REGEX = Regex("""video duration is\s+(.+)$""", RegexOption.IGNORE_CASE)
    private val PAGE_HREF_REGEX = Regex("""(?:page/|page=)(\d+)""")

    internal fun normalizeImageUrl(raw: String): String {
        val url = raw.trim()
        if (url.isBlank() || url.startsWith("data:")) return ""
        val resolved = when {
            url.startsWith("//") -> "https:$url"
            url.startsWith("http://") || url.startsWith("https://") -> url
            else -> PornHoarderConstants.absUrl(url)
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

    private fun cleanText(raw: String?): String =
        raw.orEmpty().replace(Regex("""\s+"""), " ").trim()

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

    private fun optionAction(el: Element?): String {
        if (el == null) return "add"
        return el.attr("data-action").trim()
            .ifBlank { if (el.hasClass("remove")) "remove" else "add" }
    }

    private fun parseCardActions(el: Element): PornHoarderCardActions =
        PornHoarderCardActions(
            watchlistAction = optionAction(el.selectFirst(".js_options_watchlist_add")),
            favouriteAction = optionAction(el.selectFirst(".js_options_favourites_add")),
        )

    private fun cardLink(el: Element): Element? =
        el.selectFirst("a.video-link[href]")
            ?: el.selectFirst("a[href*=/video/]")
            ?: el.selectFirst("a[href*=/pornvideo/]")

    private fun cardCode(el: Element): String? {
        val link = cardLink(el) ?: return null
        val url = link.absUrl("href").ifBlank { link.attr("href") }
        return PornHoarderConstants.codeFromUrl(url)
    }

    private fun parseCard(el: Element): HanimeInfo? {
        if (el.hasClass("category")) return null
        val link = cardLink(el) ?: return null
        val url = link.absUrl("href").ifBlank { link.attr("href") }
        val code = PornHoarderConstants.codeFromUrl(url) ?: return null
        val title = cleanText(
            el.selectFirst(".video-content h1")?.text()
                ?: el.selectFirst(".video-content h2")?.text()
                ?: el.selectFirst("h1, h2")?.text()
                ?: el.selectFirst("img[alt]")?.attr("alt")
        )
        if (title.isBlank()) return null

        val cover = el.selectFirst(
            ".video-image.primary[data-src], .video-image.b-lazy[data-src], .video-image[data-src], .video-image img"
        )?.realImageUrl().orEmpty().ifBlank {
            val lazy = el.selectFirst(".video-image")
            lazy?.attr("data-src")?.takeIf { it.isNotBlank() }
                ?.let(::normalizeImageUrl).orEmpty()
        }
        val duration = cleanText(el.selectFirst(".video-length")?.text()).ifBlank { null }

        val metaItems = el.select(".video-meta .item")
        val metaTexts = metaItems.map { item ->
            val text = cleanText(item.text()).removePrefix("ico ").trim()
            if (text.isNotBlank()) text else cleanText(item.attr("title"))
        }
        val host = metaTexts.getOrNull(0)?.takeIf { it.isNotBlank() }
        val age = metaTexts.getOrNull(1)?.takeIf { it.isNotBlank() }

        return HanimeInfo(
            title = title,
            coverUrl = cover,
            videoCode = code,
            duration = duration,
            uploadTime = age,
            currentArtist = host,
            itemType = HanimeInfo.NORMAL,
        )
    }

    private fun hasNextPagination(doc: Document, page: Int): Boolean {
        val pagination = doc.selectFirst("ul.pagination, #search-pagination") ?: return false
        val dataPages = pagination.select("[data-page]").mapNotNull {
            it.attr("data-page").trim().toIntOrNull()
        }
        val hrefPages = pagination.select("a[href]").mapNotNull { a ->
            PAGE_HREF_REGEX.find(a.attr("href"))?.groupValues?.get(1)?.toIntOrNull()
        }
        val lastPage = (dataPages + hrefPages).maxOrNull()
        if (lastPage != null) return lastPage > page
        return pagination.selectFirst("li.next") != null
    }

    /** Whether the account list page explicitly says the list is empty (not an unknown page). */
    fun isAccountEmptyPage(html: String): Boolean {
        val doc = Jsoup.parse(html, PornHoarderConstants.BASE_URL)
        if (doc.selectFirst(".video-list .video") != null) return false
        val text = cleanText(doc.body()?.text())
        return text.contains("There are no videos", ignoreCase = true) ||
            text.contains("no videos found", ignoreCase = true) ||
            text.contains("You have no", ignoreCase = true) ||
            text.contains("No subscriptions", ignoreCase = true)
    }

    fun parseListPage(html: String, page: Int = 1): PornHoarderListPage {
        val doc = Jsoup.parse(html, PornHoarderConstants.BASE_URL)
        val cards = doc.select(".video-list .video:not(.category)").ifEmpty {
            doc.select(".video-list article:not(.category)")
        }.ifEmpty {
            doc.select("article.video:not(.category)")
        }
        val items = cards
            .mapNotNull(::parseCard)
            .distinctBy { it.videoCode }
        val cardActions = linkedMapOf<String, PornHoarderCardActions>()
        cards.forEach { card ->
            val code = cardCode(card) ?: return@forEach
            if (code !in cardActions) cardActions[code] = parseCardActions(card)
        }
        return PornHoarderListPage(
            items = items,
            hasNext = items.isNotEmpty() && hasNextPagination(doc, page),
            channel = parseChannel(doc),
            cardActions = cardActions,
        )
    }

    private fun channelHrefPath(raw: String): String {
        val href = raw.trim()
        if (href.isBlank() || href.startsWith("#") || href.startsWith("javascript:", ignoreCase = true)) {
            return ""
        }
        if (href.startsWith("http://") || href.startsWith("https://") || href.startsWith("//")) {
            val withoutScheme = href.substringAfter("://", href).removePrefix("//")
            val slash = withoutScheme.indexOf('/')
            return if (slash >= 0) withoutScheme.substring(slash) else "/"
        }
        return if (href.startsWith("/")) href else "/$href"
    }

    private fun parseChannel(doc: Document): PornHoarderChannel? {
        val subscribe = doc.selectFirst(".js_channel_favourites_add")
        val header = doc.selectFirst(".channel-header")
        val nav = doc.selectFirst("ul.channel-nav")
        val id = subscribe?.attr("data-id")?.trim().orEmpty()
        val type = subscribe?.attr("data-channel-type")?.trim().orEmpty()
        val hasSubscribe = id.isNotBlank() && type.isNotBlank()
        if (!hasSubscribe && header == null && nav == null) return null
        val action = subscribe?.let { el ->
            el.attr("data-action").trim()
                .ifBlank { if (el.hasClass("remove")) "remove" else "add" }
        } ?: "add"

        val tabs = nav?.select("li")?.mapNotNull { li ->
            val link = li.selectFirst("a[href]") ?: return@mapNotNull null
            val label = cleanText(link.text()).ifBlank { cleanText(link.attr("title")) }
            val path = channelHrefPath(link.attr("href"))
            if (label.isBlank() || path.isBlank()) return@mapNotNull null
            PornHoarderChannelTab(
                label = label,
                path = path,
                active = li.hasClass("active") || link.hasClass("active"),
            )
        }.orEmpty()

        val kind = PornHoarderChannelKind.fromWireType(type)
            .takeIf { it != PornHoarderChannelKind.UNKNOWN }
            ?: tabs.firstNotNullOfOrNull { tab ->
                PornHoarderChannelKind.fromPath(tab.path)
                    .takeIf { it != PornHoarderChannelKind.UNKNOWN }
            }
            ?: PornHoarderChannelKind.UNKNOWN

        val name = cleanText(
            header?.selectFirst(".channel-name")?.text()
                ?: header?.selectFirst(".channel-jumbo-title h1")?.text()
                ?: header?.selectFirst(".channel-jumbo-title")?.text()
                ?: header?.selectFirst("h1")?.text()
                ?: doc.selectFirst(".channel-name")?.text()
        )
        val avatarUrl = header?.selectFirst(".user-avatar-image")?.realImageUrl().orEmpty()
            .ifBlank { header?.selectFirst(".user-avatar img")?.realImageUrl().orEmpty() }
            .ifBlank { doc.selectFirst(".user-avatar-image")?.realImageUrl().orEmpty() }
            .ifBlank { doc.selectFirst(".user-avatar img")?.realImageUrl().orEmpty() }
        val coverUrls = buildList {
            addAll(
                doc.select(".channel-jumbo-background .item").mapNotNull { item ->
                    item.realImageUrl().takeIf { it.isNotBlank() }
                }.distinct()
            )
            if (isEmpty()) {
                doc.selectFirst(".channel-header-bg")
                    ?.realImageUrl()
                    ?.takeIf { it.isNotBlank() }
                    ?.let(::add)
                doc.selectFirst(".channel-jumbo-background")
                    ?.realImageUrl()
                    ?.takeIf { it.isNotBlank() }
                    ?.let(::add)
            }
        }.distinct()
        val description = cleanText(
            doc.selectFirst(".alert.alert-info.alert-fullwidth")?.text()
                ?: doc.selectFirst(".channel-description")?.text()
        )
        val summary = doc.selectFirst(".video-block-header")
        val summaryTitle = cleanText(summary?.selectFirst("h3")?.text())
        val summaryText = cleanText(summary?.selectFirst("p")?.text())

        return PornHoarderChannel(
            id = id,
            type = type,
            action = action,
            kind = kind,
            name = name,
            avatarUrl = avatarUrl,
            coverUrl = coverUrls.firstOrNull().orEmpty(),
            coverUrls = coverUrls,
            description = description,
            summaryTitle = summaryTitle,
            summaryText = summaryText,
            tabs = tabs,
        )
    }

    /** Reads the favourite/like button state of a video page without resolving streams. */
    fun parseDetailActions(html: String, code: String): PornHoarderDetailActions {
        val doc = Jsoup.parse(html, PornHoarderConstants.BASE_URL)
        return parseActions(doc, code)
    }

    private fun parseActions(doc: Document, code: String): PornHoarderDetailActions {
        val fav = doc.selectFirst(".js_detail_options_favourites_add")
        val like = doc.selectFirst(".js_detail_options_thumbs_up")
        val favAction = fav?.let { el ->
            el.attr("data-action").trim().ifBlank { if (el.hasClass("remove")) "remove" else "add" }
        } ?: "add"
        val liked = like?.hasClass("remove") == true
        val actionId = fav?.attr("data-id")?.trim().orEmpty()
            .ifBlank { like?.attr("data-id")?.trim().orEmpty() }
            .ifBlank { code.substringAfter('/', "").trim() }
        return PornHoarderDetailActions(
            actionId = actionId,
            favouriteAction = favAction,
            liked = liked,
        )
    }

    fun parseSearchPage(html: String, page: Int): PornHoarderListPage = parseListPage(html, page)

    private fun parseJsonLd(doc: Document): JSONObject? {
        for (el in doc.select("""script[type="application/ld+json"]""")) {
            val raw = el.data().trim()
            if (raw.isBlank()) continue
            val obj = runCatching { JSONObject(raw) }.getOrNull()
            if (obj != null) {
                if (obj.has("@graph")) {
                    val graph = obj.optJSONArray("@graph") ?: continue
                    for (i in 0 until graph.length()) {
                        val node = graph.optJSONObject(i) ?: continue
                        if (isVideoObject(node)) return node
                    }
                }
                if (isVideoObject(obj)) return obj
                continue
            }
            val array = runCatching { JSONArray(raw) }.getOrNull() ?: continue
            for (i in 0 until array.length()) {
                val node = array.optJSONObject(i) ?: continue
                if (isVideoObject(node)) return node
            }
        }
        return null
    }

    private fun isVideoObject(obj: JSONObject): Boolean {
        val type = obj.opt("@type")
        return when (type) {
            is String -> type.equals("VideoObject", ignoreCase = true)
            is JSONArray -> (0 until type.length()).any {
                type.optString(it).equals("VideoObject", ignoreCase = true)
            }
            else -> false
        }
    }

    private fun ldTitle(ld: JSONObject?): String =
        cleanText(ld?.optString("name"))
            .substringBefore(" | PornHoarder")
            .substringBefore("| PornHoarder")
            .trim()

    private fun ldCover(ld: JSONObject?): String {
        val raw = ld?.opt("thumbnailUrl") ?: return ""
        return when (raw) {
            is JSONArray -> (0 until raw.length()).firstNotNullOfOrNull { i ->
                raw.optString(i).takeIf { it.isNotBlank() }
            }.orEmpty()
            else -> raw.toString()
        }
    }

    private fun tokenFromUrl(url: String): String {
        val text = url.trim()
        if (text.isBlank()) return ""
        val rawQuery = runCatching { java.net.URI(text).rawQuery }.getOrNull()
            ?: text.substringAfter('?', "")
        val encoded = rawQuery.split('&')
            .firstOrNull { it.substringBefore('=') == "video" }
            ?.substringAfter('=', "")
            .orEmpty()
        if (encoded.isBlank()) return ""
        return runCatching {
            URLDecoder.decode(encoded.replace("+", "%2B"), "UTF-8")
        }.getOrDefault(encoded)
    }

    private fun parseDetailDescription(container: Element?): String {
        if (container == null) return ""
        val parts = mutableListOf<String>()
        for (h in container.select("h3")) {
            if (!cleanText(h.text()).equals("Description", ignoreCase = true)) continue
            var sibling = h.nextElementSibling()
            while (sibling != null && sibling.tagName() != "h3") {
                val text = cleanText(sibling.text())
                if (text.isNotBlank()) parts += text
                sibling = sibling.nextElementSibling()
            }
        }
        return parts.joinToString("\n\n").trim()
    }

    private fun detailLinks(doc: Document, prefix: String): List<PornHoarderLink> {
        val prefixes = when (prefix) {
            "pornstar" -> setOf("pornstar", "porn-star")
            "tag" -> setOf("tag", "porn-tag")
            "studio" -> setOf("studio", "porn-studio")
            else -> setOf(prefix)
        }
        val root = doc.selectFirst(".video-detail-description") ?: doc
        return root.select("a[href]").mapNotNull { a ->
            val url = a.absUrl("href").ifBlank { a.attr("href") }
            val path = runCatching { java.net.URI(url).path }.getOrNull().orEmpty()
            val segments = path.trim('/').split('/')
            if (segments.size != 2 || segments[0] !in prefixes || segments[1].isBlank()) {
                return@mapNotNull null
            }
            val title = if (prefix == "pornstar") {
                cleanText(
                    a.selectFirst(".video-pornstar-title")?.text()
                        ?: a.selectFirst("h4")?.text()
                        ?: a.text()
                )
            } else {
                cleanText(a.text())
            }
            if (title.isBlank() || !url.startsWith("http")) null
            else PornHoarderLink(title, url)
        }.distinctBy { it.url }
    }

    private fun parseServers(doc: Document): List<PornHoarderServer> =
        doc.select(".video-detail-servers a[href]").mapNotNull { a ->
            val url = a.absUrl("href").ifBlank { a.attr("href") }
            val code = PornHoarderConstants.codeFromUrl(url) ?: return@mapNotNull null
            val host = cleanText(a.selectFirst("img[alt]")?.attr("alt"))
                .ifBlank {
                    HOST_EXTRACT_REGEX.find(a.attr("title"))?.groupValues?.get(1).orEmpty().trim()
                }
            val label = cleanText(a.text()).ifBlank { host }
            PornHoarderServer(
                label = label,
                host = host.ifBlank { label },
                code = code,
                url = url,
            )
        }.distinctBy { it.code }

    private fun parseRelated(doc: Document, currentCode: String): List<HanimeInfo> =
        doc.select(".video-list .video:not(.category)")
            .mapNotNull(::parseCard)
            .filter { it.videoCode != currentCode }
            .distinctBy { it.videoCode }

    private fun parseRelatedActions(
        doc: Document,
        currentCode: String,
    ): Map<String, PornHoarderCardActions> {
        val actions = linkedMapOf<String, PornHoarderCardActions>()
        doc.select(".video-list .video:not(.category)").forEach { card ->
            val code = cardCode(card) ?: return@forEach
            if (code != currentCode && code !in actions) actions[code] = parseCardActions(card)
        }
        return actions
    }

    private fun isNotFoundDocument(doc: Document): Boolean {
        val pageTitle = cleanText(doc.title())
        if (pageTitle.contains("video not found", ignoreCase = true)) return true
        val blockHeader = cleanText(doc.selectFirst(".video-block-header")?.text())
        if (blockHeader.contains("this video was not found", ignoreCase = true)) return true
        val heading = cleanText(doc.selectFirst("h1:not(.logo)")?.text())
        return heading.contains("video not found", ignoreCase = true) ||
            heading.contains("video was not found", ignoreCase = true)
    }

    fun parseDetail(html: String, code: String): PornHoarderDetail? {
        val doc = Jsoup.parse(html, PornHoarderConstants.BASE_URL)
        if (isNotFoundDocument(doc)) return null
        val ld = parseJsonLd(doc)
        val title = cleanText(
            doc.selectFirst(".video-detail-content h1")?.text()
                ?: doc.selectFirst(".video-detail h1")?.text()
                ?: doc.selectFirst("h1:not(.logo)")?.text()
        ).ifBlank { ldTitle(ld) }
            .ifBlank { cleanText(doc.selectFirst("meta[property=og:title]")?.attr("content")) }
        if (title.isBlank()) return null

        val cover = normalizeImageUrl(
            ldCover(ld).ifBlank {
                doc.selectFirst("meta[property=og:image]")?.attr("content").orEmpty()
            }.ifBlank {
                doc.selectFirst(".video-detail-content img[data-src]")?.attr("data-src").orEmpty()
            }
        )

        var age = ""
        var host = ""
        var size = ""
        var durationText = ""
        doc.select(".video-info .item").forEach { item ->
            val titleAttr = item.attr("title").trim()
            val text = cleanText(item.text())
            val combined = listOf(titleAttr, text).filter { it.isNotBlank() }
            combined.forEach { value ->
                if (age.isBlank()) {
                    AGE_EXTRACT_REGEX.find(value)?.groupValues?.get(1)?.trim()?.let { age = it }
                }
                if (host.isBlank()) {
                    HOST_EXTRACT_REGEX.find(value)?.groupValues?.get(1)?.trim()?.let { host = it }
                }
                if (size.isBlank()) {
                    SIZE_EXTRACT_REGEX.find(value)?.groupValues?.get(1)?.trim()?.let { size = it }
                }
                if (durationText.isBlank()) {
                    DURATION_EXTRACT_REGEX.find(value)?.groupValues?.get(1)?.trim()
                        ?.let { durationText = it }
                }
            }
        }

        val date = cleanText(ld?.optString("uploadDate"))
            .substringBefore('T')
            .substringBefore(' ')
        val durationSeconds = parseIsoDuration(ld?.optString("duration").orEmpty())
            .takeIf { it > 0 }
            ?: parseClockDuration(durationText)
                .takeIf { it > 0 }
                ?: parseClockDuration(
                    doc.selectFirst(".video-info .item[title*=duration]")?.attr("title").orEmpty()
                )

        val authorAnchor = doc.selectFirst(
            ".video-detail-meta .author-name a[href], .video-detail-meta .video-author a.user-avatar-link[href]"
        )
        val authorName = cleanText(authorAnchor?.text())
            .ifBlank { cleanText(doc.selectFirst(".video-detail-meta .author-name")?.text()) }
            .ifBlank { cleanText(doc.selectFirst(".video-detail-meta .video-author a.user-avatar-link[href]")?.attr("href")) }
        val authorUrl = authorAnchor?.absUrl("href").orEmpty().ifBlank {
            authorAnchor?.attr("href").orEmpty()
        }
        val authorAvatarUrl = doc.selectFirst(".video-detail-meta .video-author .user-avatar-image")
            ?.realImageUrl().orEmpty()
            .ifBlank {
                doc.selectFirst(".video-detail-meta .video-author .user-avatar img")?.realImageUrl().orEmpty()
            }
            .ifBlank {
                doc.selectFirst(".video-author .user-avatar-image")?.realImageUrl().orEmpty()
            }

        val descriptionContainer = doc.selectFirst(".video-detail-description")
        val description = parseDetailDescription(descriptionContainer)
            .ifBlank {
                cleanText(doc.selectFirst("meta[name=description]")?.attr("content"))
            }

        val pornstars = detailLinks(doc, "pornstar")
        val tags = detailLinks(doc, "tag")
        val studios = detailLinks(doc, "studio")
        val servers = parseServers(doc)

        val iframeSrc = doc.selectFirst(".video-player iframe[src]")?.attr("src").orEmpty()
        val ldEmbedUrl = cleanText(ld?.optString("embedUrl"))
        val downloadAnchor = doc.selectFirst("""a[title="Download video"][href], a[href*=download.php]""")
        val downloadHref = downloadAnchor?.absUrl("href").orEmpty()
            .ifBlank { downloadAnchor?.attr("href").orEmpty() }
        val playerToken = tokenFromUrl(iframeSrc)
            .ifBlank { tokenFromUrl(ldEmbedUrl) }
            .ifBlank { tokenFromUrl(downloadHref) }
        val embedUrl = ldEmbedUrl.ifBlank { iframeSrc }
        val downloadUrl = downloadHref.ifBlank {
            playerToken.takeIf { it.isNotBlank() }?.let { PornHoarderConstants.gatewayDownloadUrl(it) }.orEmpty()
        }
        val downloads = if (downloadUrl.isNotBlank()) {
            listOf(PornHoarderDownload(label = "Download", url = downloadUrl))
        } else {
            emptyList()
        }
        val actions = parseActions(doc, code)

        return PornHoarderDetail(
            code = code,
            title = title,
            coverUrl = cover,
            pageUrl = PornHoarderConstants.videoUrl(code),
            date = date,
            age = age,
            host = host,
            size = size,
            authorName = authorName,
            authorUrl = authorUrl,
            authorAvatarUrl = authorAvatarUrl,
            durationSeconds = durationSeconds,
            description = description,
            embedUrl = embedUrl,
            playerToken = playerToken,
            actionId = actions.actionId,
            favouriteAction = actions.favouriteAction,
            liked = actions.liked,
            downloads = downloads,
            pornstars = pornstars,
            tags = tags,
            studios = studios,
            servers = servers,
            related = parseRelated(doc, code),
            relatedActions = parseRelatedActions(doc, code),
        )
    }

    /** Reads the signed-in `/settings/` page (general preferences, e-mail and My Feed keywords). */
    fun parseAccountSettings(html: String): PornHoarderAccountSettings {
        val doc = Jsoup.parse(html, PornHoarderConstants.BASE_URL)
        fun checked(name: String, default: Int): Int =
            doc.selectFirst("input[name='$name'][checked]")?.attr("value")?.toIntOrNull() ?: default
        val email = doc.selectFirst("input[name=email]")?.attr("value").orEmpty()
        val keywords = doc.selectFirst("textarea[name=keywords]")?.wholeText().orEmpty().trim()
        return PornHoarderAccountSettings(
            orientation = checked("sexual-orientation", 2),
            theme = checked("theme", 0),
            imageSize = checked("size", 0),
            interfaceSize = checked("web_size", 1),
            email = email,
            feedKeywords = keywords,
        )
    }

    /**
     * Whether the page is an anonymous view: either a login form is present (login page or
     * `/watchlist/` redirect target) or the header shows the signed-out Log In / Sign Up links.
     * Signed-out `/settings/` returns HTTP 200 with only the general preferences form, so the
     * header markers are the reliable signal there. A signed-in Log Out link
     * (`/login/?action=logout`) is not treated as a login link.
     */
    fun isSignedOutDocument(doc: Document): Boolean {
        // A username field or the hidden login/signup/reset marker only appears on the account
        // forms. Do not treat password inputs alone as signed out: the signed-in settings page
        // has its own change-password fields (password / password_new / password_new2). The
        // password-reset page has no header navigation, so its hidden reset marker is needed.
        if (doc.selectFirst(
                "input[name=username], input[name=login][type=hidden], " +
                    "input[name=signup][type=hidden], input[name=reset][type=hidden]"
            ) != null
        ) {
            return true
        }
        val links = doc.select(".header-user-nav a[href], .header-user a[href]")
        return links.any { a ->
            val href = a.attr("href").trim()
            val query = href.substringAfter('?', "")
            val path = href.substringBefore('?').trimEnd('/')
            val loginPath = path == "/login" || path.endsWith("/login")
            loginPath && !query.contains("logout", ignoreCase = true)
        }
    }

    fun isSignedOutPage(html: String): Boolean {
        val doc = Jsoup.parse(html, PornHoarderConstants.BASE_URL)
        return isSignedOutDocument(doc)
    }

    /** Reads the site's `.alert` banner returned after a settings/profile POST. */
    fun parseFormMessage(html: String): PornHoarderAjaxResult {
        val doc = Jsoup.parse(html, PornHoarderConstants.BASE_URL)
        val alert = doc.selectFirst(".alert-success, .alert-error, .alert-danger, .alert")
        val message = cleanText(alert?.text())
        val ok = alert != null &&
            !alert.hasClass("alert-error") &&
            !alert.hasClass("alert-danger")
        return PornHoarderAjaxResult(
            ok = ok,
            code = if (ok) "1" else "0",
            message = message,
        )
    }

    fun parseTermsPage(html: String, fallbackTitle: String = "", page: Int = 1): PornHoarderTermsPage {
        val doc = Jsoup.parse(html, PornHoarderConstants.BASE_URL)
        val pageTitle = cleanText(
            doc.selectFirst(".page-header h1")?.text()
                ?: doc.selectFirst(".page-header-title")?.text()
                ?: doc.selectFirst("h1:not(.logo)")?.text()
        ).ifBlank { fallbackTitle }
        val terms = doc.select(".video.category").mapNotNull { card ->
            val link = card.selectFirst("a.video-link[href]") ?: return@mapNotNull null
            val url = link.absUrl("href").ifBlank { link.attr("href") }
            val name = cleanText(
                card.selectFirst("h2")?.text()
                    ?: card.selectFirst(".video-content")?.text()
                    ?: link.attr("title")
            )
            if (url.isBlank() || name.isBlank()) return@mapNotNull null
            val cover = card.selectFirst(".video-image[data-src], .video-image img")?.realImageUrl().orEmpty()
            val count = cleanText(
                card.selectFirst(".video-content-meta")?.text()
                    ?: card.selectFirst(".video-conunt")?.text()
            )
            PornHoarderTerm(
                title = name,
                url = url,
                count = count,
                coverUrl = cover,
            )
        }.distinctBy { it.url }
        return PornHoarderTermsPage(
            title = pageTitle,
            terms = terms,
            hasNext = terms.isNotEmpty() && hasNextPagination(doc, page),
        )
    }
}
