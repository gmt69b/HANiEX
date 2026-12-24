package com.yenaly.han1meviewer.SitesHub.Coomer.ui.post

import com.yenaly.han1meviewer.ui.component.SitePhotoViewer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.yenaly.han1meviewer.SitesHub.Coomer.common.CoomerImageLoader
import com.yenaly.han1meviewer.SitesHub.Coomer.common.CoomerSettings

fun coomerSafeName(s: String): String =
    s.replace(Regex("[\\\\/:*?\"<>|]"), "_").trim().take(60).ifBlank { "coomer" }

@Composable
fun CoomerPhotoViewer(
    photos: List<String>,
    initialIndex: Int,
    title: String,
    pageUrl: String,
    onDismiss: () -> Unit,
) = SitePhotoViewer(
    photos = photos,
    initialIndex = initialIndex,
    imageLoader = CoomerImageLoader.get(LocalContext.current),
    tapToFlip = CoomerSettings.viewerTapToFlip,
    folder = listOf("Coomer", coomerSafeName(title)),
    client = { CoomerImageLoader.downloadClient() },
    headers = { CoomerImageLoader.downloadHeaders(pageUrl) },
    onDismiss = onDismiss,
)
