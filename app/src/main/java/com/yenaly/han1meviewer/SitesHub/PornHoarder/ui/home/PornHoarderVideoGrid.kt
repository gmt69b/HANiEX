package com.yenaly.han1meviewer.SitesHub.PornHoarder.ui.home

import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.SitesHub.PornHoarder.common.PornHoarderImageLoader
import com.yenaly.han1meviewer.ui.component.SiteVideoCard
import com.yenaly.han1meviewer.ui.component.SiteVideoGridLayout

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
        card = { video ->
            SiteVideoCard(
                title = video.title,
                coverUrl = video.coverUrl,
                onClick = { onOpenVideo(video.videoCode) },
                aspectRatio = 2f / 3f,
                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                views = video.views,
                duration = video.duration,
                subtitle = video.currentArtist?.takeIf { it.isNotBlank() },
                reviews = video.reviews,
                uploadTime = video.uploadTime,
                isWatched = video.videoCode in watched,
                imageLoader = imageLoader,
                playlistCode = video.videoCode,
                playlistSite = SiteType.PORNHOARDER,
            )
        },
    )
}
