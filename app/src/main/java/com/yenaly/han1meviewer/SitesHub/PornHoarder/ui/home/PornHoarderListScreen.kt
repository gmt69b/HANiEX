package com.yenaly.han1meviewer.SitesHub.PornHoarder.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SitesHub.PornHoarder.common.PornHoarderAuth
import com.yenaly.han1meviewer.ui.component.GlobalToasts
import com.yenaly.han1meviewer.ui.component.SiteListScaffold
import com.yenaly.han1meviewer.ui.component.content.LoginLockedScreen

private fun isPornHoarderAccountPath(path: String): Boolean {
    val clean = path.trim().substringBefore('?')
    return clean.startsWith("/watchlist") ||
        clean.startsWith("/favourite-videos") ||
        clean.startsWith("/subscriptions")
}

@Composable
fun PornHoarderListScreen(
    title: String,
    path: String,
    onBack: () -> Unit,
    onNavigateToVideo: (String) -> Unit,
    onSignIn: () -> Unit = {},
    viewModel: PornHoarderListViewModel = hiltViewModel(),
) {
    val loggedIn by PornHoarderAuth.loggedIn.collectAsStateWithLifecycle()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val channel by viewModel.channel.collectAsStateWithLifecycle()
    val channelBusy by viewModel.channelBusy.collectAsStateWithLifecycle()
    val cardActions by viewModel.cardActions.collectAsStateWithLifecycle()

    if (isPornHoarderAccountPath(path) && !loggedIn) {
        LoginLockedScreen(
            title = title,
            onBack = onBack,
            onSignIn = onSignIn,
        )
        return
    }

    LaunchedEffect(path) {
        viewModel.clearChannel()
        viewModel.setSource(PornHoarderListSource.Path(path))
    }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { GlobalToasts.show(it) }
    }

    val channelHeader: (@Composable () -> Unit)? = if (channel != null) {
        val ch = channel!!
        {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FilterChip(
                    selected = ch.subscribed,
                    onClick = { viewModel.toggleChannel() },
                    enabled = !channelBusy,
                    label = {
                        Text(
                            stringResource(
                                if (ch.subscribed) R.string.pornhoarder_unsubscribe
                                else R.string.pornhoarder_subscribe,
                            )
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = if (ch.subscribed) Icons.Filled.Favorite
                            else Icons.Filled.FavoriteBorder,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                    },
                )
            }
        }
    } else {
        null
    }

    val emptyHint = when {
        path.startsWith("/favourite-videos") ->
            stringResource(R.string.pornhoarder_empty_favourites)

        path.startsWith("/subscriptions") ->
            stringResource(R.string.pornhoarder_empty_subscriptions)

        path.startsWith("/watchlist") ->
            stringResource(R.string.pornhoarder_empty_watchlist)

        else -> stringResource(R.string.pornhoarder_nothing_here)
    }

    SiteListScaffold(
        title = title,
        onBack = onBack,
        loading = state.isLoading,
        onRefresh = { viewModel.refresh() },
    ) { gridState ->
        PornHoarderVideoGrid(
            state = state,
            gridState = gridState,
            onRetry = { viewModel.refresh() },
            onLoadMore = { viewModel.loadMore() },
            onOpenVideo = onNavigateToVideo,
            header = channelHeader,
            emptyHint = emptyHint,
            cardActions = cardActions,
            onToggleWatchlist = { viewModel.toggleCardWatchlist(it) },
            onToggleFavourite = { viewModel.toggleCardFavourite(it) },
        )
    }
}