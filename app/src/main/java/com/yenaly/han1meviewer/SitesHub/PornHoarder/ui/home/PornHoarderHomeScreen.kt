package com.yenaly.han1meviewer.SitesHub.PornHoarder.ui.home

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.SitesHub.PornHoarder.common.PornHoarderConstants
import com.yenaly.han1meviewer.SitesHub.PornHoarder.common.PornHoarderSettings
import com.yenaly.han1meviewer.SitesHub.PornHoarder.ui.settings.PornHoarderOrientationButton
import com.yenaly.han1meviewer.ui.component.GlobalToasts
import com.yenaly.han1meviewer.ui.component.SiteBarIconButton
import com.yenaly.han1meviewer.ui.component.SiteChipRow
import com.yenaly.han1meviewer.ui.component.SiteHomeScaffold

@Composable
fun PornHoarderHomeScreen(
    onNavigateToVideo: (String) -> Unit,
    onNavigateToSearch: (String?) -> Unit,
    onNavigateToHistory: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: PornHoarderListViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val sections = remember(PornHoarderConstants.BASE_URL) {
        PornHoarderSettings.visibleSections()
    }
    var sectionKey by rememberSaveable { mutableStateOf(sections.first().key) }
    val section = sections.firstOrNull { it.key == sectionKey } ?: sections.first()
    val orientationEpoch by PornHoarderSettings.orientationEpoch.collectAsStateWithLifecycle()
    var loadedOrientationEpoch by remember { mutableStateOf(-1) }

    LaunchedEffect(section.key, orientationEpoch) {
        val force = loadedOrientationEpoch != orientationEpoch
        loadedOrientationEpoch = orientationEpoch
        viewModel.setSource(PornHoarderListSource.Path(section.path), force = force)
    }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { GlobalToasts.show(it) }
    }

    SiteHomeScaffold(
        site = SiteType.PORNHOARDER,
        hint = stringResource(R.string.pornhoarder_search_hint),
        onSearchClick = { onNavigateToSearch(null) },
        loading = state.isLoading,
        onRefresh = { viewModel.refresh() },
        modifier = modifier,
        action = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                PornHoarderOrientationButton()
                SiteBarIconButton(
                    imageVector = Icons.Default.History,
                    contentDescription = stringResource(R.string.watch_history),
                    onClick = onNavigateToHistory,
                )
            }
        },
    ) { gridState ->
        PornHoarderVideoGrid(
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
