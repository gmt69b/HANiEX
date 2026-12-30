package com.yenaly.han1meviewer.SitesHub.Balbums.ui.search

import com.yenaly.han1meviewer.SiteType
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.yenaly.han1meviewer.SitesHub.Balbums.common.BalbumsConstants
import com.yenaly.han1meviewer.SitesHub.Balbums.ui.home.BalbumsItemGrid
import com.yenaly.han1meviewer.SitesHub.Balbums.ui.home.BalbumsListViewModel
import com.yenaly.han1meviewer.SitesHub.Balbums.ui.home.BalbumsSource
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.ui.component.SiteBackButton
import com.yenaly.han1meviewer.ui.component.SiteChipRow
import com.yenaly.han1meviewer.ui.component.SiteSearchAppBar
import com.yenaly.han1meviewer.ui.component.SiteSearchPrompt
import com.yenaly.han1meviewer.ui.component.SiteTopAppBar

@Composable
fun BalbumsSearchScreen(
    initialQuery: String?,
    onBack: () -> Unit,
    onNavigateToItem: (String) -> Unit,
    viewModel: BalbumsListViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf(initialQuery.orEmpty()) }
    var submitted by rememberSaveable { mutableStateOf(initialQuery.orEmpty()) }
    var mode by rememberSaveable { mutableStateOf(BalbumsConstants.SearchMode.BROAD) }
    var sort by rememberSaveable { mutableStateOf(BalbumsConstants.Sort.LATEST) }
    val keyboard = LocalSoftwareKeyboardController.current
    val focus = remember { FocusRequester() }

    LaunchedEffect(submitted, mode, sort) {
        if (submitted.isBlank()) return@LaunchedEffect
        val code = BalbumsConstants.parseReference(submitted)
        if (code != null) {
            onNavigateToItem(code)
            submitted = ""
        } else {
            viewModel.setSource(BalbumsSource.Browse(query = submitted, sort = sort, mode = mode))
        }
    }
    LaunchedEffect(Unit) { if (initialQuery.isNullOrBlank()) focus.requestFocus() }

    Scaffold(
        topBar = {
            SiteSearchAppBar(
                historySite = SiteType.BALBUMS,
                query = query,
                onQueryChange = { query = it },
                onSubmit = { submitted = query.trim() },
                onBack = onBack,
                hint = stringResource(R.string.balbums_search_hint),
                focusRequester = focus,
            )
        },
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            if (submitted.isBlank()) {
                SiteSearchPrompt(
    stringResource(R.string.balbums_search_prompt),
    site = SiteType.BALBUMS,
    query = query,
    onPick = { query = it; submitted = it.trim() },
)
            } else {
                SiteChipRow(
                    options = BalbumsConstants.SearchMode.entries,
                    selected = mode,
                    label = { it.title },
                    onSelect = { mode = it },
                    key = { it.name },
                )
                SiteChipRow(
                    options = BalbumsConstants.Sort.entries,
                    selected = sort,
                    label = { it.title },
                    onSelect = { sort = it },
                    key = { it.name },
                )
                state.heading?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                }
                BalbumsItemGrid(
                    state = state,
                    onRetry = { viewModel.refresh() },
                    onLoadMore = { viewModel.loadMore() },
                    onOpen = onNavigateToItem,
                    emptyHint = stringResource(R.string.balbums_no_results),
                )
            }
        }
    }
}
