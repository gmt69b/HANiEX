package com.yenaly.han1meviewer.SitesHub.HornySimp.ui.video
import com.yenaly.han1meviewer.ui.component.SiteVideoBody
import com.yenaly.han1meviewer.ui.component.player.rememberSiteSubtitles
import com.yenaly.han1meviewer.ui.component.player.exitSiteFullscreen
import com.yenaly.han1meviewer.ui.component.player.enterSiteFullscreen
import com.yenaly.han1meviewer.ui.component.player.SiteProgressSaveEffect
import com.yenaly.han1meviewer.ui.component.player.SitePlayerSourceEffect
import com.yenaly.han1meviewer.ui.component.player.SitePlayerReleaseEffect
import com.yenaly.han1meviewer.ui.component.player.SitePlayerLifecycleEffect
import com.yenaly.han1meviewer.SitesHub.HornySimp.ui.history.HornySimpHistoryViewModel
import com.yenaly.han1meviewer.ui.component.SiteVideoRatingButtons
import com.yenaly.han1meviewer.ui.component.ExpandableRichText
import com.yenaly.han1meviewer.ui.component.SiteVideoTags
import com.yenaly.han1meviewer.ui.component.SiteInfoValue
import com.yenaly.han1meviewer.ui.component.SiteInfoRow
import com.yenaly.han1meviewer.ui.component.SiteVideoInfoBox
import com.yenaly.han1meviewer.ui.component.SiteVideoMetaRow
import com.yenaly.han1meviewer.ui.component.SiteVideoTitle

import com.yenaly.han1meviewer.ui.screen.rememberVideoGridColumns
import com.yenaly.han1meviewer.ui.component.SiteBackWithHomeButton
import androidx.compose.ui.res.stringResource
import com.yenaly.han1meviewer.SiteType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.first
import com.yenaly.han1meviewer.ui.component.SiteVideoActionBar
import com.yenaly.han1meviewer.ui.component.CollapsingPlayerLayout
import com.yenaly.han1meviewer.ui.component.SiteTopAppBar
import com.yenaly.han1meviewer.ui.component.SiteLoadingContent
import com.yenaly.han1meviewer.ui.component.SiteErrorContent
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import com.yenaly.han1meviewer.ui.component.SiteVideoSectionHeader
import com.yenaly.han1meviewer.ui.component.SiteVideoCard
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.source.MediaSource
import com.yenaly.han1meviewer.ui.component.player.SitePlayerSettings
import com.yenaly.han1meviewer.ui.component.player.PipSupport
import com.yenaly.han1meviewer.ui.component.player.SitePipEffect
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.hls.HlsMediaSource
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import com.yenaly.han1meviewer.SitesHub.HornySimp.data.model.HornySimpDetail
import com.yenaly.han1meviewer.SitesHub.HornySimp.data.remote.HornySimpNetwork
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.ContentCopy
import coil3.compose.AsyncImage
import com.yenaly.han1meviewer.ui.component.GlobalToasts
import com.yenaly.han1meviewer.util.copyTextToClipboard
import androidx.compose.material3.AssistChip
import androidx.compose.material3.FilterChip
import com.yenaly.han1meviewer.R

private const val PLAYER_TAG = "HornySimpPlayer"
private const val RESUME_THRESHOLD_MS = 5_000L
private const val RESUME_CLAMP_BACKOFF_MS = 5_000L
private const val SAVE_INTERVAL_MS = 2_000L
private const val DELTA_GUARD_MS = 10_000L

private tailrec fun Context.findHostActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findHostActivity()
    else -> null
}

