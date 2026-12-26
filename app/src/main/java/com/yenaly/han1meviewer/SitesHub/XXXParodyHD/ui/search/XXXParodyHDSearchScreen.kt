package com.yenaly.han1meviewer.SitesHub.XXXParodyHD.ui.search

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.SitesHub.XXXParodyHD.common.XXXParodyHDConstants
import com.yenaly.han1meviewer.SitesHub.XXXParodyHD.ui.home.XXXParodyHDListSource
import com.yenaly.han1meviewer.SitesHub.XXXParodyHD.ui.home.XXXParodyHDListViewModel
import com.yenaly.han1meviewer.SitesHub.XXXParodyHD.ui.home.XXXParodyHDVideoGrid
import com.yenaly.han1meviewer.ui.component.SiteSimpleSearchScreen

@Composable
fun XXXParodyHDSearchScreen(
    initialQuery: String?,
    onBack: () -> Unit,
    onNavigateToVideo: (String) -> Unit,
    viewModel: XXXParodyHDListViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    SiteSimpleSearchScreen(
        site = SiteType.XXXPARODYHD,
        initialQuery = initialQuery,
        hint = stringResource(R.string.xxxparodyhd_search_hint),
        prompt = stringResource(R.string.xxxparodyhd_search_prompt),
        onBack = onBack,
        onSearch = { submitted, clear ->
            val code = XXXParodyHDConstants.parseVideoReference(submitted)
            if (code != null) {
                onNavigateToVideo(code)
                clear()
            } else {
                viewModel.setSource(XXXParodyHDListSource.Search(submitted))
            }
        },
    ) {
        XXXParodyHDVideoGrid(
            state = state,
            onRetry = { viewModel.refresh() },
            onLoadMore = { viewModel.loadMore() },
            onOpenVideo = onNavigateToVideo,
            emptyHint = stringResource(R.string.xxxparodyhd_no_results),
        )
    }
}
