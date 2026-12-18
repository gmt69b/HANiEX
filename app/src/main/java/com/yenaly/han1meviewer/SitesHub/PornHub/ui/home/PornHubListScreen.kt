package com.yenaly.han1meviewer.SitesHub.PornHub.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.yenaly.han1meviewer.SitesHub.PornHub.common.PornHubConstants
import com.yenaly.han1meviewer.SitesHub.PornHub.common.PornHubImageLoader
import com.yenaly.han1meviewer.ui.component.SiteBackButton
import com.yenaly.han1meviewer.ui.component.SiteChipRow
import com.yenaly.han1meviewer.ui.component.SitePullToRefresh
import com.yenaly.han1meviewer.ui.component.SiteScrollToTopButton
import com.yenaly.han1meviewer.ui.component.SiteTopAppBar

/**
 * A category (`/video?c=5`) or a performer / channel page (`/pornstar/name`), with sort chips.
 * Performer pages also show their avatar, name and stats above the grid.
 */
@Composable
fun PornHubListScreen(
    title: String,
    path: String,
    onBack: () -> Unit,
    onNavigateToVideo: (String) -> Unit,
    viewModel: PornHubListViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val sorts = remember(path) { PornHubConstants.sortOptionsFor(path) }
    var sortKey by rememberSaveable(path) { mutableStateOf(sorts.first().key) }
    val sort = sorts.firstOrNull { it.key == sortKey } ?: sorts.first()

    LaunchedEffect(path, sortKey) {
        viewModel.setSource(PornHubListSource.Browse(path, sort.param))
    }

    val shownTitle = state.profile?.name?.takeIf { it.isNotBlank() } ?: title

    Scaffold(
        topBar = {
            SiteTopAppBar(
                title = { Text(shownTitle, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = { SiteBackButton(onClick = onBack) },
            )
        },
    ) { padding ->
        val gridState = androidx.compose.foundation.lazy.grid.rememberLazyGridState()
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            SitePullToRefresh(
                loading = state.isLoading,
                onRefresh = { viewModel.refresh() },
                modifier = Modifier.fillMaxSize(),
            ) {
                PornHubVideoGrid(
                    header = {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            state.profile?.let { profile ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    if (profile.avatarUrl.isNotBlank()) {
                                        AsyncImage(
                                            model = profile.avatarUrl,
                                            imageLoader = PornHubImageLoader.get(LocalContext.current),
                                            contentDescription = null,
                                            modifier = Modifier.size(64.dp).clip(CircleShape),
                                        )
                                    }
                                    Column {
                                        Text(profile.name, style = MaterialTheme.typography.titleMedium)
                                        if (profile.stats.isNotEmpty()) {
                                            Text(
                                                profile.stats.joinToString("  ·  "),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }
                            }
                            SiteChipRow(
                                options = sorts,
                                selected = sort,
                                label = { it.title },
                                onSelect = { sortKey = it.key },
                                key = { it.key },
                                horizontalPadding = 0.dp,
                            )
                        }
                    },
                    state = state,
                    gridState = gridState,
                    onRetry = { viewModel.refresh() },
                    onLoadMore = { viewModel.loadMore() },
                    onOpenVideo = onNavigateToVideo,
                )
            }
            SiteScrollToTopButton(gridState)
        }
    }
}
