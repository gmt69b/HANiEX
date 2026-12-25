package com.yenaly.han1meviewer.SitesHub.LatestLeaks.ui.search

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.SitesHub.LatestLeaks.common.LatestLeaksConstants
import com.yenaly.han1meviewer.SitesHub.LatestLeaks.ui.home.LatestLeaksListSource
import com.yenaly.han1meviewer.SitesHub.LatestLeaks.ui.home.LatestLeaksListViewModel
import com.yenaly.han1meviewer.SitesHub.LatestLeaks.ui.home.LatestLeaksVideoGrid
import com.yenaly.han1meviewer.ui.component.SiteSimpleSearchScreen

@Composable
fun LatestLeaksSearchScreen(
    initialQuery: String?,
    onBack: () -> Unit,
    onNavigateToVideo: (String) -> Unit,
    viewModel: LatestLeaksListViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    SiteSimpleSearchScreen(
        site = SiteType.LATESTLEAKS,
        initialQuery = initialQuery,
        hint = stringResource(R.string.latestleaks_search_hint),
        prompt = stringResource(R.string.latestleaks_search_prompt),
        onBack = onBack,
        onSearch = { submitted, clear ->
            val code = LatestLeaksConstants.parseVideoReference(submitted)
            if (code != null) {
                onNavigateToVideo(code)
                clear()
            } else {
                viewModel.setSource(LatestLeaksListSource.Search(submitted))
            }
        },
    ) {
        LatestLeaksVideoGrid(
            state = state,
            onRetry = { viewModel.refresh() },
            onLoadMore = { viewModel.loadMore() },
            onOpenVideo = onNavigateToVideo,
            emptyHint = stringResource(R.string.latestleaks_no_results),
        )
    }
}
