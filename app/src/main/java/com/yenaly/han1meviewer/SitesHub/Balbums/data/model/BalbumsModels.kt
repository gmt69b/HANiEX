package com.yenaly.han1meviewer.SitesHub.Balbums.data.model

import com.yenaly.han1meviewer.logic.model.HanimeInfo

data class BalbumsListPage(
    val items: List<HanimeInfo>,

    val nextUrl: String?,

    val heading: String? = null,
)

enum class BalbumsFileKind { IMAGE, VIDEO, AUDIO, FILE }

data class BalbumsFile(
    val slug: String,
    val name: String,
    val sizeText: String,
    val kind: BalbumsFileKind,
    val thumbUrl: String,
    val dateText: String,
)

data class BalbumsAlbumPage(
    val code: String,
    val title: String,
    val pageUrl: String,
    val coverUrl: String,
    val fileCount: Int?,
    val sizeText: String?,
    val page: Int,
    val totalPages: Int,
    val files: List<BalbumsFile>,
)

data class BalbumsFilePage(
    val slug: String,
    val name: String,
    val sizeText: String,
    val kind: BalbumsFileKind,
    val cdnUrl: String?,
    val mime: String?,
    val posterUrl: String?,
    val albumCode: String?,
    val downloadUrl: String?,
    val signUrl: String? = null,
)

data class BalbumsMedia(
    val slug: String,
    val name: String,
    val sizeText: String,
    val kind: BalbumsFileKind,
    val url: String,
    val mime: String?,
    val posterUrl: String?,
    val pageUrl: String,
    val albumCode: String?,
    val expiresAtMs: Long,
)
