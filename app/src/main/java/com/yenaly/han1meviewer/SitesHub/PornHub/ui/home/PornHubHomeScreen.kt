package com.yenaly.han1meviewer.SitesHub.PornHub.ui.home

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SitesHub.PornHub.common.PornHubSettings
import com.yenaly.han1meviewer.ui.component.SiteBarIconButton
import com.yenaly.han1meviewer.ui.component.SiteChipRow
import com.yenaly.han1meviewer.ui.component.SiteHomeTopBar
import com.yenaly.han1meviewer.ui.component.SitePullToRefresh
import com.yenaly.han1meviewer.ui.component.SiteScrollToTopButton

@Composable
fun PornHubHomeScreen(
    onNavigateToVideo: (String) -> Unit,
    onNavigateToSearch: (String?) -> Unit,
    onNavigateToHistory: () -> Unit,
    onNavigateToCategories: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: PornHubListViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val sections = remember { PornHubSettings.visibleSections() }
    var sectionKey by rememberSaveable { mutableStateOf(sections.first().key) }
    val section = sections.firstOrNull { it.key == sectionKey } ?: sections.first()

    LaunchedEffect(section.key) {
        viewModel.setSource(PornHubListSource.Path(section.path))
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            SiteHomeTopBar(
                site = com.yenaly.han1meviewer.SiteType.PORNHUB,
                hint = stringResource(R.string.pornhub_search_hint),
                onSearchClick = { onNavigateToSearch(null) },
                action = {
                    Row {
                        SiteBarIconButton(
                            imageVector = Icons.Default.Category,
                            contentDescription = stringResource(R.string.pornhub_categories),
                            onClick = onNavigateToCategories,
                        )
                        SiteBarIconButton(
                            imageVector = Icons.Default.History,
                            contentDescription = stringResource(R.string.watch_history),
                            onClick = onNavigateToHistory,
                        )
                    }
                },
            )
        },
    ) { padding ->
        val gridState = androidx.compose.foundation.lazy.grid.rememberLazyGridState()
        Box(
            modifier = modifier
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
                        Column {
                            if (sections.size > 1) {
                                SiteChipRow(
                                    options = sections,
                                    selected = section,
                                    label = { it.title },
                                    onSelect = { sectionKey = it.key },
                                    key = { it.key },
                                    horizontalPadding = 0.dp,
                                )
                            }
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
