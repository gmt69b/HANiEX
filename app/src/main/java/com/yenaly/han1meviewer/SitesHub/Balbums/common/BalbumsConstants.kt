package com.yenaly.han1meviewer.SitesHub.Balbums.common

import com.yenaly.han1meviewer.Preferences
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.logic.network.SiteNetworkPrefs
import java.net.URLEncoder

object BalbumsConstants {

    val BASE_URL: String
        get() = Preferences.balbumsBaseUrl.trimEnd('/')

    val HOSTNAME: Array<String>
        get() = SiteNetworkPrefs.knownHosts(SiteType.BALBUMS, listOf("balbums.st"))

    const val BUNKR_URL = "https://bunkr.cr"

    val BUNKR_HOSTS: Array<String> = arrayOf("bunkr.cr")

    const val SIGN_URL = "https://sign-1sze5u7f.cdn.cr/sign"

    private const val CDN_SUFFIX = "cdn.cr"

    private const val ALBUM_PREFIX = "a/"
    private const val FILE_PREFIX = "f/"

    val REFERER: String get() = "$BASE_URL/"

    const val BUNKR_REFERER = "$BUNKR_URL/"

    fun isSiteHost(host: String): Boolean {
        val h = host.lowercase().removePrefix("www.")
        return HOSTNAME.any { h == it || h.endsWith(".$it") }
    }

    fun isBunkrHost(host: String): Boolean {
        val h = host.lowercase().removePrefix("www.")
        return BUNKR_HOSTS.any { h == it || h.endsWith(".$it") }
    }

    fun isCdnHost(host: String): Boolean {
        val h = host.lowercase()
        return h == CDN_SUFFIX || h.endsWith(".$CDN_SUFFIX")
    }

    fun needsBunkrHeaders(host: String): Boolean = isBunkrHost(host) || isCdnHost(host)

    fun albumCode(id: String): String = ALBUM_PREFIX + id.trim('/')

    fun fileCode(slug: String): String = FILE_PREFIX + slug.trim('/')

    fun isAlbumCode(code: String): Boolean = code.startsWith(ALBUM_PREFIX)

    fun isFileCode(code: String): Boolean = code.startsWith(FILE_PREFIX)

    fun idOf(code: String): String = code.substringAfter('/').trim('/')

    fun albumUrl(code: String, page: Int = 1): String {
        val base = "$BUNKR_URL/a/${idOf(code)}"
        return if (page <= 1) base else "$base?page=$page"
    }

    fun fileUrl(code: String): String = "$BUNKR_URL/f/${idOf(code)}"

    enum class Sort(val key: String, val title: String) {
        LATEST("latest", "Latest"),
        OLDEST("oldest", "Oldest"),
        FILES("files", "Most files"),
    }

    enum class SearchMode(val key: String, val title: String) {
        BROAD("broad", "Broad"),
        STRICT("strict", "Strict"),
        FUZZY("fuzzy", "Fuzzy"),
        SUBSTRING("substring", "Substring"),
        WHOLE("whole", "Word"),
    }

    val LAPSES: List<Pair<String, String>> = listOf(
        "24h" to "24H",
        "7d" to "7D",
        "30d" to "30D",
        "all" to "All",
    )

    enum class TopKind(val path: String, val title: String) {
        ALBUMS("topalbums", "Top albums"),
        VIDEOS("topvideos", "Top videos"),
        IMAGES("topimages", "Top images"),
        FILES("topfiles", "Top files"),
    }

    enum class LiveKind(val key: String, val title: String) {
        ALBUM("album", "Live albums"),
        FILE("file", "Live files"),
    }

    fun browseUrl(
        query: String = "",
        sort: Sort = Sort.LATEST,
        mode: String = "broad",
        per: Int = 40,
    ): String =
        "$BASE_URL/?search=" + URLEncoder.encode(query, "UTF-8") +
            "&mode=$mode&per=$per&sort=${sort.key}"

    fun searchUrl(query: String): String = browseUrl(query = query)

    fun topUrl(kind: TopKind, lapse: String): String = "$BASE_URL/${kind.path}?lapse=$lapse"

    fun liveUrl(kind: LiveKind): String = "$BASE_URL/api/live?type=${kind.key}"

    fun isLiveUrl(url: String): Boolean = url.contains("/api/live")

    private val CONTENT_PATH = Regex("""^/(a|f|v|i)/([^/?#]+)/?$""")

    fun codeFromPath(path: String): String? {
        val m = CONTENT_PATH.find(path.trim()) ?: return null
        val (kind, id) = m.destructured
        return if (kind == "a") albumCode(id) else fileCode(id)
    }

    fun codeFromUrl(url: String): String? {
        val path = runCatching { java.net.URI(url.trim()).rawPath }.getOrNull()
            ?: url.substringBefore('?').substringBefore('#')
        return codeFromPath(path)
    }

    fun parseReference(input: String): String? {
        val text = input.trim()
        if (!(text.startsWith("http://") || text.startsWith("https://"))) return null
        val host = runCatching { java.net.URI(text).host }.getOrNull().orEmpty()
        if (!isBunkrHost(host) && !isSiteHost(host)) return null
        return codeFromUrl(text)
    }
}
