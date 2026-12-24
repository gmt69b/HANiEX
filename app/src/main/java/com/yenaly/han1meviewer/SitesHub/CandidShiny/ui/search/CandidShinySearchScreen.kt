package com.yenaly.han1meviewer.SitesHub.CandidShiny.ui.search

import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.R
import androidx.compose.ui.res.stringResource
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.yenaly.han1meviewer.SitesHub.CandidShiny.common.CandidShinyConstants
import com.yenaly.han1meviewer.SitesHub.CandidShiny.ui.home.CandidShinyListViewModel
import com.yenaly.han1meviewer.SitesHub.CandidShiny.ui.home.CandidShinyListSource
import com.yenaly.han1meviewer.SitesHub.CandidShiny.ui.home.CandidShinyVideoGrid
import com.yenaly.han1meviewer.ui.component.SiteSimpleSearchScreen

@Composable
fun CandidShinySearchScreen(
    initialQuery: String?,
    onBack: () -> Unit,
    onNavigateToVideo: (String) -> Unit,
    viewModel: CandidShinyListViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    SiteSimpleSearchScreen(
        site = SiteType.CANDIDSHINY,
        initialQuery = initialQuery,
        hint = stringResource(R.string.candidshiny_search_hint),
        prompt = stringResource(R.string.candidshiny_search_prompt),
        onBack = onBack,
        onSearch = { submitted, clear ->
            val code = CandidShinyConstants.parseVideoReference(submitted)
            if (code != null) {
                onNavigateToVideo(code)
                clear()
            } else {
                viewModel.setSource(CandidShinyListSource.Search(submitted))
            }
        },
    ) {
        CandidShinyVideoGrid(
            state = state,
            onRetry = { viewModel.refresh() },
            onLoadMore = { viewModel.loadMore() },
            onOpenVideo = onNavigateToVideo,
            emptyHint = stringResource(R.string.candidshiny_no_results),
        )
    }
}
