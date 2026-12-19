package com.yenaly.han1meviewer.SitesHub.PornHub.ui.library

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SitesHub.PornHub.common.PornHubAuth
import com.yenaly.han1meviewer.SitesHub.PornHub.data.remote.PornHubRepo
import com.yenaly.han1meviewer.SitesHub.PornHub.ui.home.PornHubListSource
import com.yenaly.han1meviewer.SitesHub.PornHub.ui.home.PornHubListViewModel
import com.yenaly.han1meviewer.SitesHub.PornHub.ui.home.PornHubVideoGrid
import com.yenaly.han1meviewer.SitesHub.PornHub.ui.login.rememberPornHubLoginLauncher
import com.yenaly.han1meviewer.ui.component.SiteBackButton
import com.yenaly.han1meviewer.ui.component.SiteErrorContent
import com.yenaly.han1meviewer.ui.component.SitePullToRefresh
import com.yenaly.han1meviewer.ui.component.SiteScrollToTopButton
import com.yenaly.han1meviewer.ui.component.SiteTopAppBar
import com.yenaly.han1meviewer.ui.component.content.LoginLockedContent

/** The video lists a Pornhub account keeps. */
enum class PornHubLibraryKind(val titleRes: Int) {
    LIKED(R.string.pornhub_liked_videos),
    SUBSCRIPTIONS(R.string.pornhub_subscriptions),
    FAVORITES(R.string.pornhub_favorites);

    companion object {
        fun from(name: String): PornHubLibraryKind =
            entries.firstOrNull { it.name == name } ?: LIKED
    }
}

/**
 * Liked videos, the subscription feed or favourites of the signed-in account. The lists are the
 * site's own pages, so they page and show cards like every other Pornhub list.
 */
@Composable
fun PornHubLibraryScreen(
    kind: PornHubLibraryKind,
    onBack: () -> Unit,
    onNavigateToVideo: (String) -> Unit,
    viewModel: PornHubListViewModel = hiltViewModel(),
) {
    val loggedIn by PornHubAuth.loggedIn.collectAsStateWithLifecycle()
    val launchLogin = rememberPornHubLoginLauncher()
    val state by viewModel.state.collectAsStateWithLifecycle()
    var pathError by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableIntStateOf(0) }

    LaunchedEffect(kind, loggedIn, reload) {
        if (!loggedIn) return@LaunchedEffect
        pathError = null
        val path: String = when (kind) {
            PornHubLibraryKind.LIKED -> "/likedvideos"
            PornHubLibraryKind.SUBSCRIPTIONS -> "/subscriptions"
            PornHubLibraryKind.FAVORITES -> {
                val result = PornHubRepo.instance().favoritesPath()
                val resolved = result.getOrNull()
                if (resolved == null) {
                    pathError = result.exceptionOrNull()?.message ?: "Could not open your favourites"
                    return@LaunchedEffect
                }
                resolved
            }
        }
        viewModel.setSource(PornHubListSource.Path(path), force = reload > 0)
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            SiteTopAppBar(
                title = { Text(stringResource(kind.titleRes)) },
                navigationIcon = { SiteBackButton(onClick = onBack) },
            )
        },
    ) { padding ->
        val gridState = rememberLazyGridState()
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            when {
                !loggedIn -> LoginLockedContent(onSignIn = launchLogin)
                pathError != null -> SiteErrorContent(
                    message = pathError,
                    onRetry = { reload++ },
                )
                else -> {
                    SitePullToRefresh(
                        loading = state.isLoading,
                        onRefresh = {
                            if (state.items.isEmpty() && state.error == null) reload++
                            else viewModel.refresh()
                        },
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        PornHubVideoGrid(
                            state = state,
                            gridState = gridState,
                            emptyHint = stringResource(R.string.pornhub_library_empty),
                            onRetry = { viewModel.refresh() },
                            onLoadMore = { viewModel.loadMore() },
                            onOpenVideo = onNavigateToVideo,
                        )
                    }
                    SiteScrollToTopButton(gridState)
                }
            }
        }
    }
}
