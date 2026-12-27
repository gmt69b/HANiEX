package com.yenaly.han1meviewer.ui.component

import androidx.compose.foundation.layout.size
import com.yenaly.han1meviewer.ui.theme.SpacingNormal
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.yenaly.han1meviewer.ui.screen.rememberVideoGridColumns
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter

/** The video list every site shows: loading, error and empty states, paging and the grid. */
@Composable
fun <T : Any> SiteVideoGridLayout(
    items: List<T>,
    itemKey: (T) -> Any,
    isLoading: Boolean,
    isLoadingMore: Boolean,
    error: String?,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
    header: (@Composable () -> Unit)?,
    emptyHint: String,
    gridState: LazyGridState,
    modifier: Modifier = Modifier,
    columns: Int? = null,
    card: @Composable (T) -> Unit,
) {
    if (items.isEmpty()) {
        Column(modifier = modifier.fillMaxSize()) {
            if (header != null) {
                Box(modifier = Modifier.padding(start = SpacingNormal, end = SpacingNormal, top = SpacingNormal)) {
                    header()
                }
            }
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                when {
                    isLoading -> SiteLoadingContent()
                    error != null -> SiteErrorContent(message = error, onRetry = onRetry)
                    else -> SiteEmptyContent(hint = emptyHint)
                }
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
    val loadMore by rememberUpdatedState(onLoadMore)
    LaunchedEffect(gridState, items.size) {
        snapshotFlow { nearEnd }
            .distinctUntilChanged()
            .filter { it }
            .collect { loadMore() }
    }
    val defaultColumns = rememberVideoGridColumns()
    val resolvedColumns = columns ?: defaultColumns
    LazyVerticalGrid(
        columns = GridCells.Fixed(resolvedColumns),
        state = gridState,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(SpacingNormal),
        horizontalArrangement = Arrangement.spacedBy(SpacingNormal),
        verticalArrangement = Arrangement.spacedBy(SpacingNormal),
    ) {
        if (header != null) {
            item(span = { GridItemSpan(maxLineSpan) }) { header() }
        }
        items(items, key = itemKey) { card(it) }
        if (isLoadingMore) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    contentAlignment = Alignment.Center,
                ) { CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp) }
            }
        }
    }
}
