package com.yenaly.han1meviewer.SitesHub.PornHoarder.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SitesHub.PornHoarder.common.PornHoarderAuth
import com.yenaly.han1meviewer.SitesHub.PornHoarder.common.PornHoarderImageLoader
import com.yenaly.han1meviewer.SitesHub.PornHoarder.data.model.PornHoarderChannel
import com.yenaly.han1meviewer.SitesHub.PornHoarder.data.model.PornHoarderChannelKind
import com.yenaly.han1meviewer.ui.component.GlobalToasts
import com.yenaly.han1meviewer.ui.component.SiteListScaffold
import com.yenaly.han1meviewer.ui.component.content.LoginLockedScreen
import com.yenaly.han1meviewer.ui.component.social.CollapsingProfileLayout
import com.yenaly.han1meviewer.ui.component.social.SocialActionButton
import com.yenaly.han1meviewer.ui.component.social.SocialButtonStyle
import com.yenaly.han1meviewer.ui.component.social.SocialChip
import com.yenaly.han1meviewer.ui.component.social.SocialDefaults
import com.yenaly.han1meviewer.ui.component.social.SocialProfileHeader
import com.yenaly.han1meviewer.ui.component.social.SocialTabRow
import com.yenaly.han1meviewer.ui.component.social.SocialTone

private fun isPornHoarderAccountPath(path: String): Boolean {
    val clean = path.trim().substringBefore('?')
    return clean.startsWith("/watchlist") ||
        clean.startsWith("/favourite-videos") ||
        clean.startsWith("/subscriptions")
}

private val PornHoarderChannel.hasProfileInfo: Boolean
    get() = name.isNotBlank() ||
        avatarUrl.isNotBlank() ||
        coverUrl.isNotBlank() ||
        description.isNotBlank() ||
        summaryText.isNotBlank() ||
        tabs.isNotEmpty()

private val PornHoarderChannel.isCommunity: Boolean
    get() = kind == PornHoarderChannelKind.STUDIO || kind == PornHoarderChannelKind.TAG

private data class PornHoarderDisplayTab(val label: String, val path: String)

private fun normalizedTabPath(path: String): String =
    path.trim().substringBefore('?').substringBefore('#').trimEnd('/')

private val CHANNEL_BASE_PATH_REGEX =
    Regex("""^/((?:pornstar|porn-star|studio|porn-studio|tag|porn-tag)/[^/]+)""")

private fun tabSection(path: String): String {
    val clean = normalizedTabPath(path).lowercase()
    return when {
        clean.contains("/search") -> "search"
        clean.contains("/popular-videos") -> "popular"
        clean.endsWith("/videos") || clean.contains("/videos/") -> "videos"
        clean.contains("action=videos") -> "videos"
        else -> "home"
    }
}

private fun channelBasePath(path: String): String? {
    val clean = path.trim().substringBefore('?').substringBefore('#')
    val match = CHANNEL_BASE_PATH_REGEX.find(clean) ?: return null
    return "/${match.groupValues[1]}/"
}

private fun selectedChannelTabIndex(tabs: List<PornHoarderDisplayTab>, path: String): Int {
    if (tabs.isEmpty()) return 0
    val target = tabSection(path)
    val matching = tabs.indexOfFirst { tabSection(it.path) == target }
    return if (matching >= 0) matching else 0
}

