package com.yenaly.han1meviewer.SitesHub.PornOne.ui.home

import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.People
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SitesHub.PornOne.common.PornOneConstants
import com.yenaly.han1meviewer.SitesHub.PornOne.common.PornOneSettings
import com.yenaly.han1meviewer.ui.component.SiteBarIconButton
import com.yenaly.han1meviewer.ui.component.SiteChipRow
import com.yenaly.han1meviewer.ui.component.SiteHomeScaffold
import com.yenaly.han1meviewer.ui.component.SitePullToRefresh
import com.yenaly.han1meviewer.ui.component.SiteScrollToTopButton

@Composable
fun PornOneHomeScreen(
    onNavigateToVideo: (String) -> Unit,
    onNavigateToSearch: (String?) -> Unit,
    onNavigateToHistory: () -> Unit,
    onNavigateToShorts: () -> Unit,
    onNavigateToEntities: (PornOneConstants.EntityKind) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: PornOneListViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val sections = remember { PornOneSettings.visibleSections() }
    var sectionKey by rememberSaveable { mutableStateOf(sections.first().key) }
    val section = sections.firstOrNull { it.key == sectionKey } ?: sections.first()

    LaunchedEffect(section.key) {
        viewModel.setSource(PornOneListSource.Path(section.path))
    }

    SiteHomeScaffold(
        site = com.yenaly.han1meviewer.SiteType.PORNONE,
        hint = stringResource(R.string.pornone_search_hint),
        onSearchClick = { onNavigateToSearch(null) },
        loading = state.isLoading,
        onRefresh = { viewModel.refresh() },
        modifier = modifier,
        action = {
            Row {
                SiteBarIconButton(
                    imageVector = Icons.Default.PlayCircle,
                    contentDescription = stringResource(R.string.pornone_shorts),
                    onClick = onNavigateToShorts,
                )
                SiteBarIconButton(
                    imageVector = Icons.Default.People,
                    contentDescription = stringResource(R.string.pornone_models),
                    onClick = { onNavigateToEntities(PornOneConstants.EntityKind.MODELS) },
                )
                SiteBarIconButton(
                    imageVector = Icons.Default.Category,
                    contentDescription = stringResource(R.string.pornone_categories),
                    onClick = { onNavigateToEntities(PornOneConstants.EntityKind.CATEGORIES) },
                )
                SiteBarIconButton(
                    imageVector = Icons.Default.History,
                    contentDescription = stringResource(R.string.watch_history),
                    onClick = onNavigateToHistory,
                )
            }
        },
    ) { gridState ->
        PornOneVideoGrid(
            header = {
                Column {
                    if (sections.size > 1) {
                        SiteChipRow(
                            options = sections,
                            selected = section,
                            label = { it.title },
                            onSelect = { sectionKey = it.key },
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
