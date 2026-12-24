package com.yenaly.han1meviewer.SitesHub.Cosplaytele.ui.post

import com.yenaly.han1meviewer.ui.component.SitePhotoViewer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.yenaly.han1meviewer.SitesHub.Cosplaytele.common.CosplayteleImageLoader
import com.yenaly.han1meviewer.SitesHub.Cosplaytele.common.CosplayteleSettings

fun cosplayteleSafeName(s: String): String =
    s.replace(Regex("[\\\\/:*?\"<>|]"), "_").trim().take(60).ifBlank { "cosplaytele" }

@Composable
fun CosplaytelePhotoViewer(
    photos: List<String>,
    initialIndex: Int,
    title: String,
    pageUrl: String,
    onDismiss: () -> Unit,
) = SitePhotoViewer(
    photos = photos,
    initialIndex = initialIndex,
    imageLoader = CosplayteleImageLoader.get(LocalContext.current),
    tapToFlip = CosplayteleSettings.viewerTapToFlip,
    folder = listOf("Cosplaytele", cosplayteleSafeName(title)),
    client = { CosplayteleImageLoader.downloadClient() },
    headers = { CosplayteleImageLoader.downloadHeaders(pageUrl) },
    onDismiss = onDismiss,
)
