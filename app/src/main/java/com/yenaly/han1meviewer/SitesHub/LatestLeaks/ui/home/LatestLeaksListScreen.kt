package com.yenaly.han1meviewer.SitesHub.LatestLeaks.ui.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yenaly.han1meviewer.ui.component.SiteListScaffold

@Composable
fun LatestLeaksListScreen(
    title: String,
    path: String,
    onBack: () -> Unit,
    onNavigateToVideo: (String) -> Unit,
    viewModel: LatestLeaksListViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(path) {
        viewModel.setSource(LatestLeaksListSource.Path(path))
    }

    SiteListScaffold(
        title = title,
        onBack = onBack,
        loading = state.isLoading,
        onRefresh = { viewModel.refresh() },
    ) { gridState ->
        LatestLeaksVideoGrid(
            state = state,
            gridState = gridState,
            onRetry = { viewModel.refresh() },
            onLoadMore = { viewModel.loadMore() },
            onOpenVideo = onNavigateToVideo,
        )
    }
}
