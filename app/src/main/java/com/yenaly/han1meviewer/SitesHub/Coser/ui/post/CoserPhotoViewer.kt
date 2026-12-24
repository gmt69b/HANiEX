package com.yenaly.han1meviewer.SitesHub.Coser.ui.post

import com.yenaly.han1meviewer.ui.component.SitePhotoViewer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.yenaly.han1meviewer.SitesHub.Coser.common.CoserImageLoader
import com.yenaly.han1meviewer.SitesHub.Coser.common.CoserSettings

fun coserSafeName(s: String): String =
    s.replace(Regex("[\\\\/:*?\"<>|]"), "_").trim().take(60).ifBlank { "coser" }

@Composable
fun CoserPhotoViewer(
    photos: List<String>,
    initialIndex: Int,
    title: String,
    pageUrl: String,
    onDismiss: () -> Unit,
) = SitePhotoViewer(
    photos = photos,
    initialIndex = initialIndex,
    imageLoader = CoserImageLoader.get(LocalContext.current),
    tapToFlip = CoserSettings.viewerTapToFlip,
    folder = listOf("Coser", coserSafeName(title)),
    client = { CoserImageLoader.downloadClient() },
    headers = { CoserImageLoader.downloadHeaders(pageUrl) },
    onDismiss = onDismiss,
)
