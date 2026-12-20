package com.yenaly.han1meviewer.SitesHub.PornHub.common

object PornHubConstants {

    val BASE_URL: String
        get() = com.yenaly.han1meviewer.Preferences.pornHubBaseUrl.trimEnd('/')

    val HOSTNAME: Array<String>
        get() = com.yenaly.han1meviewer.logic.network.SiteNetworkPrefs.knownHosts(
            com.yenaly.han1meviewer.SiteType.PORNHUB,
            listOf("pornhub.com", "www.pornhub.com"),
        )

    /** Cookie that skips the age gate. */
    const val AGE_COOKIE = "accessAgeDisclaimerPH"

    /**
     * Cookies Pornhub's own site sets once the age notice / cookie banner is dismissed. Without
     * `platform=pc` the site may answer with the mobile layout, which the parser does not read.
     *
     * The values match what a real browser holds after accepting the notice (`accessAgeDisclaimerPH=2`,
     * `cookieConsent=3`); the old value `1` is no longer accepted everywhere and made the site show
     * the age gate (a page without any videos) instead of the listing.
     */
    val GATE_COOKIES: List<Pair<String, String>> = listOf(
        AGE_COOKIE to "2",
        "accessAgeDisclaimerUK" to "1",
        "accessPH" to "1",
        "hasVisited" to "1",
        "cookiesBannerSeen" to "1",
        "cookieConsent" to "3",
        "platform" to "pc",
    )

    /** Names of [GATE_COOKIES]; a saved session must never bring back stale values for these. */
    val GATE_COOKIE_NAMES: Set<String> = GATE_COOKIES.mapTo(HashSet()) { it.first }

    /** Hottest-region cookie; it follows the app setting and is never restored from a saved copy. */
    const val COUNTRY_COOKIE = "overwriteCCVal"

    /** Cookies that are never saved or replayed: gate values and the region follow the app. */
    val NEVER_PERSIST_NAMES: Set<String> = GATE_COOKIE_NAMES + COUNTRY_COOKIE

    /** Cookie set by Pornhub once an account is signed in. */
    const val LOGIN_COOKIE = "il"

    /** Headers a normal browser sends when it opens a page; sent for HTML requests only. */
    val DOCUMENT_HEADERS: Map<String, String> = mapOf(
        "Accept" to "text/html,application/xhtml+xml,application/xml;q=0.9,image/avif,image/webp,*/*;q=0.8",
        "Accept-Language" to "en-US,en;q=0.9",
        "Upgrade-Insecure-Requests" to "1",
        "Sec-Fetch-Dest" to "document",
        "Sec-Fetch-Mode" to "navigate",
        "Sec-Fetch-Site" to "none",
        "Sec-Fetch-User" to "?1",
    )

    fun loginUrl(): String = "$BASE_URL/login"

    /** Domains whose media (CDN) requests need the site Referer. */
    val MEDIA_HOSTS: List<String> = listOf("phncdn.com", "pornhub.com")

    data class Section(val key: String, val title: String, val path: String)

    val SECTIONS: List<Section> = listOf(
        Section("hottest", "Hottest", "/video?o=ht"),
        Section("newest", "Newest", "/video?o=cm"),
        Section("most-viewed", "Most Viewed", "/video?o=mv"),
        Section("top-rated", "Top Rated", "/video?o=tr"),
        Section("longest", "Longest", "/video?o=lg"),
    )

    /** Search ordering. [param] is the value of Pornhub's `o` query parameter. */
    data class SearchOrder(val key: String, val title: String, val param: String)

    val SEARCH_ORDERS: List<SearchOrder> = listOf(
        SearchOrder("relevant", "Relevant", ""),
        SearchOrder("newest", "Newest", "mr"),
        SearchOrder("most-viewed", "Most Viewed", "mv"),
        SearchOrder("top-rated", "Top Rated", "tr"),
        SearchOrder("longest", "Longest", "lg"),
    )

    data class SortOption(val key: String, val title: String, val param: String)

    private val PROFILE_PATH = Regex("""^/(pornstar|model|channels|users)/([A-Za-z0-9._-]+)""")

    fun sanitizeProfilePath(raw: String): String {
        if (raw.isBlank()) return ""
        val path = runCatching { java.net.URI(raw.trim()).path }.getOrNull() ?: raw.trim()
        val m = PROFILE_PATH.find(path) ?: return ""
        return "/${m.groupValues[1]}/${m.groupValues[2]}"
    }

    fun isProfilePath(path: String): Boolean = PROFILE_PATH.containsMatchIn(path.substringBefore('?'))

    /** Orderings of the `/pornstars` index (`o` parameter). */
    val PERFORMER_INDEX_SORTS: List<SortOption> = listOf(
        SortOption("popular", "Most Popular", ""),
        SortOption("most-viewed", "Most Viewed", "mv"),
        SortOption("trending", "Top Trending", "t"),
        SortOption("subscribed", "Most Subscribed", "ms"),
        SortOption("alphabetical", "Alphabetical", "a"),
        SortOption("videos", "No. Of Videos", "nv"),
    )

    fun performersUrl(orderParam: String): String =
        absUrl("/pornstars" + if (orderParam.isBlank()) "" else "?o=$orderParam")

    /** Profile root (`/model/name`) without any tab suffix. */
    fun profileRoot(path: String): String = sanitizeProfilePath(path).ifEmpty { path.substringBefore('?') }

