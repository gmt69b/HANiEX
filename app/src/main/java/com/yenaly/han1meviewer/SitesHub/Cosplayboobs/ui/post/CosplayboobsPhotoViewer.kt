package com.yenaly.han1meviewer.SitesHub.Cosplayboobs.ui.post

import com.yenaly.han1meviewer.ui.component.SitePhotoViewer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.yenaly.han1meviewer.SitesHub.Cosplayboobs.common.CosplayboobsImageLoader
import com.yenaly.han1meviewer.SitesHub.Cosplayboobs.common.CosplayboobsSettings

fun cosplayboobsSafeName(s: String): String =
    s.replace(Regex("[\\\\/:*?\"<>|]"), "_").trim().take(60).ifBlank { "cosplayboobs" }

@Composable
fun CosplayboobsPhotoViewer(
    photos: List<String>,
    initialIndex: Int,
    title: String,
    pageUrl: String,
    onDismiss: () -> Unit,
) = SitePhotoViewer(
    photos = photos,
    initialIndex = initialIndex,
    imageLoader = CosplayboobsImageLoader.get(LocalContext.current),
    tapToFlip = CosplayboobsSettings.viewerTapToFlip,
    folder = listOf("Cosplayboobs", cosplayboobsSafeName(title)),
    client = { CosplayboobsImageLoader.downloadClient() },
    headers = { CosplayboobsImageLoader.downloadHeaders(pageUrl) },
    onDismiss = onDismiss,
)
