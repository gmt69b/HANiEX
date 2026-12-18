package com.yenaly.han1meviewer.SitesHub.PornHub.ui.search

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
import com.yenaly.han1meviewer.SitesHub.PornHub.common.PornHubConstants
import com.yenaly.han1meviewer.SitesHub.PornHub.ui.home.PornHubListSource
import com.yenaly.han1meviewer.SitesHub.PornHub.ui.home.PornHubListViewModel
import com.yenaly.han1meviewer.SitesHub.PornHub.ui.home.PornHubVideoGrid
import com.yenaly.han1meviewer.ui.component.SiteChipRow
import com.yenaly.han1meviewer.ui.component.SiteSearchAppBar
import com.yenaly.han1meviewer.ui.component.SiteSearchPrompt

@Composable
fun PornHubSearchScreen(
    initialQuery: String?,
    onBack: () -> Unit,
    onNavigateToVideo: (String) -> Unit,
    videoViewModel: PornHubListViewModel = hiltViewModel(),
) {
    val videoState by videoViewModel.state.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf(initialQuery.orEmpty()) }
    var submitted by rememberSaveable { mutableStateOf(initialQuery.orEmpty()) }
    var orderKey by rememberSaveable { mutableStateOf(PornHubConstants.SEARCH_ORDERS.first().key) }
    val order = PornHubConstants.SEARCH_ORDERS.first { it.key == orderKey }
    val focus = remember { FocusRequester() }

    LaunchedEffect(submitted, orderKey) {
        if (submitted.isBlank()) return@LaunchedEffect

        val code = PornHubConstants.parseVideoReference(submitted)
        if (code != null) {
            onNavigateToVideo(code)
            submitted = ""
            return@LaunchedEffect
        }
        videoViewModel.setSource(PornHubListSource.Search(submitted, order.param))
    }
    LaunchedEffect(Unit) {
        if (initialQuery.isNullOrBlank()) focus.requestFocus()
    }

    Scaffold(
        topBar = {
            SiteSearchAppBar(
                historySite = SiteType.PORNHUB,
                query = query,
                onQueryChange = { query = it },
                onSubmit = { submitted = query.trim() },
                onBack = onBack,
                hint = stringResource(R.string.pornhub_search_hint),
                focusRequester = focus,
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            Column(modifier = Modifier.padding(start = 12.dp, end = 12.dp, top = 8.dp)) {
                SiteChipRow(
                    options = PornHubConstants.SEARCH_ORDERS,
                    selected = order,
                    label = { it.title },
                    onSelect = { orderKey = it.key },
                    key = { it.key },
                    horizontalPadding = 0.dp,
                )
            }
            when {
                submitted.isBlank() -> SiteSearchPrompt(
                    stringResource(R.string.pornhub_search_prompt),
                    site = SiteType.PORNHUB,
                    query = query,
                    onPick = { query = it; submitted = it.trim() },
                )
                else -> PornHubVideoGrid(
                    state = videoState,
                    onRetry = { videoViewModel.refresh() },
                    onLoadMore = { videoViewModel.loadMore() },
                    onOpenVideo = onNavigateToVideo,
                    emptyHint = stringResource(R.string.pornhub_no_results),
                )
            }
        }
    }
}
