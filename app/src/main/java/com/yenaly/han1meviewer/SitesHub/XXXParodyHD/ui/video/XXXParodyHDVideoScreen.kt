package com.yenaly.han1meviewer.SitesHub.XXXParodyHD.ui.video

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.AssistChip
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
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
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.SitesHub.XXXParodyHD.common.XXXParodyHDImageLoader
import com.yenaly.han1meviewer.SitesHub.XXXParodyHD.data.model.XXXParodyHDDetail
import com.yenaly.han1meviewer.SitesHub.XXXParodyHD.data.remote.PeePlayerSession
import com.yenaly.han1meviewer.SitesHub.XXXParodyHD.data.remote.XXXParodyHDNetwork
import com.yenaly.han1meviewer.SitesHub.XXXParodyHD.ui.history.XXXParodyHDHistoryViewModel
import com.yenaly.han1meviewer.ui.component.CollapsingPlayerLayout
import com.yenaly.han1meviewer.ui.component.ExpandableRichText
import com.yenaly.han1meviewer.ui.component.GlobalToasts
import com.yenaly.han1meviewer.ui.component.SiteBackWithHomeButton
import com.yenaly.han1meviewer.ui.component.SiteErrorContent
import com.yenaly.han1meviewer.ui.component.SiteInfoRow
import com.yenaly.han1meviewer.ui.component.SiteInfoValue
import com.yenaly.han1meviewer.ui.component.SiteLoadingContent
import com.yenaly.han1meviewer.ui.component.SiteTopAppBar
import com.yenaly.han1meviewer.ui.component.SiteVideoActionBar
import com.yenaly.han1meviewer.ui.component.SiteVideoCard
import com.yenaly.han1meviewer.ui.component.SiteVideoInfoBox
import com.yenaly.han1meviewer.ui.component.SiteVideoMetaRow
import com.yenaly.han1meviewer.ui.component.SiteVideoRatingButtons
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
import com.yenaly.han1meviewer.ui.screen.rememberVideoGridColumns
import com.yenaly.han1meviewer.util.copyTextToClipboard
import com.yenaly.han1meviewer.util.ignoreErrors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

private const val PLAYER_TAG = "XXXParodyHDPlayer"
private const val RESUME_THRESHOLD_MS = 5_000L
private const val RESUME_CLAMP_BACKOFF_MS = 5_000L
private const val SAVE_INTERVAL_MS = 2_000L
private const val DELTA_GUARD_MS = 10_000L

private tailrec fun Context.findHostActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findHostActivity()
    else -> null
}

