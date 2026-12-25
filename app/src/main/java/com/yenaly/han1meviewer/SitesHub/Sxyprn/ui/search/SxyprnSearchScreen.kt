package com.yenaly.han1meviewer.SitesHub.Sxyprn.ui.search

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.SitesHub.Sxyprn.common.SxyprnConstants
import com.yenaly.han1meviewer.SitesHub.Sxyprn.ui.home.SxyprnListSource
import com.yenaly.han1meviewer.SitesHub.Sxyprn.ui.home.SxyprnListViewModel
import com.yenaly.han1meviewer.SitesHub.Sxyprn.ui.home.SxyprnVideoGrid
import com.yenaly.han1meviewer.ui.component.SiteSimpleSearchScreen

@Composable
fun SxyprnSearchScreen(
    initialQuery: String?,
    onBack: () -> Unit,
    onNavigateToVideo: (String) -> Unit,
    viewModel: SxyprnListViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    SiteSimpleSearchScreen(
        site = SiteType.SXYPRN,
        initialQuery = initialQuery,
        hint = stringResource(R.string.sxyprn_search_hint),
        prompt = stringResource(R.string.sxyprn_search_prompt),
        onBack = onBack,
        onSearch = { submitted, clear ->
            val code = SxyprnConstants.parseVideoReference(submitted)
            if (code != null) {
                onNavigateToVideo(code)
                clear()
            } else {
                viewModel.setSource(SxyprnListSource.Search(submitted))
            }
        },
    ) {
        SxyprnVideoGrid(
            state = state,
            onRetry = { viewModel.refresh() },
            onLoadMore = { viewModel.loadMore() },
            onOpenVideo = onNavigateToVideo,
            emptyHint = stringResource(R.string.sxyprn_no_results),
        )
    }
}
