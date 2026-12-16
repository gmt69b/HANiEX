package com.yenaly.han1meviewer.SitesHub.FuckingSession.common

import com.yenaly.han1meviewer.SitesHub.FuckingSession.data.model.FuckingSessionServer

/** Video hosts the app can play, listed in the order used by the "Automatic" setting. */
object FuckingSessionHosts {

    const val AUTO = "auto"

    data class Host(val id: String, val title: String, val domains: List<String>)

    val ICEYFILE = Host("iceyfile", "IceyFile", listOf("iceyfile"))
    val STREAMTAPE = Host("streamtape", "Streamtape", listOf("streamtape", "strtape", "strtpe"))
    val MIXDROP = Host("mixdrop", "Mixdrop", listOf("mixdrop", "mixdroop", "m1xdrop"))
    val PLAYMOGO = Host("playmogo", "PlayMogo", listOf("playmogo", "dood", "d000d", "d0000d", "dsvplay"))

    val ALL = listOf(ICEYFILE, STREAMTAPE, MIXDROP, PLAYMOGO)

    private fun hostName(url: String): String =
        runCatching { java.net.URI(url.trim()).host }.getOrNull().orEmpty().lowercase().removePrefix("www.")

    fun hostOf(url: String): Host? {
        val labels = hostName(url).split('.').dropLast(1)
        return ALL.firstOrNull { host -> labels.any { label -> host.domains.any { label.startsWith(it) } } }
    }

    /** Embedded players are always kept; plain links only when we know how to play that host. */
    fun servers(embeds: List<String>, links: List<String>): List<FuckingSessionServer> {
        val embedded = embeds.map { url ->
            val host = hostOf(url)
            FuckingSessionServer(host?.id ?: hostName(url), host?.title ?: hostName(url), url)
        }
        val linked = links.mapNotNull { url ->
            val host = hostOf(url) ?: return@mapNotNull null
            FuckingSessionServer(host.id, host.title, url)
        }
        return (embedded + linked).distinctBy { it.id }
    }

    /** Puts the preferred host first and keeps the others as fallbacks. */
    fun ordered(servers: List<FuckingSessionServer>, preferred: String): List<FuckingSessionServer> =
        servers.sortedBy { server ->
            val rank = ALL.indexOfFirst { it.id == server.id }
            when {
                server.id == preferred -> -1
                rank >= 0 -> rank
                else -> ALL.size
            }
        }
}
