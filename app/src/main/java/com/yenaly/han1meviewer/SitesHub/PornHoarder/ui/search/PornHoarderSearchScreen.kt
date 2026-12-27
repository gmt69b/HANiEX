package com.yenaly.han1meviewer.SitesHub.PornHoarder.ui.search

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.SitesHub.PornHoarder.common.PornHoarderConstants
import com.yenaly.han1meviewer.SitesHub.PornHoarder.ui.home.PornHoarderListSource
import com.yenaly.han1meviewer.SitesHub.PornHoarder.ui.home.PornHoarderListViewModel
import com.yenaly.han1meviewer.SitesHub.PornHoarder.ui.home.PornHoarderVideoGrid
import com.yenaly.han1meviewer.ui.component.SiteSimpleSearchScreen

@Composable
fun PornHoarderSearchScreen(
    initialQuery: String?,
    onBack: () -> Unit,
    onNavigateToVideo: (String) -> Unit,
    viewModel: PornHoarderListViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    SiteSimpleSearchScreen(
        site = SiteType.PORNHOARDER,
        initialQuery = initialQuery,
        hint = stringResource(R.string.pornhoarder_search_hint),
        prompt = stringResource(R.string.pornhoarder_search_prompt),
        onBack = onBack,
        onSearch = { submitted, clear ->
            val code = PornHoarderConstants.parseVideoReference(submitted)
            if (code != null) {
                onNavigateToVideo(code)
                clear()
            } else {
                viewModel.setSource(PornHoarderListSource.Search(submitted))
            }
        },
    ) {
        PornHoarderVideoGrid(
            state = state,
            onRetry = { viewModel.refresh() },
            onLoadMore = { viewModel.loadMore() },
            onOpenVideo = onNavigateToVideo,
            emptyHint = stringResource(R.string.pornhoarder_no_results),
        )
    }
}
