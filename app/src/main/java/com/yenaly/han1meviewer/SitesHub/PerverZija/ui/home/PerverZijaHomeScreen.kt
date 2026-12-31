package com.yenaly.han1meviewer.SitesHub.PerverZija.ui.home

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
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
import com.yenaly.han1meviewer.SitesHub.PerverZija.common.PerverZijaConstants
import com.yenaly.han1meviewer.SitesHub.PerverZija.common.PerverZijaSettings
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.ui.component.SiteBarIconButton
import com.yenaly.han1meviewer.ui.component.SiteChipRow
import com.yenaly.han1meviewer.ui.component.SiteHomeTopBar
import com.yenaly.han1meviewer.ui.component.SitePullToRefresh
import com.yenaly.han1meviewer.ui.component.SiteScrollToTopButton

@Composable
fun PerverZijaHomeScreen(
    onNavigateToVideo: (String) -> Unit,
    onNavigateToSearch: (String?) -> Unit,
    onNavigateToHistory: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: PerverZijaListViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val sections = remember { PerverZijaSettings.visibleSections() }
    var sectionKey by rememberSaveable { mutableStateOf(sections.first().key) }
    var filterKey by rememberSaveable { mutableStateOf("") }
    val section = sections.firstOrNull { it.key == sectionKey } ?: sections.first()
    val filters = PerverZijaConstants.SORTS
    val isRail = section.path in PerverZijaConstants.RAILS
    val filter = filters.firstOrNull { it.key == filterKey } ?: filters.first()

    LaunchedEffect(section.key, filter.key) {
        viewModel.setSource(PerverZijaSource.Path(if (isRail) section.path else section.path + filter.path))
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            SiteHomeTopBar(
                site = com.yenaly.han1meviewer.SiteType.PERVERZIJA,
                hint = stringResource(R.string.perverzija_search_hint),
                onSearchClick = { onNavigateToSearch(null) },
                action = {
                    SiteBarIconButton(
                        imageVector = Icons.Default.History,
                        contentDescription = stringResource(R.string.watch_history),
                        onClick = onNavigateToHistory,
                    )
                },
            )
        },
    ) { padding ->
        val gridState = androidx.compose.foundation.lazy.grid.rememberLazyGridState()
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            SitePullToRefresh(
                loading = state.isLoading,
                onRefresh = { viewModel.refresh() },
                modifier = Modifier.fillMaxSize(),
            ) {
                PerverZijaVideoGrid(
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
                            if (filters.isNotEmpty() && !isRail) {
                                SiteChipRow(
                                    options = filters,
                                    selected = filter,
                                    label = { it.title },
                                    onSelect = { filterKey = it.key },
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
            SiteScrollToTopButton(gridState)
        }
    }
}

@Composable
internal fun browseLabel(kind: PerverZijaConstants.EntityKind): String = stringResource(
    when (kind) {
        PerverZijaConstants.EntityKind.STUDIOS -> R.string.perverzija_studios
        PerverZijaConstants.EntityKind.STARS -> R.string.perverzija_stars
        PerverZijaConstants.EntityKind.TAGS -> R.string.perverzija_tags
    }
)
