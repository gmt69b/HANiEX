package com.yenaly.han1meviewer.SitesHub.PornHoarder.data.model

import com.yenaly.han1meviewer.logic.model.HanimeInfo

data class PornHoarderSearchFilters(
    val sort: Int = 0,
    val date: Int = 0,
    val author: Int = 0,
    val servers: Set<Int> = emptySet(),
)

data class PornHoarderCardActions(
    val watchlistAction: String = "add",
    val favouriteAction: String = "add",
) {
    val inWatchlist: Boolean get() = watchlistAction == "remove"
    val favourite: Boolean get() = favouriteAction == "remove"
}

data class PornHoarderListPage(
    val items: List<HanimeInfo>,
    val hasNext: Boolean,
    val channel: PornHoarderChannel? = null,
    val cardActions: Map<String, PornHoarderCardActions> = emptyMap(),
)

data class PornHoarderAccountSettings(
    val orientation: Int = 2,
    val theme: Int = 0,
    val imageSize: Int = 0,
    val interfaceSize: Int = 1,
    val email: String = "",
    val feedKeywords: String = "",
)

enum class PornHoarderChannelKind(val wireType: String) {
    USER("0"),
    PORNSTAR("1"),
    STUDIO("2"),
    TAG("3"),
    UNKNOWN("");

    companion object {
        fun fromWireType(raw: String): PornHoarderChannelKind {
            val type = raw.trim()
            return values().firstOrNull { it.wireType == type && type.isNotEmpty() } ?: UNKNOWN
        }

        fun fromPath(path: String): PornHoarderChannelKind {
            val clean = path.substringBefore('?').substringBefore('#').trim().trimStart('/')
            return when (clean.substringBefore('/')) {
                "user" -> USER
                "pornstar", "porn-star" -> PORNSTAR
                "studio", "porn-studio" -> STUDIO
                "tag", "porn-tag" -> TAG
                else -> UNKNOWN
            }
        }
    }
}

data class PornHoarderChannelTab(
    val label: String,
    val path: String,
    val active: Boolean = false,
)

data class PornHoarderChannel(
    val id: String,
    val type: String,
    val action: String = "add",
    val kind: PornHoarderChannelKind = PornHoarderChannelKind.UNKNOWN,
    val name: String = "",
    val avatarUrl: String = "",
    val coverUrl: String = "",
    val coverUrls: List<String> = emptyList(),
    val description: String = "",
    val summaryTitle: String = "",
    val summaryText: String = "",
    val tabs: List<PornHoarderChannelTab> = emptyList(),
) {
    val subscribed: Boolean get() = action == "remove"
    val canSubscribe: Boolean get() = id.isNotBlank() && type.isNotBlank()
}

data class PornHoarderAjaxResult(
    val ok: Boolean,
    val code: String,
    val message: String,
)

data class PornHoarderDetailActions(
    val actionId: String = "",
    val favouriteAction: String = "add",
    val liked: Boolean = false,
)

data class PornHoarderLink(val title: String, val url: String) {

    val path: String
        get() = runCatching {
            val uri = java.net.URI(url)
            uri.rawPath.orEmpty() + uri.rawQuery?.let { "?$it" }.orEmpty()
        }.getOrNull().orEmpty().ifBlank { url }
}

data class PornHoarderTerm(
    val title: String,
    val url: String,
    val count: String = "",
    val coverUrl: String = "",
) {

    val path: String
        get() = PornHoarderLink(title, url).path
}

data class PornHoarderTermOption(val title: String, val url: String, val selected: Boolean)

data class PornHoarderTermsPage(
    val title: String,
    val terms: List<PornHoarderTerm>,
    val hasNext: Boolean = false,
)

data class PornHoarderDownload(
    val label: String,
    val url: String,
)

data class PornHoarderServer(
    val label: String,
    val host: String,
    val code: String,
    val url: String,
)

data class PornHoarderSource(
    val label: String,
    val url: String,
    val height: Int = 0,
    val referer: String = "",
)

data class PornHoarderDetail(
    val code: String,
    val title: String,
    val coverUrl: String,
    val pageUrl: String,
    val date: String = "",
    val age: String = "",
    val host: String = "",
    val size: String = "",
    val authorName: String = "",
    val authorUrl: String = "",
    val authorAvatarUrl: String = "",
    val durationSeconds: Long = 0L,
    val description: String = "",
    val embedUrl: String = "",
    val playerToken: String = "",
    val actionId: String = "",
    val favouriteAction: String = "add",
    val liked: Boolean = false,
    val downloads: List<PornHoarderDownload> = emptyList(),
    val pornstars: List<PornHoarderLink> = emptyList(),
    val tags: List<PornHoarderLink> = emptyList(),
    val studios: List<PornHoarderLink> = emptyList(),
    val servers: List<PornHoarderServer> = emptyList(),
    val sources: List<PornHoarderSource> = emptyList(),
    val related: List<HanimeInfo> = emptyList(),
    val relatedActions: Map<String, PornHoarderCardActions> = emptyMap(),
) {
    val authorPath: String
        get() = PornHoarderLink(authorName, authorUrl).path
}
