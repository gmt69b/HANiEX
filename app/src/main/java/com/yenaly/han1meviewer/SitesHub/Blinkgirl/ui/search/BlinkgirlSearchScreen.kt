package com.yenaly.han1meviewer.SitesHub.Blinkgirl.ui.search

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
import com.yenaly.han1meviewer.SitesHub.Blinkgirl.common.BlinkgirlConstants
import com.yenaly.han1meviewer.SitesHub.Blinkgirl.ui.home.BlinkgirlAlbumGrid
import com.yenaly.han1meviewer.SitesHub.Blinkgirl.ui.home.BlinkgirlListViewModel
import com.yenaly.han1meviewer.SitesHub.Blinkgirl.ui.home.BlinkgirlSource
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.ui.component.SiteSimpleSearchScreen

@Composable
fun BlinkgirlSearchScreen(
    initialQuery: String?,
    onBack: () -> Unit,
    onNavigateToAlbum: (String) -> Unit,
    viewModel: BlinkgirlListViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    SiteSimpleSearchScreen(
        site = SiteType.BLINKGIRL,
        initialQuery = initialQuery,
        hint = stringResource(R.string.blinkgirl_search_hint),
        prompt = stringResource(R.string.blinkgirl_search_prompt),
        onBack = onBack,
        onSearch = { submitted, clear ->
            val code = BlinkgirlConstants.parseAlbumReference(submitted)
            if (code != null) {
                onNavigateToAlbum(code)
                clear()
            } else {
                viewModel.setSource(BlinkgirlSource.Search(submitted))
            }
        },
    ) {
        state.heading?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )
        }
        BlinkgirlAlbumGrid(
            state = state,
            onRetry = { viewModel.refresh() },
            onLoadMore = { viewModel.loadMore() },
            onOpenAlbum = onNavigateToAlbum,
            emptyHint = stringResource(R.string.blinkgirl_no_results),
        )
    }
}
