package com.yenaly.han1meviewer.SitesHub.Hanime1.ui.screen.home

import androidx.compose.ui.res.pluralStringResource
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import com.yenaly.han1meviewer.ui.component.HanimePullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.yenaly.han1meviewer.Preferences
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.logic.model.HanimeInfo
import com.yenaly.han1meviewer.logic.state.PageLoadingState
import com.yenaly.han1meviewer.logic.state.WebsiteState
import com.yenaly.han1meviewer.ui.component.ConfirmDialog
import com.yenaly.han1meviewer.ui.component.PageContent
import com.yenaly.han1meviewer.ui.component.appbar.HanimeScaffold
import com.yenaly.han1meviewer.ui.component.content.EmptyContent
import com.yenaly.han1meviewer.ui.component.content.ErrorContent
import com.yenaly.han1meviewer.ui.preview.ComponentPreview
import com.yenaly.han1meviewer.ui.preview.fakeHomePageVideos
import com.yenaly.han1meviewer.SitesHub.Hanime1.ui.screen.home.videogrid.VideoGridContent
import com.yenaly.han1meviewer.SitesHub.Hanime1.ui.screen.home.videogrid.VideoGridUiState
import com.yenaly.han1meviewer.SitesHub.Hanime1.ui.screen.home.videogrid.canLoadMore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import com.yenaly.han1meviewer.SitesHub.Hanime1.ui.screen.home.videogrid.BatchQualityDialog
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.worker.PlaylistDownloader
import com.yenaly.han1meviewer.worker.PlaylistSources

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun VideoGridScreen(
    items: List<HanimeInfo>,
    state: PageLoadingState<*>,
    deleteStateFlow: Flow<WebsiteState<Boolean>>,
    loadedPageCount: Int,
    totalPages: Int,
    isLoadingMore: Boolean,
    titleRes: Int,
    helpMessageRes: Int,
    deleteTitleRes: Int,
    onBack: () -> Unit,
    onOpenVideo: (HanimeInfo) -> Unit,
    onDeleteItem: (HanimeInfo) -> Unit,
    onRefresh: () -> Unit,
    onLoadMore: () -> Unit,
    onGoToPage: (Int) -> Unit,
) {
    val context = LocalContext.current
    val gridState = rememberLazyGridState()
    val snackbarHostState = remember { SnackbarHostState() }
    var pendingDelete by remember { mutableStateOf<HanimeInfo?>(null) }
    var showHelpDialog by rememberSaveable { mutableStateOf(false) }
    var pendingRefresh by rememberSaveable { mutableStateOf(false) }
    val deleteFailedText = stringResource(R.string.delete_failed)
    val deleteSuccessText = stringResource(R.string.delete_success)
    val searchPagination = Preferences.searchPagination
    var selectionMode by rememberSaveable { mutableStateOf(false) }
    var selectedCodes by remember { mutableStateOf<Set<String>>(emptySet()) }
    var qualityDialogVisible by remember { mutableStateOf(false) }
    val currentItemCodes = remember(items) { items.map { it.videoCode }.toSet() }
    val allSelected = currentItemCodes.isNotEmpty() && selectedCodes.size == currentItemCodes.size

    LaunchedEffect(currentItemCodes) {
        if (selectedCodes.isNotEmpty()) {
            selectedCodes = selectedCodes.intersect(currentItemCodes)
        }
    }

    val refreshing = state is PageLoadingState.Loading && pendingRefresh
    val refreshingState = rememberPullToRefreshState()
    val isError = state is PageLoadingState.Error && items.isEmpty()
    val isEmpty = state is PageLoadingState.NoMoreData && items.isEmpty()
    val shouldBootstrap = items.isEmpty() && state is PageLoadingState.Loading && loadedPageCount == 0

    LaunchedEffect(shouldBootstrap) {
        if (shouldBootstrap) {
            pendingRefresh = true
            onRefresh()
        }
    }

    LaunchedEffect(state) {
        if (state !is PageLoadingState.Loading) {
            pendingRefresh = false
        }
    }

    LaunchedEffect(gridState.canLoadMore(items, state), pendingRefresh, isLoadingMore, searchPagination) {
        if (!searchPagination && gridState.canLoadMore(items, state) && !pendingRefresh && !isLoadingMore) {
            onLoadMore()
        }
    }

    LaunchedEffect(deleteStateFlow, deleteFailedText, deleteSuccessText) {
        deleteStateFlow.collect { deleteState ->
            when (deleteState) {
                is WebsiteState.Error -> snackbarHostState.showSnackbar(message = deleteFailedText)
                is WebsiteState.Success -> snackbarHostState.showSnackbar(message = deleteSuccessText)
                WebsiteState.Loading -> Unit
            }
        }
    }

    ConfirmDialog(
        visible = pendingDelete != null,
        title = stringResource(deleteTitleRes),
        message = stringResource(R.string.sure_to_delete_s, pendingDelete?.title.orEmpty()),
        confirmText = stringResource(R.string.delete),
        dismissText = stringResource(R.string.cancel),
        onConfirm = {
            pendingDelete?.let(onDeleteItem)
            pendingDelete = null
        },
        onDismiss = { pendingDelete = null },
    )

    ConfirmDialog(
        visible = showHelpDialog,
        title = stringResource(R.string.help),
        message = stringResource(helpMessageRes),
        confirmText = stringResource(R.string.ok),
        dismissText = stringResource(R.string.close),
        onConfirm = { showHelpDialog = false },
        onDismiss = { showHelpDialog = false },
    )

    val uiState = VideoGridUiState(
        items = items,
        state = state,
        loadedPageCount = loadedPageCount,
        totalPages = totalPages,
        isLoadingMore = isLoadingMore,
        isRefreshing = refreshing,
        isError = isError,
        isEmpty = isEmpty,
    )

    val screenTitle = stringResource(titleRes)
    BatchQualityDialog(
        visible = qualityDialogVisible,
        selectedCount = selectedCodes.size,
        onConfirm = { quality ->
            val targets = items
                .filter { it.videoCode in selectedCodes }
            qualityDialogVisible = false
            selectionMode = false
            selectedCodes = emptySet()
            PlaylistDownloader.instance().startWithQuality(
                context = context,
                key = "selected:${targets.map { it.videoCode }.hashCode()}",
                name = screenTitle,
                quality = quality,
                load = { PlaylistSources.instance().itemsOf(SiteType.HANIME, targets) },
            )
        },
        onDismiss = { qualityDialogVisible = false },
    )

    HanimeScaffold(
        title = if (selectionMode) {
            stringResource(R.string.batch_download_selected, selectedCodes.size)
        } else {
            stringResource(titleRes)
        },
        subtitle = {
            Text(
                text = pluralStringResource(R.plurals.video_count, items.size, items.size),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
        onBack = {
            if (selectionMode) {
                selectionMode = false
                selectedCodes = emptySet()
            } else {
                onBack()
            }
        },
        actions = {
            if (selectionMode) {
                TextButton(
                    onClick = {
                        selectedCodes = if (allSelected) {
                            emptySet()
                        } else {
                            items.map { it.videoCode }.toSet()
                        }
                    },
                ) {
                    Text(
                        text = stringResource(
                            if (allSelected) R.string.batch_download_deselect_all else R.string.select_all
                        )
                    )
                }
                FilledIconButton(
                    onClick = { qualityDialogVisible = true },
                    enabled = selectedCodes.isNotEmpty(),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_baseline_download_24),
                        contentDescription = stringResource(R.string.batch_download),
                    )
                }
                FilledIconButton(
                    onClick = {
                        selectionMode = false
                        selectedCodes = emptySet()
                    },
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_baseline_close_24),
                        contentDescription = stringResource(R.string.cancel),
                    )
                }
            } else {
                if (items.isNotEmpty()) {
                    FilledIconButton(
                        onClick = {
                            selectionMode = true
                            selectedCodes = emptySet()
                        },
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_baseline_download_24),
                            contentDescription = stringResource(R.string.batch_download),
                        )
                    }
                }
                FilledIconButton(onClick = { showHelpDialog = true }) {
                    Icon(
                        painter = painterResource(R.drawable.ic_baseline_help_24),
                        contentDescription = stringResource(R.string.help),
                    )
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { paddingValues ->
        HanimePullToRefreshBox(
            isRefreshing = refreshing,
            state = refreshingState,
            onRefresh = {
                pendingRefresh = true
                onRefresh()
            },
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
        ) {
            PageContent(
                isLoading = false,
                isError = isError,
                isEmpty = isEmpty,
                onRetry = {
                    pendingRefresh = true
                    onRefresh()
                },
                error = {
                    ErrorContent(
                        title = stringResource(R.string.load_failed_retry),
                        onRetry = {
                            pendingRefresh = true
                            onRefresh()
                        },
                        modifier = Modifier.align(Alignment.Center),
                    )
                },
                empty = {
                    EmptyContent(hint = stringResource(R.string.empty_content))
                },
            ) {
                VideoGridContent(
                    uiState = uiState,
                    gridState = gridState,
                    onOpenVideo = onOpenVideo,
                    onDeleteItem = { pendingDelete = it },
                    onGoToPage = onGoToPage,
                    onLoadMore = onLoadMore,
                    selectionMode = selectionMode,
                    selectedCodes = selectedCodes,
                    onToggleSelect = { code ->
                        selectedCodes = if (code in selectedCodes) {
                            selectedCodes - code
                        } else {
                            selectedCodes + code
                        }
                    },
                )
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 420, heightDp = 900)
@Composable
private fun VideoGridScreenPreview() {
    ComponentPreview {
        VideoGridScreen(
            items = fakeHomePageVideos.take(6),
            state = PageLoadingState.Success(Unit),
            deleteStateFlow = flowOf(WebsiteState.Success(true)),
            loadedPageCount = 2,
            totalPages = 10,
            isLoadingMore = false,
            titleRes = R.string.fav_video,
            helpMessageRes = R.string.long_press_to_cancel_fav,
            deleteTitleRes = R.string.delete_fav,
            onBack = {},
            onOpenVideo = {},
            onDeleteItem = {},
            onRefresh = {},
            onLoadMore = {},
            onGoToPage = {},
        )
    }
}
