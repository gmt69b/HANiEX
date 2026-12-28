package com.yenaly.han1meviewer.SitesHub.PornHoarder.ui.home

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.ImageLoader
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.SitesHub.PornHoarder.common.PornHoarderImageLoader
import com.yenaly.han1meviewer.logic.model.HanimeInfo
import com.yenaly.han1meviewer.ui.component.SiteVideoCard
import com.yenaly.han1meviewer.ui.component.SiteVideoGridLayout
import com.yenaly.han1meviewer.ui.screen.LocalVideoGridAvailableWidth
import com.yenaly.han1meviewer.ui.screen.SiteLayoutSettings
import com.yenaly.han1meviewer.ui.screen.rememberSiteGridColumns

/** The site's `.video-image-container` is 100% wide and 60% tall: a 5:3 landscape thumbnail. */
internal const val PORNHOARDER_VIDEO_CARD_RATIO = 5f / 3f

/**
 * Matches the website's responsive `.video` widths: one column on phones (<=560dp), two on
 * small tablets (<=768dp), three up to desktop widths, then four and five. A user override from
 * the site layout settings wins when set.
 */
@Composable
fun rememberPornHoarderGridColumns(): Int {
    val windowWidth = with(LocalDensity.current) {
        LocalWindowInfo.current.containerSize.width.toDp()
    }
    val width = LocalVideoGridAvailableWidth.current ?: windowWidth
    val siteColumns = rememberSiteGridColumns(SiteType.PORNHOARDER)
    if (siteColumns != SiteLayoutSettings.FOLLOW_APP) return siteColumns
    return pornHoarderColumnsForWidth(width)
}

internal fun pornHoarderColumnsForWidth(width: Dp): Int = when {
    width < 560.dp -> 1
    width < 768.dp -> 2
    width < 1720.dp -> 3
    width < 1880.dp -> 4
    else -> 5
}

@Composable
fun PornHoarderVideoGrid(
    state: PornHoarderListUiState,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
    onOpenVideo: (String) -> Unit,
    header: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier,
    emptyHint: String = stringResource(R.string.pornhoarder_nothing_here),
    gridState: LazyGridState = rememberLazyGridState(),
) {
    val imageLoader = PornHoarderImageLoader.get(LocalContext.current)
    val watched = rememberPornHoarderWatched()
    SiteVideoGridLayout(
        items = state.items,
        itemKey = { it.videoCode },
        isLoading = state.isLoading,
        isLoadingMore = state.isLoadingMore,
        error = state.error,
        onRetry = onRetry,
        onLoadMore = onLoadMore,
        header = header,
        emptyHint = emptyHint,
        gridState = gridState,
        modifier = modifier,
        columns = rememberPornHoarderGridColumns(),
        card = { video ->
            PornHoarderGridCard(
                video = video,
                isWatched = video.videoCode in watched,
                imageLoader = imageLoader,
                onOpen = { onOpenVideo(video.videoCode) },
            )
        },
    )
}

@Composable
internal fun PornHoarderGridCard(
    video: HanimeInfo,
    isWatched: Boolean,
    imageLoader: ImageLoader,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    SiteVideoCard(
        title = video.title,
        coverUrl = video.coverUrl,
        onClick = onOpen,
        modifier = modifier.fillMaxWidth(),
        aspectRatio = PORNHOARDER_VIDEO_CARD_RATIO,
        contentScale = ContentScale.Crop,
        views = video.views,
        duration = video.duration,
        subtitle = video.currentArtist?.takeIf { it.isNotBlank() },
        reviews = video.reviews,
        uploadTime = video.uploadTime,
        isWatched = isWatched,
        imageLoader = imageLoader,
        playlistCode = video.videoCode,
        playlistSite = SiteType.PORNHOARDER,
    )
}
