package com.yenaly.han1meviewer.SitesHub.PerverZija.common

object PerverZijaConstants {

    val BASE_URL: String
        get() = com.yenaly.han1meviewer.Preferences.perverZijaBaseUrl.trimEnd('/')

    val HOSTNAME: Array<String>
        get() = com.yenaly.han1meviewer.logic.network.SiteNetworkPrefs.knownHosts(
            com.yenaly.han1meviewer.SiteType.PERVERZIJA,
            listOf("tube.perverzija.com", "perverzija.com"),
        )

    const val PLAYER_DOMAIN = "xtremestream.xyz"

    val QUALITIES = listOf("2160p", "1080p", "720p", "480p", "360p")
    const val DEFAULT_QUALITY = "1080p"

    data class Section(val key: String, val title: String, val path: String)

    val SECTIONS: List<Section> = listOf(
        Section("latest", "Latest", ""),
        Section("trending", "Trending", "/trending"),
        Section("top-studios", "Top Studios", "/trending/top-studios"),
        Section("featured", "Featured", "/featured-scenes"),
        Section("scenes", "Scenes", "/studio"),
        Section("4k", "4K Quality", "/tag/4k-quality"),
        Section("vr", "VR", "/vr"),
        Section("full-movie", "Full Movies", "/full-movie"),
        Section("erotic", "Erotic Movies", "/full-movie/erotic-movies"),
        Section("subtitled", "Subtitled", "/tag/subtitles"),
    )

    /** Home page carousels: path to the id of the JSON block that carries their videos. */
    val RAILS: Map<String, String> = mapOf(
        "/trending" to "f-pt-tr-data",
        "/trending/top-studios" to "f-pt-fs-data",
    )

    val SORTS: List<Section> = listOf(
        Section("date", "Date", ""),
        Section("title", "Title", "?orderby=title"),
        Section("view", "Views", "?orderby=view"),
        Section("like", "Likes", "?orderby=like"),
        Section("comment", "Comments", "?orderby=comment"),
    )

    enum class EntityKind(val key: String, val path: String) {
        STUDIOS("studios", "/studios"),
        STARS("stars", "/stars"),
        TAGS("tags", "/tags");

        companion object {
            fun fromKey(key: String): EntityKind = entries.firstOrNull { it.key == key } ?: STUDIOS
        }
    }

    private fun splitQuery(path: String): Pair<String, String> {
        val i = path.indexOf('?')
        return if (i < 0) path to "" else path.substring(0, i) to path.substring(i)
    }

    fun pagedUrl(path: String, page: Int): String {
        val (rawPath, query) = splitQuery(path.trim())
        val clean = rawPath.trim('/')
        val prefix = if (clean.isEmpty()) "$BASE_URL/" else "$BASE_URL/$clean/"
        return if (page <= 1) prefix + query else "${prefix}page/$page/$query"
    }

    fun searchUrl(query: String, page: Int): String {
        val q = java.net.URLEncoder.encode(query.trim(), "UTF-8")
        return if (page <= 1) "$BASE_URL/?s=$q" else "$BASE_URL/page/$page/?s=$q"
    }

    private val RESERVED = setOf(
        "studio", "studios", "stars", "star", "tag", "tags", "vr", "full-movie", "featured-scenes",
        "featured", "page", "category", "author", "advanced-search", "search", "feed", "comments",
        "wp-content", "wp-includes", "wp-admin", "wp-json", "wp-login.php", "about", "trending", "contact",
        "dmca", "2257", "privacy", "terms", "login", "register", "my-account", "favorites",
    )

    fun codeFromUrl(url: String): String? {
        val path = runCatching { java.net.URI(url).path }.getOrNull() ?: url.substringBefore('?')
        val segs = path.split('/').filter { it.isNotBlank() }
        if (segs.size != 1) return null
        val slug = segs[0]
        if (slug.lowercase() in RESERVED) return null
        if (slug.all(Char::isDigit)) return null
        if (!SLUG_REGEX.matches(slug)) return null
        return slug
    }

    private val SLUG_REGEX = Regex("""[A-Za-z0-9][A-Za-z0-9._~%\-]*""")

    fun parseVideoReference(input: String): String? {
        val text = input.trim()
        if (text.startsWith("id:", ignoreCase = true)) {
            val slug = text.substring(3).trim().trim('/')
            return slug.takeIf { it.isNotEmpty() && SLUG_REGEX.matches(it) }
        }
        if (text.startsWith("http://") || text.startsWith("https://")) {
            val host = runCatching { java.net.URI(text).host }.getOrNull().orEmpty().lowercase()
            if (HOSTNAME.none { host == it || host.endsWith(".$it") }) return null
            return codeFromUrl(text)
        }
        return null
    }

    fun videoUrl(code: String): String = "$BASE_URL/$code/"
}
