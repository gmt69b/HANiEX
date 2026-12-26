package com.yenaly.han1meviewer.SitesHub.Hanime1.ui.screen.home

import androidx.compose.ui.res.painterResource
import androidx.compose.material3.Icon
import androidx.compose.material3.FilledIconButton
import com.yenaly.han1meviewer.ui.component.ConfirmDialog
import com.yenaly.han1meviewer.logic.filter.SpecialFollowStore
import com.yenaly.han1meviewer.ui.component.HanimePullToRefreshBox
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.pullToRefresh
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.logic.exception.LoginStateExpiredException
import com.yenaly.han1meviewer.SitesHub.Hanime1.logic.model.SubscriptionItem
import com.yenaly.han1meviewer.SitesHub.Hanime1.logic.model.SubscriptionVideosItem
import com.yenaly.han1meviewer.logic.state.WebsiteState
import com.yenaly.han1meviewer.ui.component.PullRefreshOverlay
import com.yenaly.han1meviewer.ui.component.animation.SittingCatLoadingAnimation
import com.yenaly.han1meviewer.ui.component.appbar.HanimeScaffold
import com.yenaly.han1meviewer.ui.component.appbar.rememberPinnedAppBarScrollBehavior
import com.yenaly.han1meviewer.ui.component.content.EmptyContent
import com.yenaly.han1meviewer.SitesHub.Hanime1.ui.screen.home.subscription.SubscriptionContent
import com.yenaly.han1meviewer.SitesHub.Hanime1.ui.screen.home.subscription.SubscriptionEvent
import com.yenaly.han1meviewer.SitesHub.Hanime1.ui.screen.home.subscription.SubscriptionUiState
import com.yenaly.han1meviewer.SitesHub.Hanime1.ui.viewmodel.MySubscriptionsViewModel

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SubscriptionScreen(
    navigateBack: () -> Unit,
    viewModel: MySubscriptionsViewModel,
    onClickArtist: (String) -> Unit,
    onToggleSpecialFollow: (String) -> Unit,
    onClickVideosItem: (String) -> Unit,
    onLongClickVideosItem: (String, String) -> Unit,
) {
    val state by viewModel.subscriptionsState.collectAsStateWithLifecycle()
    val loadedPage by viewModel.loadedPage.collectAsStateWithLifecycle()
    val specialFollowArtists by SpecialFollowStore.artists.collectAsStateWithLifecycle()
    var helpDialogVisible by rememberSaveable { mutableStateOf(false) }
    val cachedArtists = rememberSaveable { mutableStateOf<List<SubscriptionItem>>(emptyList()) }
    val cachedVideos = rememberSaveable { mutableStateOf<List<SubscriptionVideosItem>>(emptyList()) }
    val scrollBehavior = rememberPinnedAppBarScrollBehavior()
    val gridState = rememberLazyGridState()

    val refreshState = rememberPullToRefreshState()
    var isRefreshing by rememberSaveable { mutableStateOf(false) }

    val canLoadMore = viewModel.canLoadMore()

    val maxPage = (state as? WebsiteState.Success)?.info?.maxPage ?: 1

    val showCached = state is WebsiteState.Loading && cachedArtists.value.isNotEmpty() ||
            state is WebsiteState.Error && cachedArtists.value.isNotEmpty()

    LaunchedEffect(state) {
        when (val s = state) {
            is WebsiteState.Success -> {
                cachedArtists.value = s.info.subscriptions.toList()
                cachedVideos.value = s.info.subscriptionsVideos.toList()
            }
            is WebsiteState.Loading -> {
                if (cachedArtists.value.isEmpty()) viewModel.loadMySubscriptions()
            }
            else -> Unit
        }
        if (state !is WebsiteState.Loading) {
            isRefreshing = false
        }
    }

    val uiState = SubscriptionUiState(
        artists = cachedArtists.value,
        videos = cachedVideos.value,
        isRefreshing = isRefreshing,
        canLoadMore = canLoadMore,
        currentPage = loadedPage,
        maxPage = maxPage,
        error = (state as? WebsiteState.Error)?.throwable,
        showCached = showCached,
    )

    val handleEvent: (SubscriptionEvent) -> Unit = { event ->
        when (event) {
            SubscriptionEvent.OnBack -> navigateBack()
            is SubscriptionEvent.OnClickArtist -> onClickArtist(event.artistName)
            is SubscriptionEvent.OnLongClickArtist -> onToggleSpecialFollow(event.artistName)
            is SubscriptionEvent.OnClickVideo -> onClickVideosItem(event.videoCode)
            is SubscriptionEvent.OnLongClickVideo -> onLongClickVideosItem(event.videoCode, event.title)
            SubscriptionEvent.OnRefresh -> {
                isRefreshing = true
                viewModel.loadMySubscriptions(forceReload = true)
            }
            SubscriptionEvent.OnLoadMore -> viewModel.loadMySubscriptions()
            is SubscriptionEvent.OnGoToPage -> viewModel.goToPage(event.page)
        }
    }

    ConfirmDialog(
        visible = helpDialogVisible,
        title = stringResource(R.string.help),
        message = stringResource(R.string.special_follow_help),
        confirmText = stringResource(R.string.ok),
        dismissText = stringResource(R.string.close),
        onConfirm = { helpDialogVisible = false },
        onDismiss = { helpDialogVisible = false },
    )

    HanimeScaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        title = stringResource(R.string.my_subscribe),
        onBack = null,
        scrollBehavior = scrollBehavior,
        actions = {
            FilledIconButton(onClick = { helpDialogVisible = true }) {
                Icon(
                    painter = painterResource(R.drawable.ic_baseline_help_24),
                    contentDescription = stringResource(R.string.help),
                )
            }
        },
    ) { innerPadding ->
        HanimePullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = { handleEvent(SubscriptionEvent.OnRefresh) },
            state = refreshState,
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            when (state) {
                is WebsiteState.Loading -> {
                    if (cachedArtists.value.isEmpty() && cachedVideos.value.isEmpty()) {
                        SittingCatLoadingAnimation(modifier = Modifier.size(70.dp).align(Alignment.Center))
                    } else {
                        SubscriptionContent(
                            uiState = uiState,
                            specialFollowArtists = specialFollowArtists,
                            onEvent = handleEvent,
                            gridState = gridState,
                        )
                    }
                }

                is WebsiteState.Error -> {
                    if (cachedArtists.value.isEmpty() && cachedVideos.value.isEmpty()) {
                        val throwable = (state as WebsiteState.Error).throwable
                        EmptyContent(
                            hint = if (throwable is LoginStateExpiredException) {
                                stringResource(R.string.subscription_login_required)
                            } else {
                                stringResource(
                                    R.string.load_failed_with_reason,
                                    throwable.message.orEmpty(),
                                )
                            },
                            picRes = R.drawable.h_chan_sad,
                            action = {
                                TextButton(onClick = { handleEvent(SubscriptionEvent.OnRefresh) }) {
                                    Text(stringResource(R.string.retry))
                                }
                            },
                        )
                    } else {
                        SubscriptionContent(
                            uiState = uiState,
                            specialFollowArtists = specialFollowArtists,
                            onEvent = handleEvent,
                            gridState = gridState,
                        )
                    }
                }

                is WebsiteState.Success -> {
                    if (cachedArtists.value.isEmpty() && cachedVideos.value.isEmpty()) {
                        EmptyContent(
                            hint = stringResource(R.string.subscription_empty),
                            subHint = stringResource(R.string.subscription_empty_hint),
                        )
                    } else {
                        SubscriptionContent(
                            uiState = uiState,
                            specialFollowArtists = specialFollowArtists,
                            onEvent = handleEvent,
                            gridState = gridState,
                        )
                    }
                }
            }
        }
    }
}
