package com.yenaly.han1meviewer.ui.component

import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.GridCells
import com.yenaly.han1meviewer.Preferences
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.material3.TextButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ListItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.clickable
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SitesHub.Hanime1.ui.screen.video.VideoTabItem
import com.yenaly.han1meviewer.SitesHub.Hanime1.ui.screen.video.VideoTabKind
import com.yenaly.han1meviewer.SitesHub.Hanime1.ui.screen.video.VideoTabsContent
import com.yenaly.han1meviewer.ui.theme.SpacingNormal

/**
 * Video page body under the player: Introduction, plus Comments and Related tabs when given.
 * Related videos only get a tab when that setting is on.
 */
@Composable
fun SiteVideoTabsPage(
    contentKey: String,
    commentCount: Int = 0,
    introduction: @Composable () -> Unit,
    comments: (@Composable () -> Unit)? = null,
    related: (LazyListScope.() -> Unit)? = null,
    relatedPage: (@Composable () -> Unit)? = related?.let { section ->
        @Composable { SiteVideoList(rememberLazyListState(), 16.dp, 12.dp, section) }
    },
) {
    val tabs = buildList {
        add(VideoTabItem(VideoTabKind.INTRODUCTION, R.string.introduction))
        if (comments != null) {
            add(VideoTabItem(VideoTabKind.COMMENT, R.string.comment, badgeCount = commentCount))
        }
        if (relatedPage != null && Preferences.relatedVideoAsTab) {
            add(VideoTabItem(VideoTabKind.RELATED, R.string.related_video))
        }
    }
    if (tabs.size == 1) {
        introduction()
        return
    }
    var selectedTab by rememberSaveable(contentKey) { mutableIntStateOf(0) }
    VideoTabsContent(
        tabs = tabs,
        selectedTabIndex = selectedTab,
        onSelectedTabChange = { selectedTab = it },
    ) { page ->
        when (tabs.getOrNull(page)?.kind) {
            VideoTabKind.COMMENT -> comments?.invoke()
            VideoTabKind.RELATED -> relatedPage?.invoke()
            else -> introduction()
        }
    }
}

/**
 * Hanime-style comment list: cards, sort / notice row, loading, error and load-more states,
 * a floating "Comment" button and a bottom composer.
 *
 * @param onOpenComposer null hides the button, for pages that cannot post.
 * @param composer shown at the bottom while [composerVisible] is true.
 * @param header first row, for a sort button or a notice. Stays visible when the list is empty.
 * @param autoLoadMore also loads the next page when the end of the list is near.
 * @param errorActions extra buttons beside Retry, for example "Open in browser".
 */
