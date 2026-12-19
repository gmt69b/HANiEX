package com.yenaly.han1meviewer.SitesHub.PornHub.ui.library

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SitesHub.PornHub.common.PornHubAuth
import com.yenaly.han1meviewer.SitesHub.PornHub.common.PornHubImageLoader
import com.yenaly.han1meviewer.SitesHub.PornHub.data.model.PornHubNotification
import com.yenaly.han1meviewer.SitesHub.PornHub.ui.login.rememberPornHubLoginLauncher
import com.yenaly.han1meviewer.ui.component.SiteBackButton
import com.yenaly.han1meviewer.ui.component.SiteEmptyContent
import com.yenaly.han1meviewer.ui.component.SiteErrorContent
import com.yenaly.han1meviewer.ui.component.SiteLoadingContent
import com.yenaly.han1meviewer.ui.component.SitePullToRefresh
import com.yenaly.han1meviewer.ui.component.SiteTopAppBar
import com.yenaly.han1meviewer.ui.component.content.LoginLockedContent

/**
 * The account's notification feed. Entries that carry a video open it; entries from another
 * user open that user's page.
 */
@Composable
fun PornHubNotificationsScreen(
    onBack: () -> Unit,
    onNavigateToVideo: (String) -> Unit,
    onNavigateToProfile: (title: String, path: String) -> Unit,
    viewModel: PornHubNotificationsViewModel = hiltViewModel(),
) {
    val loggedIn by PornHubAuth.loggedIn.collectAsStateWithLifecycle()
    val launchLogin = rememberPornHubLoginLauncher()
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(loggedIn) {
        if (loggedIn) viewModel.load()
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            SiteTopAppBar(
                title = { Text(stringResource(R.string.pornhub_notifications)) },
                navigationIcon = { SiteBackButton(onClick = onBack) },
            )
        },
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            when {
                !loggedIn -> LoginLockedContent(onSignIn = launchLogin)
                state.items.isEmpty() && state.isLoading -> SiteLoadingContent()
                state.items.isEmpty() && state.error != null -> SiteErrorContent(
                    message = state.error,
                    onRetry = { viewModel.load(force = true) },
                )
                state.items.isEmpty() -> SiteEmptyContent(
                    hint = stringResource(R.string.pornhub_notifications_empty),
                )
                else -> SitePullToRefresh(
                    loading = state.isLoading,
                    onRefresh = { viewModel.load(force = true) },
                    modifier = Modifier.fillMaxSize(),
                ) {
                    LazyColumn(modifier = Modifier.fillMaxSize()) {
                        items(state.items, key = { it.id }) { n ->
                            NotificationRow(
                                n = n,
                                onClick = when {
                                    n.videoCode != null -> ({ onNavigateToVideo(n.videoCode) })
                                    n.actorPath.isNotBlank() ->
                                        ({ onNavigateToProfile(n.actor.ifBlank { n.actorPath }, n.actorPath) })
                                    else -> null
                                },
                            )
                            HorizontalDivider()
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NotificationRow(n: PornHubNotification, onClick: (() -> Unit)?) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        if (n.avatarUrl.isNotBlank()) {
            AsyncImage(
                model = n.avatarUrl,
                imageLoader = PornHubImageLoader.get(LocalContext.current),
                contentDescription = null,
                modifier = Modifier.size(40.dp).clip(CircleShape),
            )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(n.text, style = MaterialTheme.typography.bodyLarge)
            if (n.body.isNotBlank()) {
                Text(
                    n.body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (n.date.isNotBlank()) {
                Text(
                    n.date,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
