package com.yenaly.han1meviewer.SitesHub.JavMost.ui.home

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
import com.yenaly.han1meviewer.SitesHub.JavMost.common.JavMostConstants
import com.yenaly.han1meviewer.ui.component.SiteBarIconButton
import com.yenaly.han1meviewer.ui.component.SiteChipRow
import com.yenaly.han1meviewer.ui.component.SiteSearchTopBar

@Composable
fun JavMostHomeScreen(
    onNavigateToVideo: (String) -> Unit,
    onNavigateToSearch: (String?) -> Unit,
    onNavigateToHistory: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: JavMostListViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var selectedKey by rememberSaveable { mutableStateOf(JavMostConstants.SECTIONS.first().key) }
    val selected = JavMostConstants.SECTIONS.first { it.key == selectedKey }

    LaunchedEffect(selectedKey) {
        viewModel.setSource(JavMostSource.Listing(selected.type, selected.group))
    }

    SiteHomeScaffold(
        site = com.yenaly.han1meviewer.SiteType.JAVMOST,
        hint = stringResource(R.string.javmost_search_hint),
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
        JavMostVideoGrid(

            header = {
                SiteChipRow(
                    options = JavMostConstants.SECTIONS,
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
            onOpenVideo = onNavigateToVideo,
        )
    }
}
