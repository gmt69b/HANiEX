package com.yenaly.han1meviewer.SitesHub.PornHoarder.ui.video

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.AssistChip
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.hls.HlsMediaSource
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import coil3.ImageLoader
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.SitesHub.PornHoarder.common.PornHoarderAuth
import com.yenaly.han1meviewer.SitesHub.PornHoarder.common.PornHoarderImageLoader
import com.yenaly.han1meviewer.SitesHub.PornHoarder.data.model.PornHoarderDetail
import com.yenaly.han1meviewer.SitesHub.PornHoarder.data.model.PornHoarderLink
import com.yenaly.han1meviewer.SitesHub.PornHoarder.data.remote.PornHoarderNetwork
import com.yenaly.han1meviewer.SitesHub.PornHoarder.ui.history.PornHoarderHistoryViewModel
import com.yenaly.han1meviewer.SitesHub.PornHoarder.ui.home.PornHoarderGridCard
import com.yenaly.han1meviewer.SitesHub.PornHoarder.ui.home.rememberPornHoarderGridColumns
import com.yenaly.han1meviewer.ui.component.CollapsingPlayerLayout
import com.yenaly.han1meviewer.ui.component.ExpandableRichText
import com.yenaly.han1meviewer.ui.component.GlobalToasts
import com.yenaly.han1meviewer.ui.component.SiteBackWithHomeButton
import com.yenaly.han1meviewer.ui.component.SiteErrorContent
import com.yenaly.han1meviewer.ui.component.SiteLoadingContent
import com.yenaly.han1meviewer.ui.component.SiteTopAppBar
import com.yenaly.han1meviewer.ui.component.SiteVideoActionBar
import com.yenaly.han1meviewer.ui.component.SiteVideoMetaRow
import com.yenaly.han1meviewer.ui.component.SiteVideoSectionHeader
import com.yenaly.han1meviewer.ui.component.SiteVideoTags
import com.yenaly.han1meviewer.ui.component.SiteVideoTitle
import com.yenaly.han1meviewer.ui.component.player.PipSupport
import com.yenaly.han1meviewer.ui.component.player.SitePipEffect
import com.yenaly.han1meviewer.ui.component.player.SitePlayerLifecycleEffect
import com.yenaly.han1meviewer.ui.component.player.SitePlayerReleaseEffect
import com.yenaly.han1meviewer.ui.component.player.SitePlayerSettings
import com.yenaly.han1meviewer.ui.component.player.SitePlayerSourceEffect
import com.yenaly.han1meviewer.ui.component.player.SiteProgressSaveEffect
import com.yenaly.han1meviewer.ui.component.player.enterSiteFullscreen
import com.yenaly.han1meviewer.ui.component.player.exitSiteFullscreen
import com.yenaly.han1meviewer.ui.component.player.isDecoderProblem
import com.yenaly.han1meviewer.ui.component.player.rememberSiteSubtitles
import com.yenaly.han1meviewer.ui.component.social.SocialAvatar
import com.yenaly.han1meviewer.util.copyToClipboard
import com.yenaly.han1meviewer.util.ignoreErrors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

private const val PLAYER_TAG = "PornHoarderPlayer"
private const val RESUME_THRESHOLD_MS = 5_000L
private const val RESUME_CLAMP_BACKOFF_MS = 5_000L
private const val SAVE_INTERVAL_MS = 2_000L
private const val DELTA_GUARD_MS = 10_000L
private const val SERVER_PREVIEW_COUNT = 12

private tailrec fun Context.findHostActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findHostActivity()
    else -> null
}

