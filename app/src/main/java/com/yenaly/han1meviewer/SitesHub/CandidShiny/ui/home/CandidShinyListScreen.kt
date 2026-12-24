package com.yenaly.han1meviewer.SitesHub.CandidShiny.ui.home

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
import com.yenaly.han1meviewer.SitesHub.CandidShiny.common.CandidShinyConstants
import com.yenaly.han1meviewer.ui.component.SiteBackButton
import com.yenaly.han1meviewer.ui.component.SiteChipRow
import com.yenaly.han1meviewer.ui.component.SitePullToRefresh
import com.yenaly.han1meviewer.ui.component.SiteScrollToTopButton
import com.yenaly.han1meviewer.ui.component.SiteListScaffold

@Composable
fun CandidShinyListScreen(
    title: String,
    path: String,
    onBack: () -> Unit,
    onNavigateToVideo: (String) -> Unit,
    viewModel: CandidShinyListViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var sortKey by rememberSaveable { mutableStateOf(CandidShinyConstants.ORDERS.first().key) }
    val sorted = path.trim('/') !in CandidShinyConstants.SECTIONS.map { it.path.trim('/') }
    val sort = if (sorted) CandidShinyConstants.ORDERS.first { it.key == sortKey }
    else CandidShinyConstants.ORDERS.first()

    LaunchedEffect(path, sortKey) {
        viewModel.setSource(CandidShinyListSource.Path(path.trimEnd('/') + sort.path))
    }

    SiteListScaffold(
        title = title,
        onBack = onBack,
        loading = state.isLoading,
        onRefresh = { viewModel.refresh() },
    ) { gridState ->
        CandidShinyVideoGrid(
            header = if (sorted) {
                {
                    SiteChipRow(
                        options = CandidShinyConstants.ORDERS,
                        selected = sort,
                        label = { it.title },
                        onSelect = { sortKey = it.key },
                        key = { it.key },
                        horizontalPadding = 0.dp,
                    )
                }
            } else null,
            state = state,
            gridState = gridState,
            onRetry = { viewModel.refresh() },
            onLoadMore = { viewModel.loadMore() },
            onOpenVideo = onNavigateToVideo,
        )
    }
}
