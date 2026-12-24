package com.yenaly.han1meviewer.ui.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.yenaly.han1meviewer.SiteType

/**
 * Home page frame shared by sites: search top bar, pull to refresh and scroll-to-top
 * button around a grid that uses the provided [LazyGridState].
 */
@Composable
fun SiteHomeScaffold(
    site: SiteType,
    hint: String,
    onSearchClick: () -> Unit,
    loading: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null,
    content: @Composable (LazyGridState) -> Unit,
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            SiteHomeTopBar(
                site = site,
                hint = hint,
                onSearchClick = onSearchClick,
                action = action,
            )
        },
    ) { padding ->
        val gridState = rememberLazyGridState()
        Box(
            modifier = modifier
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
