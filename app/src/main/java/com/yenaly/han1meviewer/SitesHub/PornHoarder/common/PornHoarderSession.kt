package com.yenaly.han1meviewer.SitesHub.PornHoarder.common

/**
 * Session-probe URL and response classification, kept free of Android/network dependencies so
 * the login check can be unit tested without a device.
 */
internal object PornHoarderSession {

    /** Markers that appear on PornHoarder's login page but not on the watchlist page. */
    private val LOGIN_MARKERS = listOf(
        Regex("name=.?username", RegexOption.IGNORE_CASE),
        Regex("h-captcha", RegexOption.IGNORE_CASE),
    )

    /**
     * The account page probe URL. The live site's account pages are directory paths and
     * `/watchlist` without the trailing slash answers 404, so the slash is required.
     */
    fun probeUrl(): String = PornHoarderConstants.pagedUrl("/watchlist/", 1)

    /**
     * Classifies the final response of the `/watchlist/` probe:
     * `true` = signed-in account page, `false` = the site clearly served the login page,
     * and `null` = inconclusive (HTTP error, unexpected status, blank body). Only a definitive
     * login page should clear a saved session.
     */
    fun classifyResponse(code: Int, finalPath: String, body: String): Boolean? = when {
        code != 200 -> null
        finalPath.contains("/login", ignoreCase = true) -> false
        body.isBlank() -> null
        LOGIN_MARKERS.any { it.containsMatchIn(body) } -> false
        else -> true
    }
}
