package com.yenaly.han1meviewer.SitesHub.FuckingSession.ui.video
import com.yenaly.han1meviewer.SitesHub.FuckingSession.ui.history.FuckingSessionHistoryViewModel
import com.yenaly.han1meviewer.ui.component.ExpandableRichText
import com.yenaly.han1meviewer.ui.component.SiteVideoTags
import com.yenaly.han1meviewer.ui.component.SiteInfoValue
import com.yenaly.han1meviewer.ui.component.SiteInfoRow
import com.yenaly.han1meviewer.ui.component.SiteVideoInfoBox
import com.yenaly.han1meviewer.ui.component.SiteVideoMetaRow
import com.yenaly.han1meviewer.ui.component.SiteVideoTitle

import com.yenaly.han1meviewer.ui.component.ColorfulTagChip
import com.yenaly.han1meviewer.ui.screen.rememberVideoGridColumns
import com.yenaly.han1meviewer.ui.component.SiteBackWithHomeButton
import com.yenaly.han1meviewer.util.PlayerOrientation
import androidx.compose.ui.res.stringResource
import com.yenaly.han1meviewer.SiteType
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import com.yenaly.han1meviewer.SitesHub.MissAV.ui.video.SubtitleCue
import com.yenaly.han1meviewer.SitesHub.MissAV.ui.video.SubtitleParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.first
import com.yenaly.han1meviewer.ui.component.SiteVideoActionBar
import com.yenaly.han1meviewer.ui.component.CollapsingPlayerLayout
import com.yenaly.han1meviewer.ui.component.SiteBackButton
import com.yenaly.han1meviewer.ui.component.SiteTopAppBar
import com.yenaly.han1meviewer.ui.component.SiteLoadingContent
import com.yenaly.han1meviewer.ui.component.SiteErrorContent
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import android.content.pm.ActivityInfo
import android.os.Build
import android.util.Log
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import com.yenaly.han1meviewer.ui.theme.VideoSimplifiedCardMinWidth
import com.yenaly.han1meviewer.ui.theme.SpacingNormal
import com.yenaly.han1meviewer.ui.component.SiteVideoSectionHeader
import com.yenaly.han1meviewer.ui.component.SiteVideoCard
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import com.yenaly.han1meviewer.ui.component.player.isDecoderProblem
import androidx.media3.common.Player
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.source.MediaSource
import com.yenaly.han1meviewer.ui.component.player.SitePlayerSettings
import com.yenaly.han1meviewer.ui.component.player.PipSupport
import com.yenaly.han1meviewer.ui.component.player.SitePipEffect
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.hls.HlsMediaSource
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import com.yenaly.han1meviewer.SitesHub.FuckingSession.data.local.FuckingSessionHistoryEntity
import com.yenaly.han1meviewer.SitesHub.FuckingSession.data.model.FuckingSessionDetail
import com.yenaly.han1meviewer.SitesHub.FuckingSession.data.remote.FuckingSessionNetwork
import com.yenaly.han1meviewer.SitesHub.FuckingSession.data.repository.FuckingSessionHistoryRepo
import com.yenaly.han1meviewer.SitesHub.FuckingSession.common.FuckingSessionConstants
import androidx.compose.material3.AssistChip
import androidx.compose.material3.FilterChip
import androidx.compose.runtime.collectAsState
import com.yenaly.han1meviewer.ui.component.VideoCardItem
import com.yenaly.han1meviewer.ui.screen.rememberCardResponsiveWidth
import com.yenaly.han1meviewer.logic.model.HanimeInfo
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.ui.component.player.createSitePlayer
import com.yenaly.han1meviewer.util.ignoreErrors

private const val PLAYER_TAG = "FuckingSessionPlayer"
private const val RESUME_THRESHOLD_MS = 5_000L
private const val RESUME_CLAMP_BACKOFF_MS = 5_000L
private const val SAVE_INTERVAL_MS = 2_000L
private const val DELTA_GUARD_MS = 10_000L

private tailrec fun Context.findHostActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findHostActivity()
    else -> null
}

