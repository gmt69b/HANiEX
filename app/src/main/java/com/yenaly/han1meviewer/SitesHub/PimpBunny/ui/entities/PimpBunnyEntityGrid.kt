package com.yenaly.han1meviewer.SitesHub.PimpBunny.ui.entities

import com.yenaly.han1meviewer.ui.component.rememberTermPins
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SitesHub.PimpBunny.common.PimpBunnyImageLoader
import com.yenaly.han1meviewer.SitesHub.PimpBunny.data.model.PimpBunnyEntity
import com.yenaly.han1meviewer.ui.component.SiteEmptyContent
import com.yenaly.han1meviewer.ui.component.SiteErrorContent
import com.yenaly.han1meviewer.ui.component.SiteLoadingContent
import com.yenaly.han1meviewer.ui.component.SiteVideoCard
import com.yenaly.han1meviewer.ui.screen.rememberVideoGridColumns
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter

@Composable
fun PimpBunnyEntityGrid(
    state: PimpBunnyEntityUiState,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
    onOpen: (PimpBunnyEntity) -> Unit,
    modifier: Modifier = Modifier,
    emptyHint: String = stringResource(R.string.pimpbunny_nothing_here),
    pinScope: String = "PimpBunny:entities",
    gridState: LazyGridState = rememberLazyGridState(),
    aspectRatio: Float = 1f,
) {
    val imageLoader = PimpBunnyImageLoader.get(LocalContext.current)
    if (state.items.isEmpty()) {
        Box(modifier = modifier.fillMaxSize()) {
            when {
                state.isLoading -> SiteLoadingContent()
                state.error != null -> SiteErrorContent(message = state.error, onRetry = onRetry)
                else -> SiteEmptyContent(hint = emptyHint)
            }
        }
        return
    }
    val nearEnd by remember(gridState) {
        derivedStateOf {
            val info = gridState.layoutInfo
            val last = info.visibleItemsInfo.lastOrNull()?.index ?: 0
            info.totalItemsCount > 0 && last >= info.totalItemsCount - 6
        }
    }
    LaunchedEffect(gridState, state.items.size) {
        snapshotFlow { nearEnd }
            .distinctUntilChanged()
            .filter { it }
            .collect { onLoadMore() }
    }
    val pins = rememberTermPins(pinScope)
    val orderedItems = remember(pins, state.items) { pins.order(state.items) { it.path } }
    LazyVerticalGrid(
        columns = GridCells.Fixed(rememberVideoGridColumns()),
        state = gridState,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(orderedItems, key = { it.path }) { entity ->
            SiteVideoCard(
                title = entity.title,
                coverUrl = entity.coverUrl,
                onClick = { onOpen(entity) },
                onLongClick = { pins.toggle(entity.path) },
                isPinned = pins.isPinned(entity.path),
                aspectRatio = aspectRatio,
                subtitle = entity.videos.takeIf { it.isNotBlank() },
                views = entity.views.takeIf { it.isNotBlank() },
                imageLoader = imageLoader,
            )
        }
        if (state.isLoadingMore) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    contentAlignment = Alignment.Center,
                ) { CircularProgressIndicator() }
            }
        }
    }
}
