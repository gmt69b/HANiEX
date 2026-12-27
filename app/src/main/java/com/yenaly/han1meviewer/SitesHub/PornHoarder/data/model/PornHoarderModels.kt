package com.yenaly.han1meviewer.SitesHub.PornHoarder.data.model

import com.yenaly.han1meviewer.logic.model.HanimeInfo

data class PornHoarderListPage(
    val items: List<HanimeInfo>,
    val hasNext: Boolean,
    val channel: PornHoarderChannel? = null,
)

data class PornHoarderChannel(
    val id: String,
    val type: String,
    val action: String = "add",
) {
    val subscribed: Boolean get() = action == "remove"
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
)
