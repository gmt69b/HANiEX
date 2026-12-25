package com.yenaly.han1meviewer.SitesHub.PimpBunny.common

object PimpBunnyConstants {

    val BASE_URL: String
        get() = com.yenaly.han1meviewer.Preferences.pimpBunnyBaseUrl.trimEnd('/')

    val HOSTNAME: Array<String>
        get() = com.yenaly.han1meviewer.logic.network.SiteNetworkPrefs.knownHosts(
            com.yenaly.han1meviewer.SiteType.PIMPBUNNY,
            listOf("pimpbunny.com"),
        )

    data class Section(val key: String, val title: String, val path: String)

    val SECTIONS: List<Section> = listOf(
        Section("latest", "Latest", "/videos/"),
        Section("most-viewed", "Most Viewed", "/videos/?sort_by=video_viewed"),
        Section("top-rated", "Best Rated", "/videos/?sort_by=rating"),
    )

    val ORDERS: List<Section> = listOf(
        Section("latest", "Most Recent", "?sort_by=post_date"),
        Section("viewed", "Most Viewed", "?sort_by=video_viewed"),
        Section("rating", "Best Rated", "?sort_by=rating"),
    )

    enum class EntityKind(val listPath: String) {
        MODELS("/onlyfans-creators/"),
        CATEGORIES("/categories/");

        companion object {
            fun fromKey(key: String?): EntityKind =
                entries.firstOrNull { it.name == key } ?: MODELS
        }
    }

    /** The video index, one model or one category: the pages that offer sorting. */
    private val SORTABLE = Regex("""^/(videos|(onlyfans-creators|models|categories)/[^/]+)/$""")

    fun isSortable(path: String): Boolean = SORTABLE.matches(path)

    private val VIDEO_PATH = Regex("""^/videos/([^/?#]+)/?$""")

    fun absUrl(pathOrUrl: String): String =
        if (pathOrUrl.startsWith("http://") || pathOrUrl.startsWith("https://")) pathOrUrl
        else BASE_URL + (if (pathOrUrl.startsWith("/")) pathOrUrl else "/$pathOrUrl")

    fun withQuery(path: String, query: String): String {
        if (query.isEmpty()) return path
        val q = query.removePrefix("?")
        return if (path.contains('?')) "$path&$q" else "$path?$q"
    }

    fun searchUrl(query: String): String {
        val encoded = java.net.URLEncoder.encode(query.trim(), "UTF-8").replace("+", "%20")
        return "$BASE_URL/search/$encoded/"
    }

    /** The video code is the page slug. Numeric segments are list pages, not videos. */
    fun codeFromPath(path: String): String? {
        val clean = path.substringBefore('?').substringBefore('#')
        val slug = VIDEO_PATH.find(clean)?.groupValues?.get(1) ?: return null
        return slug.takeUnless { s -> s.all { it.isDigit() } }
    }

    fun codeFromUrl(url: String): String? {
        val path = runCatching { java.net.URI(url).path }.getOrNull() ?: url
        return codeFromPath(path)
    }

    fun videoUrl(code: String): String = "$BASE_URL/videos/$code/"

    fun parseVideoReference(input: String): String? {
        val text = input.trim()
        if (!(text.startsWith("http://") || text.startsWith("https://"))) return null
        val host = runCatching { java.net.URI(text).host }.getOrNull().orEmpty().lowercase()
        if (HOSTNAME.none { host == it || host.endsWith(".$it") }) return null
        return codeFromUrl(text)
    }
}
