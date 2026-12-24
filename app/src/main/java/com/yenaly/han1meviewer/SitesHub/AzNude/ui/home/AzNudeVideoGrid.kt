package com.yenaly.han1meviewer.SitesHub.AzNude.ui.home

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
import com.yenaly.han1meviewer.SitesHub.AzNude.common.AzNudeConstants
import com.yenaly.han1meviewer.SitesHub.AzNude.common.AzNudeImageLoader
import com.yenaly.han1meviewer.ui.component.SiteVideoCard

@Composable
fun AzNudeVideoGrid(
    state: AzNudeListUiState,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
    onOpenVideo: (String) -> Unit,
    onOpenEntity: ((title: String, path: String) -> Unit)? = null,
    header: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier,
    emptyHint: String = stringResource(R.string.aznude_nothing_here),
    gridState: LazyGridState = rememberLazyGridState(),
) {
    val imageLoader = AzNudeImageLoader.get(LocalContext.current)
    val watched = rememberAzNudeWatched()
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
            val isEntity = AzNudeConstants.isEntityCode(video.videoCode)
            SiteVideoCard(
                title = video.title,
                coverUrl = video.coverUrl,
                onClick = {
                    if (isEntity) {
                        onOpenEntity?.invoke(
                            video.title,
                            AzNudeConstants.entityPath(video.videoCode),
                        )
                    } else {
                        onOpenVideo(video.videoCode)
                    }
                },
                aspectRatio = 16f / 9f,
                views = video.views,
                duration = video.duration,
                reviews = video.reviews,
                uploadTime = video.uploadTime,
                isWatched = !isEntity && video.videoCode in watched,
                imageLoader = imageLoader,
                playlistCode = if (isEntity) null else video.videoCode,
                playlistSite = if (isEntity) null else com.yenaly.han1meviewer.SiteType.AZNUDE,
            )
        },
    )
}