private fun buildXXXParodyHDMediaSource(context: Context, url: String, referer: String): MediaSource {
    val base = referer.ifBlank { XXXParodyHDNetwork.get().baseUrl.trimEnd('/') + "/" }
    val streamOrigin = runCatching {
        val u = java.net.URI(base)
        if (u.host.isNullOrBlank()) null else "${u.scheme ?: "https"}://${u.host}"
    }.getOrNull()
    val client = XXXParodyHDNetwork.get().sharedOkHttpClient.newBuilder()
        .addInterceptor { chain ->
            val request = chain.request()
            val builder = request.newBuilder()
            if (request.header("Referer").isNullOrBlank()) builder.header("Referer", base)
            if (request.header("Origin").isNullOrBlank() && streamOrigin != null) {
                builder.header("Origin", streamOrigin)
            }
            if (request.header("Cookie").isNullOrBlank()) {
                PeePlayerSession.cookieHeader(request.url.host)?.let { builder.header("Cookie", it) }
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
fun XXXParodyHDVideoScreen(
    videoCode: String,
    onBack: () -> Unit,
    onNavigateToVideo: (String) -> Unit,
    onNavigateToSearch: (String?) -> Unit,
    onNavigateToList: (String, String) -> Unit,
    resumePosition: Long = 0L,
    viewModel: XXXParodyHDVideoViewModel = hiltViewModel(),
) {
    val historyRepo = hiltViewModel<XXXParodyHDHistoryViewModel>().repo
    val context = LocalContext.current
    val activity = remember(context) { context.findHostActivity() }

    val detailState by viewModel.detailState.collectAsStateWithLifecycle()
    val engagement by viewModel.engagement.collectAsStateWithLifecycle()
    val playerState by viewModel.playerState.collectAsStateWithLifecycle()
    val streamState by viewModel.streamState.collectAsStateWithLifecycle()
    val referer by viewModel.referer.collectAsStateWithLifecycle()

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
    ) { url -> buildXXXParodyHDMediaSource(context, url, referer) }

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

    val playerConfig = SitePlayerSettings.config(SiteType.XXXPARODYHD)
    val inPip = PipSupport.instance().inPip
    SitePipEffect(site = SiteType.XXXPARODYHD, isPlaying = playerState.isPlaying)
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
        val viewed = (detailState as? XXXParodyHDDetailState.Success)?.detail ?: return@LaunchedEffect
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
        val detail = (detailState as? XXXParodyHDDetailState.Success)?.detail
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

    val detail = (detailState as? XXXParodyHDDetailState.Success)?.detail

    @Composable
    fun Player(fullscreen: Boolean, modifier: Modifier) {
        XXXParodyHDVideoPlayer(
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
            is XXXParodyHDDetailState.Loading -> SiteLoadingContent(modifier = Modifier.padding(paddingValues))
            is XXXParodyHDDetailState.Error -> SiteErrorContent(
                message = state.message,
                onRetry = { viewModel.load(videoCode, force = true) },
                modifier = Modifier.padding(paddingValues),
            )

            is XXXParodyHDDetailState.Success -> {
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
                        XXXParodyHDVideoContent(
                            info = info,
                            listState = listState,
                            streamState = streamState,
                            engagement = engagement,
                            playerState = playerState,
                            videoCode = videoCode,
                            viewModel = viewModel,
                            onNavigateToVideo = onNavigateToVideo,
                            onNavigateToSearch = onNavigateToSearch,
                            onNavigateToList = onNavigateToList,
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
private fun XXXParodyHDVideoContent(
    info: XXXParodyHDDetail,
    listState: androidx.compose.foundation.lazy.LazyListState,
    streamState: XXXParodyHDStreamState,
    engagement: XXXParodyHDEngagement,
    playerState: XXXParodyHDPlayerState,
    videoCode: String,
    viewModel: XXXParodyHDVideoViewModel,
    onNavigateToVideo: (String) -> Unit,
    onNavigateToSearch: (String?) -> Unit,
    onNavigateToList: (String, String) -> Unit,
    subtitleCount: Int,
    subtitlesVisible: Boolean,
    onToggleSubtitles: (Boolean) -> Unit,
    onPickSubtitleFile: () -> Unit,
    onRemoveSubtitle: () -> Unit,
) {
    val context = LocalContext.current
    val copiedText = stringResource(R.string.xxxparodyhd_copied)
    val ratingText = listOfNotNull(
        engagement.likes.takeIf { it.isNotBlank() },
        engagement.pct.takeIf { it.isNotBlank() }?.let { "$it%" },
    ).joinToString(" · ")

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
                    leading = if (info.postId.isNotBlank() || ratingText.isNotBlank()) {
                        {
                            SiteVideoRatingButtons(
                                text = ratingText.ifBlank { stringResource(R.string.xxxparodyhd_rate) },
                                liked = engagement.userVote == "up",
                                disliked = engagement.userVote == "down",
                                enabled = engagement.userVote == null && !engagement.submitting,
                                onLike = { viewModel.vote("up") },
                                onDislike = { viewModel.vote("down") },
                            )
                        }
                    } else null,
                    views = info.views.takeIf { it.isNotBlank() }
                        ?.let { "$it ${context.getString(R.string.xxxparodyhd_views)}" },
                    date = info.date.takeIf { it.isNotBlank() },
                    duration = info.durationSeconds.takeIf { it > 0 }?.let { secs ->
                        val h = secs / 3600
                        val m = (secs % 3600) / 60
                        val sec = secs % 60
                        if (h > 0) "%d:%02d:%02d".format(h, m, sec) else "%d:%02d".format(m, sec)
                    },
                    extras = listOfNotNull(
                        info.resolution.takeIf { it.isNotBlank() }
                            ?.let { Icons.Default.HighQuality to it },
                        info.studio.takeIf { it.isNotBlank() }
                            ?.let { Icons.Rounded.Storage to it },
                        info.year.takeIf { it.isNotBlank() }
                            ?.let { Icons.Filled.DateRange to it },
                    ),
                )
            }
        }

        item(key = "actions") {
            SiteVideoActionBar(
                site = SiteType.XXXPARODYHD,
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
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    SiteVideoSectionHeader(title = stringResource(R.string.xxxparodyhd_description))
                    ExpandableRichText(text = info.description)
                }
            }
        }

        if (info.downloads.isNotEmpty()) {
            item(key = "downloads") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SiteVideoSectionHeader(title = stringResource(R.string.xxxparodyhd_downloads))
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

        if (playerState.qualityOptions.isNotEmpty() || streamState is XXXParodyHDStreamState.Failed) {
            item(key = "quality") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (playerState.qualityOptions.isNotEmpty()) {
                        SiteVideoSectionHeader(title = stringResource(R.string.xxxparodyhd_quality_header))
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
                    if (streamState is XXXParodyHDStreamState.Failed) {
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

        if (info.embedCode.isNotBlank() || info.embedUrl.isNotBlank()) {
            item(key = "embed") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SiteVideoSectionHeader(title = stringResource(R.string.xxxparodyhd_embed))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        if (info.embedCode.isNotBlank()) {
                            AssistChip(
                                onClick = {
                                    info.embedCode.copyToClipboard("XXXParodyHD embed")
                                    GlobalToasts.show(copiedText)
                                },
                                label = { Text(stringResource(R.string.xxxparodyhd_embed_copy_code)) },
                            )
                        }
                        if (info.embedUrl.isNotBlank()) {
                            AssistChip(
                                onClick = {
                                    info.embedUrl.copyToClipboard("XXXParodyHD player")
                                    GlobalToasts.show(copiedText)
                                },
                                label = { Text(stringResource(R.string.xxxparodyhd_embed_copy_link)) },
                            )
                        }
                    }
                }
            }
        }

        item(key = "subtitles") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SiteVideoSectionHeader(title = stringResource(R.string.xxxparodyhd_subtitles))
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
                                    R.string.xxxparodyhd_subtitle_show,
                                    subtitleCount,
                                ) else stringResource(R.string.xxxparodyhd_subtitle_none)
                            )
                        },
                    )
                    AssistChip(
                        onClick = onPickSubtitleFile,
                        label = { Text(stringResource(R.string.xxxparodyhd_subtitle_load_srt)) },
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

        val categoryLabel = stringResource(R.string.xxxparodyhd_info_category)
        val genresLabel = stringResource(R.string.xxxparodyhd_info_genres)
        val studioLabel = stringResource(R.string.xxxparodyhd_info_studio)
        val directorLabel = stringResource(R.string.xxxparodyhd_info_director)
        val yearLabel = stringResource(R.string.xxxparodyhd_info_year)
        val infoRows = buildList {
            info.category.takeIf { it.isNotEmpty() }?.let { links ->
                add(
                    SiteInfoRow(
                        label = categoryLabel,
                        values = links.map { link ->
                            SiteInfoValue(
                                text = link.title,
                                onClick = { onNavigateToList(link.title, link.path) },
                            )
                        },
                    ),
                )
            }
            info.genres.takeIf { it.isNotEmpty() }?.let { links ->
                add(
                    SiteInfoRow(
                        label = genresLabel,
                        values = links.map { link ->
                            SiteInfoValue(
                                text = link.title,
                                onClick = { onNavigateToList(link.title, link.path) },
                            )
                        },
                    ),
                )
            }
            info.studio.takeIf { it.isNotBlank() }?.let { studio ->
                add(
                    SiteInfoRow(
                        label = studioLabel,
                        values = listOf(SiteInfoValue(text = studio)),
                    ),
                )
            }
            info.director.takeIf { it.isNotEmpty() }?.let { links ->
                add(
                    SiteInfoRow(
                        label = directorLabel,
                        values = links.map { link ->
                            SiteInfoValue(
                                text = link.title,
                                onClick = { onNavigateToList(link.title, link.path) },
                            )
                        },
                    ),
                )
            }
            info.releaseYear.takeIf { it.isNotEmpty() }?.let { links ->
                add(
                    SiteInfoRow(
                        label = yearLabel,
                        values = links.map { link ->
                            SiteInfoValue(
                                text = link.title,
                                onClick = { onNavigateToList(link.title, link.path) },
                            )
                        },
                    ),
                )
            }
        }
        if (infoRows.isNotEmpty()) {
            item(key = "info") { SiteVideoInfoBox(rows = infoRows) }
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

        if (info.recentSearches.isNotEmpty()) {
            item(key = "recent_searches") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SiteVideoSectionHeader(title = stringResource(R.string.xxxparodyhd_recent_searches))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        info.recentSearches.forEach { term ->
                            AssistChip(
                                onClick = { onNavigateToSearch(term.title) },
                                label = { Text(term.title) },
                            )
                        }
                    }
                }
            }
        }

        if (info.related.isNotEmpty()) {
            item(key = "related_header") {
                SiteVideoSectionHeader(title = stringResource(R.string.xxxparodyhd_related))
            }
            item(key = "related_grid") {
                val relatedColumns = rememberVideoGridColumns()
                val watched = com.yenaly.han1meviewer.SitesHub.XXXParodyHD.ui.home.rememberXXXParodyHDWatched()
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
                            aspectRatio = 2f / 3f,
                            contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                            duration = item.duration,
                            views = item.views,
                            uploadTime = item.uploadTime,
                            isWatched = item.videoCode in watched,
                            imageLoader = XXXParodyHDImageLoader.get(context),
                            playlistCode = item.videoCode,
                            playlistSite = SiteType.XXXPARODYHD,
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