@Composable
fun PornHoarderListScreen(
    title: String,
    path: String,
    onBack: () -> Unit,
    onNavigateToVideo: (String) -> Unit,
    onSignIn: () -> Unit = {},
    onOpenPath: (title: String, path: String) -> Unit = { _, _ -> },
    viewModel: PornHoarderListViewModel = hiltViewModel(),
) {
    val loggedIn by PornHoarderAuth.loggedIn.collectAsStateWithLifecycle()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val channel by viewModel.channel.collectAsStateWithLifecycle()
    val channelBusy by viewModel.channelBusy.collectAsStateWithLifecycle()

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

    val rawChannel = channel
    val effectiveKind = rawChannel?.kind?.takeIf { it != PornHoarderChannelKind.UNKNOWN }
        ?: PornHoarderChannelKind.fromPath(path)
    val currentChannel = rawChannel?.let { ch ->
        if (ch.kind == effectiveKind) ch else ch.copy(kind = effectiveKind)
    }
    val hasProfile = currentChannel?.hasProfileInfo == true
    val screenTitle = currentChannel?.name?.takeIf { it.isNotBlank() } ?: title
    val homeTabLabel = stringResource(R.string.pornhoarder_channel_tab_home)
    val videosTabLabel = stringResource(R.string.pornhoarder_channel_tab_videos)
    val popularTabLabel = stringResource(R.string.pornhoarder_channel_tab_popular)
    val displayTabs = buildList {
        val parsed = currentChannel?.tabs.orEmpty().filter { tabSection(it.path) != "search" }
        val labels = mapOf(
            "home" to homeTabLabel,
            "videos" to videosTabLabel,
            "popular" to popularTabLabel,
        )
        val sections = listOf("home", "videos", "popular")
        val supportsSectionTabs = effectiveKind == PornHoarderChannelKind.PORNSTAR ||
            effectiveKind == PornHoarderChannelKind.STUDIO ||
            effectiveKind == PornHoarderChannelKind.TAG
        val base = if (supportsSectionTabs) {
            channelBasePath(path)
                ?: parsed.firstNotNullOfOrNull { channelBasePath(it.path) }
        } else {
            null
        }
        val fallback = if (base != null) {
            mapOf(
                "home" to base,
                "videos" to "${base}videos/",
                "popular" to "${base}popular-videos/",
            )
        } else {
            emptyMap()
        }
        sections.forEach { section ->
            val parsedPath = parsed.firstOrNull { tabSection(it.path) == section }?.path
            val target = parsedPath ?: fallback[section]
            if (target != null) {
                add(PornHoarderDisplayTab(labels.getValue(section), target))
            }
        }
        parsed.filter { tabSection(it.path) !in sections }
            .forEach { add(PornHoarderDisplayTab(it.label, it.path)) }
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
        title = screenTitle,
        onBack = onBack,
        loading = state.isLoading,
        onRefresh = { viewModel.refresh() },
    ) { gridState ->
        if (currentChannel != null && hasProfile) {
            val selectedTab = selectedChannelTabIndex(displayTabs, path)
            CollapsingProfileLayout(
                modifier = Modifier.fillMaxSize(),
                header = {
                    PornHoarderProfileHeader(
                        channel = currentChannel,
                        fallbackTitle = title,
                        channelBusy = channelBusy,
                        onToggleSubscribe = { viewModel.toggleChannel() },
                    )
                },
                pinned = {
                    if (displayTabs.isNotEmpty()) {
                        Surface(color = MaterialTheme.colorScheme.background) {
                            SocialTabRow(
                                labels = displayTabs.map { it.label },
                                selectedIndex = selectedTab,
                                onSelect = { index ->
                                    val tab = displayTabs.getOrNull(index)
                                    if (tab != null && normalizedTabPath(tab.path) != normalizedTabPath(path)) {
                                        onOpenPath(tab.label, tab.path)
                                    }
                                },
                                community = currentChannel.isCommunity,
                                showSingle = true,
                            )
                        }
                    }
                },
            ) {
                PornHoarderVideoGrid(
                    state = state,
                    gridState = gridState,
                    onRetry = { viewModel.refresh() },
                    onLoadMore = { viewModel.loadMore() },
                    onOpenVideo = onNavigateToVideo,
                    emptyHint = emptyHint,
                )
            }
        } else {
            val channelHeader: (@Composable () -> Unit)? = currentChannel?.let { ch ->
                {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (ch.canSubscribe) {
                            SocialActionButton(
                                label = stringResource(
                                    if (ch.subscribed) R.string.site_subscribed
                                    else R.string.site_subscribe,
                                ),
                                onClick = { viewModel.toggleChannel() },
                                style = if (ch.subscribed) SocialButtonStyle.Tonal else SocialButtonStyle.Primary,
                                loading = channelBusy,
                            )
                        }
                    }
                }
            }
            PornHoarderVideoGrid(
                state = state,
                gridState = gridState,
                onRetry = { viewModel.refresh() },
                onLoadMore = { viewModel.loadMore() },
                onOpenVideo = onNavigateToVideo,
                header = channelHeader,
                emptyHint = emptyHint,
            )
        }
    }
}

@Composable
private fun PornHoarderProfileHeader(
    channel: PornHoarderChannel,
    fallbackTitle: String,
    channelBusy: Boolean,
    onToggleSubscribe: () -> Unit,
) {
    val imageLoader = PornHoarderImageLoader.get(LocalContext.current)
    val community = channel.isCommunity
    val kindLabel = when (channel.kind) {
        PornHoarderChannelKind.USER -> stringResource(R.string.pornhoarder_profile_kind_user)
        PornHoarderChannelKind.PORNSTAR -> stringResource(R.string.pornhoarder_profile_kind_pornstar)
        PornHoarderChannelKind.STUDIO -> stringResource(R.string.pornhoarder_profile_kind_studio)
        PornHoarderChannelKind.TAG -> stringResource(R.string.pornhoarder_profile_kind_tag)
        PornHoarderChannelKind.UNKNOWN -> null
    }
    val description = channel.description.trim()
    val summary = channel.summaryText.trim()
    val bio = description.ifBlank { summary }.takeIf { it.isNotBlank() }
    val metaLines = if (description.isNotBlank() && summary.isNotBlank() && summary != description) {
        listOf(summary)
    } else {
        emptyList()
    }
    val chips = if (kindLabel != null) listOf(SocialChip(kindLabel, SocialTone.Accent)) else emptyList()

    SocialProfileHeader(
        name = channel.name.ifBlank { fallbackTitle },
        coverUrl = channel.coverUrl.takeIf { it.isNotBlank() },
        avatarUrl = channel.avatarUrl.takeIf { it.isNotBlank() },
        avatarShape = if (community) SocialDefaults.CommunityAvatarShape else CircleShape,
        isCommunity = community,
        chips = chips,
        bio = bio,
        metaLines = metaLines,
        imageLoader = imageLoader,
        actions = if (channel.canSubscribe) {
            {
                SocialActionButton(
                    label = stringResource(
                        if (channel.subscribed) R.string.site_subscribed
                        else R.string.site_subscribe,
                    ),
                    onClick = onToggleSubscribe,
                    style = if (channel.subscribed) SocialButtonStyle.Tonal else SocialButtonStyle.Primary,
                    loading = channelBusy,
                    modifier = Modifier.weight(1f),
                )
            }
        } else {
            null
        },
    )
}