private fun buildFuckingSessionMediaSource(context: Context, url: String, referer: String): MediaSource {
    val base = referer.ifBlank { FuckingSessionNetwork.get().baseUrl + "/" }
    val http = OkHttpDataSource.Factory(FuckingSessionNetwork.get().sharedOkHttpClient)
        .setDefaultRequestProperties(hashMapOf("Referer" to base))
    val dsFactory = DefaultDataSource.Factory(context, http)
    val mediaItem = MediaItem.Builder().setUri(url).build()
    return if (url.substringBefore('?').contains(".m3u8", ignoreCase = true)) {
        HlsMediaSource.Factory(dsFactory).createMediaSource(mediaItem)
    } else {
        ProgressiveMediaSource.Factory(dsFactory).createMediaSource(mediaItem)
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FuckingSessionVideoScreen(
    videoCode: String,
    onBack: () -> Unit,
    onNavigateToVideo: (String) -> Unit,
    onNavigateToSearch: (String?) -> Unit,
    onNavigateToList: (String, String) -> Unit,
    resumePosition: Long = 0L,
    viewModel: FuckingSessionVideoViewModel = hiltViewModel(),
) {
    val historyRepo = hiltViewModel<FuckingSessionHistoryViewModel>().repo
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val activity = remember(context) { context.findHostActivity() }

    val detailState by viewModel.detailState.collectAsStateWithLifecycle()
    val playerState by viewModel.playerState.collectAsStateWithLifecycle()
    val streamState by viewModel.streamState.collectAsStateWithLifecycle()
    val referer by viewModel.referer.collectAsStateWithLifecycle()

    var pendingResume by remember { mutableLongStateOf(0L) }
    var subtitleCues by remember { mutableStateOf<List<SubtitleCue>>(emptyList()) }
    var subtitlesVisible by remember { mutableStateOf(true) }
    var resumeApplied by remember { mutableStateOf(false) }
    var showResumeDialog by remember { mutableStateOf(false) }

    val listState = rememberLazyListState()

    val subtitleText = remember(subtitleCues, subtitlesVisible, playerState.position) {
        if (!subtitlesVisible || subtitleCues.isEmpty()) ""
        else subtitleCues.findLast { playerState.position >= it.startTime }
            ?.takeIf { playerState.position <= it.endTime }?.text.orEmpty()
    }

    fun loadSubtitle(uri: Uri) {
        scope.launch {
            try {
                val cues = withContext(Dispatchers.IO) { SubtitleParser.parseSRT(uri, context) }
                if (cues.isNotEmpty()) {
                    subtitleCues = cues
                    subtitlesVisible = true
                    Toast.makeText(
                        context, context.getString(R.string.site_subtitle_loaded, cues.size),
                        Toast.LENGTH_SHORT
                    ).show()
                } else {
                    subtitleCues = emptyList()
                    Toast.makeText(
                        context, context.getString(R.string.site_subtitle_none), Toast.LENGTH_LONG
                    ).show()
                }
            } catch (e: Exception) {
                subtitleCues = emptyList()
                Toast.makeText(
                    context,
                    context.getString(R.string.site_subtitle_load_failed, e.message.orEmpty()),
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    fun removeSubtitle() {
        subtitleCues = emptyList()
        Toast.makeText(
            context, context.getString(R.string.site_subtitle_removed), Toast.LENGTH_SHORT
        ).show()
    }

    val subtitlePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri -> if (uri != null) loadSubtitle(uri) }
    val exoPlayer = remember { mutableStateOf<ExoPlayer?>(null) }
    val currentMediaUrl = remember { mutableStateOf<String?>(null) }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP && !PipSupport.instance().inPip && viewModel.playerState.value.isPlaying) {
                viewModel.setPlaying(false)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            if (viewModel.playerState.value.isFullscreen) {
                activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    activity?.window?.insetsController?.show(
                        android.view.WindowInsets.Type.statusBars() or
                                android.view.WindowInsets.Type.navigationBars()
                    )
                } else {
                    @Suppress("DEPRECATION")
                    activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN)
                }
                viewModel.setFullscreen(false)
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            Log.d(PLAYER_TAG, "Screen disposing: releasing player")
            exoPlayer.value?.release()
            exoPlayer.value = null
            currentMediaUrl.value = null
        }
    }

    LaunchedEffect(playerState.url) {
        val url = playerState.url
        if (!playerState.isReady || url.isBlank()) return@LaunchedEffect
        val existing = exoPlayer.value
        if (existing != null && currentMediaUrl.value == url) return@LaunchedEffect

        if (existing == null) {
            val player = createSitePlayer(context)
            player.setMediaSource(buildFuckingSessionMediaSource(context, url, referer))
            player.prepare()
            player.setPlaybackSpeed(playerState.speed)
            exoPlayer.value = player
            currentMediaUrl.value = url
        } else {
            val wasPlaying = existing.playWhenReady
            val pos = existing.currentPosition
            existing.setMediaSource(buildFuckingSessionMediaSource(context, url, referer))
            existing.prepare()
            existing.seekTo(pos)
            existing.playWhenReady = wasPlaying
            currentMediaUrl.value = url
        }
    }

    DisposableEffect(exoPlayer.value) {
        val player = exoPlayer.value
        val listener = object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) {
                // Decoder problems are handled by the shared player (mpv), not by another server.
                if (error.isDecoderProblem()) return
                currentMediaUrl.value?.let { viewModel.onPlaybackFailed(it) }
            }
        }
        player?.addListener(listener)
        onDispose { player?.removeListener(listener) }
    }

    val playerConfig = SitePlayerSettings.config(SiteType.FUCKINGSESSION)
    val inPip = PipSupport.instance().inPip
    SitePipEffect(site = SiteType.FUCKINGSESSION, isPlaying = playerState.isPlaying)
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

    LaunchedEffect(videoCode, resumePosition) {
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
        val viewed = (detailState as? FuckingSessionDetailState.Success)?.detail ?: return@LaunchedEffect
        withContext(Dispatchers.IO) {
            val _ = runCatching { historyRepo.recordView(videoCode, viewed.title, viewed.coverUrl) }
        }
    }

    LaunchedEffect(playerState.isPlaying, detailState) {
        val detail = (detailState as? FuckingSessionDetailState.Success)?.detail ?: return@LaunchedEffect
        if (!playerState.isPlaying) return@LaunchedEffect
        var lastSavedPosition = playerState.position
        while (isActive) {
            delay(SAVE_INTERVAL_MS)
            val pos = playerState.position
            val delta = pos - lastSavedPosition
            lastSavedPosition = pos
            val total = playerState.duration
            if (total > 0L && pos > 0L && delta in 0L..DELTA_GUARD_MS) {
                withContext(Dispatchers.IO) {
                    runCatching {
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
            }
        }
    }

    fun enterFullscreen() {
        PlayerOrientation.instance().enterFullscreen(activity)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            activity?.window?.insetsController?.hide(
                android.view.WindowInsets.Type.statusBars() or
                        android.view.WindowInsets.Type.navigationBars()
            )
        } else {
            @Suppress("DEPRECATION")
            activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN)
        }
        viewModel.setFullscreen(true)
    }

    fun exitFullscreen() {
        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            activity?.window?.insetsController?.show(
                android.view.WindowInsets.Type.statusBars() or
                        android.view.WindowInsets.Type.navigationBars()
            )
        } else {
            @Suppress("DEPRECATION")
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN)
        }
        viewModel.setFullscreen(false)
    }

    BackHandler(enabled = playerState.isFullscreen) { exitFullscreen() }

    val detail = (detailState as? FuckingSessionDetailState.Success)?.detail

    @Composable
    fun Player(fullscreen: Boolean, modifier: Modifier) {
        FuckingSessionVideoPlayer(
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
            is FuckingSessionDetailState.Loading -> SiteLoadingContent(modifier = Modifier.padding(paddingValues))
            is FuckingSessionDetailState.Error -> SiteErrorContent(
                message = state.message,
                onRetry = { viewModel.load(videoCode, force = true) },
                modifier = Modifier.padding(paddingValues),
            )

            is FuckingSessionDetailState.Success -> {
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
                        FuckingSessionVideoContent(
                            info = info,
                            listState = listState,
                            streamState = streamState,
                            playerState = playerState,
                            videoCode = videoCode,
                            viewModel = viewModel,
                            onNavigateToVideo = onNavigateToVideo,
                            onNavigateToSearch = onNavigateToSearch,
                            onNavigateToList = onNavigateToList,
                            subtitleCount = subtitleCues.size,
                            subtitlesVisible = subtitlesVisible,
                            onToggleSubtitles = { subtitlesVisible = it },
                            onPickSubtitleFile = { subtitlePicker.launch("*/*") },
                            onRemoveSubtitle = { removeSubtitle() },
                        )
                    },
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FuckingSessionVideoContent(
    info: FuckingSessionDetail,
    listState: androidx.compose.foundation.lazy.LazyListState,
    streamState: FuckingSessionStreamState,
    playerState: FuckingSessionPlayerState,
    videoCode: String,
    viewModel: FuckingSessionVideoViewModel,
    onNavigateToVideo: (String) -> Unit,
    onNavigateToSearch: (String?) -> Unit,
    onNavigateToList: (String, String) -> Unit,
    subtitleCount: Int,
    subtitlesVisible: Boolean,
    onToggleSubtitles: (Boolean) -> Unit,
    onPickSubtitleFile: () -> Unit,
    onRemoveSubtitle: () -> Unit,
) {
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
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SiteVideoTitle(title = info.title)
                SiteVideoMetaRow(
                    date = info.date.takeIf { it.isNotBlank() },
                    duration = info.durationSeconds.takeIf { it > 0 }?.let { secs ->
                        val h = secs / 3600
                        val m = (secs % 3600) / 60
                        val sec = secs % 60
                        if (h > 0) "%d:%02d:%02d".format(h, m, sec) else "%d:%02d".format(m, sec)
                    },
                )
            }
        }

        item(key = "actions") {
            SiteVideoActionBar(
                site = SiteType.FUCKINGSESSION,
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

        item(key = "quality") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (playerState.qualityOptions.isNotEmpty()) {
                    SiteVideoSectionHeader(title = stringResource(R.string.fuckingsession_quality_header))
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
                if (streamState is FuckingSessionStreamState.Failed) {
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

        if (info.servers.isNotEmpty()) {
            item(key = "servers") {
                val activeServer by viewModel.activeServer.collectAsStateWithLifecycle()
                val switchingTo by viewModel.switchingTo.collectAsStateWithLifecycle()
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SiteVideoSectionHeader(title = stringResource(R.string.fuckingsession_servers))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        info.servers.forEach { server ->
                            FilterChip(
                                selected = server == activeServer,
                                onClick = { viewModel.selectServer(server) },
                                label = { Text(server.name) },
                            )
                        }
                    }
                    switchingTo?.let {
                        Text(
                            text = stringResource(R.string.fuckingsession_trying_server, it),
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
        }

        if (info.mirrors.isNotEmpty()) {
            item(key = "mirrors") {
                val context = LocalContext.current
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SiteVideoSectionHeader(title = stringResource(R.string.fuckingsession_mirrors))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        info.mirrors.forEach { mirror ->
                            AssistChip(
                                onClick = {
                                    ignoreErrors {
                                        context.startActivity(
                                            Intent(Intent.ACTION_VIEW, Uri.parse(mirror.url))
                                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        )
                                    }
                                },
                                label = { Text(mirror.title) },
                            )
                        }
                    }
                }
            }
        }

        item(key = "subtitles") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SiteVideoSectionHeader(title = stringResource(R.string.fuckingsession_subtitles))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    FilterChip(
                        selected = subtitlesVisible && subtitleCount > 0,
                        onClick = { onToggleSubtitles(!subtitlesVisible) },
                        enabled = subtitleCount > 0,
                        label = { Text(if (subtitleCount > 0) stringResource(R.string.fuckingsession_subtitle_show, subtitleCount) else stringResource(R.string.fuckingsession_subtitle_none)) },
                    )
                    AssistChip(onClick = onPickSubtitleFile, label = { Text(stringResource(R.string.fuckingsession_subtitle_load_srt)) })
                    if (subtitleCount > 0) {
                        AssistChip(onClick = onRemoveSubtitle, label = { Text(stringResource(R.string.remove)) })
                    }
                }
            }
        }

        if (info.categories.isNotEmpty()) {
            item(key = "info") {
                SiteVideoInfoBox(
                    rows = listOf(
                        SiteInfoRow(
                            label = stringResource(R.string.site_info_categories),
                            values = info.categories.map { category ->
                                SiteInfoValue(
                                    text = category.title,
                                    onClick = { onNavigateToList(category.title, category.path) },
                                )
                            },
                        ),
                    ),
                )
            }
        }

        if (info.tags.isNotEmpty()) {
            item(key = "tags") {
                SiteVideoTags(
                    tags = info.tags.map { it.title },
                    onTagClick = { title ->
                        info.tags.firstOrNull { it.title == title }
                            ?.let { onNavigateToList(it.title, it.path) }
                    },
                )
            }
        }

        if (info.related.isNotEmpty()) {
            item(key = "related_header") {
                SiteVideoSectionHeader(title = stringResource(R.string.fuckingsession_related))
            }
            item(key = "related_grid") {
                val relatedColumns = rememberVideoGridColumns()
                val watched = com.yenaly.han1meviewer.SitesHub.FuckingSession.ui.home.rememberFuckingSessionWatched()
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    maxItemsInEachRow = relatedColumns,
                ) {
                    info.related.forEach { item ->
                        SiteVideoCard(
                            modifier = Modifier.weight(1f),
                            title = item.title,
                            coverUrl = item.coverUrl,
                            onClick = { onNavigateToVideo(item.videoCode) },
                            aspectRatio = 16f / 9f,
                            duration = item.duration,
                            views = item.views,
                            uploadTime = item.uploadTime,
                            isWatched = item.videoCode in watched,
                            imageLoader = com.yenaly.han1meviewer.SitesHub.FuckingSession.common.FuckingSessionImageLoader
                                .get(LocalContext.current),
                            playlistCode = item.videoCode,
                            playlistSite = com.yenaly.han1meviewer.SiteType.FUCKINGSESSION,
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
