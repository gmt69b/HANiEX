package com.yenaly.han1meviewer.ui.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow

/** Titled list page: back button, pull to refresh and scroll-to-top around a grid. */
@Composable
fun SiteListScaffold(
    title: String,
    onBack: () -> Unit,
    loading: Boolean,
    onRefresh: () -> Unit,
    content: @Composable (LazyGridState) -> Unit,
) {
    Scaffold(
        topBar = {
            SiteTopAppBar(
                title = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = { SiteBackButton(onClick = onBack) },
            )
        },
    ) { padding ->
        val gridState = rememberLazyGridState()
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            SitePullToRefresh(
                loading = loading,
                onRefresh = onRefresh,
                modifier = Modifier.fillMaxSize(),
            ) {
                content(gridState)
            }
            SiteScrollToTopButton(gridState)
        }
    }
}
