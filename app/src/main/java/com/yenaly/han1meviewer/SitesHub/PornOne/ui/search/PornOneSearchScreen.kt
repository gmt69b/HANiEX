package com.yenaly.han1meviewer.SitesHub.PornOne.ui.search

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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SitesHub.PornOne.common.PornOneConstants
import com.yenaly.han1meviewer.SitesHub.PornOne.ui.home.PornOneListSource
import com.yenaly.han1meviewer.SitesHub.PornOne.ui.home.PornOneListViewModel
import com.yenaly.han1meviewer.SitesHub.PornOne.ui.home.PornOneVideoGrid
import com.yenaly.han1meviewer.ui.component.SiteSimpleSearchScreen

@Composable
fun PornOneSearchScreen(
    initialQuery: String?,
    onBack: () -> Unit,
    onNavigateToVideo: (String) -> Unit,
    videoViewModel: PornOneListViewModel = hiltViewModel(),
) {
    val videoState by videoViewModel.state.collectAsStateWithLifecycle()
    SiteSimpleSearchScreen(
        site = SiteType.PORNONE,
        initialQuery = initialQuery,
        hint = stringResource(R.string.pornone_search_hint),
        prompt = stringResource(R.string.pornone_search_prompt),
        onBack = onBack,
        onSearch = { submitted, clear ->
            val code = PornOneConstants.parseVideoReference(submitted)
            if (code != null) {
                onNavigateToVideo(code)
                clear()
                return@SiteSimpleSearchScreen
            }
            videoViewModel.setSource(PornOneListSource.Search(submitted))
        },
    ) {
        PornOneVideoGrid(
            state = videoState,
            onRetry = { videoViewModel.refresh() },
            onLoadMore = { videoViewModel.loadMore() },
            onOpenVideo = onNavigateToVideo,
            emptyHint = stringResource(R.string.pornone_no_results),
        )
    }
}