@Composable
fun <T : Any> SiteCommentsPage(
    comments: List<T>,
    modifier: Modifier = Modifier,
    composerVisible: Boolean = false,
    onOpenComposer: (() -> Unit)? = null,
    composer: @Composable () -> Unit = {},
    key: ((T) -> Any)? = null,
    header: (@Composable () -> Unit)? = null,
    loading: Boolean = false,
    error: String? = null,
    onRetry: () -> Unit = {},
    errorActions: @Composable () -> Unit = {},
    hasMore: Boolean = false,
    onLoadMore: () -> Unit = {},
    loadMoreText: String = "",
    autoLoadMore: Boolean = false,
    emptyHint: String = stringResource(R.string.comment_not_found),
    card: @Composable (T) -> Unit,
) {
    val listState = rememberLazyListState()
    val loadMore by rememberUpdatedState(onLoadMore)
    if (autoLoadMore) {
        LaunchedEffect(listState, hasMore, loading, error, comments.size) {
            snapshotFlow {
                val info = listState.layoutInfo
                val last = info.visibleItemsInfo.lastOrNull()?.index ?: -1
                info.totalItemsCount > 0 && last >= info.totalItemsCount - 3
            }.collect { nearEnd ->
                if (nearEnd && hasMore && !loading && error == null) loadMore()
            }
        }
    }
    val showButton = !composerVisible && onOpenComposer != null
    Box(modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            Box(Modifier.weight(1f).fillMaxWidth()) {
                if (comments.isEmpty()) {
                    Column(Modifier.fillMaxSize()) {
                        if (header != null) {
                            Box(Modifier.padding(SpacingNormal)) { header() }
                        }
                        Box(Modifier.weight(1f).fillMaxWidth()) {
                            when {
                                loading -> SiteLoadingContent()
                                error != null -> SiteErrorContent(message = error, onRetry = onRetry)
                                else -> SiteEmptyContent(hint = emptyHint)
                            }
                        }
                    }
                } else {
                    val bottom = if (onOpenComposer != null) {
                        88.dp
                    } else {
                        24.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                    }
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = SpacingNormal,
                            top = SpacingNormal,
                            end = SpacingNormal,
                            bottom = bottom,
                        ),
                        verticalArrangement = Arrangement.spacedBy(SpacingNormal),
                    ) {
                        if (header != null) {
                            item(key = "comments_header") { header() }
                        }
                        items(comments, key = key) { card(it) }
                        item(key = "comments_footer") {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(SpacingNormal),
                            ) {
                                when {
                                    loading -> CircularProgressIndicator(
                                        Modifier.size(24.dp),
                                        strokeWidth = 2.dp,
                                    )

                                    error != null -> {
                                        Text(
                                            text = error,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.error,
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(SpacingNormal)) {
                                            OutlinedButton(onClick = onRetry) {
                                                Text(stringResource(R.string.retry))
                                            }
                                            errorActions()
                                        }
                                    }

                                    hasMore -> OutlinedButton(onClick = onLoadMore) {
                                        Text(loadMoreText)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            if (composerVisible) composer()
        }
        AnimatedVisibility(
            visible = showButton,
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
            enter = fadeIn() + slideInVertically { it / 2 },
            exit = fadeOut() + slideOutVertically { it / 2 },
        ) {
            ExtendedFloatingActionButton(
                text = { Text(stringResource(R.string.comment)) },
                icon = {
                    Icon(
                        painter = painterResource(R.drawable.ic_baseline_reply_24),
                        contentDescription = null,
                    )
                },
                onClick = { onOpenComposer?.invoke() },
            )
        }
    }
}

/** Hanime's sort control: a tonal button at the end of the row that opens a bottom sheet. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> SiteCommentSortButton(
    options: List<T>,
    selected: T,
    label: @Composable (T) -> String,
    onSelect: (T) -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
        FilledTonalButton(onClick = { open = true }) { Text(label(selected)) }
    }
    if (open) {
        ModalBottomSheet(onDismissRequest = { open = false }) {
            options.forEach { option ->
                val text = label(option)
                ListItem(
                    headlineContent = { Text(text) },
                    trailingContent = {
                        RadioButton(selected = option == selected, onClick = null)
                    },
                    modifier = Modifier.clickable {
                        open = false
                        onSelect(option)
                    },
                )
            }
        }
    }
}

/** A comment card followed by a show / hide toggle for its inline replies. */
@Composable
fun <T> SiteCommentThread(
    replies: List<T>,
    expanded: Boolean,
    onToggle: () -> Unit,
    showText: String,
    hideText: String,
    card: @Composable () -> Unit,
    reply: @Composable (T) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(SpacingNormal)) {
        card()
        if (replies.isNotEmpty()) {
            TextButton(onClick = onToggle, modifier = Modifier.padding(start = 16.dp)) {
                Icon(
                    painter = painterResource(
                        if (expanded) R.drawable.ic_video_expand_less_24
                        else R.drawable.ic_video_expand_more_24,
                    ),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = if (expanded) hideText else showText,
                    style = MaterialTheme.typography.labelMedium,
                )
            }
            if (expanded) {
                replies.forEach { item ->
                    Box(Modifier.padding(start = 16.dp)) { reply(item) }
                }
            }
        }
    }
}

/**
 * Introduction list of a video page without comment tabs.
 * Related videos close the list, or get their own tab when that setting is on.
 */
@Composable
fun SiteVideoBody(
    listState: LazyListState,
    spacing: Dp = 16.dp,
    horizontalPadding: Dp = 12.dp,
    related: (LazyListScope.() -> Unit)? = null,
    introduction: LazyListScope.() -> Unit,
) {
    val asTab = related != null && Preferences.relatedVideoAsTab
    SiteVideoTabsPage(
        contentKey = "",
        introduction = {
            SiteVideoList(listState, spacing, horizontalPadding) {
                introduction()
                if (!asTab) related?.invoke(this)
            }
        },
        relatedPage = related?.let { section ->
            @Composable { SiteVideoList(rememberLazyListState(), spacing, horizontalPadding, section) }
        },
    )
}

/** [SiteVideoBody] for pages laid out as a grid, such as photo posts. */
@Composable
fun SiteVideoGridBody(
    columns: Int,
    spacing: Dp,
    gridState: LazyGridState = rememberLazyGridState(),
    related: (LazyGridScope.() -> Unit)? = null,
    introduction: LazyGridScope.() -> Unit,
) {
    val asTab = related != null && Preferences.relatedVideoAsTab
    SiteVideoTabsPage(
        contentKey = "",
        introduction = {
            SiteVideoGrid(columns, spacing, gridState) {
                introduction()
                if (!asTab) related?.invoke(this)
            }
        },
        relatedPage = related?.let { section ->
            @Composable { SiteVideoGrid(columns, spacing, rememberLazyGridState(), section) }
        },
    )
}

@Composable
private fun sitePagePadding(horizontal: Dp) = PaddingValues(
    start = horizontal,
    top = 12.dp,
    end = horizontal,
    bottom = 24.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding(),
)

@Composable
private fun SiteVideoList(state: LazyListState, spacing: Dp, horizontalPadding: Dp, content: LazyListScope.() -> Unit) {
    LazyColumn(
        state = state,
        modifier = Modifier.fillMaxSize(),
        contentPadding = sitePagePadding(horizontalPadding),
        verticalArrangement = Arrangement.spacedBy(spacing),
        content = content,
    )
}

@Composable
private fun SiteVideoGrid(columns: Int, spacing: Dp, state: LazyGridState, content: LazyGridScope.() -> Unit) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(columns),
        state = state,
        modifier = Modifier.fillMaxSize(),
        contentPadding = sitePagePadding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(spacing),
        verticalArrangement = Arrangement.spacedBy(spacing),
        content = content,
    )
}
