package com.yenaly.han1meviewer.SitesHub.CamCaps.ui.home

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
import com.yenaly.han1meviewer.SitesHub.CamCaps.common.CamCapsConstants
import com.yenaly.han1meviewer.ui.component.SiteBackButton
import com.yenaly.han1meviewer.ui.component.SiteChipRow
import com.yenaly.han1meviewer.ui.component.SitePullToRefresh
import com.yenaly.han1meviewer.ui.component.SiteScrollToTopButton
import com.yenaly.han1meviewer.ui.component.SiteListScaffold

@Composable
fun CamCapsListScreen(
    title: String,
    path: String,
    onBack: () -> Unit,
    onNavigateToVideo: (String) -> Unit,
    viewModel: CamCapsListViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var sortKey by rememberSaveable { mutableStateOf(CamCapsConstants.ORDERS.first().key) }
    val sorted = path.trim('/') !in CamCapsConstants.SECTIONS.map { it.path.trim('/') }
    val sort = if (sorted) CamCapsConstants.ORDERS.first { it.key == sortKey }
    else CamCapsConstants.ORDERS.first()

    LaunchedEffect(path, sortKey) {
        viewModel.setSource(CamCapsListSource.Path(path.trimEnd('/') + sort.path))
    }

    SiteListScaffold(
        title = title,
        onBack = onBack,
        loading = state.isLoading,
        onRefresh = { viewModel.refresh() },
    ) { gridState ->
        CamCapsVideoGrid(
            header = if (sorted) {
                {
                    SiteChipRow(
                        options = CamCapsConstants.ORDERS,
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
