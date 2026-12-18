package com.yenaly.han1meviewer.SitesHub.CandidShiny.common

object CandidShinyConstants {

    val BASE_URL: String
        get() = com.yenaly.han1meviewer.Preferences.candidShinyBaseUrl.trimEnd('/')

    val HOSTNAME: Array<String>
        get() = com.yenaly.han1meviewer.logic.network.SiteNetworkPrefs.knownHosts(
            com.yenaly.han1meviewer.SiteType.CANDIDSHINY,
            listOf("candidshiny.com"),
        )

    const val EMBED_HOST = "streamcash.to"

    const val STREAM_REFERER = "https://streamcash.to/"

    data class Section(val key: String, val title: String, val path: String)

    val SECTIONS: List<Section> = listOf(
        Section("best", "Best", "/best/"),
        Section("new", "New", "/new/"),
        Section("shorts", "Shorts", "/shorts/"),
    )

    val ORDERS: List<Section> = listOf(
        Section("best", "Best", ""),
        Section("latest", "Latest", "/archive"),
    )

    private val RESERVED_SEGMENTS = setOf(
        "new", "best", "history", "categories", "search", "random", "thumbs", "css", "js",
        "icons", "shorts", "archive", "favicon.ico", "t.png", "l.php",
    )

    private val CODE_REGEX = Regex("""^([a-z0-9]+)-([A-Za-z0-9_]{4})$""")

    private val STREAM_ID_REGEX = Regex(
        """(?:https?:)?//(?:[A-Za-z0-9-]+\.)*streamcash\.to/(?:embed|e|v|videos|uploads/thumbnails)/([A-Za-z0-9_-]+)""",
        RegexOption.IGNORE_CASE,
    )

    private val EMBED_VIDEO_ID_REGEX = Regex(
        """window\.__videoId\s*=\s*["']([A-Za-z0-9_-]+)["']""",
    )
    private val EMBED_POSTER_REGEX = Regex(
        """["'(]/uploads/thumbnails/([A-Za-z0-9_-]+)\.(?:jpe?g|png|webp)""",
        RegexOption.IGNORE_CASE,
    )

    fun pagedUrl(path: String, page: Int): String {
        val clean = path.substringBefore('?').trim('/')
        if (clean.isEmpty()) return "$BASE_URL/"
        if (page > 1) return "$BASE_URL/$clean/$page"
        val latest = clean == "archive" || clean.endsWith("/archive")
        return if (latest) "$BASE_URL/$clean" else "$BASE_URL/$clean/"
    }

    val SEARCH_URL: String
        get() = "$BASE_URL/search"

    val CATEGORIES_URL: String
        get() = "$BASE_URL/categories/"

    val HOME_URL: String
        get() = "$BASE_URL/"

    fun coverFromTn(tn: String): String {
        val value = tn.trim()
        if (value.isEmpty()) return ""
        if (value.length > 6) {
            return when {
                value.startsWith("http://") || value.startsWith("https://") -> value
                value.startsWith("//") -> "https:$value"
                value.startsWith("/") -> BASE_URL + value
                else -> "$BASE_URL/$value"
            }
        }
        val prefix = if (value.length < 5) "AA/" else ""
        return "$BASE_URL/thumbs/$prefix${value.chunked(2).joinToString("/")}.jpg"
    }

    fun categoryPath(slug: String): String = "/$slug/"

