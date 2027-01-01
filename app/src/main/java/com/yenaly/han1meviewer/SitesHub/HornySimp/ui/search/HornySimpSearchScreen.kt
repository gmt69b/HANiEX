package com.yenaly.han1meviewer.SitesHub.HornySimp.ui.search

import com.yenaly.han1meviewer.SiteType
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import coil3.compose.AsyncImage
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SitesHub.HornySimp.common.HornySimpConstants
import com.yenaly.han1meviewer.SitesHub.HornySimp.common.HornySimpImageLoader
import com.yenaly.han1meviewer.SitesHub.HornySimp.data.model.HornySimpSuggestion
import com.yenaly.han1meviewer.SitesHub.HornySimp.ui.home.HornySimpListSource
import com.yenaly.han1meviewer.SitesHub.HornySimp.ui.home.HornySimpListViewModel
import com.yenaly.han1meviewer.SitesHub.HornySimp.ui.home.HornySimpVideoGrid
import com.yenaly.han1meviewer.ui.component.SiteSearchAppBar
import com.yenaly.han1meviewer.ui.component.SiteSearchPrompt

@Composable
fun HornySimpSearchScreen(
    initialQuery: String?,
    onBack: () -> Unit,
    onNavigateToVideo: (String) -> Unit,
    onNavigateToList: (title: String, path: String) -> Unit,
    viewModel: HornySimpListViewModel = hiltViewModel(),
    searchViewModel: HornySimpSearchViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val typing by searchViewModel.typing.collectAsStateWithLifecycle()
    val related by searchViewModel.related.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf(initialQuery.orEmpty()) }
    var submitted by rememberSaveable { mutableStateOf(initialQuery.orEmpty()) }
    val keyboard = LocalSoftwareKeyboardController.current
    val focus = remember { FocusRequester() }

    LaunchedEffect(submitted) {
        if (submitted.isBlank()) return@LaunchedEffect

        val code = HornySimpConstants.parseVideoReference(submitted)
        if (code != null) {
            onNavigateToVideo(code)
            submitted = ""
        } else {
            viewModel.setSource(HornySimpListSource.Search(submitted))
            searchViewModel.loadRelated(submitted)
            searchViewModel.clearTyping()
        }
    }
    LaunchedEffect(Unit) {
        if (initialQuery.isNullOrBlank()) focus.requestFocus()
    }

    val trimmed = query.trim()
    val showSuggestions = trimmed.isNotEmpty() && trimmed != submitted

    fun submit(text: String) {
        val t = text.trim()
        if (t.isEmpty()) return
        query = t
        submitted = t
        keyboard?.hide()
    }

    Scaffold(
        topBar = {
            SiteSearchAppBar(
                historySite = SiteType.HORNYSIMP,
                query = query,
                onQueryChange = {
                    query = it
                    searchViewModel.onQueryChanged(it)
                },
                onSubmit = { submit(query) },
                onBack = onBack,
                hint = stringResource(R.string.hornysimp_search_hint),
                focusRequester = focus,
            )
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            when {
                submitted.isNotBlank() -> HornySimpVideoGrid(
                    header = {
                        HornySimpSearchResultsHeader(
                            query = submitted,
                            related = related.items,
                            onOpen = { onNavigateToList(it.name, it.path) },
                        )
                    },
                    onOpenModel = onNavigateToList,
                    state = state,
                    onRetry = { viewModel.refresh() },
                    onLoadMore = { viewModel.loadMore() },
                    onOpenVideo = onNavigateToVideo,
                    emptyHint = stringResource(R.string.hornysimp_no_results),
                )

                !showSuggestions -> SiteSearchPrompt(
    stringResource(R.string.hornysimp_search_prompt),
    site = SiteType.HORNYSIMP,
    query = query,
    onPick = { submit(it) },
)
            }
            if (showSuggestions) {
                HornySimpSuggestionPanel(
                    query = trimmed,
                    loading = typing.isLoading,
                    suggestions = if (typing.forQuery == trimmed) typing.items else emptyList(),
                    onSearch = { submit(trimmed) },
                    onOpen = {
                        keyboard?.hide()
                        onNavigateToList(it.name, it.path)
                    },
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }
}

@Composable
private fun HornySimpSuggestionPanel(
    query: String,
    loading: Boolean,
    suggestions: List<HornySimpSuggestion>,
    onSearch: () -> Unit,
    onOpen: (HornySimpSuggestion) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.background(MaterialTheme.colorScheme.background)) {
        if (loading) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }
        LazyColumn(modifier = Modifier.fillMaxSize()) {
            item(key = "search-for") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onSearch)
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        modifier = Modifier.size(24.dp),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = stringResource(R.string.hornysimp_search_for, query),
                        style = MaterialTheme.typography.bodyLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
            items(suggestions, key = { it.type + ":" + it.slug }) { s ->
                HornySimpSuggestionRow(s, query, onClick = { onOpen(s) })
            }
        }
    }
}

@Composable
private fun HornySimpSuggestionRow(
    suggestion: HornySimpSuggestion,
    query: String,
    onClick: () -> Unit,
) {
    val context = LocalContext.current
    val imageLoader = remember { HornySimpImageLoader.get(context) }
    val fallback = rememberVectorPainter(if (suggestion.isModel) Icons.Default.Person else Icons.Default.Tag)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center,
        ) {
            if (suggestion.avatarUrl.isNotBlank()) {
                AsyncImage(
                    model = suggestion.avatarUrl,
                    imageLoader = imageLoader,
                    contentDescription = suggestion.name,
                    contentScale = ContentScale.Crop,
                    placeholder = fallback,
                    error = fallback,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Icon(
                    painter = fallback,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = highlightMatch(suggestion.name, query),
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = suggestion.label.ifBlank { suggestion.badge },
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (suggestion.count > 0) {
            Text(
                text = stringResource(R.string.hornysimp_video_count, suggestion.count),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun HornySimpSearchResultsHeader(
    query: String,
    related: List<HornySimpSuggestion>,
    onOpen: (HornySimpSuggestion) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(R.string.hornysimp_search_results_for, query),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (related.isNotEmpty()) {
            Text(
                text = stringResource(R.string.hornysimp_search_related),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(related, key = { it.type + ":" + it.slug }) { s ->
                    HornySimpRelatedChip(s, onClick = { onOpen(s) })
                }
            }
        }
    }
}

@Composable
private fun HornySimpRelatedChip(suggestion: HornySimpSuggestion, onClick: () -> Unit) {
    val context = LocalContext.current
    val imageLoader = remember { HornySimpImageLoader.get(context) }
    val fallback = rememberVectorPainter(if (suggestion.isModel) Icons.Default.Person else Icons.Default.Tag)
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable(onClick = onClick)
            .padding(start = 6.dp, end = 14.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (suggestion.avatarUrl.isNotBlank()) {
            AsyncImage(
                model = suggestion.avatarUrl,
                imageLoader = imageLoader,
                contentDescription = suggestion.name,
                contentScale = ContentScale.Crop,
                placeholder = fallback,
                error = fallback,
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape),
            )
        } else {
            Icon(
                painter = fallback,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .padding(start = 4.dp)
                    .size(20.dp),
            )
        }
        Text(
            text = suggestion.name,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private fun highlightMatch(text: String, query: String): AnnotatedString {
    if (query.isBlank()) return AnnotatedString(text)
    val start = text.indexOf(query, ignoreCase = true)
    if (start < 0) return AnnotatedString(text)
    val end = start + query.length
    return buildAnnotatedString {
        append(text.substring(0, start))
        withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(text.substring(start, end)) }
        append(text.substring(end))
    }
}
