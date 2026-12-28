package com.yenaly.han1meviewer.SitesHub.PornHoarder.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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
import com.yenaly.han1meviewer.SitesHub.PornHoarder.data.model.PornHoarderCardActions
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
    cardActions: Map<String, PornHoarderCardActions> = emptyMap(),
    onToggleWatchlist: ((HanimeInfo) -> Unit)? = null,
    onToggleFavourite: ((HanimeInfo) -> Unit)? = null,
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
            val actions = cardActions[video.videoCode] ?: PornHoarderCardActions()
            PornHoarderGridCard(
                video = video,
                actions = actions,
                isWatched = video.videoCode in watched,
                imageLoader = imageLoader,
                onOpen = { onOpenVideo(video.videoCode) },
                onToggleWatchlist = onToggleWatchlist?.let { { it(video) } },
                onToggleFavourite = onToggleFavourite?.let { { it(video) } },
            )
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PornHoarderGridCard(
    video: HanimeInfo,
    actions: PornHoarderCardActions,
    isWatched: Boolean,
    imageLoader: ImageLoader,
    onOpen: () -> Unit,
    onToggleWatchlist: (() -> Unit)?,
    onToggleFavourite: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    var menuOpen by remember(video.videoCode) { mutableStateOf(false) }
    val hasMenu = onToggleWatchlist != null || onToggleFavourite != null

    Box(modifier = modifier.fillMaxWidth()) {
        SiteVideoCard(
            title = video.title,
            coverUrl = video.coverUrl,
            onClick = onOpen,
            onLongClick = if (hasMenu) {
                { menuOpen = true }
            } else {
                null
            },
            aspectRatio = PORNHOARDER_VIDEO_CARD_RATIO,
            contentScale = androidx.compose.ui.layout.ContentScale.Crop,
            views = video.views,
            duration = video.duration,
            subtitle = video.currentArtist?.takeIf { it.isNotBlank() },
            reviews = video.reviews,
            uploadTime = video.uploadTime,
            isWatched = isWatched,
            imageLoader = imageLoader,
            playlistCode = if (hasMenu) null else video.videoCode,
            playlistSite = SiteType.PORNHOARDER,
        )
        if (hasMenu) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(6.dp)
                    .size(30.dp)
                    .background(Color.Black.copy(alpha = 0.62f), CircleShape)
                    .clickable { menuOpen = true },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Default.MoreVert,
                    contentDescription = stringResource(R.string.pornhoarder_card_options),
                    tint = Color.White,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }

    if (menuOpen) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { menuOpen = false },
            sheetState = sheetState,
        ) {
            Column(modifier = Modifier.padding(bottom = 24.dp)) {
                Text(
                    text = video.title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 2,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                )
                if (onToggleWatchlist != null) {
                    ListItem(
                        headlineContent = {
                            Text(
                                stringResource(
                                    if (actions.inWatchlist) R.string.pornhoarder_remove_from_watchlist
                                    else R.string.pornhoarder_add_to_watchlist
                                )
                            )
                        },
                        leadingContent = {
                            Icon(
                                imageVector = if (actions.inWatchlist) Icons.Filled.Bookmark
                                else Icons.Filled.BookmarkBorder,
                                contentDescription = null,
                            )
                        },
                        modifier = Modifier.clickable {
                            menuOpen = false
                            onToggleWatchlist()
                        },
                    )
                }
                if (onToggleFavourite != null) {
                    ListItem(
                        headlineContent = {
                            Text(
                                stringResource(
                                    if (actions.favourite) R.string.pornhoarder_remove_from_favourites
                                    else R.string.pornhoarder_add_to_favourites
                                )
                            )
                        },
                        leadingContent = {
                            Icon(
                                imageVector = if (actions.favourite) Icons.Filled.Favorite
                                else Icons.Filled.FavoriteBorder,
                                contentDescription = null,
                            )
                        },
                        modifier = Modifier.clickable {
                            menuOpen = false
                            onToggleFavourite()
                        },
                    )
                }
            }
        }
    }
}
