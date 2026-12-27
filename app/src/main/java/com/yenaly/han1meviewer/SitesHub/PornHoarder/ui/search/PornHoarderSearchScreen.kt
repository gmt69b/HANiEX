package com.yenaly.han1meviewer.SitesHub.PornHoarder.ui.search

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.AssistChip
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.SitesHub.PornHoarder.common.PornHoarderConstants
import com.yenaly.han1meviewer.SitesHub.PornHoarder.data.model.PornHoarderSearchFilters
import com.yenaly.han1meviewer.SitesHub.PornHoarder.ui.home.PornHoarderListSource
import com.yenaly.han1meviewer.SitesHub.PornHoarder.ui.home.PornHoarderListViewModel
import com.yenaly.han1meviewer.SitesHub.PornHoarder.ui.home.PornHoarderVideoGrid
import com.yenaly.han1meviewer.ui.component.GlobalToasts
import com.yenaly.han1meviewer.ui.component.SiteSimpleSearchScreen

@Composable
fun PornHoarderSearchScreen(
    initialQuery: String?,
    onBack: () -> Unit,
    onNavigateToVideo: (String) -> Unit,
    viewModel: PornHoarderListViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val cardActions by viewModel.cardActions.collectAsStateWithLifecycle()
    var filters by remember { mutableStateOf(PornHoarderSearchFilters()) }
    var lastQuery by rememberSaveable { mutableStateOf(initialQuery.orEmpty()) }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { GlobalToasts.show(it) }
    }

    SiteSimpleSearchScreen(
        site = SiteType.PORNHOARDER,
        initialQuery = initialQuery,
        hint = stringResource(R.string.pornhoarder_search_hint),
        prompt = stringResource(R.string.pornhoarder_search_prompt),
        onBack = onBack,
        onSearch = { submitted, clear ->
            val code = PornHoarderConstants.parseVideoReference(submitted)
            if (code != null) {
                onNavigateToVideo(code)
                clear()
            } else {
                lastQuery = submitted
                viewModel.setSource(PornHoarderListSource.Search(submitted, filters))
            }
        },
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            PornHoarderSearchFiltersBar(
                filters = filters,
                onChange = { updated ->
                    filters = updated
                    if (lastQuery.isNotBlank()) {
                        viewModel.setSource(PornHoarderListSource.Search(lastQuery, updated))
                    }
                },
            )
            PornHoarderVideoGrid(
                state = state,
                onRetry = { viewModel.refresh() },
                onLoadMore = { viewModel.loadMore() },
                onOpenVideo = onNavigateToVideo,
                emptyHint = stringResource(R.string.pornhoarder_no_results),
                modifier = Modifier.weight(1f),
                cardActions = cardActions,
                onToggleWatchlist = { viewModel.toggleCardWatchlist(it) },
                onToggleFavourite = { viewModel.toggleCardFavourite(it) },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun PornHoarderSearchFiltersBar(
    filters: PornHoarderSearchFilters,
    onChange: (PornHoarderSearchFilters) -> Unit,
) {
    var serverSheet by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.padding(horizontal = 12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        FilterRow(label = stringResource(R.string.pornhoarder_filter_sort)) {
            listOf(
                0 to R.string.pornhoarder_sort_date,
                1 to R.string.pornhoarder_sort_relevance,
                2 to R.string.pornhoarder_sort_popularity,
            ).forEach { (value, labelRes) ->
                FilterChip(
                    selected = filters.sort == value,
                    onClick = { onChange(filters.copy(sort = value)) },
                    label = { Text(stringResource(labelRes)) },
                )
            }
        }
        FilterRow(label = stringResource(R.string.pornhoarder_filter_date)) {
            listOf(
                0 to R.string.pornhoarder_date_any,
                1 to R.string.pornhoarder_date_3days,
                2 to R.string.pornhoarder_date_week,
                3 to R.string.pornhoarder_date_month,
                4 to R.string.pornhoarder_date_6months,
            ).forEach { (value, labelRes) ->
                FilterChip(
                    selected = filters.date == value,
                    onClick = { onChange(filters.copy(date = value)) },
                    label = { Text(stringResource(labelRes)) },
                )
            }
        }
        FilterRow(label = stringResource(R.string.pornhoarder_filter_author)) {
            listOf(
                0 to R.string.pornhoarder_author_any,
                1 to R.string.pornhoarder_author_site,
                2 to R.string.pornhoarder_author_users,
            ).forEach { (value, labelRes) ->
                FilterChip(
                    selected = filters.author == value,
                    onClick = { onChange(filters.copy(author = value)) },
                    label = { Text(stringResource(labelRes)) },
                )
            }
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AssistChip(
                onClick = { serverSheet = true },
                label = {
                    val label = stringResource(R.string.pornhoarder_filter_servers)
                    Text(
                        if (filters.servers.isEmpty()) label
                        else "$label (${filters.servers.size})"
                    )
                },
            )
            if (filters.servers.isNotEmpty()) {
                TextButton(onClick = { onChange(filters.copy(servers = emptySet())) }) {
                    Text(stringResource(R.string.pornhoarder_filter_clear))
                }
            }
        }
    }

    if (serverSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { serverSheet = false },
            sheetState = sheetState,
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = stringResource(R.string.pornhoarder_filter_servers),
                    style = MaterialTheme.typography.titleMedium,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    PornHoarderConstants.SERVER_IDS.forEach { (name, id) ->
                        val selected = id in filters.servers
                        FilterChip(
                            selected = selected,
                            onClick = {
                                val updated = if (selected) filters.servers - id else filters.servers + id
                                onChange(filters.copy(servers = updated))
                            },
                            label = { Text(name.replaceFirstChar { it.uppercase() }) },
                        )
                    }
                }
                Row(
                    modifier = Modifier.padding(bottom = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    TextButton(
                        onClick = {
                            onChange(filters.copy(servers = emptySet()))
                        },
                    ) {
                        Text(stringResource(R.string.pornhoarder_filter_clear))
                    }
                    TextButton(onClick = { serverSheet = false }) {
                        Text(stringResource(R.string.pornhoarder_filter_done))
                    }
                }
            }
        }
    }
}

@Composable
private fun FilterRow(
    label: String,
    content: @Composable () -> Unit,
) {
    Row(
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            content()
        }
    }
}