    fun prettyCategory(slug: String): String =
        slug.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }

    fun categoryOf(code: String): String = CODE_REGEX.matchEntire(code)?.groupValues?.get(1).orEmpty()

    fun idOf(code: String): String = CODE_REGEX.matchEntire(code)?.groupValues?.get(2).orEmpty()

    fun fallbackTitle(code: String): String {
        val cat = categoryOf(code)
        val id = idOf(code)
        return if (cat.isEmpty() || id.isEmpty()) code else "${prettyCategory(cat)} $id"
    }

    fun codeFromPath(path: String): String? {
        val clean = path.substringBefore('?').substringBefore('#').trim('/')
        if (clean.isEmpty() || '/' in clean) return null
        if (clean.lowercase() in RESERVED_SEGMENTS) return null
        return clean.takeIf { CODE_REGEX.matches(it) }
    }

    fun codeFromUrl(url: String): String? {
        val path = runCatching { java.net.URI(url).path }.getOrNull().orEmpty()
        return codeFromPath(path)
    }

    fun parseVideoReference(input: String): String? {
        val text = input.trim()
        if (!(text.startsWith("http://") || text.startsWith("https://"))) return null
        val host = runCatching { java.net.URI(text).host }.getOrNull().orEmpty().lowercase()
        if (HOSTNAME.none { host == it || host.endsWith(".$it") }) return null
        return codeFromUrl(text)
    }

    fun videoUrl(code: String): String = "$BASE_URL/${code.trim('/')}"

    fun streamIdOf(url: String): String? = STREAM_ID_REGEX.find(url)?.groupValues?.get(1)

    fun embedUrl(id: String): String = "https://$EMBED_HOST/embed/$id"

    fun hlsUrl(id: String): String = "https://cdn.$EMBED_HOST/videos/$id/index.m3u8"

    val IGNORED_MEDIA_HOSTS: List<String> = listOf(
        "acscdn.com", "magsrv.com", "pemsrv.com", "carwheelcn.com", "nresystems.com",
        "show-sb.com", "cloudpiko.com", "bkcdn.net", "auctionr.org", "g2288.com", "u5s5.com",
        "intelligenceadx.com", "usrpubtrck.com", "adsco.re", "rm358.com", "yandex.ru",
        "googlesyndication.com", "googletagservices.com", "cloudflareinsights.com",
        "coruftuiov.com", "rirki.com", "webls.net", "facebook.com", "realsrv.com",
        "loridiansed.com", "exoclick", "juicyads", "trafficjunky", "doubleclick",
    )

    private val EXTERNAL_EMBED_PATH_REGEX = Regex(
        """^/(?:e|embed|v|d|f|player|play|watch)/[A-Za-z0-9_-]{4,}""",
        RegexOption.IGNORE_CASE,
    )

    fun hostOf(url: String): String =
        runCatching { java.net.URI(url.trim()).host }.getOrNull().orEmpty().lowercase()

    fun isSiteUrl(url: String): Boolean {
        val host = hostOf(url)
        return host.isNotEmpty() && HOSTNAME.any { host == it || host.endsWith(".$it") }
    }

    fun isIgnoredMediaHost(url: String): Boolean {
        val host = hostOf(url)
        return IGNORED_MEDIA_HOSTS.any { host.contains(it) }
    }

    // Player hosts that don't follow the /e/<id> style path, so any URL on them is an embed.
    private val ANY_PATH_PLAYER_KEYS = listOf("peeplayer")

    fun isAnyPathPlayerHost(host: String): Boolean {
        val h = host.lowercase()
        return h.isNotEmpty() && ANY_PATH_PLAYER_KEYS.any { h.contains(it) }
    }

    fun isExternalEmbedUrl(url: String): Boolean {
        val text = url.trim()
        if (!(text.startsWith("http://") || text.startsWith("https://"))) return false
        val host = hostOf(text)
        if (host.isEmpty() || isSiteUrl(text) || isIgnoredMediaHost(text)) return false
        if (host == EMBED_HOST || host.endsWith(".$EMBED_HOST")) return false
        if (isAnyPathPlayerHost(host)) {
            val p = runCatching { java.net.URI(text).rawPath }.getOrNull().orEmpty()
            return p.trim('/').isNotEmpty()
        }
        val path = runCatching { java.net.URI(text).rawPath }.getOrNull().orEmpty()
        return EXTERNAL_EMBED_PATH_REGEX.containsMatchIn(path)
    }

    // DoodStream-family players (playmogo.com, dood.*, ds2play, ...). They all share the same
    // /e/<id> embed page and /pass_md5/ stream handshake.
    private val DOOD_BASE_NAMES = setOf(
        "playmogo", "doodstream", "doods", "dooood", "d0o0d", "d000d", "d0000d", "ds2play",
        "ds2video", "dsvplay", "vidply", "vide0", "myvidplay", "all3do", "do7go", "do0od",
        "dood", "d-s",
    )

    fun isDoodHost(host: String): Boolean {
        val h = host.lowercase().removePrefix("www.")
        if (h.isEmpty()) return false
        val labels = h.split('.')
        if (labels.size < 2) return false
        val base = labels[labels.size - 2]
        return base in DOOD_BASE_NAMES || base.startsWith("dood")
    }

    private val DOOD_EMBED_REGEX = Regex(
        """https?://([A-Za-z0-9.-]+)/(?:e|d)/([A-Za-z0-9]{6,})""",
        RegexOption.IGNORE_CASE,
    )
    private val ANY_PATH_PLAYER_REGEX = Regex(
        """https?://[A-Za-z0-9.-]*(?:${ANY_PATH_PLAYER_KEYS.joinToString("|")})[A-Za-z0-9.-]*/[^\s"'<>\\)]+""",
        RegexOption.IGNORE_CASE,
    )
    private val META_REFRESH_REGEX = Regex(
        """<meta[^>]+http-equiv=["']?refresh["']?[^>]*content=["'][^"']*?url=([^"'>\s]+)""",
        RegexOption.IGNORE_CASE,
    )
    private val JS_REDIRECT_REGEX = Regex(
        """(?:location(?:\.href)?\s*=|location\.(?:replace|assign)\()\s*["'](https?://[^"']+)["']""",
        RegexOption.IGNORE_CASE,
    )

    fun toEmbedPath(url: String): String {
        val host = hostOf(url)
        if (!isDoodHost(host)) return url
        return url.replace(Regex("""^(https?://[^/]+)/d/""", RegexOption.IGNORE_CASE), "$1/e/")
    }

    fun findExternalEmbedUrls(html: String): List<String> {
        val text = html.replace("\\/", "/").replace("&amp;", "&")
        val urls = LinkedHashSet<String>()
        DOOD_EMBED_REGEX.findAll(text).forEach { m ->
            if (isDoodHost(m.groupValues[1])) {
                urls.add("https://${m.groupValues[1].lowercase()}/e/${m.groupValues[2]}")
            }
        }
        ANY_PATH_PLAYER_REGEX.findAll(text).forEach { m ->
            val u = m.value.trimEnd('.', ',', ';')
            if (isExternalEmbedUrl(u)) urls.add(u)
        }
        META_REFRESH_REGEX.findAll(text).forEach { m ->
            val u = m.groupValues[1].trim()
            if (isExternalEmbedUrl(u)) urls.add(toEmbedPath(u))
        }
        JS_REDIRECT_REGEX.findAll(text).forEach { m ->
            val u = m.groupValues[1].trim()
            if (isExternalEmbedUrl(u)) urls.add(toEmbedPath(u))
        }
        return urls.toList()
    }

    fun findEmbedUrls(html: String): List<String> {
        val text = html.replace("\\/", "/")
            .replace("%3A", ":", ignoreCase = true)
            .replace("%2F", "/", ignoreCase = true)
        val ids = LinkedHashSet<String>()
        STREAM_ID_REGEX.findAll(text).forEach { ids.add(it.groupValues[1]) }
        EMBED_VIDEO_ID_REGEX.findAll(text).forEach { ids.add(it.groupValues[1]) }
        if (ids.isEmpty()) {
            EMBED_POSTER_REGEX.findAll(text).forEach { ids.add(it.groupValues[1]) }
        }
        return ids.map(::embedUrl)
    }
}
