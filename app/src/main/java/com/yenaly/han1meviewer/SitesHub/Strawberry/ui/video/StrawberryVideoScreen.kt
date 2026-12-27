package com.yenaly.han1meviewer.SitesHub.Strawberry.ui.video

import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.layout.imePadding
import com.yenaly.han1meviewer.ui.component.SiteVideoTabsPage
import com.yenaly.han1meviewer.ui.component.SiteCommentsPage
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import com.yenaly.han1meviewer.ui.screen.rememberVideoGridColumns
import com.yenaly.han1meviewer.ui.component.SiteVideoSectionHeader
import com.yenaly.han1meviewer.ui.component.SiteBackWithHomeButton
import com.yenaly.han1meviewer.SitesHub.Strawberry.ui.components.StrawberryVideoCardItem
import com.yenaly.han1meviewer.SitesHub.Strawberry.ui.components.rememberStrawberryWatched
import com.yenaly.han1meviewer.ui.component.SiteCommentCard
import com.yenaly.han1meviewer.ui.component.SiteCommentComposer
import com.yenaly.han1meviewer.ui.component.SiteVideoRatingButtons
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Storage
import com.yenaly.han1meviewer.ui.component.SiteInfoRow
import com.yenaly.han1meviewer.ui.component.SiteInfoValue
import com.yenaly.han1meviewer.ui.component.SiteVideoInfoBox
import com.yenaly.han1meviewer.ui.component.SiteVideoMetaRow
import com.yenaly.han1meviewer.ui.component.SiteVideoTags
import com.yenaly.han1meviewer.ui.component.SiteVideoTitle
import com.yenaly.han1meviewer.util.PlayerOrientation
import androidx.compose.ui.res.stringResource
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.ui.component.CollapsingPlayerLayout
import com.yenaly.han1meviewer.ui.component.SiteTopAppBar
import com.yenaly.han1meviewer.ui.component.SiteLoadingContent
import com.yenaly.han1meviewer.ui.component.SiteErrorContent
import android.app.Activity
import android.content.pm.ActivityInfo
import androidx.activity.compose.BackHandler
import android.content.Context
import android.content.ContextWrapper
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.compose.ui.window.DialogWindowProvider
import kotlinx.coroutines.launch
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.History
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yenaly.han1meviewer.SitesHub.Strawberry.common.StrawberryUrlUtils
import com.yenaly.han1meviewer.SitesHub.Strawberry.data.model.StrawberryVideoDetail
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.ui.component.SiteVideoActionBar
import com.yenaly.han1meviewer.logic.state.VideoLoadingState
import com.yenaly.han1meviewer.ui.screen.rememberRandomLoadingHint
import com.yenaly.han1meviewer.util.applicationContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StrawberryVideoScreen(
    videoId: String,
    preferredQuality: String?,
    viewModel: StrawberryVideoViewModel,
    onBack: () -> Unit,
    onOpenVideo: (String) -> Unit,
    onOpenUser: (String) -> Unit,
    onOpenTag: (String) -> Unit,
    onLoadFailure: (String) -> Unit = {},
) {
    val state by viewModel.pageState.collectAsStateWithLifecycle()
    val playerState by viewModel.playerState.collectAsStateWithLifecycle()
    val showResumeBanner by viewModel.showResumeBanner.collectAsStateWithLifecycle()
    val resumePosition by viewModel.resumePosition.collectAsStateWithLifecycle()
    val inPip = com.yenaly.han1meviewer.ui.component.player.PipSupport.instance().inPip
    com.yenaly.han1meviewer.ui.component.player.SitePipEffect(
        site = com.yenaly.han1meviewer.SiteType.STRAWBERRY,
        isPlaying = playerState.playbackIntent == PlaybackIntent.Playing,
    )

    val context = LocalContext.current
    val exoPlayer = remember { com.yenaly.han1meviewer.ui.component.player.createSitePlayer(context) }
    DisposableEffect(exoPlayer) {
        onDispose { exoPlayer.release() }
    }

    DisposableEffect(playerState.isFullscreen) {
        val activity = context.findActivity()
        if (playerState.isFullscreen) {
            PlayerOrientation.instance().enterFullscreen(activity)
        }
        onDispose {
            if (playerState.isFullscreen) {
                activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            }
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                if (!com.yenaly.han1meviewer.ui.component.player.PipSupport.instance().inPip &&
                    viewModel.playerState.value.playbackIntent == PlaybackIntent.Playing
                ) {
                    viewModel.pausePlayback()
                }
                viewModel.persistProgress()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            viewModel.persistProgress()
        }
    }

    LaunchedEffect(Unit) {
        viewModel.setSpeed(
            com.yenaly.han1meviewer.ui.component.player.SitePlayerSettings
                .config(com.yenaly.han1meviewer.SiteType.STRAWBERRY).defaultSpeed
        )
    }

    val strawberryConfig = com.yenaly.han1meviewer.ui.component.player.SitePlayerSettings.config(com.yenaly.han1meviewer.SiteType.STRAWBERRY)
    var autoKicked by remember(videoId) { mutableStateOf(false) }
    LaunchedEffect(
        videoId, playerState.activeUrl, playerState.playbackIntent, state,
        playerState.isSwitchLoading,
    ) {
        if (!strawberryConfig.autoPlay || playerState.playbackIntent != PlaybackIntent.NotStarted) return@LaunchedEffect
        if (state !is VideoLoadingState.Success) return@LaunchedEffect
        if (showResumeBanner && strawberryConfig.resumePlayback) return@LaunchedEffect
        if (!autoKicked || !playerState.activeUrl.isNullOrBlank()) {
            autoKicked = true
            delay(400)
            viewModel.startPlayback()
        }
    }

    LaunchedEffect(videoId) {
        exoPlayer.stop()
        exoPlayer.clearMediaItems()
    }

    LaunchedEffect(videoId, preferredQuality) {
        viewModel.loadVideo(videoId, preferredQuality)
    }

    LaunchedEffect(playerState.playbackIntent) {
        if (playerState.playbackIntent != PlaybackIntent.NotStarted) {
            viewModel.persistProgress()
            viewModel.markCompletedIfNeeded()
        }
    }

    LaunchedEffect(playerState.playbackIntent) {
        if (playerState.playbackIntent != PlaybackIntent.Playing) return@LaunchedEffect
        while (isActive) {
            delay(10_000L)
            viewModel.persistProgress()
            viewModel.markCompletedIfNeeded()
        }
    }

    LaunchedEffect(state) {
        val s = state
        if (s is VideoLoadingState.Error) {
            onLoadFailure(s.throwable.message ?: applicationContext.getString(R.string.strawberry_video_failed))
        }
    }

    BackHandler(enabled = playerState.isFullscreen) {
        viewModel.setFullscreen(false)
    }

    val playPauseToggle: () -> Unit = {
        when (playerState.playbackIntent) {
            PlaybackIntent.NotStarted -> viewModel.startPlayback()
            PlaybackIntent.Playing -> viewModel.pausePlayback()
            PlaybackIntent.Paused -> viewModel.resumePlayback()
        }
    }

    val navigateToVideoAndCancel: (String) -> Unit = { id ->
        viewModel.cancelPendingExtraction()
        if (id != videoId) onOpenVideo(id)
    }

    if (playerState.isFullscreen) {
        Dialog(
            onDismissRequest = { viewModel.setFullscreen(false) },
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false,
            ),
        ) {
            val view = LocalView.current
            DisposableEffect(view) {
                val window = (view.parent as? DialogWindowProvider)?.window
                if (window != null) {
                    WindowCompat.setDecorFitsSystemWindows(window, false)
                    val controller = WindowInsetsControllerCompat(window, view)
                    controller.systemBarsBehavior =
                        WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                    controller.hide(WindowInsetsCompat.Type.systemBars())
                }
                onDispose { }
            }
            val info = (state as? VideoLoadingState.Success)?.info
            StrawberryVideoPlayer(
                state = playerState,
                isFullscreen = true,
                player = exoPlayer,
                title = info?.title.orEmpty(),
                onPlayPause = playPauseToggle,
                onSeek = viewModel::seekTo,
                onSeekBy = viewModel::seekBy,
                onSeekConsumed = viewModel::consumeSeek,
                onPositionUpdate = viewModel::onPositionUpdate,
                onQualityChange = viewModel::selectQuality,
                onSpeedChange = viewModel::setSpeed,
                onToggleFullscreen = { viewModel.setFullscreen(false) },
                onToggleMute = viewModel::toggleMute,
                onToggleLoop = viewModel::toggleLoop,
                onToggleLock = viewModel::toggleLock,
                onEnded = viewModel::onPlaybackEnded,
                onRetryQuality = { viewModel.selectQuality(it) },
                onStreamUnavailable = viewModel::markStreamUnavailable,
                onTokenExpired = {
                    viewModel.markStreamUnavailable(
                        playerState.currentQuality,
                        applicationContext.getString(R.string.strawberry_session_expired_sign_in_again_to),
                    )
                },
                coverUrl = info?.coverUrl?.takeIf { it.isNotBlank() },
                modifier = Modifier.fillMaxSize(),
            )
        }
    }

    Scaffold(
        topBar = {
            if (!inPip) SiteTopAppBar(
                title = {
                    val title = (state as? VideoLoadingState.Success)?.info?.title ?: stringResource(R.string.video)
                    Text(text = title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                },
                navigationIcon = {
                    SiteBackWithHomeButton(onBack = {
                        viewModel.cancelPendingExtraction()
                        onBack()
                    })
                },
            )
        },
    ) { paddingValues ->
        when (val s = state) {
            is VideoLoadingState.Loading -> SiteLoadingContent(
                modifier = Modifier.padding(paddingValues),
                message = rememberRandomLoadingHint(),
            )

            is VideoLoadingState.Error -> SiteErrorContent(
                message = s.throwable.message ?: stringResource(R.string.site_failed_to_load),
                onRetry = { viewModel.loadVideo(videoId, preferredQuality) },
                modifier = Modifier.padding(paddingValues),
            )

            is VideoLoadingState.NoContent -> SiteErrorContent(
                message = stringResource(R.string.strawberry_video_not_found),
                onRetry = { viewModel.loadVideo(videoId, preferredQuality) },
                modifier = Modifier.padding(paddingValues),
            )

            is VideoLoadingState.Success -> {
                val detail = s.info
                CollapsingPlayerLayout(
                    pip = inPip,
                    pinEnabled = strawberryConfig.pinVideo,
                    pinActive = playerState.playbackIntent == PlaybackIntent.Playing,
                    onPinClose = { viewModel.pausePlayback() },
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues),
                    player = {
                    Column {
                    if (!playerState.isFullscreen) {
                        StrawberryVideoPlayer(
                            state = playerState,
                            isFullscreen = false,
                            player = exoPlayer,
                            title = detail.title,
                            onBack = onBack,
                            onPlayPause = playPauseToggle,
                            onSeek = viewModel::seekTo,
                            onSeekBy = viewModel::seekBy,
                            onSeekConsumed = viewModel::consumeSeek,
                            onPositionUpdate = viewModel::onPositionUpdate,
                            onQualityChange = viewModel::selectQuality,
                            onSpeedChange = viewModel::setSpeed,
                            onToggleFullscreen = { viewModel.setFullscreen(true) },
                            onToggleMute = viewModel::toggleMute,
                            onToggleLoop = viewModel::toggleLoop,
                            onToggleLock = viewModel::toggleLock,
                            onEnded = viewModel::onPlaybackEnded,
                            onRetryQuality = { viewModel.selectQuality(it) },
                            onStreamUnavailable = viewModel::markStreamUnavailable,
                            onTokenExpired = {
                                viewModel.markStreamUnavailable(
                                    playerState.currentQuality,
                                    applicationContext.getString(R.string.strawberry_session_expired_sign_in_again_to),
                                )
                            },
                            coverUrl = detail.coverUrl.takeIf { it.isNotBlank() },
                        )
                    }
                    }
                    },
                    content = {
                    VideoDetailContent(
                        detail = detail,
                        onOpenUser = onOpenUser,
                        onOpenTag = onOpenTag,
                        onOpenVideo = navigateToVideoAndCancel,
                        header = {
                    if (showResumeBanner && com.yenaly.han1meviewer.ui.component.player.SitePlayerSettings.config(com.yenaly.han1meviewer.SiteType.STRAWBERRY).resumePlayback) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.History,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                )
                                Text(
                                    text = stringResource(R.string.site_resume_from, formatMillis(resumePosition)),
                                    modifier = Modifier.weight(1f),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                )
                                TextButton(onClick = {
                                    viewModel.startFromBeginning()
                                    viewModel.startPlayback()
                                }) { Text(stringResource(R.string.strawberry_restart)) }
                                FilledTonalButton(
                                    onClick = {
                                        viewModel.applyResume()
                                        viewModel.startPlayback()
                                    },
                                    shape = RoundedCornerShape(50),
                                ) { Text(stringResource(R.string.site_resume)) }
                            }
                        }
                    }

                        },
                        actions = {
                    SiteVideoActionBar(
                        site = SiteType.STRAWBERRY,
                        videoCode = videoId,
                        title = detail.title,
                        coverUrl = detail.coverUrl.takeIf { it.isNotBlank() },
                        webUrl = StrawberryUrlUtils.normalizeVideoUrl(videoId),

                        downloadUrl = playerState.activeUrl,
                        downloadQuality = playerState.currentQuality,
                        resolveDownloadUrl = {
                            val quality = playerState.currentQuality.ifBlank { com.yenaly.han1meviewer.SitesHub.Strawberry.common.StrawberrySitePreferences.preferredQuality }
                            com.yenaly.han1meviewer.SitesHub.Strawberry.data.remote.StrawberryStreamFetcher.instance()
                                .fetch(videoId, quality)?.url
                        },
                    )
                        },
                    )
                    },
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VideoDetailContent(
    detail: StrawberryVideoDetail,
    onOpenUser: (String) -> Unit,
    onOpenTag: (String) -> Unit,
    onOpenVideo: (String) -> Unit,
    header: @Composable () -> Unit = {},
    actions: @Composable () -> Unit = {},
) {
    val watchedIds = rememberStrawberryWatched()
    val scope = rememberCoroutineScope()
    val doneText = stringResource(R.string.strawberry_action_done)
    val failedText = stringResource(R.string.strawberry_action_failed)
    val sentText = stringResource(R.string.strawberry_comment_posted)
    var draft by rememberSaveable(detail.videoId) { mutableStateOf("") }
    var posting by remember(detail.videoId) { mutableStateOf(false) }
    fun toast(ok: Boolean, message: String) = com.yenaly.han1meviewer.ui.component.GlobalToasts.show(
        message,
        level = if (ok) com.yenaly.han1meviewer.ui.component.GlobalToasts.ToastLevel.SUCCESS
        else com.yenaly.han1meviewer.ui.component.GlobalToasts.ToastLevel.INFO,
    )
    fun runAction(url: String?) {
        if (url.isNullOrBlank()) return
        scope.launch {
            val r = com.yenaly.han1meviewer.SitesHub.Strawberry.data.remote.StrawberryNetworkRepo.instance()
                .performFileAction(url)
            toast(r.ok, if (r.ok) doneText else (r.message ?: failedText))
        }
    }
    val related: (LazyListScope.() -> Unit)? = if (detail.recommendedVideos.isNotEmpty()) {
        {
            if (detail.recommendedVideos.isNotEmpty()) {
                item(key = "related_header") {
                    SiteVideoSectionHeader(title = stringResource(R.string.strawberry_more_videos))
                }
                item(key = "related_grid") {
                    val columns = rememberVideoGridColumns()
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        maxItemsInEachRow = columns,
                    ) {
                        detail.recommendedVideos.forEach { card ->
                            StrawberryVideoCardItem(
                                card = card,
                                onClick = { onOpenVideo(card.videoId) },
                                modifier = Modifier.weight(1f),
                                isWatched = card.videoId in watchedIds,
                            )
                        }
                        repeat((columns - detail.recommendedVideos.size % columns) % columns) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    } else {
        null
    }
    Column(modifier = Modifier.fillMaxSize()) {
    header()
    SiteVideoTabsPage(
        contentKey = detail.videoId.toString(),
        commentCount = detail.comments.size,
        related = related,
        introduction = {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 12.dp, top = 12.dp, end = 12.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item(key = "title") {
            SiteVideoTitle(title = detail.title)
        }

        item(key = "meta") {
            SiteVideoMetaRow(
                leading = if (detail.likeUrl != null && detail.dislikeUrl != null) {
                    {
                        SiteVideoRatingButtons(
                            text = stringResource(R.string.strawberry_like),
                            liked = false,
                            disliked = false,
                            onLike = { runAction(detail.likeUrl) },
                            onDislike = { runAction(detail.dislikeUrl) },
                        )
                    }
                } else null,
                views = detail.viewsRaw,
                date = detail.uploadedAt,
                duration = detail.duration,
                extras = listOfNotNull(
                    detail.fileSize?.let { Icons.Rounded.Storage to it },
                    detail.downloadCount?.let { Icons.Rounded.Download to "$it" },
                    detail.favoriteCount?.let { Icons.Rounded.StarBorder to "$it" },
                ),
            )
        }

        item(key = "actions") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                actions()
                detail.bookmarkUrl?.let { url ->
                    FilledTonalButton(onClick = { runAction(url) }) {
                        Icon(Icons.Default.StarBorder, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.strawberry_bookmark))
                    }
                }
            }
        }

        item(key = "info") {
            SiteVideoInfoBox(
                rows = listOf(
                    SiteInfoRow(
                        label = stringResource(R.string.site_uploader),
                        values = listOfNotNull(detail.uploaderName).map { name ->
                            SiteInfoValue(
                                text = name,
                                onClick = {
                                    val path = com.yenaly.han1meviewer.SitesHub.Strawberry.common
                                    .StrawberryUrlUtils.extractUsername(detail.uploaderUrl)
                                    if (!path.isNullOrBlank()) onOpenUser(path)
                                },
                            )
                        },
                    ),
                    SiteInfoRow(
                        label = stringResource(R.string.site_info_categories),
                        values = listOfNotNull(detail.categoryName).map { SiteInfoValue(text = it) },
                    ),
                ),
            )
        }

        if (detail.tags.isNotEmpty()) {
            item(key = "tags") {
                SiteVideoTags(tags = detail.tags.map { it.name }, onTagClick = onOpenTag)
            }
        }
        if (!com.yenaly.han1meviewer.Preferences.relatedVideoAsTab) related?.invoke(this)
    }
        },
        comments = {
            var showComposer by rememberSaveable(detail.videoId) { mutableStateOf(false) }
            SiteCommentsPage(
                comments = detail.comments,
                composerVisible = showComposer && detail.commentForm != null,
                onOpenComposer = if (detail.commentForm != null) {
                    { showComposer = true }
                } else null,
                composer = {
                    SiteCommentComposer(
                        replyingTo = null,
                        sending = posting,
                        enabled = true,
                        onCancelReply = {},
                        placeholder = stringResource(R.string.strawberry_add_comment),
                        draft = draft,
                        onDraftChange = { draft = it },
                        onSend = { body ->
                            posting = true
                            scope.launch {
                                val r = com.yenaly.han1meviewer.SitesHub.Strawberry.data.remote
                                    .StrawberryNetworkRepo.instance().postComment(detail, body)
                                posting = false
                                if (r.ok) {
                                    draft = ""
                                    showComposer = false
                                }
                                toast(r.ok, if (r.ok) sentText else (r.message ?: failedText))
                            }
                        },
                        modifier = Modifier.imePadding(),
                    )
                },
            ) { c ->
                val username = com.yenaly.han1meviewer.SitesHub.Strawberry.common.StrawberryUrlUtils
                    .extractUsername(c.authorUrl)
                SiteCommentCard(
                    author = c.author.orEmpty(),
                    avatarUrl = null,
                    text = c.body,
                    dateText = c.time,
                    onAuthorClick = username?.let { { onOpenUser(it) } },
                )
            }
        },
    )
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private fun formatMillis(ms: Long): String {
    val total = (ms / 1000).coerceAtLeast(0)
    val h = total / 3600
    val m = (total % 3600) / 60
    val s = total % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%d:%02d".format(m, s)
}
