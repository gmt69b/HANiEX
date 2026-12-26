package com.yenaly.han1meviewer.SitesHub.XXXParodyHD.common

object XXXParodyHDConstants {

    val BASE_URL: String
        get() = com.yenaly.han1meviewer.Preferences.xxxParodyHdBaseUrl.trimEnd('/')

    val HOSTNAME: Array<String>
        get() = com.yenaly.han1meviewer.logic.network.SiteNetworkPrefs.knownHosts(
            com.yenaly.han1meviewer.SiteType.XXXPARODYHD,
            listOf("xxxparodyhd.net"),
        )

    data class Section(val key: String, val title: String, val path: String)

    val SECTIONS: List<Section> = listOf(
        Section("latest", "Latest", "/"),
        Section("movies", "Movies", "/movies/"),
        Section("gay", "Gay", "/category/gay-porn-movies/"),
        Section("jav-censored", "JAV Censored", "/category/jav-censored/"),
        Section("jav-uncensored", "JAV Uncensored", "/category/jav-uncensored/"),
        Section("most-viewed", "Most Viewed", "/most-viewed/"),
        Section("most-rating", "Most Rating", "/most-rating/"),
        Section("long", "Long Parodies", "/long-parodies/"),
    )

    val POPULAR: List<Section> = listOf(
        Section("movies", "Movies", "/movies/"),
        Section("gay", "Gay", "/category/gay-porn-movies/"),
        Section("jav-censored", "JAV Censored", "/category/jav-censored/"),
        Section("jav-uncensored", "JAV Uncensored", "/category/jav-uncensored/"),
        Section("most-viewed", "Most Viewed", "/most-viewed/"),
        Section("most-rating", "Most Rating", "/most-rating/"),
        Section("long", "Long Parodies", "/long-parodies/"),
        Section("studios", "Studios", "/parody-studios/"),
        Section("genres", "Genres", "/parody-genres/"),
        Section("directors", "Directors", "/parody-directors/"),
        Section("years", "Years", "/parody-years/"),
        Section("a-z", "A-Z", "/parody-a-z/"),
    )

    private val RESERVED_SEGMENTS = setOf(
        "movies", "category", "director", "genre", "release-year", "pornstar", "studio",
        "most-viewed", "most-rating", "long-parodies", "random-parody", "parody-studios",
        "parody-genres", "parody-years", "parody-directors", "parody-pornstars", "parody-a-z",
        "video-embed", "page", "search", "feed", "comments", "wp-content", "wp-admin",
        "wp-includes", "wp-json", "wp-login.php", "xmlrpc.php", "sitemap.xml",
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
