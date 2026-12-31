package com.yenaly.han1meviewer.SitesHub.PerverZija.ui.home

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.yenaly.han1meviewer.SitesHub.PerverZija.common.PerverZijaConstants
import com.yenaly.han1meviewer.ui.component.SiteBackButton
import com.yenaly.han1meviewer.ui.component.SiteChipRow
import com.yenaly.han1meviewer.ui.component.SitePullToRefresh
import com.yenaly.han1meviewer.ui.component.SiteScrollToTopButton
import com.yenaly.han1meviewer.ui.component.SiteListScaffold

@Composable
fun PerverZijaListScreen(
    title: String,
    path: String,
    onBack: () -> Unit,
    onNavigateToVideo: (String) -> Unit,
    viewModel: PerverZijaListViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var sortKey by rememberSaveable { mutableStateOf(PerverZijaConstants.SORTS.first().key) }
    val sort = PerverZijaConstants.SORTS.first { it.key == sortKey }

    // Carousels and already sorted lists (Most Popular) take no sort option.
    val sortable = path !in PerverZijaConstants.RAILS && '?' !in path

    LaunchedEffect(path, sortKey) {
        val target = if (sortable) path.trimEnd('/') + sort.path else path
        viewModel.setSource(PerverZijaSource.Path(target))
    }

    SiteListScaffold(
        title = title,
        onBack = onBack,
        loading = state.isLoading,
        onRefresh = { viewModel.refresh() },
    ) { gridState ->
        PerverZijaVideoGrid(
            header = {
                if (sortable) {
                    SiteChipRow(
                        options = PerverZijaConstants.SORTS,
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
}
