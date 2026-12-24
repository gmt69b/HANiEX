package com.yenaly.han1meviewer.SitesHub.XFetish.ui.album

import com.yenaly.han1meviewer.ui.component.SitePhotoViewer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.yenaly.han1meviewer.SitesHub.XFetish.common.XFetishImageLoader

fun xfetishSafeName(s: String): String =
    s.replace(Regex("[\\\\/:*?\"<>|]"), "_").trim().take(60).ifBlank { "xfetish" }

@Composable
fun XFetishPhotoViewer(
    photos: List<String>,
    initialIndex: Int,
    title: String,
    pageUrl: String,
    onDismiss: () -> Unit,
) = SitePhotoViewer(
    photos = photos,
    initialIndex = initialIndex,
    imageLoader = XFetishImageLoader.get(LocalContext.current),
    tapToFlip = false,
    folder = listOf("X-Fetish", xfetishSafeName(title)),
    client = { XFetishImageLoader.downloadClient() },
    headers = { XFetishImageLoader.downloadHeaders(pageUrl) },
    onDismiss = onDismiss,
)
