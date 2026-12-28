package com.yenaly.han1meviewer.SitesHub.PornHoarder.ui.browse

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SitesHub.PornHoarder.common.PornHoarderImageLoader
import com.yenaly.han1meviewer.SitesHub.PornHoarder.data.model.PornHoarderTerm
import com.yenaly.han1meviewer.ui.component.SiteBackButton
import com.yenaly.han1meviewer.ui.component.SiteEmptyContent
import com.yenaly.han1meviewer.ui.component.SiteErrorContent
import com.yenaly.han1meviewer.ui.component.SiteLoadingContent
import com.yenaly.han1meviewer.ui.component.SiteTopAppBar
import com.yenaly.han1meviewer.ui.screen.LocalVideoGridAvailableWidth

/** Website CSS: `.video.category` widths at each breakpoint. */
internal fun pornHoarderTermColumnsForWidth(width: Dp, isPornstar: Boolean): Int =
    if (isPornstar) {
        when {
            width < 560.dp -> 3
            width < 768.dp -> 5
            width < 1400.dp -> 6
            width < 1880.dp -> 9
            else -> 10
        }
    } else {
        when {
            width < 560.dp -> 2
            width < 768.dp -> 3
            width < 1400.dp -> 4
            width < 1880.dp -> 5
            else -> 6
        }
    }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PornHoarderTermsScreen(
    title: String,
    path: String,
    onBack: () -> Unit,
    onOpenTerm: (String, String) -> Unit,
    viewModel: PornHoarderTermsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val gridState = rememberLazyGridState()
    val isPornstarPage = path.contains("pornstar", ignoreCase = true) ||
        path.contains("porn-star", ignoreCase = true)
    val windowWidth = with(LocalDensity.current) {
        LocalWindowInfo.current.containerSize.width.toDp()
    }
    val availableWidth = LocalVideoGridAvailableWidth.current ?: windowWidth
    val columns = remember(availableWidth, isPornstarPage) {
        pornHoarderTermColumnsForWidth(availableWidth, isPornstarPage)
    }

    LaunchedEffect(title, path) {
        viewModel.load(title, path)
    }

    val shouldLoadMore by remember(
        gridState,
        state.hasNext,
        state.isLoading,
        state.isLoadingMore,
        state.terms.size,
    ) {
        derivedStateOf {
            val info = gridState.layoutInfo
            val last = info.visibleItemsInfo.lastOrNull()?.index ?: -1
            state.hasNext && !state.isLoading && !state.isLoadingMore &&
                last >= info.totalItemsCount - 4
        }
    }
    LaunchedEffect(shouldLoadMore) {
        if (shouldLoadMore) viewModel.loadMore()
    }

    Scaffold(
        topBar = {
            SiteTopAppBar(
                title = {
                    Text(
                        text = state.title.ifBlank { title },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = { SiteBackButton(onClick = onBack) },
            )
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            when {
                state.terms.isEmpty() && state.isLoading -> SiteLoadingContent()
                state.terms.isEmpty() && state.error != null -> SiteErrorContent(
                    message = state.error,
                    onRetry = { viewModel.refresh() },
                )

                state.terms.isEmpty() -> SiteEmptyContent(
                    hint = stringResource(R.string.pornhoarder_terms_empty),
                )

                else -> LazyVerticalGrid(
                    columns = GridCells.Fixed(columns),
                    state = gridState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(state.terms, key = { it.url }) { term ->
                        val isPornstar = term.path.startsWith("/pornstar/") ||
                            term.path.startsWith("/porn-star/") ||
                            term.url.contains("/pornstar/") ||
                            term.url.contains("/porn-star/")
                        val isStudio = term.path.startsWith("/studio/") ||
                            term.path.startsWith("/porn-studio/") ||
                            term.url.contains("/studio/") ||
                            term.url.contains("/porn-studio/") ||
                            term.coverUrl.isBlank()
                        PornHoarderTermCard(
                            term = term,
                            isPornstar = isPornstar,
                            isStudio = isStudio && !isPornstar,
                            onClick = { onOpenTerm(term.title, term.path) },
                        )
                    }
                    if (state.isLoadingMore) {
                        item(span = { GridItemSpan(maxLineSpan) }, key = "loading_more") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                CircularProgressIndicator(modifier = Modifier.padding(4.dp))
                            }
                        }
                    } else if (state.error != null) {
                        item(span = { GridItemSpan(maxLineSpan) }, key = "more_error") {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text(
                                    text = state.error.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error,
                                )
                                TextButton(onClick = { viewModel.loadMore() }) {
                                    Text(stringResource(R.string.retry))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PornHoarderTermCard(
    term: PornHoarderTerm,
    isPornstar: Boolean,
    isStudio: Boolean,
    onClick: () -> Unit,
) {
    val imageLoader = PornHoarderImageLoader.get(LocalContext.current)
    if (isStudio) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(104.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFF0E0E0E))
                .clickable(onClick = onClick)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = term.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White.copy(alpha = 0.75f),
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (term.count.isNotBlank()) {
                    Text(
                        text = term.count,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.75f),
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        return
    }
    val ratio = if (isPornstar) 2f / 3f else 5f / 3f
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(ratio)
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick),
    ) {
        AsyncImage(
            model = term.coverUrl,
            imageLoader = imageLoader,
            contentDescription = term.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.86f)),
                    ),
                )
                .padding(horizontal = 8.dp, vertical = if (isPornstar) 10.dp else 8.dp),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = term.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (term.count.isNotBlank()) {
                    Text(
                        text = term.count,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.82f),
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}