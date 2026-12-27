package com.yenaly.han1meviewer.SitesHub.PimpBunny.ui.home

import kotlinx.coroutines.launch
import com.yenaly.han1meviewer.SitesHub.PimpBunny.data.remote.PimpBunnyAccount
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.yenaly.han1meviewer.SitesHub.PimpBunny.common.PimpBunnyConstants
import com.yenaly.han1meviewer.ui.component.SiteBackButton
import com.yenaly.han1meviewer.ui.component.SiteChipRow
import com.yenaly.han1meviewer.ui.component.SitePullToRefresh
import com.yenaly.han1meviewer.ui.component.SiteScrollToTopButton
import com.yenaly.han1meviewer.ui.component.SiteListScaffold

@Composable
fun PimpBunnyListScreen(
    title: String,
    path: String,
    onBack: () -> Unit,
    onNavigateToVideo: (String) -> Unit,
    onSignIn: () -> Unit,
    viewModel: PimpBunnyListViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    val basePath = remember(path) { path.substringBefore('?') }
    val sortable = PimpBunnyConstants.isSortable(basePath)
    var sortKey by rememberSaveable(path) {
        mutableStateOf(
            (PimpBunnyConstants.ORDERS.firstOrNull { path.endsWith(it.path) }
                ?: PimpBunnyConstants.ORDERS.first()).key
        )
    }
    val sort = PimpBunnyConstants.ORDERS.first { it.key == sortKey }

    LaunchedEffect(path, sortKey) {
        viewModel.setSource(PimpBunnyListSource.Path(if (sortable) basePath + sort.path else path))
    }

    // Held outside the grid, so a request survives the header scrolling away.
    val user by PimpBunnyAccount.user.collectAsStateWithLifecycle()
    val changes by PimpBunnyAccount.subscriptionChanges.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var busy by remember(path) { mutableStateOf(false) }
    var error by remember(path) { mutableStateOf<String?>(null) }
    // The page was fetched for whoever was signed in then; fetch it again after a sign-in or out.
    var loadedFor by rememberSaveable(path) { mutableStateOf(user?.id) }
    LaunchedEffect(user?.id) {
        if (loadedFor != user?.id) {
            loadedFor = user?.id
            viewModel.refresh()
        }
    }
    val isModelPage = basePath.contains("/onlyfans-creators/") || basePath.contains("/models/")
    val offered = state.profile?.subscription
    val subscribed: Boolean? = when {
        offered != null -> changes[offered.id] ?: offered.subscribed
        isModelPage && user == null -> false
        else -> null
    }

    fun toggleSubscribed() {
        if (user == null) {
            onSignIn()
            return
        }
        val id = offered?.id ?: return
        val on = !(changes[id] ?: offered.subscribed)
        if (busy) return
        busy = true
        error = null
        scope.launch {
            try {
                PimpBunnyAccount.setSubscribed(id, on).onFailure { error = it.message }
            } finally {
                busy = false
            }
        }
    }

    SiteListScaffold(
        title = title,
        onBack = onBack,
        loading = state.isLoading,
        onRefresh = { viewModel.refresh() },
    ) { gridState ->
        PimpBunnyVideoGrid(
            header = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.profile?.let {
                        PimpBunnyProfileHeader(it, subscribed, busy, error, ::toggleSubscribed)
                    }
                    if (sortable) {
                        SiteChipRow(
                            options = PimpBunnyConstants.ORDERS,
                            selected = sort,
                            label = { it.title },
                            onSelect = { sortKey = it.key },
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
