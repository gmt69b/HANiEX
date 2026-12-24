package com.yenaly.han1meviewer.SitesHub.PornHub.ui.home

import com.yenaly.han1meviewer.ui.component.SiteVideoGridLayout
import com.yenaly.han1meviewer.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.yenaly.han1meviewer.SitesHub.PornHub.common.PornHubImageLoader
import com.yenaly.han1meviewer.SitesHub.PornHub.ui.navigation.LocalPornHubChannelOpener
import com.yenaly.han1meviewer.ui.component.SiteVideoCard

@Composable
fun PornHubVideoGrid(
    state: PornHubListUiState,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
    onOpenVideo: (String) -> Unit,
    header: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier,
    emptyHint: String = stringResource(R.string.pornhub_nothing_here),
    gridState: LazyGridState = rememberLazyGridState(),
) {
    val imageLoader = PornHubImageLoader.get(LocalContext.current)
    val watched = rememberPornHubWatched()
    val openChannel = LocalPornHubChannelOpener.current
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
            val channelPath = video.artistPath
            val channelClick: (() -> Unit)? =
                if (openChannel != null && channelPath != null) {
                    { openChannel(video.currentArtist.orEmpty(), channelPath) }
                } else null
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
                topEndBadge = video.genre?.takeIf { it.isNotBlank() },
                onSubtitleClick = channelClick,
                isWatched = video.videoCode in watched,
                imageLoader = imageLoader,
                playlistCode = video.videoCode,
                playlistSite = com.yenaly.han1meviewer.SiteType.PORNHUB,
            )
        },
    )
}
