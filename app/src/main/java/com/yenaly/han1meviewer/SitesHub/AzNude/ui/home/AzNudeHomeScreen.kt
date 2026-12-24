package com.yenaly.han1meviewer.SitesHub.AzNude.ui.home

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Category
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
import com.yenaly.han1meviewer.SitesHub.AzNude.common.AzNudeConstants
import com.yenaly.han1meviewer.SitesHub.AzNude.common.AzNudeSettings
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.ui.component.SiteBarIconButton
import com.yenaly.han1meviewer.ui.component.SiteChipRow
import com.yenaly.han1meviewer.ui.component.SiteHomeScaffold
import com.yenaly.han1meviewer.ui.component.SitePullToRefresh
import com.yenaly.han1meviewer.ui.component.SiteScrollToTopButton

@Composable
fun AzNudeHomeScreen(
    onNavigateToVideo: (String) -> Unit,
    onNavigateToEntity: (title: String, path: String) -> Unit,
    onNavigateToSearch: (String?) -> Unit,
    onNavigateToHistory: () -> Unit,
    onNavigateToCategories: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AzNudeListViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val sections = remember { AzNudeSettings.visibleSections() }
    var sectionKey by rememberSaveable { mutableStateOf(sections.first().key) }
    var filterKey by rememberSaveable { mutableStateOf("") }
    val section = sections.firstOrNull { it.key == sectionKey } ?: sections.first()

    val filters = if (section.key == "home") emptyList() else AzNudeConstants.ORDERS
    val filter = filters.firstOrNull { it.key == filterKey } ?: filters.firstOrNull()

    LaunchedEffect(section.key, filter?.key) {
        viewModel.setSource(AzNudeListSource.Path(section.path + filter?.path.orEmpty()))
    }

    SiteHomeScaffold(
        site = com.yenaly.han1meviewer.SiteType.AZNUDE,
        hint = stringResource(R.string.aznude_search_hint),
        onSearchClick = { onNavigateToSearch(null) },
        loading = state.isLoading,
        onRefresh = { viewModel.refresh() },
        modifier = modifier,
        action = {
            SiteBarIconButton(
                imageVector = Icons.Default.Category,
                contentDescription = stringResource(R.string.aznude_categories),
                onClick = onNavigateToCategories,
            )
            SiteBarIconButton(
                imageVector = Icons.Default.History,
                contentDescription = stringResource(R.string.watch_history),
                onClick = onNavigateToHistory,
            )
        },
    ) { gridState ->
        AzNudeVideoGrid(
            header = {
                Column {
                    if (sections.size > 1) {
                        SiteChipRow(
                            options = sections,
                            selected = section,
                            label = { it.title },
                            onSelect = {
                                sectionKey = it.key
                                filterKey = ""
                            },
                            key = { it.key },
                            horizontalPadding = 0.dp,
                        )
                    }
                    if (filters.isNotEmpty() && filter != null) {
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
            onOpenEntity = onNavigateToEntity,
        )
    }
}
