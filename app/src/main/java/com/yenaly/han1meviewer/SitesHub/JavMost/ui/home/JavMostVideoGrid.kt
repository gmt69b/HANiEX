package com.yenaly.han1meviewer.SitesHub.JavMost.ui.home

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
import com.yenaly.han1meviewer.SitesHub.JavMost.common.JavMostImageLoader
import com.yenaly.han1meviewer.ui.component.SiteVideoCard

@Composable
fun JavMostVideoGrid(
    state: JavMostListUiState,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
    onOpenVideo: (String) -> Unit,
    header: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier,
    emptyHint: String = stringResource(R.string.javmost_nothing_here),
    gridState: LazyGridState = rememberLazyGridState(),
) {
    val imageLoader = JavMostImageLoader.get(LocalContext.current)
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
                aspectRatio = 320f / 216f,
                imageLoader = imageLoader,
                playlistCode = video.videoCode,
                playlistSite = com.yenaly.han1meviewer.SiteType.JAVMOST,
            )
        },
    )
}
