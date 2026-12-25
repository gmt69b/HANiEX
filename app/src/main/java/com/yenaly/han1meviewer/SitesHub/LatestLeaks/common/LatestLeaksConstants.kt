package com.yenaly.han1meviewer.SitesHub.LatestLeaks.common

object LatestLeaksConstants {

    val BASE_URL: String
        get() = com.yenaly.han1meviewer.Preferences.latestLeaksBaseUrl.trimEnd('/')

    val HOSTNAME: Array<String>
        get() = com.yenaly.han1meviewer.logic.network.SiteNetworkPrefs.knownHosts(
            com.yenaly.han1meviewer.SiteType.LATESTLEAKS,
            listOf("latestleaks.co"),
        )

    data class Section(val key: String, val title: String, val path: String)

    val SECTIONS: List<Section> = listOf(
        Section("latest", "Latest", "/"),
        Section("movies", "Movies", "/category/movies/"),
        Section("hd-clips", "HD Clips", "/category/hd-clips/"),
        Section("onlyfans", "OnlyFans", "/tag/onlyfans/"),
        Section("4k", "4K", "/tag/4k/"),
        Section("amateur", "Amateur", "/tag/amateur/"),
    )

    val POPULAR: List<Section> = listOf(
        Section("movies", "Movies", "/category/movies/"),
        Section("hd-clips", "HD Clips", "/category/hd-clips/"),
        Section("onlyfans", "OnlyFans", "/tag/onlyfans/"),
        Section("4k", "4K", "/tag/4k/"),
        Section("amateur", "Amateur", "/tag/amateur/"),
        Section("anal", "Anal", "/tag/anal/"),
        Section("bbc", "BBC", "/tag/bbc/"),
        Section("big-tits", "Big Tits", "/tag/big-tits/"),
    )

    private val RESERVED_SEGMENTS = setOf(
        "category", "tag", "page", "author", "search", "feed", "comments", "wp-content",
        "wp-admin", "wp-includes", "wp-json", "wp-login.php", "xmlrpc.php", "sitemap.xml",
        "sitemap_index.xml", "robots.txt", "tags", "categories", "contact", "about",
        "dmca", "privacy-policy", "terms", "login", "register", "account", "uncategorized",
    )

    fun absUrl(pathOrUrl: String): String =
        if (pathOrUrl.startsWith("http://") || pathOrUrl.startsWith("https://")) pathOrUrl
        else BASE_URL + (if (pathOrUrl.startsWith("/")) pathOrUrl else "/$pathOrUrl")

    fun pagedUrl(path: String, page: Int): String {
        val base = path.substringBefore('?').trim('/').trim()
        val query = path.substringAfter('?', "").let { if (it.isBlank()) "" else "?$it" }
        val root = if (base.isEmpty()) "$BASE_URL/" else "$BASE_URL/$base/"
        val paged = if (page <= 1) root else "${root}page/$page/"
        return paged + query
    }

    fun searchUrl(query: String, page: Int): String {
        val q = java.net.URLEncoder.encode(query.trim(), "UTF-8")
        return if (page <= 1) "$BASE_URL/?s=$q" else "$BASE_URL/page/$page/?s=$q"
    }

    fun codeFromPath(path: String): String? {
        val segments = path.substringBefore('?').substringBefore('#')
            .split('/')
            .filter { it.isNotBlank() }
        if (segments.size != 1) return null
        val slug = segments[0]
        if (slug.lowercase() in RESERVED_SEGMENTS || '.' in slug) return null
        return slug
    }

    fun codeFromUrl(url: String): String? {
        val path = runCatching { java.net.URI(url).path }.getOrNull() ?: return null
        return codeFromPath(path)
    }

    fun parseVideoReference(input: String): String? {
        val text = input.trim()
        if (!(text.startsWith("http://") || text.startsWith("https://"))) return null
        val host = runCatching { java.net.URI(text).host }.getOrNull().orEmpty().lowercase()
        if (HOSTNAME.none { host == it || host.endsWith(".$it") }) return null
        return codeFromUrl(text)
    }

    fun videoUrl(code: String): String = "$BASE_URL/$code/"
}
