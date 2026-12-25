package com.yenaly.han1meviewer.SitesHub.LatestLeaks.data.model

import com.yenaly.han1meviewer.logic.model.HanimeInfo

data class LatestLeaksListPage(
    val items: List<HanimeInfo>,
    val hasNext: Boolean,
)

data class LatestLeaksLink(val title: String, val url: String) {

    val path: String
        get() = runCatching { java.net.URI(url).path }.getOrNull().orEmpty().ifBlank { url }
}

data class LatestLeaksDownload(
    val label: String,
    val url: String,
)

data class LatestLeaksSource(
    val label: String,
    val url: String,
    val height: Int,
    val referer: String = "",
)

data class LatestLeaksDetail(
    val code: String,
    val title: String,
    val coverUrl: String,
    val pageUrl: String,
    val date: String,
    val durationSeconds: Long,
    val fileSize: String,
    val resolution: String,
    val bitrate: String,
    val categories: List<LatestLeaksLink>,
    val tags: List<LatestLeaksLink>,
    val downloads: List<LatestLeaksDownload>,
    val embeds: List<String>,
    val sources: List<LatestLeaksSource>,
    val related: List<HanimeInfo>,
)
