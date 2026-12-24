package com.yenaly.han1meviewer.SitesHub.LeakGallery.ui.post

import com.yenaly.han1meviewer.ui.component.SitePhotoViewer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.yenaly.han1meviewer.SitesHub.LeakGallery.common.LeakGalleryImageLoader
import com.yenaly.han1meviewer.SitesHub.LeakGallery.common.LeakGallerySettings

fun leakgallerySafeName(s: String): String =
    s.replace(Regex("[\\\\/:*?\"<>|]"), "_").trim().take(60).ifBlank { "leakgallery" }

@Composable
fun LeakGalleryPhotoViewer(
    photos: List<String>,
    initialIndex: Int,
    title: String,
    pageUrl: String,
    onDismiss: () -> Unit,
) = SitePhotoViewer(
    photos = photos,
    initialIndex = initialIndex,
    imageLoader = LeakGalleryImageLoader.get(LocalContext.current),
    tapToFlip = LeakGallerySettings.viewerTapToFlip,
    folder = listOf("LeakGallery", leakgallerySafeName(title)),
    client = { LeakGalleryImageLoader.downloadClient() },
    headers = { LeakGalleryImageLoader.downloadHeaders(pageUrl) },
    onDismiss = onDismiss,
)
