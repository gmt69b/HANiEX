package com.yenaly.han1meviewer.SitesHub.PornHub.data.model

/** One entry of the signed-in notification feed (`/notifications`). */
data class PornHubNotification(
    val id: String,
    /** What happened, e.g. `JadeWantX wrote a post on you's stream`. */
    val text: String,
    /** Body of a post, when the entry has one. */
    val body: String = "",
    val date: String = "",
    val actor: String = "",
    /** Profile path such as `/users/name`, or blank. */
    val actorPath: String = "",
    val avatarUrl: String = "",
    /** View key of a video the entry points at, if any. */
    val videoCode: String? = null,
)
