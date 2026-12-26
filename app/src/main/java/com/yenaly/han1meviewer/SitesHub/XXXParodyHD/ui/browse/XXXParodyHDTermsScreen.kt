package com.yenaly.han1meviewer.SitesHub.XXXParodyHD.ui.browse

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SitesHub.XXXParodyHD.common.XXXParodyHDImageLoader
import com.yenaly.han1meviewer.SitesHub.XXXParodyHD.data.model.XXXParodyHDTerm
import com.yenaly.han1meviewer.SitesHub.XXXParodyHD.data.model.XXXParodyHDTermOption
import com.yenaly.han1meviewer.ui.component.SiteBackButton
import com.yenaly.han1meviewer.ui.component.SiteChipRow
import com.yenaly.han1meviewer.ui.component.SiteEmptyContent
import com.yenaly.han1meviewer.ui.component.SiteErrorContent
import com.yenaly.han1meviewer.ui.component.SiteLoadingContent
import com.yenaly.han1meviewer.ui.component.SiteTopAppBar
import com.yenaly.han1meviewer.ui.component.text.rememberSyncedTextFieldState

private fun XXXParodyHDTermOption.queryValue(key: String): String? =
    runCatching {
        val uri = java.net.URI(url)
        val query = uri.query.orEmpty()
        query.split('&').firstNotNullOfOrNull { pair ->
            val k = pair.substringBefore('=')
            val v = pair.substringAfter('=', "")
            if (k == key) java.net.URLDecoder.decode(v, "UTF-8") else null
        }
    }.getOrNull()

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun XXXParodyHDTermsScreen(
    title: String,
    path: String,
    onBack: () -> Unit,
    onOpenTerm: (String, String) -> Unit,
    viewModel: XXXParodyHDTermsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var query by rememberSaveable(path) { mutableStateOf("") }

    LaunchedEffect(title, path) {
        viewModel.load(title, path)
    }
    LaunchedEffect(state.search) {
        if (state.search == null && query.isNotBlank()) query = ""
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
                actions = {
                    IconButton(onClick = { viewModel.refresh() }) {
                        Icon(
                            Icons.Default.Refresh,
                            contentDescription = stringResource(R.string.xxxparodyhd_terms_refresh),
                        )
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            if (state.letters.isNotEmpty() || state.sorts.isNotEmpty()) {
                OutlinedTextField(
                    state = rememberSyncedTextFieldState(query, { query = it }),
                    lineLimits = TextFieldLineLimits.SingleLine,
                    label = { Text(stringResource(R.string.xxxparodyhd_terms_search)) },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    onKeyboardAction = { viewModel.submitSearch(query) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                )
            }
            if (state.letters.size > 1) {
                SiteChipRow(
                    options = state.letters,
                    selected = state.letters.firstOrNull { it.queryValue("l") == state.letter }
                        ?: state.letters.first(),
                    label = { it.title },
                    onSelect = { viewModel.setLetter(it.queryValue("l")) },
                    key = { it.title },
                )
            }
            if (state.sorts.size > 1) {
                SiteChipRow(
                    options = state.sorts,
                    selected = state.sorts.firstOrNull { it.queryValue("sort") == state.sort }
                        ?: state.sorts.firstOrNull { it.selected } ?: state.sorts.first(),
                    label = { it.title },
                    onSelect = { viewModel.setSort(it.queryValue("sort")) },
                    key = { it.title },
                )
            }
            Box(modifier = Modifier.fillMaxSize()) {
                when {
                    state.terms.isEmpty() && state.isLoading -> SiteLoadingContent()
                    state.terms.isEmpty() && state.error != null -> SiteErrorContent(
                        message = state.error,
                        onRetry = { viewModel.refresh() },
                    )

                    state.terms.isEmpty() -> SiteEmptyContent(
                        hint = stringResource(R.string.xxxparodyhd_terms_empty),
                    )

                    else -> LazyVerticalGrid(
                        columns = GridCells.Adaptive(128.dp),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(state.terms, key = { it.url }) { term ->
                            XXXParodyHDTermCard(
                                term = term,
                                onClick = { onOpenTerm(term.title, term.path) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun XXXParodyHDTermCard(
    term: XXXParodyHDTerm,
    onClick: () -> Unit,
) {
    val imageLoader = XXXParodyHDImageLoader.get(LocalContext.current)
    ElevatedCard(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Column {
            if (term.coverUrl.isNotBlank()) {
                AsyncImage(
                    model = term.coverUrl,
                    imageLoader = imageLoader,
                    contentDescription = term.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(2f / 3f),
                )
            }
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = term.title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (term.count.isNotBlank()) {
                    Text(
                        text = term.count,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
