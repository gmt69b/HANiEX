package com.yenaly.han1meviewer.SitesHub.JavDock.ui.home

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.yenaly.han1meviewer.SitesHub.JavDock.common.JavDockConstants
import com.yenaly.han1meviewer.ui.component.SiteBackButton
import com.yenaly.han1meviewer.ui.component.SiteChipRow
import com.yenaly.han1meviewer.ui.component.SitePullToRefresh
import com.yenaly.han1meviewer.ui.component.SiteScrollToTopButton
import com.yenaly.han1meviewer.ui.component.SiteListScaffold

@Composable
fun JavDockListScreen(
    title: String,
    path: String,
    onBack: () -> Unit,
    onNavigateToVideo: (String) -> Unit,
    viewModel: JavDockListViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    val basePath = remember(path) { JavDockConstants.cleanPath(path) }
    var sortKey by rememberSaveable(path) {
        mutableStateOf(JavDockConstants.orderOf(basePath).key)
    }
    val sort = JavDockConstants.ORDERS.first { it.key == sortKey }

    LaunchedEffect(basePath, sortKey) {
        viewModel.setSource(JavDockListSource.Path(JavDockConstants.withOrder(basePath, sort)))
    }

    SiteListScaffold(
        title = title,
        onBack = onBack,
        loading = state.isLoading,
        onRefresh = { viewModel.refresh() },
    ) { gridState ->
        JavDockVideoGrid(
            header = {
                SiteChipRow(
                    options = JavDockConstants.ORDERS,
                    selected = sort,
                    label = { it.title },
                    onSelect = { sortKey = it.key },
                    key = { it.key },
                    horizontalPadding = 0.dp,
                )
            },
            state = state,
            gridState = gridState,
            onRetry = { viewModel.refresh() },
            onLoadMore = { viewModel.loadMore() },
            onOpenVideo = onNavigateToVideo,
        )
    }
}
