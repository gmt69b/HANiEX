package com.yenaly.han1meviewer.SitesHub.Sxyprn.data.model

import com.yenaly.han1meviewer.logic.model.HanimeInfo

data class SxyprnListPage(
    val items: List<HanimeInfo>,
    val nextUrl: String?,
)

data class SxyprnLink(val title: String, val url: String) {

    val path: String
        get() = runCatching { java.net.URI(url).path }.getOrNull().orEmpty().ifBlank { url }

    val listingPath: String
        get() = path
}

data class SxyprnSource(
    val label: String,
    val url: String,
    val height: Int,
    val referer: String = "",
)

data class SxyprnDetail(
    val code: String,
    val title: String,
    val coverUrl: String,
    val pageUrl: String,
    val date: String,
    val durationSeconds: Long,
    val views: String,
    val models: List<SxyprnLink>,
    val categories: List<SxyprnLink>,
    val tags: List<SxyprnLink>,
    val sources: List<SxyprnSource>,
    val related: List<HanimeInfo>,
)
