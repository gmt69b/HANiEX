package com.yenaly.han1meviewer.SitesHub.Balbums.ui.home

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import com.yenaly.han1meviewer.SitesHub.Balbums.common.BalbumsConstants
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.ui.component.SiteBarIconButton
import com.yenaly.han1meviewer.ui.component.SiteChipRow
import com.yenaly.han1meviewer.ui.component.SiteHomeScaffold
import com.yenaly.han1meviewer.ui.component.SitePullToRefresh
import com.yenaly.han1meviewer.ui.component.SiteScrollToTopButton

private data class HomeTab(
    val key: String,
    val title: String,
    val source: (lapse: String) -> BalbumsSource,
    val hasLapse: Boolean = false,
)

private val HOME_TABS: List<HomeTab> = buildList {
    BalbumsConstants.Sort.entries.forEach { sort ->
        add(HomeTab("sort_${sort.key}", sort.title, { BalbumsSource.Browse(sort = sort) }))
    }
    BalbumsConstants.LiveKind.entries.forEach { kind ->
        add(HomeTab("live_${kind.key}", kind.title, { BalbumsSource.Live(kind) }))
    }
    BalbumsConstants.TopKind.entries.forEach { kind ->
        add(HomeTab("top_${kind.path}", kind.title, { lapse -> BalbumsSource.Top(kind, lapse) }, hasLapse = true))
    }
}

@Composable
fun BalbumsHomeScreen(
    onNavigateToItem: (String) -> Unit,
    onNavigateToSearch: (String?) -> Unit,
    onNavigateToHistory: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: BalbumsListViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var selectedKey by rememberSaveable { mutableStateOf(HOME_TABS.first().key) }
    var lapse by rememberSaveable { mutableStateOf(BalbumsConstants.LAPSES.first().first) }
    val selected = HOME_TABS.firstOrNull { it.key == selectedKey } ?: HOME_TABS.first()

    LaunchedEffect(selectedKey, lapse) { viewModel.setSource(selected.source(lapse)) }

    SiteHomeScaffold(
        site = SiteType.BALBUMS,
        hint = stringResource(R.string.balbums_search_hint),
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
        BalbumsItemGrid(
            header = {
                Column {
                    SiteChipRow(
                        options = HOME_TABS,
                        selected = selected,
                        label = { it.title },
                        onSelect = { selectedKey = it.key },
                        key = { it.key },
                        horizontalPadding = 0.dp,
                    )
                    if (selected.hasLapse) {
                        SiteChipRow(
                            options = BalbumsConstants.LAPSES,
                            selected = BalbumsConstants.LAPSES.first { it.first == lapse },
                            label = { it.second },
                            onSelect = { lapse = it.first },
                            key = { it.first },
                            horizontalPadding = 0.dp,
                        )
                    }
                }
            },
            state = state,
            gridState = gridState,
            onRetry = { viewModel.refresh() },
            onLoadMore = { viewModel.loadMore() },
            onOpen = onNavigateToItem,
        )
    }
}
