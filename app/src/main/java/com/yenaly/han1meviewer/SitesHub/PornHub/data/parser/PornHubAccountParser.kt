package com.yenaly.han1meviewer.SitesHub.PornHub.data.parser

import com.yenaly.han1meviewer.SitesHub.PornHub.common.PornHubConstants
import com.yenaly.han1meviewer.SitesHub.PornHub.data.model.PornHubNotification
import org.jsoup.Jsoup

/** Parsers for the pages that need a signed-in account. */
object PornHubAccountParser {

    private val WHITESPACE = Regex("""\s+""")
    private val VIEWKEY = Regex("""viewkey=([A-Za-z0-9]{6,32})""")

    /** The signed-in user's profile name, read from the account menu every page carries. */
    fun parseUsername(html: String): String? {
        val doc = Jsoup.parse(html, PornHubConstants.BASE_URL)
        val href = doc.selectFirst("a.username[href^=\"/users/\"]")?.attr("href").orEmpty()
        val path = PornHubConstants.sanitizeProfilePath(href)
        return path.substringAfterLast('/').takeIf { path.startsWith("/users/") && it.isNotBlank() }
    }

    fun parseNotifications(html: String): List<PornHubNotification> {
        val doc = Jsoup.parse(html, PornHubConstants.BASE_URL)
        return doc.select("section.feedItemSection").mapNotNull { sec ->
            val id = sec.attr("data-id").ifBlank { sec.id() }
            if (id.isBlank()) return@mapNotNull null
            val info = sec.selectFirst(".feedInfo")
            val date = info?.selectFirst(".feedDate")?.text().orEmpty().squash()
            info?.select(".pinText, .feedDate, .offlineStatus")?.remove()
            val body = sec.selectFirst(".feedBlogContent")?.text().orEmpty().squash()
            val text = info?.text().orEmpty().squash().ifBlank { body }
            if (text.isBlank()) return@mapNotNull null
            val actorLink = sec.selectFirst(".boxUserBold[href], a.userLink[href]")
            val actorPath = PornHubConstants.sanitizeProfilePath(actorLink?.attr("href").orEmpty())
            val actor = sec.selectFirst(".boxUserBold")?.text().orEmpty().squash()
                .ifBlank { sec.selectFirst("img.avatar")?.attr("title").orEmpty() }
            val avatar = sec.selectFirst(".boxUserSlim img.avatar")?.let { img ->
                listOf("src", "data-src").map { img.absUrl(it) }
                    .firstOrNull { it.isNotBlank() && !it.startsWith("data:") }
            }.orEmpty()
            val videoCode = sec.selectFirst("[data-video-vkey]")?.attr("data-video-vkey")
                ?.takeIf { it.isNotBlank() }
                ?: sec.select("a[href*=\"viewkey=\"]").firstNotNullOfOrNull {
                    VIEWKEY.find(it.attr("href"))?.groupValues?.get(1)
                }
            PornHubNotification(
                id = id,
                text = text,
                body = body.takeIf { it != text }.orEmpty(),
                date = date,
                actor = actor,
                actorPath = actorPath,
                avatarUrl = avatar,
                videoCode = videoCode,
            )
        }.distinctBy { it.id }
    }

    /**
     * Called when the notifications page produced no entries. Null means the page is the real
     * (empty) feed; otherwise the page was something else, usually a sign-in wall.
     */
    fun explainNoFeed(html: String): String? {
        val doc = Jsoup.parse(html, PornHubConstants.BASE_URL)
        if (doc.selectFirst(".notificationsFeed, #moreData") != null) return null
        return "Pornhub did not recognise your session. Sign out and sign in again from the " +
            "account page, then retry."
    }

    private fun String.squash(): String = replace(WHITESPACE, " ").trim()
}