private fun buildPornHoarderMediaSource(context: Context, url: String, referer: String): MediaSource {
    val base = referer.ifBlank { PornHoarderNetwork.get().baseUrl.trimEnd('/') + "/" }
    val streamOrigin = runCatching {
        val u = java.net.URI(base)
        if (u.host.isNullOrBlank()) null else "${u.scheme ?: "https"}://${u.host}"
    }.getOrNull()
    val client = PornHoarderNetwork.get().sharedOkHttpClient.newBuilder()
        .addInterceptor { chain ->
            val request = chain.request()
            val builder = request.newBuilder()
            if (request.header("Referer").isNullOrBlank()) builder.header("Referer", base)
            if (request.header("Origin").isNullOrBlank() && streamOrigin != null) {
                builder.header("Origin", streamOrigin)
            }
            chain.proceed(builder.build())
        }
        .build()
    val http = OkHttpDataSource.Factory(client)
        .setDefaultRequestProperties(hashMapOf("Referer" to base, "Accept" to "*/*"))
    val dsFactory = DefaultDataSource.Factory(context, http)
    val mediaItem = MediaItem.Builder().setUri(url).build()
    val isHls = url.startsWith("data:application/vnd.apple.mpegurl", ignoreCase = true) ||
        url.substringBefore('?').contains(".m3u8", ignoreCase = true)
    return if (isHls) {
        HlsMediaSource.Factory(dsFactory).createMediaSource(mediaItem)
    } else {
        ProgressiveMediaSource.Factory(dsFactory).createMediaSource(mediaItem)
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PornHoarderVideoScreen(
    videoCode: String,
    onBack: () -> Unit,
    onNavigateToVideo: (String) -> Unit,
    onNavigateToSearch: (String?) -> Unit,
    onNavigateToList: (String, String) -> Unit,
    onNavigateToAccount: () -> Unit = {},
    resumePosition: Long = 0L,
    viewModel: PornHoarderVideoViewModel = hiltViewModel(),
) {
    val historyRepo = hiltViewModel<PornHoarderHistoryViewModel>().repo
    val context = LocalContext.current
    val activity = remember(context) { context.findHostActivity() }

    val detailState by viewModel.detailState.collectAsStateWithLifecycle()
    val playerState by viewModel.playerState.collectAsStateWithLifecycle()
    val streamState by viewModel.streamState.collectAsStateWithLifecycle()
    val referer by viewModel.referer.collectAsStateWithLifecycle()
    val actions by viewModel.actions.collectAsStateWithLifecycle()
    val loggedIn by PornHoarderAuth.loggedIn.collectAsStateWithLifecycle()

    var pendingResume by remember { mutableLongStateOf(0L) }
    var resumeApplied by remember { mutableStateOf(false) }
    var showResumeDialog by remember { mutableStateOf(false) }

    val listState = rememberLazyListState()

    val subtitles = rememberSiteSubtitles()
    val subtitleText = subtitles.textAt(playerState.position)

    val exoPlayer = remember { mutableStateOf<ExoPlayer?>(null) }
    val currentMediaUrl = remember { mutableStateOf<String?>(null) }

    SitePlayerLifecycleEffect(
        activity = activity,
        isPlaying = { viewModel.playerState.value.isPlaying },
        isFullscreen = { viewModel.playerState.value.isFullscreen },
        onPause = { viewModel.setPlaying(false) },
        onLeaveFullscreen = { viewModel.setFullscreen(false) },
    )

    SitePlayerReleaseEffect(exoPlayer, currentMediaUrl, PLAYER_TAG)

    SitePlayerSourceEffect(
        url = playerState.url,
        isReady = playerState.isReady,
        speed = playerState.speed,
        exoPlayer = exoPlayer,
        currentMediaUrl = currentMediaUrl,
    ) { url -> buildPornHoarderMediaSource(context, url, referer) }

    DisposableEffect(exoPlayer.value) {
        val player = exoPlayer.value
        val listener = object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) {
                // Decoder problems are handled by the shared player (mpv), not by another source.
                if (error.isDecoderProblem()) return
                currentMediaUrl.value?.let { viewModel.onPlaybackFailed(it) }
            }
        }
        player?.addListener(listener)
        onDispose { player?.removeListener(listener) }
    }

    val playerConfig = SitePlayerSettings.config(SiteType.PORNHOARDER)
    val inPip = PipSupport.instance().inPip
    SitePipEffect(site = SiteType.PORNHOARDER, isPlaying = playerState.isPlaying)
    LaunchedEffect(playerConfig.defaultSpeed) {
        viewModel.setSpeed(playerConfig.defaultSpeed)
    }
    LaunchedEffect(playerState.isReady, playerState.url, playerConfig.autoPlay) {
        if (playerConfig.autoPlay && playerState.isReady && playerState.url.isNotBlank()) {
            delay(500)
            if (!showResumeDialog && !viewModel.playerState.value.isPlaying) {
                viewModel.setPlaying(true)
            }
        }
    }

    LaunchedEffect(videoCode) {
        viewModel.load(videoCode)
        resumeApplied = false
        pendingResume = 0L
    }

    LaunchedEffect(Unit) {
        viewModel.actionMessages.collect { GlobalToasts.show(it) }
    }

    LaunchedEffect(loggedIn) {
        if (loggedIn) viewModel.refreshActions()
    }

    LaunchedEffect(videoCode, resumePosition) {
        showResumeDialog = false
        val history = withContext(Dispatchers.IO) { historyRepo.getByVideoCode(videoCode) }
        pendingResume = when {
            resumePosition > 0L -> resumePosition
            history != null && history.lastPosition > RESUME_THRESHOLD_MS &&
                    (history.totalDuration <= 0L ||
                            history.lastPosition < history.totalDuration - RESUME_CLAMP_BACKOFF_MS) ->
                history.lastPosition

            else -> 0L
        }
        if (pendingResume > 0L && playerConfig.resumePlayback) showResumeDialog = true
    }

    LaunchedEffect(playerState.duration, pendingResume, exoPlayer.value) {
        if (!resumeApplied && pendingResume > 0L && playerState.duration > 0L) {
            val maxSeek = (playerState.duration - RESUME_CLAMP_BACKOFF_MS).coerceAtLeast(0L)
            exoPlayer.value?.seekTo(pendingResume.coerceAtMost(maxSeek))
            resumeApplied = true
        }
    }

    LaunchedEffect(videoCode, detailState) {
        val viewed = (detailState as? PornHoarderDetailState.Success)?.detail ?: return@LaunchedEffect
        if (viewed.code != videoCode) return@LaunchedEffect
        withContext(Dispatchers.IO) {
            val _ = runCatching { historyRepo.recordView(videoCode, viewed.title, viewed.coverUrl) }
        }
    }

    SiteProgressSaveEffect(
        isPlaying = playerState.isPlaying,
        contentKey = detailState,
        position = { playerState.position },
        duration = { playerState.duration },
        intervalMs = SAVE_INTERVAL_MS,
        maxStepMs = DELTA_GUARD_MS,
    ) { pos, total ->
        val detail = (detailState as? PornHoarderDetailState.Success)?.detail
        if (detail != null && detail.code == videoCode) {
            historyRepo.upsertWatchProgress(
                videoCode = videoCode,
                title = detail.title,
                coverUrl = detail.coverUrl,
                currentPosition = pos,
                totalDuration = total,
                isPlaying = true,
                wasPlayed = pos >= total - RESUME_CLAMP_BACKOFF_MS,
            )
        }
    }

    fun enterFullscreen() {
        enterSiteFullscreen(activity)
        viewModel.setFullscreen(true)
    }

    fun exitFullscreen() {
        exitSiteFullscreen(activity)
        viewModel.setFullscreen(false)
    }

    BackHandler(enabled = playerState.isFullscreen) { exitFullscreen() }

    val detail = (detailState as? PornHoarderDetailState.Success)?.detail

    @Composable
    fun Player(fullscreen: Boolean, modifier: Modifier) {
        PornHoarderVideoPlayer(
            state = playerState,
            exoPlayer = exoPlayer.value,
            coverUrl = detail?.coverUrl.orEmpty(),
            isFullscreen = fullscreen,
            onPlayPause = { viewModel.setPlaying(!playerState.isPlaying) },
            onSeek = { pos -> exoPlayer.value?.seekTo(pos) },
            onSkip = { delta ->
                val current = exoPlayer.value?.currentPosition ?: 0L
                exoPlayer.value?.seekTo((current + delta).coerceAtLeast(0L))
            },
            onToggleFullscreen = { if (fullscreen) exitFullscreen() else enterFullscreen() },
            onPositionUpdate = { pos, dur -> viewModel.setPosition(pos, dur) },
            modifier = modifier,
            showResumeButton = !fullscreen && showResumeDialog,
            savedPosition = pendingResume,
            onResumeFromSaved = {
                exoPlayer.value?.seekTo(pendingResume)
                showResumeDialog = false
            },
            onStartFromBeginning = {
                exoPlayer.value?.seekTo(0)
                showResumeDialog = false
            },
            title = detail?.title.orEmpty(),
            onBack = { if (fullscreen) exitFullscreen() else onBack() },
            onSpeedSelect = { viewModel.setSpeed(it) },
            onQualitySelect = { viewModel.setQuality(it) },
            referer = referer,
            subtitleText = subtitleText,
        )
    }

    if (playerState.isFullscreen) {
        Dialog(
            onDismissRequest = { exitFullscreen() },
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false,
            ),
        ) {
            Player(fullscreen = true, modifier = Modifier.fillMaxSize())
        }
    }

    Scaffold(
        topBar = {
            if (!inPip) SiteTopAppBar(
                title = {
                    Text(
                        text = detail?.title ?: stringResource(R.string.video),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = { SiteBackWithHomeButton(onBack = onBack) },
            )
        },
    ) { paddingValues ->
        when (val state = detailState) {
            is PornHoarderDetailState.Loading -> SiteLoadingContent(modifier = Modifier.padding(paddingValues))
            is PornHoarderDetailState.Error -> SiteErrorContent(
                message = state.message,
                onRetry = { viewModel.load(videoCode, force = true) },
                modifier = Modifier.padding(paddingValues),
            )

            is PornHoarderDetailState.Success -> {
                val info = state.detail
                CollapsingPlayerLayout(
                    pip = inPip,
                    pinEnabled = playerConfig.pinVideo,
                    pinActive = playerState.isPlaying,
                    onPinClose = { viewModel.setPlaying(false) },
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues),
                    player = {
                        if (!playerState.isFullscreen) {
                            Player(fullscreen = false, modifier = Modifier.fillMaxWidth())
                        }
                    },
                    content = {
                        PornHoarderVideoContent(
                            info = info,
                            listState = listState,
                            streamState = streamState,
                            playerState = playerState,
                            videoCode = videoCode,
                            viewModel = viewModel,
                            onNavigateToVideo = onNavigateToVideo,
                            onNavigateToSearch = onNavigateToSearch,
                            onNavigateToList = onNavigateToList,
                            onNavigateToAccount = onNavigateToAccount,
                            actions = actions,
                            loggedIn = loggedIn,
                            onToggleFavourite = { viewModel.toggleFavourite() },
                            onToggleWatchlist = { viewModel.toggleWatchlist() },
                            onLike = { viewModel.likeVideo() },
                            subtitleCount = subtitles.count,
                            subtitlesVisible = subtitles.visible,
                            onToggleSubtitles = { subtitles.visible = it },
                            onPickSubtitleFile = { subtitles.pickFile() },
                            onRemoveSubtitle = { subtitles.remove() },
                        )
                    },
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PornHoarderVideoContent(
    info: PornHoarderDetail,
    listState: androidx.compose.foundation.lazy.LazyListState,
    streamState: PornHoarderStreamState,
    playerState: PornHoarderPlayerState,
    videoCode: String,
    viewModel: PornHoarderVideoViewModel,
    onNavigateToVideo: (String) -> Unit,
    onNavigateToSearch: (String?) -> Unit,
    onNavigateToList: (String, String) -> Unit,
    onNavigateToAccount: () -> Unit,
    actions: PornHoarderVideoActionsState,
    loggedIn: Boolean,
    onToggleFavourite: () -> Unit,
    onToggleWatchlist: () -> Unit,
    onLike: () -> Unit,
    subtitleCount: Int,
    subtitlesVisible: Boolean,
    onToggleSubtitles: (Boolean) -> Unit,
    onPickSubtitleFile: () -> Unit,
    onRemoveSubtitle: () -> Unit,
) {
    val context = LocalContext.current
    val imageLoader = remember(context) { PornHoarderImageLoader.get(context) }
    val copiedText = stringResource(R.string.pornhoarder_copied)
    var showAllServers by remember(info.code) { mutableStateOf(false) }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 12.dp,
            top = 12.dp,
            end = 12.dp,
            bottom = 24.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding(),
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item(key = "header") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SiteVideoTitle(title = info.title)
                SiteVideoMetaRow(
                    date = info.date.takeIf { it.isNotBlank() },
                    duration = info.durationSeconds.takeIf { it > 0 }?.let { secs ->
                        val h = secs / 3600
                        val m = (secs % 3600) / 60
                        val sec = secs % 60
                        if (h > 0) "%d:%02d:%02d".format(h, m, sec) else "%d:%02d".format(m, sec)
                    },
                    extras = listOfNotNull(
                        info.host.takeIf { it.isNotBlank() }
                            ?.let { Icons.Rounded.Storage to it },
                        info.size.takeIf { it.isNotBlank() }
                            ?.let { Icons.Default.HighQuality to it },
                        info.age.takeIf { it.isNotBlank() }
                            ?.let { Icons.Default.DateRange to it },
                    ),
                )
                if (info.authorName.isNotBlank()) {
                    val authorPath = info.authorPath
                    PornHoarderCreatorCard(
                        authorName = info.authorName,
                        authorAvatarUrl = info.authorAvatarUrl,
                        imageLoader = imageLoader,
                        onClick = authorPath.takeIf { it.isNotBlank() }?.let { path ->
                            { onNavigateToList(info.authorName, path) }
                        },
                    )
                }
            }
        }

        item(key = "account_actions") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (!loggedIn) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(start = 12.dp, end = 4.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.pornhoarder_sign_in_for_actions),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(onClick = onNavigateToAccount) {
                                Text(stringResource(R.string.pornhoarder_account_sign_in))
                            }
                        }
                    }
                }
                val lockedDescription = stringResource(R.string.pornhoarder_account_required)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    PornHoarderActionChip(
                        label = stringResource(
                            if (actions.liked) R.string.pornhoarder_liked
                            else R.string.pornhoarder_like,
                        ),
                        icon = if (actions.liked) Icons.Filled.ThumbUp else Icons.Outlined.ThumbUp,
                        selected = actions.liked,
                        onClick = onLike,
                        enabled = !actions.liked && actions.busy == null,
                        loading = actions.busy == "like",
                    )
                    PornHoarderActionChip(
                        label = stringResource(
                            if (actions.favourite) R.string.pornhoarder_favourited
                            else R.string.pornhoarder_favourite,
                        ),
                        icon = if (actions.favourite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        selected = actions.favourite,
                        onClick = {
                            if (loggedIn) onToggleFavourite() else onNavigateToAccount()
                        },
                        enabled = actions.busy == null,
                        loading = actions.busy == "favourite",
                        locked = !loggedIn,
                        lockedDescription = lockedDescription,
                    )
                    PornHoarderActionChip(
                        label = stringResource(
                            if (actions.inWatchlist) R.string.pornhoarder_in_watchlist
                            else R.string.pornhoarder_watchlist,
                        ),
                        icon = if (actions.inWatchlist) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                        selected = actions.inWatchlist,
                        onClick = {
                            if (loggedIn) onToggleWatchlist() else onNavigateToAccount()
                        },
                        enabled = actions.busy == null,
                        loading = actions.busy == "watchlist",
                        locked = !loggedIn,
                        lockedDescription = lockedDescription,
                    )
                }
            }
        }

        item(key = "actions") {
            SiteVideoActionBar(
                site = SiteType.PORNHOARDER,
                videoCode = videoCode,
                title = info.title,
                coverUrl = info.coverUrl,
                webUrl = info.pageUrl,
                downloadUrl = playerState.url.takeIf { it.isNotBlank() },
                downloadQuality = playerState.quality,
                resolveDownloadUrl = {
                    viewModel.playerState.value.url.takeIf { it.isNotBlank() }
                        ?: kotlinx.coroutines.withTimeoutOrNull(20_000L) {
                            viewModel.playerState.first { it.url.isNotBlank() }.url
                        }
                },
            )
        }

        if (info.description.isNotBlank()) {
            item(key = "description") {
                PornHoarderDetailCard {
                    SiteVideoSectionHeader(title = stringResource(R.string.pornhoarder_description))
                    ExpandableRichText(text = info.description)
                }
            }
        }

        if (info.pornstars.isNotEmpty()) {
            item(key = "pornstars") {
                PornHoarderDetailCard {
                    SiteVideoSectionHeader(title = stringResource(R.string.pornhoarder_info_pornstars))
                    PornHoarderLinkChipFlow(
                        links = info.pornstars,
                        onOpen = { link -> onNavigateToList(link.title, link.path) },
                    )
                }
            }
        }

        if (info.studios.isNotEmpty()) {
            item(key = "studios") {
                PornHoarderDetailCard {
                    SiteVideoSectionHeader(title = stringResource(R.string.pornhoarder_info_studio))
                    PornHoarderLinkChipFlow(
                        links = info.studios,
                        onOpen = { link -> onNavigateToList(link.title, link.path) },
                    )
                }
            }
        }

        if (info.tags.isNotEmpty()) {
            item(key = "tags") {
                PornHoarderDetailCard {
                    SiteVideoSectionHeader(title = stringResource(R.string.pornhoarder_info_tags))
                    SiteVideoTags(
                        tags = info.tags.map { it.title },
                        onTagClick = { title ->
                            info.tags.firstOrNull { it.title == title }
                                ?.let { onNavigateToList(it.title, it.path) }
                        },
                    )
                }
            }
        }

        if (info.downloads.isNotEmpty()) {
            item(key = "downloads") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SiteVideoSectionHeader(title = stringResource(R.string.pornhoarder_downloads))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        info.downloads.forEach { download ->
                            AssistChip(
                                onClick = {
                                    ignoreErrors {
                                        context.startActivity(
                                            Intent(Intent.ACTION_VIEW, Uri.parse(download.url))
                                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        )
                                    }
                                },
                                label = { Text(download.label) },
                            )
                        }
                    }
                }
            }
        }

        if (playerState.qualityOptions.isNotEmpty() || streamState is PornHoarderStreamState.Failed) {
            item(key = "quality") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (playerState.qualityOptions.isNotEmpty()) {
                        SiteVideoSectionHeader(title = stringResource(R.string.pornhoarder_quality_header))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            playerState.qualityOptions.keys.forEach { label ->
                                FilterChip(
                                    selected = label == playerState.quality,
                                    onClick = { viewModel.setQuality(label) },
                                    label = { Text(label) },
                                )
                            }
                        }
                    }
                    if (streamState is PornHoarderStreamState.Failed) {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = streamState.reason,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    style = MaterialTheme.typography.bodySmall,
                                )
                                TextButton(onClick = { viewModel.retry() }) {
                                    Text(stringResource(R.string.retry))
                                }
                            }
                        }
                    }
                }
            }
        }

        if (info.embedUrl.isNotBlank()) {
            item(key = "embed") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SiteVideoSectionHeader(title = stringResource(R.string.pornhoarder_embed))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        AssistChip(
                            onClick = {
                                info.embedUrl.copyToClipboard("PornHoarder player")
                                GlobalToasts.show(copiedText)
                            },
                            label = { Text(stringResource(R.string.pornhoarder_embed_copy_link)) },
                        )
                    }
                }
            }
        }

        item(key = "subtitles") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SiteVideoSectionHeader(title = stringResource(R.string.pornhoarder_subtitles))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    FilterChip(
                        selected = subtitlesVisible && subtitleCount > 0,
                        onClick = { onToggleSubtitles(!subtitlesVisible) },
                        enabled = subtitleCount > 0,
                        label = {
                            Text(
                                if (subtitleCount > 0) stringResource(
                                    R.string.pornhoarder_subtitle_show,
                                    subtitleCount,
                                ) else stringResource(R.string.pornhoarder_subtitle_none)
                            )
                        },
                    )
                    AssistChip(
                        onClick = onPickSubtitleFile,
                        label = { Text(stringResource(R.string.pornhoarder_subtitle_load_srt)) },
                    )
                    if (subtitleCount > 0) {
                        AssistChip(
                            onClick = onRemoveSubtitle,
                            label = { Text(stringResource(R.string.remove)) },
                        )
                    }
                }
            }
        }

        if (info.servers.isNotEmpty()) {
            item(key = "servers") {
                val labeledServers = remember(info.code, info.servers) {
                    val bases = info.servers.map { server ->
                        server.label.ifBlank { server.host }.ifBlank { "?" }
                    }
                    val totals = bases.groupingBy { it }.eachCount()
                    val seen = mutableMapOf<String, Int>()
                    info.servers.mapIndexed { index, server ->
                        val base = bases[index]
                        val number = (seen[base] ?: 0) + 1
                        seen[base] = number
                        server to if ((totals[base] ?: 0) > 1) "$base $number" else base
                    }
                }
                val visibleServers = if (showAllServers) labeledServers
                else labeledServers.take(SERVER_PREVIEW_COUNT)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SiteVideoSectionHeader(
                        title = stringResource(
                            R.string.pornhoarder_servers_count,
                            labeledServers.size,
                        )
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        visibleServers.forEach { (server, label) ->
                            AssistChip(
                                onClick = { onNavigateToVideo(server.code) },
                                label = { Text(label) },
                            )
                        }
                    }
                    if (labeledServers.size > SERVER_PREVIEW_COUNT) {
                        TextButton(onClick = { showAllServers = !showAllServers }) {
                            Text(
                                if (showAllServers) {
                                    stringResource(R.string.pornhoarder_show_less_servers)
                                } else {
                                    stringResource(
                                        R.string.pornhoarder_show_all_servers,
                                        labeledServers.size,
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }

        if (info.related.isNotEmpty()) {
            item(key = "related_header") {
                SiteVideoSectionHeader(title = stringResource(R.string.pornhoarder_related))
            }
            item(key = "related_grid") {
                val relatedColumns = rememberPornHoarderGridColumns()
                val watched = com.yenaly.han1meviewer.SitesHub.PornHoarder.ui.home.rememberPornHoarderWatched()
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    maxItemsInEachRow = relatedColumns,
                ) {
                    info.related.forEach { item ->
                        PornHoarderGridCard(
                            modifier = Modifier.weight(1f),
                            video = item,
                            isWatched = item.videoCode in watched,
                            imageLoader = imageLoader,
                            onOpen = { onNavigateToVideo(item.videoCode) },
                        )
                    }
                    repeat((relatedColumns - info.related.size % relatedColumns) % relatedColumns) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun PornHoarderDetailCard(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            content()
        }
    }
}

@Composable
private fun PornHoarderCreatorCard(
    authorName: String,
    authorAvatarUrl: String,
    imageLoader: ImageLoader,
    onClick: (() -> Unit)?,
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .then(onClick?.let { Modifier.clickable(onClick = it) } ?: Modifier),
        shape = RoundedCornerShape(16.dp),
        color = scheme.surfaceContainerLow,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SocialAvatar(
                url = authorAvatarUrl.takeIf { it.isNotBlank() },
                name = authorName,
                size = 44.dp,
                imageLoader = imageLoader,
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = stringResource(R.string.pornhoarder_info_author),
                    style = MaterialTheme.typography.labelSmall,
                    color = scheme.onSurfaceVariant,
                )
                Text(
                    text = authorName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (onClick != null) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = scheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun PornHoarderActionChip(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    enabled: Boolean,
    loading: Boolean = false,
    locked: Boolean = false,
    lockedDescription: String? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val container = if (selected) scheme.primaryContainer else scheme.surfaceContainerHigh
    val content = if (selected) scheme.onPrimaryContainer else scheme.onSurface
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .clickable(enabled = enabled, onClick = onClick),
        shape = RoundedCornerShape(50),
        color = container,
        contentColor = content,
        border = BorderStroke(
            1.dp,
            if (selected) scheme.primary.copy(alpha = 0.45f)
            else scheme.outlineVariant.copy(alpha = 0.5f),
        ),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            if (loading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp,
                    color = scheme.primary,
                )
            } else {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
            if (locked) {
                Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = lockedDescription,
                    modifier = Modifier.size(15.dp),
                    tint = scheme.onSurfaceVariant,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PornHoarderLinkChipFlow(
    links: List<PornHoarderLink>,
    onOpen: (PornHoarderLink) -> Unit,
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        links.forEach { link ->
            AssistChip(
                onClick = { onOpen(link) },
                label = {
                    Text(
                        text = link.title,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
            )
        }
    }
}
