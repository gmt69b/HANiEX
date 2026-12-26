package com.yenaly.han1meviewer.SitesHub.XXXParodyHD.data.model

import com.yenaly.han1meviewer.logic.model.HanimeInfo

data class XXXParodyHDListPage(
    val items: List<HanimeInfo>,
    val hasNext: Boolean,
)

data class XXXParodyHDLink(val title: String, val url: String) {

    val path: String
        get() = runCatching { java.net.URI(url).path }.getOrNull().orEmpty().ifBlank { url }
}

data class XXXParodyHDTerm(
    val title: String,
    val url: String,
    val count: String = "",
    val coverUrl: String = "",
) {

    val path: String
        get() = runCatching { java.net.URI(url).path }.getOrNull().orEmpty().ifBlank { url }
}

data class XXXParodyHDTermOption(val title: String, val url: String, val selected: Boolean)

data class XXXParodyHDTermsPage(
    val title: String,
    val terms: List<XXXParodyHDTerm>,
    val letters: List<XXXParodyHDTermOption> = emptyList(),
    val sorts: List<XXXParodyHDTermOption> = emptyList(),
    val hasSearch: Boolean = false,
)

data class XXXParodyHDDownload(
    val label: String,
    val url: String,
)

data class XXXParodyHDEmbed(
    val label: String,
    val url: String,
    val key: String = "",
    val group: String = "",
)

data class XXXParodyHDSource(
    val label: String,
    val url: String,
    val height: Int,
    val referer: String = "",
)

data class XXXParodyHDVote(
    val up: Int = 0,
    val down: Int = 0,
    val pct: Int = 0,
)

data class XXXParodyHDDetail(
    val code: String,
    val title: String,
    val coverUrl: String,
    val pageUrl: String,
    val date: String,
    val durationSeconds: Long,
    val resolution: String,
    val studio: String,
    val postId: String = "",
    val views: String = "",
    val year: String = "",
    val description: String = "",
    val likes: String = "",
    val dislikes: String = "",
    val ratingPercent: String = "",
    val embedUrl: String = "",
    val embedCode: String = "",
    val category: List<XXXParodyHDLink> = emptyList(),
    val genres: List<XXXParodyHDLink> = emptyList(),
    val director: List<XXXParodyHDLink> = emptyList(),
    val releaseYear: List<XXXParodyHDLink> = emptyList(),
    val recentSearches: List<XXXParodyHDLink> = emptyList(),
    val categories: List<XXXParodyHDLink>,
    val tags: List<XXXParodyHDLink>,
    val downloads: List<XXXParodyHDDownload>,
    val embeds: List<XXXParodyHDEmbed>,
    val sources: List<XXXParodyHDSource>,
    val related: List<HanimeInfo>,
)
