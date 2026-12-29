package com.yenaly.han1meviewer.SitesHub.PornHoarder.common

import java.net.URLDecoder
import java.net.URLEncoder

object PornHoarderConstants {

    const val DEFAULT_BASE_URL = "https://ww8.pornhoarder.org"

    /** Official host suffixes that use the newer `/welcome/` + `/pornvideo/` site layout. */
    private val MODERN_HOSTS = listOf("pornhoarder.st", "pornhoarder.gd", "pornhoarder.tv")

    /** Core PornHoarder domains, used even when preferences are not readable (unit tests). */
    private val CORE_HOSTS = listOf(
        "pornhoarder.org",
        "pornhoarder.st",
        "pornhoarder.gd",
        "pornhoarder.tv",
    )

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
                CORE_HOSTS,
            )
        }.getOrNull() ?: CORE_HOSTS.toTypedArray()

    const val GATEWAY_PLAYER_URL = "https://pornhoarder.net/player.php"
    const val GATEWAY_DOWNLOAD_URL = "https://pornhoarder.net/download.php"
    const val AJAX_SEARCH_PATH = "/ajax_search.php"
    /** hCaptcha site key used by the site's own `/login/` form. */
    const val HCAPTCHA_SITE_KEY = "a59db3a6-730e-4ae4-a6da-f70644ae297a"

    data class Section(val key: String, val title: String, val path: String)

    fun hostOf(url: String): String =
        url.trim()
            .substringAfter("://", url)
            .substringBefore('/')
            .substringBefore(':')
            .substringAfter('@')
            .trim()
            .lowercase()
            .removePrefix("www.")

    fun isPornHoarderHost(host: String): Boolean {
        val h = host.trim().lowercase().removePrefix("www.").trimEnd('.')
        if (h.isBlank()) return false
        return CORE_HOSTS.any { h == it || h.endsWith(".$it") } ||
            HOSTNAME.any { h == it || h.endsWith(".$it") }
    }

    /**
     * The newer `.st`/`.gd`/`.tv` mirrors use `/welcome/`, `/pornvideo/` and hyphenated
     * `/porn-star/`, `/porn-tag/`, `/porn-studio/` paths. The legacy `ww8.pornhoarder.org`
     * mirror still uses `/hp/`, `/video/` and `/pornstar/`, `/tag/`, `/studio/`.
     */
    fun isModernHost(baseUrl: String = BASE_URL): Boolean {
        val host = hostOf(baseUrl)
        return MODERN_HOSTS.any { host == it || host.endsWith(".$it") }
    }

    /** The site's "Latest Videos" list; unlike the welcome page it paginates through ajax. */
    const val LATEST_PATH = "/search/?search=&sort=0"

    fun sectionsFor(baseUrl: String = BASE_URL): List<Section> {
        return listOf(
            Section("latest", "Latest", LATEST_PATH),
            Section("trending", "Trending", "/trending-videos/"),
            Section("popular", "Popular", "/search/?search=&sort=2"),
            Section("random", "Random", "/random-videos/"),
        )
    }

    val SECTIONS: List<Section>
        get() = sectionsFor(BASE_URL)

    val BROWSE_PAGES: List<Section> = listOf(
        Section("trending", "Trending", "/trending-videos/"),
        Section("popular", "Popular", "/search/?search=&sort=2"),
        Section("random", "Random", "/random-videos/"),
    )

    val INDEX_PAGES: List<Section>
        get() = listOf(
            Section("categories", "Categories", "/categories/"),
            Section(
                "pornstars",
                "Pornstars",
                if (isModernHost()) "/porn-stars/" else "/pornstars/",
            ),
            Section(
                "studios",
                "Studios",
                if (isModernHost()) "/porn-studios/" else "/studios/",
            ),
        )

    val POPULAR: List<Section>
        get() = BROWSE_PAGES + INDEX_PAGES

    private val CHANNEL_PATH_REGEX = Regex(
        """^/(?:(?:tag|pornstar|studio|porn-tag|porn-star|porn-studio|user)/[^/&]+)$"""
    )
    private val CHANNEL_VIDEOS_REGEX = Regex(
        """^/(?:(?:tag|pornstar|studio|porn-tag|porn-star|porn-studio)/[^/]+/videos(?:/.*)?|user/[^/&]+&action=videos(?:&page=\d+)?)$"""
    )
    private val TERMS_PATHS = setOf(
        "/categories/",
        "/pornstars/",
        "/porn-stars/",
        "/studios/",
        "/porn-studios/",
    )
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

    /** Root profile path of a channel, stripping any tab suffix such as `/videos/`. */
    fun channelProfilePath(path: String): String {
        val clean = path.trim().substringBefore('?').substringBefore('#')
        val segments = clean.trim('/').split('/').filter { it.isNotBlank() }
        if (segments.size < 2) return "/${clean.trim('/')}/"
        return "/${segments[0]}/${segments[1]}/"
    }

    private fun userChannelName(path: String): String? {
        val clean = path.trim().trimStart('/')
        if (!clean.startsWith("user/")) return null
        val tail = clean.removePrefix("user/")
        val name = tail.substringBefore('/').substringBefore('&').trim()
        return name.takeIf { it.isNotEmpty() }
    }

    private fun canonicalListPath(clean: String, modern: Boolean): String {
        if (clean.isBlank()) return ""
        val segments = clean.split('/')
        val first = segments.first()
        val mapped = when (first) {
            "hp", "welcome" -> if (modern) "welcome" else "hp"
            "pornstars", "porn-stars" -> if (modern) "porn-stars" else "pornstars"
            "studios", "porn-studios" -> if (modern) "porn-studios" else "studios"
            "pornstar", "porn-star" -> if (modern) "porn-star" else "pornstar"
            "tag", "porn-tag" -> if (modern) "porn-tag" else "tag"
            "studio", "porn-studio" -> if (modern) "porn-studio" else "studio"
            else -> first
        }
        return (listOf(mapped) + segments.drop(1)).joinToString("/")
    }

    fun absUrl(pathOrUrl: String): String =
        if (pathOrUrl.startsWith("http://") || pathOrUrl.startsWith("https://")) pathOrUrl
        else BASE_URL + (if (pathOrUrl.startsWith("/")) pathOrUrl else "/$pathOrUrl")

    fun pagedUrl(path: String, page: Int, baseUrl: String = BASE_URL): String {
        val base = baseUrl.trimEnd('/')
        val raw = normalizeListPath(path.trim())
        val user = userChannelName(raw)
        val pageNum = page.coerceAtLeast(1)
        if (user != null) {
            return "$base/user/$user&action=videos&page=$pageNum"
        }
        val query = raw.substringAfter('?', "")
        val cleanRaw = raw.substringBefore('?').trim('/')
        val clean = canonicalListPath(cleanRaw, isModernHost(base))
        return when {
            clean in ACCOUNT_PAGED_PATHS -> {
                // The account pages paginate with a query string, e.g. /subscriptions/?page=2.
                if (pageNum <= 1) "$base/$clean/"
                else "$base/$clean/?page=$pageNum"
            }

            clean == "hp" || clean == "welcome" ->
                if (pageNum <= 1) "$base/$clean/"
                else "$base/$clean/?page=$pageNum"

            clean.startsWith("trending-videos") ->
                "$base/trending-videos/?page=$pageNum"

            clean.startsWith("pornstars") || clean.startsWith("porn-stars") ->
                "$base/$clean/?page=$pageNum"

            clean.startsWith("random-videos") || clean.startsWith("categories") ||
                clean.startsWith("studios") || clean.startsWith("porn-studios") ->
                "$base/$clean/"

            clean.startsWith("search") -> {
                val q = if (query.isBlank()) "" else "?$query"
                "$base/$clean/$q"
            }

            clean.endsWith("/videos") ->
                if (pageNum <= 1) "$base/$clean/"
                else "$base/$clean/page/$pageNum/"

            clean.contains("/videos/page/") -> {
                val channel = clean.substringBefore("/videos/page/")
                "$base/$channel/videos/page/$pageNum/"
            }

            clean.isEmpty() ->
                "$base/${if (isModernHost(base)) "welcome" else "hp"}/"

            else -> {
                val suffix = if (query.isBlank()) "" else "?$query"
                if (pageNum <= 1) "$base/$clean/$suffix"
                else "$base/$clean/page/$pageNum/$suffix"
            }
        }
    }

    fun codeFromPath(path: String): String? {
        val clean = path.substringBefore('?').substringBefore('#').trim('/')
        val segments = clean.split('/').filter { it.isNotBlank() }
        if (segments.size != 3) return null
        if (segments[0] != "video" && segments[0] != "pornvideo") return null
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
        if (!isPornHoarderHost(host)) return null
        return codeFromUrl(text)
    }

    fun videoUrl(code: String, baseUrl: String = BASE_URL): String {
        val base = baseUrl.trimEnd('/')
        val segment = if (isModernHost(base)) "pornvideo" else "video"
        return "$base/$segment/${code.trim('/')}"
    }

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
