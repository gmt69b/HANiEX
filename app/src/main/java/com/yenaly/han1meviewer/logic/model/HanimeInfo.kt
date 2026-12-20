package com.yenaly.han1meviewer.logic.model

import com.yenaly.han1meviewer.SitesHub.Hanime1.logic.model.MultiItemEntity

interface HanimeInfoType : MultiItemEntity

data class HanimeInfo(
    override val title: String,
    override val coverUrl: String,
    override val videoCode: String,
    override val duration: String? = null,
    override val views: String? = null,
    override val uploadTime: String? = null,
    val genre: String? = null,

    val isPlaying: Boolean = false,

    val playlistItemId: String? = null,

    override var itemType: Int,
    override val reviews: String? = "",
    override val currentArtist: String? = "",
    val watched: Boolean ?= false,
    /** Site path of [currentArtist]'s page (a channel / performer), when the site has one. */
    val artistPath: String? = null,
): VideoItemType , HanimeInfoType {
    companion object {
        const val NORMAL = 0
        const val SIMPLIFIED = 1
    }
}
