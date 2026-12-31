package com.yenaly.han1meviewer.SitesHub.HornySimp.common

object HornySimpConstants {

    val BASE_URL: String
        get() = com.yenaly.han1meviewer.Preferences.hornySimpBaseUrl.trimEnd('/')

    val HOSTNAME: Array<String>
        get() = com.yenaly.han1meviewer.logic.network.SiteNetworkPrefs.knownHosts(
            com.yenaly.han1meviewer.SiteType.HORNYSIMP,
            listOf("hornysimp.com"),
        )

    data class Section(val key: String, val title: String, val path: String)

    val SECTIONS: List<Section> = listOf(
        Section("home", "Home", "/"),
        Section("leaked-clips", "Latest Leaks", "/leaked-clips"),
        Section("hd-porns", "HD Porn", "/hd-porns"),
        Section("jav", "JAV", "/jav"),
        Section("trending", "Trending", "/trending"),
    )

    private val CONTENT_VIEWS_PATHS = setOf("hd-porns", "jav", "leaked-clips")

    val MODEL_LETTERS: List<String> = listOf("") + ('A'..'Z').map { it.toString() }

    private val RESERVED_SEGMENTS = setOf(
        "category", "tag", "tags", "model", "models", "page", "author", "search", "feed",
        "comments", "trending", "leaked-clips", "hd-porns", "jav", "wp-content", "wp-admin",
        "wp-includes", "wp-json", "wp-login.php", "xmlrpc.php", "sitemap.xml",
        "sitemap_index.xml", "robots.txt", "categories", "cdn-cgi",
    )

    private fun splitPath(path: String): Pair<String, String> {
        val idx = path.indexOf('?')
        val base = if (idx >= 0) path.substring(0, idx) else path
        val query = if (idx >= 0) path.substring(idx) else ""
        return base to query
    }

    fun isContentViewsPath(path: String): Boolean {
        val clean = splitPath(path).first.trim('/')
        return clean in CONTENT_VIEWS_PATHS
    }

    fun pagedUrl(path: String, page: Int, forceWpStyle: Boolean = false): String {
        val (base, query) = splitPath(path)
        val clean = base.trim('/').trim()
        val root = if (clean.isEmpty()) "$BASE_URL/" else "$BASE_URL/$clean/"
        if (page <= 1) return root + query
        if (!forceWpStyle && clean in CONTENT_VIEWS_PATHS) {
            return if (query.isEmpty()) "$root?_page=$page" else "$root$query&_page=$page"
        }
        return "${root}page/$page/" + query
    }

    fun searchUrl(query: String, page: Int): String {
        val q = java.net.URLEncoder.encode(query.trim(), "UTF-8")
        return if (page <= 1) "$BASE_URL/?s=$q" else "$BASE_URL/page/$page/?s=$q"
    }

    fun modelsUrl(page: Int, letter: String = "", query: String = ""): String {
        val params = mutableListOf<String>()
        if (query.isNotBlank()) {
            params += "m_q=" + java.net.URLEncoder.encode(query.trim(), "UTF-8")
        } else if (letter.isNotBlank()) {
            params += "letter=" + java.net.URLEncoder.encode(letter.trim().uppercase(), "UTF-8")
        }
        if (page > 1) params += "paged=$page"
        return "$BASE_URL/models/" + if (params.isEmpty()) "" else "?" + params.joinToString("&")
    }

    fun codeFromUrl(url: String): String? {
        val path = runCatching { java.net.URI(url).path }.getOrNull().orEmpty()
        val segments = path.split('/').filter { it.isNotBlank() }
        if (segments.size != 1) return null
        val slug = segments[0]
        if (slug.lowercase() in RESERVED_SEGMENTS || '.' in slug) return null
        return slug
    }

    fun modelSlugFromUrl(url: String): String? {
        val path = runCatching { java.net.URI(url).path }.getOrNull().orEmpty()
        val segments = path.split('/').filter { it.isNotBlank() }
        return if (segments.size == 2 && segments[0] == "model") segments[1] else null
    }

    fun parseVideoReference(input: String): String? {
        val text = input.trim()
        if (!(text.startsWith("http://") || text.startsWith("https://"))) return null
        val host = runCatching { java.net.URI(text).host }.getOrNull().orEmpty().lowercase()
        if (HOSTNAME.none { host == it || host.endsWith(".$it") }) return null
        return codeFromUrl(text)
    }

    fun suggestUrl(query: String): String {
        val q = java.net.URLEncoder.encode(query.trim(), "UTF-8")
        return "$BASE_URL/wp-json/mng/v1/suggest?q=$q"
    }

    const val SUGGEST_MIN_CHARS = 2

    fun videoUrl(code: String): String = "$BASE_URL/$code/"

    fun tagPath(slug: String): String = "/tag/$slug"

    fun tagSlugFromUrl(url: String): String? {
        val path = runCatching { java.net.URI(url).path }.getOrNull().orEmpty()
        val segments = path.split('/').filter { it.isNotBlank() }
        return if (segments.size == 2 && segments[0] == "tag") segments[1] else null
    }

    fun listPathFromUrl(url: String): String? {
        val path = runCatching { java.net.URI(url).path }.getOrNull().orEmpty()
        val segments = path.split('/').filter { it.isNotBlank() }
        if (segments.size != 2) return null
        return if (segments[0] in LISTABLE_ROOTS) "/${segments[0]}/${segments[1]}" else null
    }

    private val LISTABLE_ROOTS = setOf("model", "tag", "category")

    fun modelPath(slug: String): String = "/model/$slug"
}
