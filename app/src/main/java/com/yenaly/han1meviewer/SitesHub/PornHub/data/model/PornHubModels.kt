package com.yenaly.han1meviewer.SitesHub.PornHub.data.model

import com.yenaly.han1meviewer.logic.model.HanimeInfo

/** One labelled fact of a profile, e.g. `Height` / `5' 5" (165cm)`. */
data class PornHubProfileDetail(val label: String, val value: String)

/** Header of a performer / channel page ("community" profile). */
data class PornHubProfile(
    val name: String,
    val avatarUrl: String,
    val stats: List<String>,
    val coverUrl: String = "",
    val bio: String = "",
    val verified: Boolean = false,
    /** Value / label pairs of the header, e.g. `1.9B` / `Views`. */
    val counts: List<Pair<String, String>> = emptyList(),
    val details: List<PornHubProfileDetail> = emptyList(),
    /** Subscribe button of the header, when the page has one. */
    val channel: PornHubChannel? = null,
    /** Tab keys the profile offers (`videos`, `gifs`, `about`, ...). */
    val tabs: Set<String> = emptySet(),
)

/** A GIF of a performer page; the MP4 / WebM are what the player loops. */
data class PornHubGif(
    val id: String,
    val title: String,
    val pageUrl: String,
    val mp4Url: String,
    val webmUrl: String,
    val gifUrl: String,
    val stillUrl: String,
)

data class PornHubGifPage(val items: List<PornHubGif>, val nextUrl: String?)

/** A card of the `/pornstars` index. */
data class PornHubPerformer(
    val name: String,
    /** Profile path such as `/pornstar/name` or `/model/name`. */
    val path: String,
    val avatarUrl: String,
    val rank: String = "",
    val videos: String = "",
    val views: String = "",
    val verified: Boolean = false,
)

data class PornHubPerformerPage(val items: List<PornHubPerformer>, val nextUrl: String?)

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

/**
 * The uploader / channel box under the player, with its subscribe button. [subscribeId] is blank
 * when the page offers no subscribe button (e.g. a private member).
 */
data class PornHubChannel(
    val name: String,
    /** Profile path such as `/model/name` or `/channels/name`; blank if the page gave none. */
    val profilePath: String,
    val avatarUrl: String = "",
    /** Count only, e.g. `93.3K`. */
    val subscribers: String = "",
    val videoCount: String = "",
    val subscribeId: String = "",
    val isSubscribed: Boolean = false,
    /** Absolute URLs the page itself gives for the two actions (they carry the page token). */
    val subscribeUrl: String = "",
    val unsubscribeUrl: String = "",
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
    /** "Recommended for you" list of the watch page, kept apart from [related]. */
    val recommended: List<HanimeInfo> = emptyList(),
    /** Numeric video id (the watch-page API calls use it, not the view key). */
    val videoId: String = "",
    /** Page token every account action must send back. */
    val token: String = "",
    val likes: Int = 0,
    val dislikes: Int = 0,
    /** 1 = liked, 0 = disliked, -1 = no vote yet. */
    val userVote: Int = -1,
    val isFavourite: Boolean = false,
    /** True when the page was served for a signed-in account. */
    val isLoggedIn: Boolean = false,
    /** The uploader box with its subscribe state, when the page has one. */
    val channel: PornHubChannel? = null,
)

/** One of the user's own playlists (for "add to playlist"). */
data class PornHubPlaylist(
    val id: String,
    val title: String,
)
