package com.yenaly.han1meviewer.SitesHub.Thotvid.ui.search

import com.yenaly.han1meviewer.SiteType
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SitesHub.Thotvid.common.ThotvidConstants
import com.yenaly.han1meviewer.SitesHub.Thotvid.ui.home.ThotvidListSource
import com.yenaly.han1meviewer.SitesHub.Thotvid.ui.home.ThotvidListViewModel
import com.yenaly.han1meviewer.SitesHub.Thotvid.ui.home.ThotvidVideoGrid
import com.yenaly.han1meviewer.ui.component.SiteSimpleSearchScreen

@Composable
fun ThotvidSearchScreen(
    initialQuery: String?,
    onBack: () -> Unit,
    onNavigateToVideo: (String) -> Unit,
    videoViewModel: ThotvidListViewModel = hiltViewModel(),
) {
    val videoState by videoViewModel.state.collectAsStateWithLifecycle()
    SiteSimpleSearchScreen(
        site = SiteType.THOTVID,
        initialQuery = initialQuery,
        hint = stringResource(R.string.thotvid_search_hint),
        prompt = stringResource(R.string.thotvid_search_prompt),
        onBack = onBack,
        onSearch = { submitted, clear ->
            val code = ThotvidConstants.parseVideoReference(submitted)
            if (code != null) {
                onNavigateToVideo(code)
                clear()
                return@SiteSimpleSearchScreen
            }
            videoViewModel.setSource(ThotvidListSource.Search(submitted))
        },
    ) {
        ThotvidVideoGrid(
            state = videoState,
            onRetry = { videoViewModel.refresh() },
            onLoadMore = { videoViewModel.loadMore() },
            onOpenVideo = onNavigateToVideo,
            emptyHint = stringResource(R.string.thotvid_no_results),
        )
    }
}
