package com.yenaly.han1meviewer.SitesHub.PornHub.ui.profile

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SitesHub.PornHub.common.PornHubConstants
import com.yenaly.han1meviewer.SitesHub.PornHub.common.PornHubImageLoader
import com.yenaly.han1meviewer.SitesHub.PornHub.data.model.PornHubProfile
import com.yenaly.han1meviewer.SitesHub.PornHub.ui.home.PornHubListSource
import com.yenaly.han1meviewer.SitesHub.PornHub.ui.home.PornHubListViewModel
import com.yenaly.han1meviewer.SitesHub.PornHub.ui.home.PornHubVideoGrid
import com.yenaly.han1meviewer.ui.component.SiteBackButton
import com.yenaly.han1meviewer.ui.component.SiteChipRow
import com.yenaly.han1meviewer.ui.component.SiteTopAppBar
import com.yenaly.han1meviewer.ui.component.social.CollapsingProfileLayout
import com.yenaly.han1meviewer.ui.component.social.SocialActionButton
import com.yenaly.han1meviewer.ui.component.social.SocialButtonStyle
import com.yenaly.han1meviewer.ui.component.social.SocialProfileHeader
import com.yenaly.han1meviewer.ui.component.social.SocialTabRow

private const val TAB_VIDEOS = "videos"
private const val TAB_GIFS = "gifs"
private const val TAB_ABOUT = "about"

/**
 * Performer / channel / member page ("community" profile): a collapsing header with the cover,
 * avatar, counts and subscribe button, and Videos / GIFs / About tabs below it.
 */
@Composable
fun PornHubProfileScreen(
    title: String,
    path: String,
    onBack: () -> Unit,
    onNavigateToVideo: (String) -> Unit,
    profileViewModel: PornHubProfileViewModel = hiltViewModel(),
    listViewModel: PornHubListViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val profileState by profileViewModel.state.collectAsStateWithLifecycle()
    val listState by listViewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(path) { profileViewModel.load(path) }
    LaunchedEffect(profileState.message) {
        profileState.message?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            profileViewModel.consumeMessage()
        }
    }

    // The video listing carries a header too; use it when the overview page could not be read.
    val profile: PornHubProfile? = profileState.profile ?: listState.profile

    val tabs = remember(profile, path) {
        buildList {
            add(TAB_VIDEOS)
            if (PornHubConstants.hasGifTab(path) && (profile == null || profile.tabs.isEmpty() || TAB_GIFS in profile.tabs)) {
                add(TAB_GIFS)
            }
            if (profile != null && (profile.bio.isNotBlank() || profile.details.isNotEmpty())) add(TAB_ABOUT)
        }
    }
    var tabIndex by rememberSaveable(path) { mutableIntStateOf(0) }
    val tab = tabs.getOrElse(tabIndex) { TAB_VIDEOS }
    val labels = tabs.map {
        when (it) {
            TAB_GIFS -> stringResource(R.string.pornhub_tab_gifs)
            TAB_ABOUT -> stringResource(R.string.pornhub_tab_about)
            else -> stringResource(R.string.pornhub_tab_videos)
        }
    }

    Scaffold(
        topBar = {
            SiteTopAppBar(
                title = {
                    Text(
                        profile?.name?.takeIf { it.isNotBlank() } ?: title,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = { SiteBackButton(onClick = onBack) },
            )
        },
    ) { padding ->
        CollapsingProfileLayout(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            header = {
                SocialProfileHeader(
                    name = profile?.name?.takeIf { it.isNotBlank() } ?: title,
                    coverUrl = profile?.coverUrl?.takeIf { it.isNotBlank() },
                    avatarUrl = profile?.avatarUrl?.takeIf { it.isNotBlank() },
                    verified = profile?.verified == true,
                    bio = profile?.bio?.takeIf { it.isNotBlank() }?.let { if (it.length > 180) it.take(180) + "…" else it },
                    metaLines = listOfNotNull(
                        profile?.stats?.takeIf { it.isNotEmpty() }?.joinToString("  ·  ")
                    ),
                    actions = profile?.channel?.takeIf { it.subscribeId.isNotBlank() }?.let { channel ->
                        {
                            SocialActionButton(
                                label = stringResource(
                                    if (channel.isSubscribed) R.string.pornhub_act_subscribed_label
                                    else R.string.pornhub_act_subscribe
                                ),
                                onClick = { profileViewModel.toggleSubscribe(path) },
                                style = if (channel.isSubscribed) SocialButtonStyle.Tonal else SocialButtonStyle.Primary,
                                loading = profileState.subscribeBusy,
                            )
                        }
                    },
                    imageLoader = PornHubImageLoader.get(context),
                    isCommunity = true,
                )
            },
            pinned = {
                SocialTabRow(
                    labels = labels,
                    selectedIndex = tabIndex.coerceIn(0, tabs.lastIndex),
                    onSelect = { tabIndex = it },
                    community = true,
                )
            },
        ) {
            when (tab) {
                TAB_GIFS -> PornHubGifsTab(path = path)
                TAB_ABOUT -> profile?.let { PornHubProfileAbout(it) }
                else -> PornHubProfileVideos(
                    path = path,
                    viewModel = listViewModel,
                    onNavigateToVideo = onNavigateToVideo,
                )
            }
        }
    }
}

@Composable
private fun PornHubProfileVideos(
    path: String,
    viewModel: PornHubListViewModel,
    onNavigateToVideo: (String) -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val sorts = remember(path) { PornHubConstants.sortOptionsFor(path) }
    var sortKey by rememberSaveable(path) { mutableStateOf(sorts.first().key) }
    val sort = sorts.firstOrNull { it.key == sortKey } ?: sorts.first()
    LaunchedEffect(path, sortKey) {
        viewModel.setSource(PornHubListSource.Browse(path, sort.param))
    }
    PornHubVideoGrid(
        header = {
            SiteChipRow(
                options = sorts,
                selected = sort,
                label = { it.title },
                onSelect = { sortKey = it.key },
                key = { it.key },
                horizontalPadding = 0.dp,
            )
        },
        state = state,
        gridState = rememberLazyGridState(),
        onRetry = { viewModel.refresh() },
        onLoadMore = { viewModel.loadMore() },
        onOpenVideo = onNavigateToVideo,
    )
}

@Composable
private fun PornHubProfileAbout(profile: PornHubProfile) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (profile.bio.isNotBlank()) {
            AboutCard(stringResource(R.string.pornhub_profile_bio)) {
                Text(profile.bio, style = MaterialTheme.typography.bodyMedium)
            }
        }
        if (profile.details.isNotEmpty()) {
            AboutCard(stringResource(R.string.pornhub_profile_details)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    profile.details.forEach { d ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top,
                        ) {
                            Text(
                                d.label,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(0.4f),
                            )
                            Text(
                                d.value,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(0.6f),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AboutCard(title: String, content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(
            modifier = Modifier.padding(PaddingValues(16.dp)),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            content()
        }
    }
}
