package com.yenaly.han1meviewer.SitesHub.PimpBunny.ui.search

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.SitesHub.PimpBunny.common.PimpBunnyConstants
import com.yenaly.han1meviewer.SitesHub.PimpBunny.ui.home.PimpBunnyListSource
import com.yenaly.han1meviewer.SitesHub.PimpBunny.ui.home.PimpBunnyListViewModel
import com.yenaly.han1meviewer.SitesHub.PimpBunny.ui.home.PimpBunnyVideoGrid
import com.yenaly.han1meviewer.ui.component.SiteSimpleSearchScreen

@Composable
fun PimpBunnySearchScreen(
    initialQuery: String?,
    onBack: () -> Unit,
    onNavigateToVideo: (String) -> Unit,
    viewModel: PimpBunnyListViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    SiteSimpleSearchScreen(
        site = SiteType.PIMPBUNNY,
        initialQuery = initialQuery,
        hint = stringResource(R.string.pimpbunny_search_hint),
        prompt = stringResource(R.string.pimpbunny_search_prompt),
        onBack = onBack,
        onSearch = { submitted, clear ->
            val code = PimpBunnyConstants.parseVideoReference(submitted)
            if (code != null) {
                onNavigateToVideo(code)
                clear()
            } else {
                viewModel.setSource(PimpBunnyListSource.Search(submitted))
            }
        },
    ) {
        PimpBunnyVideoGrid(
            state = state,
            onRetry = { viewModel.refresh() },
            onLoadMore = { viewModel.loadMore() },
            onOpenVideo = onNavigateToVideo,
            emptyHint = stringResource(R.string.pimpbunny_no_results),
        )
    }
}
