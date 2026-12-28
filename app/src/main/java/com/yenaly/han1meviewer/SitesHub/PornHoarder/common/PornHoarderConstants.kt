package com.yenaly.han1meviewer.SitesHub.PornHoarder.common

import java.net.URLDecoder
import java.net.URLEncoder

object PornHoarderConstants {

    const val DEFAULT_BASE_URL = "https://ww8.pornhoarder.org"

    val BASE_URL: String
        get() = runCatching { com.yenaly.han1meviewer.Preferences.pornHoarderBaseUrl }
            .getOrNull()
            ?.trim()
            ?.trimEnd('/')
            ?.takeIf { it.isNotBlank() }
            ?: DEFAULT_BASE_URL

    val HOSTNAME: Array<String>
        get() = runCatching {
            com.yenaly.han1meviewer.logic.network.SiteNetworkPrefs.knownHosts(
                com.yenaly.han1meviewer.SiteType.PORNHOARDER,
                listOf("pornhoarder.org"),
            )
        }.getOrNull() ?: arrayOf("pornhoarder.org")

    const val GATEWAY_PLAYER_URL = "https://pornhoarder.net/player.php"
    const val GATEWAY_DOWNLOAD_URL = "https://pornhoarder.net/download.php"
    const val AJAX_SEARCH_PATH = "/ajax_search.php"
    /** hCaptcha site key used by the site's own `/login/` form. */
    const val HCAPTCHA_SITE_KEY = "a59db3a6-730e-4ae4-a6da-f70644ae297a"

    data class Section(val key: String, val title: String, val path: String)

    val SECTIONS: List<Section> = listOf(
        Section("latest", "Latest", "/hp/"),
        Section("trending", "Trending", "/trending-videos/"),
        Section("popular", "Popular", "/search/?search=&sort=2"),
        Section("random", "Random", "/random-videos/"),
    )

    val BROWSE_PAGES: List<Section> = listOf(
        Section("trending", "Trending", "/trending-videos/"),
        Section("popular", "Popular", "/search/?search=&sort=2"),
        Section("random", "Random", "/random-videos/"),
    )

    val INDEX_PAGES: List<Section> = listOf(
        Section("categories", "Categories", "/categories/"),
        Section("pornstars", "Pornstars", "/pornstars/"),
        Section("studios", "Studios", "/studios/"),
    )

    val POPULAR: List<Section> = BROWSE_PAGES + INDEX_PAGES

    private val CHANNEL_PATH_REGEX = Regex("""^/(?:tag|pornstar|studio|user)/[^/&]+$""")
    private val CHANNEL_VIDEOS_REGEX = Regex(
        """^/(?:(?:tag|pornstar|studio)/[^/]+/videos(?:/.*)?|user/[^/&]+&action=videos(?:&page=\d+)?)$"""
    )
    private val TERMS_PATHS = setOf("/categories/", "/pornstars/", "/studios/")
    private val ACCOUNT_PAGED_PATHS = setOf("watchlist", "favourite-videos", "subscriptions")

    fun isTermsPath(path: String): Boolean {
        val clean = "/" + path.substringBefore('?').trim('/') + "/"
        return clean in TERMS_PATHS
    }

    fun isChannelPath(path: String): Boolean {
        val clean = path.substringBefore('?').trimEnd('/')
        return CHANNEL_PATH_REGEX.matches(clean) || CHANNEL_VIDEOS_REGEX.matches(clean)
    }

    /** Channel pages open their paginated "All Videos" tab; detail links point at the base channel. */
    fun normalizeListPath(path: String): String {
        val withQuery = path.trim()
        val clean = withQuery.substringBefore('?').trimEnd('/')
        if (clean.startsWith("/user/")) return withQuery
        if (CHANNEL_PATH_REGEX.matches(clean)) return "$clean/videos/"
        if (clean.endsWith("/videos")) return "$clean/"
        return withQuery
    }

    private fun userChannelName(path: String): String? {
        val clean = path.trim().trimStart('/')
        if (!clean.startsWith("user/")) return null
        val tail = clean.removePrefix("user/")
        val name = tail.substringBefore('/').substringBefore('&').trim()
        return name.takeIf { it.isNotEmpty() }
    }

    fun absUrl(pathOrUrl: String): String =
        if (pathOrUrl.startsWith("http://") || pathOrUrl.startsWith("https://")) pathOrUrl
        else BASE_URL + (if (pathOrUrl.startsWith("/")) pathOrUrl else "/$pathOrUrl")

