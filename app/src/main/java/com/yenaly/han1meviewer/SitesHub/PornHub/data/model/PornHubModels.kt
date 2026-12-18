package com.yenaly.han1meviewer.SitesHub.PornHub.data.model

import com.yenaly.han1meviewer.logic.model.HanimeInfo

/** Header of a performer / channel page. */
data class PornHubProfile(
    val name: String,
    val avatarUrl: String,
    val stats: List<String>,
)

data class PornHubListPage(
    val items: List<HanimeInfo>,
    val nextUrl: String?,
    val profile: PornHubProfile? = null,
)

/**
 * A tag / category / performer name. [profilePath] is set for performers and channels
 * (opens their page); otherwise clicking it runs a search for [title].
 */
data class PornHubLink(
    val title: String,
    val url: String = "",
    val profilePath: String = "",
)

data class PornHubCategory(
    val title: String,
    val coverUrl: String,
    /** Listing path, e.g. `/video?c=5`. */
    val path: String,
)

data class PornHubSource(
    val label: String,
    val url: String,
    val height: Int,
    val isHls: Boolean,
    val referer: String = "",
)

data class PornHubChapter(
    val title: String,
    val seconds: Int,
    val isPeak: Boolean = false,
)

data class PornHubComment(
    val id: String,
    val username: String,
    val avatarUrl: String,
    val date: String,
    val text: String,
    val upvotes: Int,
    val isReply: Boolean,
)

data class PornHubDetail(
    val code: String,
    val title: String,
    val coverUrl: String,
    val pageUrl: String,
    val date: String,
    val durationSeconds: Long,
    val views: String,
    val uploader: PornHubLink? = null,
    val models: List<PornHubLink>,
    val categories: List<PornHubLink>,
    val tags: List<PornHubLink>,
    val sources: List<PornHubSource>,
    /** Media-definition endpoints that must be fetched to get the MP4 list. */
    val remoteMediaUrls: List<String> = emptyList(),
    /** "Most replayed" curve, one value per time slice. */
    val hotspots: List<Int> = emptyList(),
    val chapters: List<PornHubChapter> = emptyList(),
    val captionsUrl: String = "",
    val commentId: String = "",
    val commentToken: String = "",
    val comments: List<PornHubComment> = emptyList(),
    val related: List<HanimeInfo>,
)
