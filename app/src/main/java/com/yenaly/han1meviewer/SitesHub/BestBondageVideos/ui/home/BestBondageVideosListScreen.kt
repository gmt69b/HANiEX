package com.yenaly.han1meviewer.SitesHub.BestBondageVideos.ui.home

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.yenaly.han1meviewer.ui.component.SiteBackButton
import com.yenaly.han1meviewer.ui.component.SitePullToRefresh
import com.yenaly.han1meviewer.ui.component.SiteScrollToTopButton
import com.yenaly.han1meviewer.ui.component.SiteListScaffold

@Composable
fun BestBondageVideosListScreen(
    title: String,
    path: String,
    onBack: () -> Unit,
    onNavigateToVideo: (String) -> Unit,
    viewModel: BestBondageVideosListViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(path) {
        viewModel.setSource(BestBondageVideosListSource.Path(path.trimEnd('/')))
    }

    SiteListScaffold(
        title = title,
        onBack = onBack,
        loading = state.isLoading,
        onRefresh = { viewModel.refresh() },
    ) { gridState ->
        BestBondageVideosVideoGrid(
            state = state,
            gridState = gridState,
            onRetry = { viewModel.refresh() },
            onLoadMore = { viewModel.loadMore() },
            onOpenVideo = onNavigateToVideo,
        )
    }
}