    fun pagedUrl(path: String, page: Int): String {
        val raw = normalizeListPath(path.trim())
        val user = userChannelName(raw)
        if (user != null) {
            return "$BASE_URL/user/$user&action=videos&page=${page.coerceAtLeast(1)}"
        }
        val clean = raw.substringBefore('?').trim('/')
        val query = raw.substringAfter('?', "")
        return when {
            clean in ACCOUNT_PAGED_PATHS -> {
                // The account pages paginate with a query string, e.g. /subscriptions/?page=2.
                if (page <= 1) "$BASE_URL/$clean/"
                else "$BASE_URL/$clean/?page=${page.coerceAtLeast(1)}"
            }

            clean == "hp" -> "$BASE_URL/hp/"
            clean.startsWith("trending-videos") ->
                "$BASE_URL/trending-videos/?page=${page.coerceAtLeast(1)}"

            clean.startsWith("pornstars") ->
                "$BASE_URL/pornstars/?page=${page.coerceAtLeast(1)}"

            clean.startsWith("random-videos") || clean.startsWith("categories") ||
                clean.startsWith("studios") ->
                "$BASE_URL/$clean/"

            clean.startsWith("search") -> {
                val q = if (query.isBlank()) "" else "?$query"
                "$BASE_URL/$clean/$q"
            }

            clean.endsWith("/videos") ->
                if (page <= 1) "$BASE_URL/$clean/"
                else "$BASE_URL/$clean/page/$page/"

            clean.contains("/videos/page/") -> {
                val base = clean.substringBefore("/videos/page/")
                "$BASE_URL/$base/videos/page/$page/"
            }

            clean.isEmpty() -> "$BASE_URL/hp/"
            else -> {
                val suffix = if (query.isBlank()) "" else "?$query"
                if (page <= 1) "$BASE_URL/$clean/$suffix"
                else "$BASE_URL/$clean/page/$page/$suffix"
            }
        }
    }

    fun codeFromPath(path: String): String? {
        val clean = path.substringBefore('?').substringBefore('#').trim('/')
        val segments = clean.split('/').filter { it.isNotBlank() }
        if (segments.size != 3 || segments[0] != "video") return null
        val slug = runCatching {
            URLDecoder.decode(segments[1].replace("+", "%2B"), "UTF-8")
        }.getOrDefault(segments[1])
        val token = runCatching {
            URLDecoder.decode(segments[2].replace("+", "%2B"), "UTF-8")
        }.getOrDefault(segments[2])
        if (slug.isBlank() || token.isBlank()) return null
        return "$slug/$token"
    }

    fun codeFromUrl(url: String): String? {
        val path = runCatching { java.net.URI(url).path }.getOrNull()
            ?: url.substringAfter("://", "").substringAfter('/', "/").let { "/$it" }
        return codeFromPath(path)
    }

    fun parseVideoReference(input: String): String? {
        val text = input.trim()
        if (!(text.startsWith("http://") || text.startsWith("https://"))) return null
        val host = runCatching { java.net.URI(text).host }.getOrNull().orEmpty().lowercase()
        if (host.isEmpty()) return null
        val allowed = HOSTNAME.any { host == it || host.endsWith(".$it") } ||
            host == "pornhoarder.org" || host.endsWith(".pornhoarder.org") ||
            host == "pornhoarder.tv" || host.endsWith(".pornhoarder.tv")
        if (!allowed) return null
        return codeFromUrl(text)
    }

    fun videoUrl(code: String): String = "$BASE_URL/video/${code.trim('/')}"

    fun gatewayPlayerUrl(token: String): String {
        val encoded = URLEncoder.encode(token, "UTF-8")
        return "$GATEWAY_PLAYER_URL?video=$encoded"
    }

    fun gatewayDownloadUrl(token: String): String {
        val encoded = URLEncoder.encode(token, "UTF-8")
        return "$GATEWAY_DOWNLOAD_URL?video=$encoded"
    }

    fun ajaxSearchUrl(): String = "$BASE_URL$AJAX_SEARCH_PATH"

    fun searchQueryFromPath(path: String): String? {
        if (!path.contains("/search")) return null
        val query = path.substringAfter('?', "")
        return query.split('&').firstOrNull { it.substringBefore('=') == "search" }
            ?.substringAfter('=', "")
            ?.let { runCatching { URLDecoder.decode(it, "UTF-8") }.getOrDefault(it) }
            ?.replace('+', ' ')
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
    }

    fun pathQueryParams(path: String): Map<String, String> {
        val query = path.substringAfter('?', "")
        if (query.isBlank()) return emptyMap()
        return query.split('&').mapNotNull { pair ->
            if (pair.isBlank()) return@mapNotNull null
            val key = pair.substringBefore('=')
            val value = runCatching {
                URLDecoder.decode(pair.substringAfter('=', ""), "UTF-8")
            }.getOrDefault(pair.substringAfter('=', ""))
            key to value
        }.toMap()
    }

    /** Filter values used by the listing header's "servers" checkboxes on the site. */
    val SERVER_IDS: Map<String, Int> = mapOf(
        "doodstream" to 21,
        "mixdrop" to 12,
        "streamtape" to 25,
        "voe" to 29,
        "netu" to 35,
        "filemoon" to 40,
        "streamwish" to 41,
        "vidguard" to 42,
        "vidhide" to 43,
        "vee" to 44,
        "lulustream" to 45,
        "bigwarp" to 47,
        "vidnest" to 48,
    )
}
