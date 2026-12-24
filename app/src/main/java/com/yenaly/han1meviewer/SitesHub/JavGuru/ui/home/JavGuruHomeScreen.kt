package com.yenaly.han1meviewer.SitesHub.JavGuru.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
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
import com.yenaly.han1meviewer.ui.component.SitePullToRefresh
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.ui.component.SiteHomeScaffold
import com.yenaly.han1meviewer.ui.component.SiteScrollToTopButton
import com.yenaly.han1meviewer.SitesHub.JavGuru.common.JavGuruConstants
import com.yenaly.han1meviewer.ui.component.SiteBarIconButton
import com.yenaly.han1meviewer.ui.component.SiteChipRow
import com.yenaly.han1meviewer.ui.component.SiteSearchTopBar

@Composable
fun JavGuruHomeScreen(
    onNavigateToVideo: (String) -> Unit,
    onNavigateToSearch: (String?) -> Unit,
    onNavigateToHistory: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: JavGuruListViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var selectedKey by rememberSaveable { mutableStateOf(JavGuruConstants.SECTIONS.first().key) }
    var sortKey by rememberSaveable { mutableStateOf(JavGuruConstants.SORTS.first().key) }
    val selected = JavGuruConstants.SECTIONS.first { it.key == selectedKey }
    val sort = JavGuruConstants.SORTS.first { it.key == sortKey }

    LaunchedEffect(selectedKey, sortKey) {
        viewModel.setSource(
            JavGuruSource.Listing(selected.path, if (selected.sortable) sort.query else "")
        )
    }

    SiteHomeScaffold(
        site = com.yenaly.han1meviewer.SiteType.JAVGURU,
        hint = stringResource(R.string.javguru_search_hint),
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
        JavGuruVideoGrid(

            header = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    SiteChipRow(
                        options = JavGuruConstants.SECTIONS,
                        selected = selected,
                        label = { it.title },
                        onSelect = { selectedKey = it.key },
                        key = { it.key },
                        horizontalPadding = 0.dp,
                    )
                    if (selected.sortable) {
                        SiteChipRow(
                            options = JavGuruConstants.SORTS,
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
