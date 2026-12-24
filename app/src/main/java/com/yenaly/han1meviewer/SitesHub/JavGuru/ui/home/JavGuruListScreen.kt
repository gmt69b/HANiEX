package com.yenaly.han1meviewer.SitesHub.JavGuru.ui.home

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.ui.unit.dp
import com.yenaly.han1meviewer.ui.component.SiteChipRow
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.yenaly.han1meviewer.SitesHub.JavGuru.common.JavGuruConstants
import com.yenaly.han1meviewer.ui.component.SiteBackButton
import com.yenaly.han1meviewer.ui.component.SitePullToRefresh
import com.yenaly.han1meviewer.ui.component.SiteScrollToTopButton
import com.yenaly.han1meviewer.ui.component.SiteListScaffold

@Composable
fun JavGuruListScreen(
    title: String,
    type: String,
    group: String,
    onBack: () -> Unit,
    onNavigateToVideo: (String) -> Unit,
    viewModel: JavGuruListViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    var genreKey by rememberSaveable { mutableStateOf(JavGuruConstants.GENRES.first().key) }
    var castKey by rememberSaveable { mutableStateOf(JavGuruConstants.CASTS.first().key) }
    var sortKey by rememberSaveable { mutableStateOf(JavGuruConstants.SORTS.first().key) }
    val genre = JavGuruConstants.GENRES.first { it.key == genreKey }
    val cast = JavGuruConstants.CASTS.first { it.key == castKey }
    val sort = JavGuruConstants.SORTS.first { it.key == sortKey }
    val filterable = !(type == "path" && !group.startsWith("/category/"))

    val headerContent: (@Composable () -> Unit)? = if (filterable) {
        @Composable {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            SiteChipRow(
                                options = JavGuruConstants.GENRES,
                                selected = genre,
                                label = { it.title },
                                onSelect = { genreKey = it.key },
                                key = { it.key },
                                horizontalPadding = 0.dp,
                            )
                            SiteChipRow(
                                options = JavGuruConstants.CASTS,
                                selected = cast,
                                label = { it.title },
                                onSelect = { castKey = it.key },
                                key = { it.key },
                                horizontalPadding = 0.dp,
                            )
                            SiteChipRow(
                                options = JavGuruConstants.SORTS,
                                selected = sort,
                                label = { it.title },
                                onSelect = { sortKey = it.key },
                                key = { it.key },
                                horizontalPadding = 0.dp,
                            )
                        }
                    }
    } else null

    LaunchedEffect(type, group, genreKey, castKey, sortKey) {
        val path = if (type == "path") group else JavGuruConstants.entityPath(type, group)
        val query = if (filterable) {
            JavGuruConstants.joinQuery(genre.query, cast.query, sort.query)
        } else ""
        viewModel.setSource(JavGuruSource.Listing(path, query))
    }

    SiteListScaffold(
        title = title,
        onBack = onBack,
        loading = state.isLoading,
        onRefresh = { viewModel.refresh() },
    ) { gridState ->
        JavGuruVideoGrid(
            header = headerContent,
            state = state,
            gridState = gridState,
            onRetry = { viewModel.refresh() },
            onLoadMore = { viewModel.loadMore() },
            onOpenVideo = onNavigateToVideo,
        )
    }
}
