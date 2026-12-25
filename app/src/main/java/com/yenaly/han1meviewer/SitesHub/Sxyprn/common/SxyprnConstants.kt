package com.yenaly.han1meviewer.SitesHub.Sxyprn.common

object SxyprnConstants {

    val BASE_URL: String
        get() = com.yenaly.han1meviewer.Preferences.sxyprnBaseUrl.trimEnd('/')

    val HOSTNAME: Array<String>
        get() = com.yenaly.han1meviewer.logic.network.SiteNetworkPrefs.knownHosts(
            com.yenaly.han1meviewer.SiteType.SXYPRN,
            listOf("sxyprn.com"),
        )

    data class Section(val key: String, val title: String, val path: String)

    val SECTIONS: List<Section> = listOf(
        Section("new", "New Videos", "/new.html?sm=latest&page=0"),
        Section("trending", "Trending", "/new.html?sm=trending&page=0"),
        Section("viewed", "Most Viewed", "/new.html?sm=views&page=0"),
        Section("orgasmic", "Orgasmic", "/new.html?sm=orgasmic&page=0"),
    )

    val POPULAR: List<Section> = listOf(
        Section("top", "Top Rated", "/popular/top-pop.html"),
        Section("day", "Popular - Day", "/popular/top-viewed.html?p=day"),
        Section("week", "Popular - Week", "/popular/top-viewed.html"),
        Section("month", "Popular - Month", "/popular/top-viewed.html?p=month"),
        Section("all", "Popular - All Time", "/popular/top-viewed.html?p=all"),
    )

    private const val PAGE_STEP = 30
    private val QUERY_PAGE = Regex("""([?&]page=)(\d+)""")
    private val PATH_PAGE = Regex("""\.html(?:/(\d+))?""")
    private val VIDEO_PATH = Regex("""^/post/([A-Za-z0-9]+)\.html$""")

    fun absUrl(pathOrUrl: String): String =
        if (pathOrUrl.startsWith("http://") || pathOrUrl.startsWith("https://")) pathOrUrl
        else BASE_URL + (if (pathOrUrl.startsWith("/")) pathOrUrl else "/$pathOrUrl")

    private val KEY_PUNCTUATION = Regex("""[`~!@#$%^&*()_|+\-=?;:'",.<>{}\[\]\\/]""")
    private val KEY_SPACES = Regex("""\s+""")

    /** The site pages by item offset: `page=30`, or `.html/30` on the popular lists. */
    fun nextPageUrl(url: String): String {
        QUERY_PAGE.find(url)?.let { m ->
            val next = m.groupValues[2].toInt() + PAGE_STEP
            return url.replaceRange(m.range, m.groupValues[1] + next)
        }
        // Tag and performer pages have no page number yet, and take it as a query.
        if ("/popular/" !in url) return url + (if ('?' in url) "&" else "?") + "page=$PAGE_STEP"
        val m = PATH_PAGE.findAll(url).last()
        val next = (m.groupValues[1].toIntOrNull() ?: 0) + PAGE_STEP
        return url.replaceRange(m.range, ".html/$next")
    }

    /** Search is a page named after the words, joined by dashes (`search` in main2.js). */
    fun searchUrl(query: String): String {
        val key = query.replace(KEY_PUNCTUATION, " ").trim().replace(KEY_SPACES, "-")
        return "$BASE_URL/${java.net.URLEncoder.encode(key, "UTF-8")}.html?page=0"
    }

    fun codeFromPath(path: String): String? =
        VIDEO_PATH.find(path.substringBefore('?').substringBefore('#'))?.groupValues?.get(1)

    fun codeFromUrl(url: String): String? =
        codeFromPath(runCatching { java.net.URI(url).path }.getOrNull() ?: url)

    fun videoUrl(code: String): String = "$BASE_URL/post/$code.html"

    fun parseVideoReference(input: String): String? {
        val text = input.trim()
        if (!(text.startsWith("http://") || text.startsWith("https://"))) return null
        val host = runCatching { java.net.URI(text).host }.getOrNull().orEmpty().lowercase()
        if (HOSTNAME.none { host == it || host.endsWith(".$it") }) return null
        return codeFromUrl(text)
    }
}
