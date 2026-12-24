package com.yenaly.han1meviewer.SitesHub.Cosplayboobs.ui.home

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.yenaly.han1meviewer.SitesHub.Cosplayboobs.common.CosplayboobsConstants
import com.yenaly.han1meviewer.SitesHub.Cosplayboobs.data.model.CosplayboobsTerm
import com.yenaly.han1meviewer.SitesHub.Cosplayboobs.ui.list.CosplayboobsCardGrid
import com.yenaly.han1meviewer.SitesHub.Cosplayboobs.ui.list.CosplayboobsListViewModel
import com.yenaly.han1meviewer.SitesHub.Cosplayboobs.ui.list.CosplayboobsSource
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.ui.component.SiteBarIconButton
import com.yenaly.han1meviewer.ui.component.SiteChipRow
import com.yenaly.han1meviewer.ui.component.SiteHomeScaffold
import com.yenaly.han1meviewer.ui.component.SitePullToRefresh
import com.yenaly.han1meviewer.ui.component.SiteScrollToTopButton

@Composable
fun CosplayboobsHomeScreen(
    onNavigateToPost: (String) -> Unit,
    onNavigateToSearch: (String?) -> Unit,
    onNavigateToHistory: () -> Unit,
    onNavigateToTerm: (CosplayboobsTerm) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: CosplayboobsListViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var selectedKey by rememberSaveable { mutableStateOf(CosplayboobsConstants.HOME_SECTIONS.first().key) }
    val selected = CosplayboobsConstants.HOME_SECTIONS.firstOrNull { it.key == selectedKey }
        ?: CosplayboobsConstants.HOME_SECTIONS.first()

    LaunchedEffect(selectedKey) {
        viewModel.setSource(CosplayboobsSource.Page(selected.path, selected.collectTerms))
    }

    SiteHomeScaffold(
        site = SiteType.COSPLAYBOOBS,
        hint = stringResource(R.string.cosplayboobs_search_hint),
        onSearchClick = { onNavigateToSearch(null) },
        loading = state.isLoading,
        onRefresh = { viewModel.refresh() },
        modifier = modifier,
        action = {
            SiteBarIconButton(
                imageVector = Icons.Default.History,
                contentDescription = stringResource(R.string.watch_history),
                onClick = onNavigateToHistory,
            )
        },
    ) { gridState ->
        CosplayboobsCardGrid(
            header = {
                SiteChipRow(
                    options = CosplayboobsConstants.HOME_SECTIONS,
                    selected = selected,
                    label = { it.title },
                    onSelect = { selectedKey = it.key },
                    key = { it.key },
                    horizontalPadding = 0.dp,
                )
            },
            state = state,
            gridState = gridState,
            onRetry = { viewModel.refresh() },
            onLoadMore = { viewModel.loadMore() },
            onOpenPost = onNavigateToPost,
            onOpenTerm = onNavigateToTerm,
        )
    }
}
