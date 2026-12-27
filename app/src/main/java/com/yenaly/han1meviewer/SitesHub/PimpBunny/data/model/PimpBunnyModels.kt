package com.yenaly.han1meviewer.SitesHub.PimpBunny.data.model

import com.yenaly.han1meviewer.logic.model.HanimeInfo

data class PimpBunnyListPage(
    val items: List<HanimeInfo>,
    val nextUrl: String?,
    val profile: PimpBunnyProfile? = null,
)

/** The header of a model page. */
data class PimpBunnyProfile(
    val name: String,
    val avatarUrl: String,
    val subscribers: String,
    val videos: String,
    val views: String,
    val bio: String,
    /** The page's Subscribe button; null when it offers none. */
    val subscription: PimpBunnySubscription? = null,
)

/** A model or category tile on an index page. */
data class PimpBunnyEntity(
    val title: String,
    val coverUrl: String,
    val path: String,
    val videos: String,
    val views: String,
) {
    val listingPath: String
        get() = path
}

data class PimpBunnyEntityPage(
    val items: List<PimpBunnyEntity>,
    val nextUrl: String?,
)

data class PimpBunnyLink(val title: String, val url: String, val avatarUrl: String = "") {

    val path: String
        get() = runCatching { java.net.URI(url).path }.getOrNull().orEmpty().ifBlank { url }

    val listingPath: String
        get() = path
}

data class PimpBunnySource(
    val label: String,
    val url: String,
    val height: Int,
    val referer: String = "",
    /** The quality the site's own player starts with. */
    val isDefault: Boolean = false,
)

data class PimpBunnyDetail(
    val code: String,
    val title: String,
    val coverUrl: String,
    val pageUrl: String,
    val date: String,
    val durationSeconds: Long,
    val views: String,
    val models: List<PimpBunnyLink>,
    val categories: List<PimpBunnyLink>,
    val tags: List<PimpBunnyLink>,
    val sources: List<PimpBunnySource>,
    val related: List<HanimeInfo>,
    val description: String = "",
    val likes: Int = 0,
    val dislikes: Int = 0,
    val uploader: String = "",
    /** The site's numeric video id, needed by every account action. */
    val videoId: Long = 0L,
    val subscriptions: List<PimpBunnySubscription> = emptyList(),
)

data class PimpBunnySubscription(val id: Long, val name: String, val subscribed: Boolean)

data class PimpBunnyUser(val id: Long, val name: String, val avatarUrl: String)

data class PimpBunnyPlaylist(val id: Long, val name: String, val added: Boolean)

data class PimpBunnySaveState(
    val favorite: Boolean = false,
    val watchLater: Boolean = false,
    val playlists: List<PimpBunnyPlaylist> = emptyList(),
)