    /** Only performers (not channels / members) have a GIF tab. */
    fun hasGifTab(path: String): Boolean =
        profileRoot(path).let { it.startsWith("/model/") || it.startsWith("/pornstar/") }

    fun gifsUrl(path: String): String = absUrl(profileRoot(path) + "/gifs")

    private val BROWSE_SORTS = listOf(
        SortOption("hottest", "Hottest", "ht"),
        SortOption("newest", "Newest", "cm"),
        SortOption("most-viewed", "Most Viewed", "mv"),
        SortOption("top-rated", "Top Rated", "tr"),
        SortOption("longest", "Longest", "lg"),
    )
    private val PERFORMER_SORTS = listOf(
        SortOption("newest", "Newest", "mr"),
        SortOption("most-viewed", "Most Viewed", "mv"),
        SortOption("top-rated", "Top Rated", "tr"),
        SortOption("longest", "Longest", "lg"),
    )
    private val CHANNEL_SORTS = listOf(
        SortOption("newest", "Newest", ""),
        SortOption("most-viewed", "Most Viewed", "vi"),
        SortOption("top-rated", "Top Rated", "ra"),
        SortOption("longest", "Longest", "lg"),
    )

    fun sortOptionsFor(path: String): List<SortOption> = when {
        path.startsWith("/channels/") -> CHANNEL_SORTS
        isProfilePath(path) -> PERFORMER_SORTS
        else -> BROWSE_SORTS
    }

    /** Listing URL for [path] with the sort [param] applied. Profiles list under `/videos`. */
    fun listUrl(path: String, param: String): String {
        val base = path.substringBefore('?')
        val kept = path.substringAfter('?', "").split('&')
            .filter { it.isNotEmpty() && !it.startsWith("o=") && !it.startsWith("page=") }
        val params = if (param.isBlank()) kept else kept + "o=$param"
        val full = if (isProfilePath(base)) "$base/videos" else base
        return absUrl(full + if (params.isEmpty()) "" else "?" + params.joinToString("&"))
    }

    /** Regions offered for the Hottest feed (`overwriteCCVal`). Blank = automatic. */
    val COUNTRIES: List<Pair<String, String>> = listOf(
        "" to "Auto", "world" to "Worldwide", "us" to "United States", "gb" to "United Kingdom",
        "de" to "Germany", "fr" to "France", "jp" to "Japan", "br" to "Brazil", "ca" to "Canada",
        "au" to "Australia", "es" to "Spain", "it" to "Italy", "nl" to "Netherlands",
        "pl" to "Poland", "mx" to "Mexico", "ru" to "Russia", "eg" to "Egypt",
    )

    private val VIEWKEY = Regex("""^[A-Za-z0-9]{6,32}$""")
    private val EMBED_PATH = Regex("""^/embed/([A-Za-z0-9]{6,32})/?$""")

    fun isViewKey(value: String): Boolean = VIEWKEY.matches(value)

    fun absUrl(pathOrUrl: String): String =
        if (pathOrUrl.startsWith("http://") || pathOrUrl.startsWith("https://")) pathOrUrl
        else BASE_URL + (if (pathOrUrl.startsWith("/")) pathOrUrl else "/$pathOrUrl")

    fun searchUrl(query: String, orderParam: String = ""): String {
        val q = java.net.URLEncoder.encode(query.trim(), "UTF-8")
        val order = if (orderParam.isBlank()) "" else "&o=$orderParam"
        return "$BASE_URL/video/search?search=$q$order"
    }

    /** Same URL with `page=<page>` set (replaces an existing page parameter). */
    fun withPage(url: String, page: Int): String {
        val base = url.substringBefore('#')
        val path = base.substringBefore('?')
        val params = base.substringAfter('?', "")
            .split('&')
            .filter { it.isNotEmpty() && !it.startsWith("page=") }
        return path + "?" + (params + "page=$page").joinToString("&")
    }

    fun pageOf(url: String): Int =
        Regex("""[?&]page=(\d+)""").find(url)?.groupValues?.get(1)?.toIntOrNull() ?: 1

    fun videoUrl(code: String): String = "$BASE_URL/view_video.php?viewkey=$code"

    fun codeFromPath(path: String, viewKey: String?): String? {
        viewKey?.trim()?.takeIf { isViewKey(it) && path.startsWith("/view_video") }?.let { return it }
        return EMBED_PATH.find(path.substringBefore('?'))?.groupValues?.get(1)
    }

    fun codeFromUrl(url: String): String? {
        val uri = runCatching { java.net.URI(url) }.getOrNull() ?: return null
        val viewKey = uri.rawQuery.orEmpty().split('&')
            .firstOrNull { it.startsWith("viewkey=") }?.substringAfter('=')
        return codeFromPath(uri.path.orEmpty(), viewKey)
    }

    fun parseVideoReference(input: String): String? {
        val text = input.trim()
        if (!(text.startsWith("http://") || text.startsWith("https://"))) return null
        val host = runCatching { java.net.URI(text).host }.getOrNull().orEmpty().lowercase()
        if (HOSTNAME.none { host == it || host.endsWith(".$it") }) return null
        return codeFromUrl(text)
    }

    /** Pornhub shows "m:ss" / "h:mm:ss" durations, convert a seconds value. */
    fun formatDuration(seconds: Long): String {
        if (seconds <= 0) return ""
        val h = seconds / 3600
        val m = (seconds % 3600) / 60
        val s = seconds % 60
        return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%d:%02d".format(m, s)
    }
}
