package com.yenaly.han1meviewer.SitesHub.PimpBunny.ui.home

import com.yenaly.han1meviewer.ui.component.SiteVideoGridLayout
import com.yenaly.han1meviewer.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.yenaly.han1meviewer.SitesHub.PimpBunny.common.PimpBunnyImageLoader
import com.yenaly.han1meviewer.ui.component.SiteVideoCard

/** Opens a model page from a card; provided by the nav host. */
val LocalPimpBunnyModelOpener = staticCompositionLocalOf<(String, String) -> Unit> { { _, _ -> } }

@Composable
fun PimpBunnyVideoGrid(
    state: PimpBunnyListUiState,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
    onOpenVideo: (String) -> Unit,
    header: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier,
    emptyHint: String = stringResource(R.string.pimpbunny_nothing_here),
    gridState: LazyGridState = rememberLazyGridState(),
) {
    val imageLoader = PimpBunnyImageLoader.get(LocalContext.current)
    val watched = rememberPimpBunnyWatched()
    val openModel = LocalPimpBunnyModelOpener.current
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
        card = { video ->
            SiteVideoCard(
                title = video.title,
                coverUrl = video.coverUrl,
                onClick = { onOpenVideo(video.videoCode) },
                aspectRatio = 16f / 9f,
                views = video.views,
                duration = video.duration,
                subtitle = video.currentArtist?.takeIf { it.isNotBlank() },
                reviews = video.reviews,
                uploadTime = video.uploadTime,
                isWatched = video.videoCode in watched,
                imageLoader = imageLoader,
                onSubtitleClick = video.artistPath?.let { path ->
                    { openModel(video.currentArtist.orEmpty(), path) }
                },
                playlistCode = video.videoCode,
                playlistSite = com.yenaly.han1meviewer.SiteType.PIMPBUNNY,
            )
        },
    )
}
