package com.yenaly.han1meviewer.SitesHub.PimpBunny.ui.entities

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SitesHub.PimpBunny.common.PimpBunnyConstants
import com.yenaly.han1meviewer.SitesHub.PimpBunny.data.model.PimpBunnyEntity
import com.yenaly.han1meviewer.ui.component.SiteBackButton
import com.yenaly.han1meviewer.ui.component.SitePullToRefresh
import com.yenaly.han1meviewer.ui.component.SiteScrollToTopButton
import com.yenaly.han1meviewer.ui.component.SiteTopAppBar

@Composable
fun PimpBunnyEntityScreen(
    kind: PimpBunnyConstants.EntityKind,
    onBack: () -> Unit,
    onOpen: (PimpBunnyEntity) -> Unit,
    viewModel: PimpBunnyEntityViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(kind) { viewModel.setSource(PimpBunnyEntitySource(kind)) }

    val title = when (kind) {
        PimpBunnyConstants.EntityKind.MODELS -> stringResource(R.string.pimpbunny_models)
        PimpBunnyConstants.EntityKind.CATEGORIES -> stringResource(R.string.pimpbunny_categories)
    }

    Scaffold(
        topBar = {
            SiteTopAppBar(
                title = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = { SiteBackButton(onClick = onBack) },
            )
        },
    ) { padding ->
        val gridState = rememberLazyGridState()
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            SitePullToRefresh(
                loading = state.isLoading,
                onRefresh = { viewModel.refresh() },
                modifier = Modifier.fillMaxSize(),
            ) {
                PimpBunnyEntityGrid(
                    state = state,
                    onRetry = { viewModel.refresh() },
                    onLoadMore = { viewModel.loadMore() },
                    onOpen = onOpen,
                    gridState = gridState,
                    pinScope = "PimpBunny:${kind.name}",
                    aspectRatio = if (kind == PimpBunnyConstants.EntityKind.MODELS) 500f / 632f else 1f,
                )
            }
            SiteScrollToTopButton(gridState)
        }
    }
}
