package com.yenaly.han1meviewer.SitesHub.PimpBunny.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import com.yenaly.han1meviewer.SitesHub.PimpBunny.common.PimpBunnyConstants
import com.yenaly.han1meviewer.ui.component.SiteBackButton
import com.yenaly.han1meviewer.ui.component.SiteChipRow
import com.yenaly.han1meviewer.ui.component.SitePullToRefresh
import com.yenaly.han1meviewer.ui.component.SiteScrollToTopButton
import com.yenaly.han1meviewer.ui.component.SiteListScaffold

@Composable
fun PimpBunnyListScreen(
    title: String,
    path: String,
    onBack: () -> Unit,
    onNavigateToVideo: (String) -> Unit,
    viewModel: PimpBunnyListViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    val basePath = remember(path) { path.substringBefore('?') }
    val sortable = PimpBunnyConstants.isSortable(basePath)
    var sortKey by rememberSaveable(path) {
        mutableStateOf(
            (PimpBunnyConstants.ORDERS.firstOrNull { path.endsWith(it.path) }
                ?: PimpBunnyConstants.ORDERS.first()).key
        )
    }
    val sort = PimpBunnyConstants.ORDERS.first { it.key == sortKey }

    LaunchedEffect(path, sortKey) {
        viewModel.setSource(PimpBunnyListSource.Path(if (sortable) basePath + sort.path else path))
    }

    SiteListScaffold(
        title = title,
        onBack = onBack,
        loading = state.isLoading,
        onRefresh = { viewModel.refresh() },
    ) { gridState ->
        PimpBunnyVideoGrid(
            header = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.profile?.let { PimpBunnyProfileHeader(it) }
                    if (sortable) {
                        SiteChipRow(
                            options = PimpBunnyConstants.ORDERS,
                            selected = sort,
                            label = { it.title },
                            onSelect = { sortKey = it.key },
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
}