private fun buildHornySimpMediaSource(context: Context, url: String, referer: String): MediaSource {
    val base = referer.ifBlank { HornySimpNetwork.get().baseUrl + "/" }
    val http = OkHttpDataSource.Factory(HornySimpNetwork.get().sharedOkHttpClient)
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
fun HornySimpVideoScreen(
    videoCode: String,
    onBack: () -> Unit,
    onNavigateToVideo: (String) -> Unit,
    onNavigateToSearch: (String?) -> Unit,
    onNavigateToList: (String, String) -> Unit,
    resumePosition: Long = 0L,
    viewModel: HornySimpVideoViewModel = hiltViewModel(),
) {
    val historyRepo = hiltViewModel<HornySimpHistoryViewModel>().repo
    val context = LocalContext.current
    val activity = remember(context) { context.findHostActivity() }

    val detailState by viewModel.detailState.collectAsStateWithLifecycle()
    val playerState by viewModel.playerState.collectAsStateWithLifecycle()
    val streamState by viewModel.streamState.collectAsStateWithLifecycle()
    val referer by viewModel.referer.collectAsStateWithLifecycle()
    val engagement by viewModel.engagement.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel) {
        viewModel.voteErrors.collect {
            GlobalToasts.show(
                context.getString(R.string.hornysimp_vote_failed),
                level = GlobalToasts.ToastLevel.ERROR,
            )
        }
    }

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
    ) { url -> buildHornySimpMediaSource(context, url, referer) }

    val playerConfig = SitePlayerSettings.config(SiteType.HORNYSIMP)
    val inPip = PipSupport.instance().inPip
    SitePipEffect(site = SiteType.HORNYSIMP, isPlaying = playerState.isPlaying)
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
        val viewed = (detailState as? HornySimpDetailState.Success)?.detail ?: return@LaunchedEffect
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
        val detail = (detailState as? HornySimpDetailState.Success)?.detail
        if (detail != null) {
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

    val detail = (detailState as? HornySimpDetailState.Success)?.detail

    @Composable
    fun Player(fullscreen: Boolean, modifier: Modifier) {
        HornySimpVideoPlayer(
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
            is HornySimpDetailState.Loading -> SiteLoadingContent(modifier = Modifier.padding(paddingValues))
            is HornySimpDetailState.Error -> SiteErrorContent(
                message = state.message,
                onRetry = { viewModel.load(videoCode, force = true) },
                modifier = Modifier.padding(paddingValues),
            )

            is HornySimpDetailState.Success -> {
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
                        HornySimpVideoContent(
                            info = info,
                            listState = listState,
                            streamState = streamState,
                            playerState = playerState,
                            engagement = engagement,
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
private fun HornySimpVideoContent(
    info: HornySimpDetail,
    listState: androidx.compose.foundation.lazy.LazyListState,
    streamState: HornySimpStreamState,
    playerState: HornySimpPlayerState,
    engagement: HornySimpEngagementState,
    videoCode: String,
    viewModel: HornySimpVideoViewModel,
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
    SiteVideoBody(
        listState = listState,
        spacing = 14.dp,
        related = if (info.related.isNotEmpty() || info.mostViewed.isNotEmpty()) {
            {
                videoSection("related", R.string.hornysimp_related, info.related, onNavigateToVideo, onNavigateToList)
                videoSection("most_viewed", R.string.hornysimp_most_viewed, info.mostViewed, onNavigateToVideo, onNavigateToList)
            }
        } else {
            null
        },
    ) {
        item(key = "header") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SiteVideoTitle(
                    title = info.title,
                    trailing = {
                        IconButton(
                            onClick = {
                                copyTextToClipboard(info.pageUrl, info.title)
                                GlobalToasts.show(
                                    context.getString(R.string.hornysimp_link_copied),
                                    level = GlobalToasts.ToastLevel.SUCCESS,
                                )
                            },
                            modifier = Modifier.size(40.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ContentCopy,
                                contentDescription = stringResource(R.string.hornysimp_copy_link),
                                modifier = Modifier.size(20.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    },
                )
                val canVote = info.postId > 0L && info.nonce.isNotBlank()
                val views = engagement.views.ifBlank { info.views }
                SiteVideoMetaRow(
                    leading = if (engagement.ratingPercent != null || engagement.likes > 0 || engagement.dislikes > 0) {
                        {
                            SiteVideoRatingButtons(
                                text = "${engagement.ratingPercent ?: 0}% (${engagement.likes})",
                                liked = engagement.userVote == HornySimpVote.LIKE,
                                disliked = engagement.userVote == HornySimpVote.DISLIKE,
                                enabled = canVote && !engagement.submitting,
                                onLike = { viewModel.vote(HornySimpVote.LIKE) },
                                onDislike = { viewModel.vote(HornySimpVote.DISLIKE) },
                            )
                        }
                    } else {
                        null
                    },
                    views = views.takeIf { it.isNotBlank() }
                        ?.let { stringResource(R.string.hornysimp_views_fmt, it) },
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

        if (info.description.isNotBlank()) {
            item(key = "description") {
                ExpandableRichText(text = info.description)
            }
        }

        item(key = "actions") {
            SiteVideoActionBar(
                site = SiteType.HORNYSIMP,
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

        if (playerState.qualityOptions.isNotEmpty() || streamState is HornySimpStreamState.Failed) {
            item(key = "quality") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (playerState.qualityOptions.isNotEmpty()) {
                        SiteVideoSectionHeader(title = stringResource(R.string.hornysimp_quality_header))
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
                    if (streamState is HornySimpStreamState.Failed) {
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

        item(key = "subtitles") {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = stringResource(R.string.hornysimp_subtitles),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                    )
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
                                    if (subtitleCount > 0) stringResource(R.string.hornysimp_subtitle_show, subtitleCount)
                                    else stringResource(R.string.hornysimp_subtitle_none)
                                )
                            },
                        )
                        AssistChip(
                            onClick = onPickSubtitleFile,
                            label = { Text(stringResource(R.string.hornysimp_subtitle_load_srt)) },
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
        }

        if (info.models.isNotEmpty() || info.categories.isNotEmpty()) {
            item(key = "info") {
                SiteVideoInfoBox(
                    rows = listOf(
                        SiteInfoRow(
                            label = stringResource(R.string.hornysimp_models),
                            values = info.models.map { model ->
                                SiteInfoValue(
                                    text = model.title,
                                    customChip = {
                                        HornySimpModelChip(
                                            name = model.title,
                                            avatarUrl = model.imageUrl,
                                            onClick = { onNavigateToList(model.title, model.path) },
                                        )
                                    },
                                )
                            },
                        ),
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
                    tags = info.tags.map { "#" + it.title },
                    onTagClick = { text ->
                        info.tags.firstOrNull { "#" + it.title == text }
                            ?.let { onNavigateToList(it.title, it.path) }
                    },
                )
            }
        }
    }
}

@Composable
private fun HornySimpModelChip(
    name: String,
    avatarUrl: String,
    onClick: () -> Unit,
) {
    val context = LocalContext.current
    Surface(
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Row(
            modifier = Modifier
                .clickable(onClick = onClick)
                .padding(start = 4.dp, end = 14.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center,
            ) {
                if (avatarUrl.isNotBlank()) {
                    AsyncImage(
                        model = avatarUrl,
                        imageLoader = com.yenaly.han1meviewer.SitesHub.HornySimp.common.HornySimpImageLoader
                            .get(context),
                        contentDescription = name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Icon(
                        imageVector = Icons.Filled.Person,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Text(
                text = name,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
private fun androidx.compose.foundation.lazy.LazyListScope.videoSection(
    key: String,
    titleRes: Int,
    videos: List<com.yenaly.han1meviewer.logic.model.HanimeInfo>,
    onNavigateToVideo: (String) -> Unit,
    onNavigateToList: (String, String) -> Unit,
) {
    if (videos.isEmpty()) return
    item(key = "${key}_header") {
        SiteVideoSectionHeader(title = stringResource(titleRes))
    }
    item(key = "${key}_grid") {
        val relatedColumns = rememberVideoGridColumns()
        val watched = com.yenaly.han1meviewer.SitesHub.HornySimp.ui.home.rememberHornySimpWatched()
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            maxItemsInEachRow = relatedColumns,
        ) {
            videos.forEach { item ->
                SiteVideoCard(
                    modifier = Modifier.weight(1f),
                    title = item.title,
                    coverUrl = item.coverUrl,
                    onClick = { onNavigateToVideo(item.videoCode) },
                    aspectRatio = 16f / 9f,
                    duration = item.duration,
                    views = item.views,
                    subtitle = item.currentArtist?.takeIf { it.isNotBlank() },
                    onSubtitleClick = item.artistPath?.let { path ->
                        { onNavigateToList(item.currentArtist.orEmpty(), path) }
                    },
                    uploadTime = item.uploadTime,
                    isWatched = item.videoCode in watched,
                    imageLoader = com.yenaly.han1meviewer.SitesHub.HornySimp.common.HornySimpImageLoader
                        .get(LocalContext.current),
                    playlistCode = item.videoCode,
                    playlistSite = com.yenaly.han1meviewer.SiteType.HORNYSIMP,
                )
            }
            repeat((relatedColumns - videos.size % relatedColumns) % relatedColumns) {
                Spacer(Modifier.weight(1f))
            }
        }
    }
}
