package com.yenaly.han1meviewer.SitesHub.PimpBunny.ui.video
import androidx.compose.ui.Alignment
import androidx.compose.material3.Switch
import androidx.compose.material3.RadioButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.AlertDialog
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.clickable
import com.yenaly.han1meviewer.ui.component.SiteVideoRatingButtons
import com.yenaly.han1meviewer.ui.component.SiteVideoAction
import com.yenaly.han1meviewer.ui.component.SiteVideoBody
import com.yenaly.han1meviewer.ui.component.player.rememberSiteSubtitles
import com.yenaly.han1meviewer.ui.component.player.exitSiteFullscreen
import com.yenaly.han1meviewer.ui.component.player.enterSiteFullscreen
import com.yenaly.han1meviewer.ui.component.player.SiteProgressSaveEffect
import com.yenaly.han1meviewer.ui.component.player.SitePlayerSourceEffect
import com.yenaly.han1meviewer.ui.component.player.SitePlayerReleaseEffect
import com.yenaly.han1meviewer.ui.component.player.SitePlayerLifecycleEffect
import com.yenaly.han1meviewer.SitesHub.PimpBunny.ui.history.PimpBunnyHistoryViewModel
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
import androidx.compose.foundation.layout.Arrangement
import com.yenaly.han1meviewer.ui.component.SiteVideoSectionHeader
import com.yenaly.han1meviewer.ui.component.SiteVideoCard
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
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
import com.yenaly.han1meviewer.SitesHub.PimpBunny.data.model.PimpBunnyDetail
import com.yenaly.han1meviewer.SitesHub.PimpBunny.data.remote.PimpBunnyNetwork
import androidx.compose.material3.AssistChip
import androidx.compose.material3.FilterChip
import com.yenaly.han1meviewer.R
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ThumbDown
import com.yenaly.han1meviewer.ui.component.ExpandableRichText

private const val PLAYER_TAG = "PimpBunnyPlayer"
private const val RESUME_THRESHOLD_MS = 5_000L
private const val RESUME_CLAMP_BACKOFF_MS = 5_000L
private const val SAVE_INTERVAL_MS = 2_000L
private const val DELTA_GUARD_MS = 10_000L

private tailrec fun Context.findHostActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findHostActivity()
    else -> null
}

private fun buildPimpBunnyMediaSource(context: Context, url: String, referer: String): MediaSource {
    val base = referer.ifBlank { PimpBunnyNetwork.get().baseUrl + "/" }
    val http = OkHttpDataSource.Factory(PimpBunnyNetwork.get().sharedOkHttpClient)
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
fun PimpBunnyVideoScreen(
    videoCode: String,
    onBack: () -> Unit,
    onNavigateToVideo: (String) -> Unit,
    onNavigateToSearch: (String?) -> Unit,
    onNavigateToList: (String, String) -> Unit,
    resumePosition: Long = 0L,
    onSignIn: () -> Unit = {},
    viewModel: PimpBunnyVideoViewModel = hiltViewModel(),
) {
    val historyRepo = hiltViewModel<PimpBunnyHistoryViewModel>().repo
    val context = LocalContext.current
    val activity = remember(context) { context.findHostActivity() }

    val detailState by viewModel.detailState.collectAsStateWithLifecycle()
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
    ) { url -> buildPimpBunnyMediaSource(context, url, referer) }

    val playerConfig = SitePlayerSettings.config(SiteType.PIMPBUNNY)
    val inPip = PipSupport.instance().inPip
    SitePipEffect(site = SiteType.PIMPBUNNY, isPlaying = playerState.isPlaying)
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
        val viewed = (detailState as? PimpBunnyDetailState.Success)?.detail ?: return@LaunchedEffect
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
        val detail = (detailState as? PimpBunnyDetailState.Success)?.detail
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

    val detail = (detailState as? PimpBunnyDetailState.Success)?.detail

    @Composable
    fun Player(fullscreen: Boolean, modifier: Modifier) {
        PimpBunnyVideoPlayer(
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
            is PimpBunnyDetailState.Loading -> SiteLoadingContent(modifier = Modifier.padding(paddingValues))
            is PimpBunnyDetailState.Error -> SiteErrorContent(
                message = state.message,
                onRetry = { viewModel.load(videoCode, force = true) },
                modifier = Modifier.padding(paddingValues),
            )

            is PimpBunnyDetailState.Success -> {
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
                        PimpBunnyVideoContent(
                            info = info,
                            listState = listState,
                            streamState = streamState,
                            playerState = playerState,
                            videoCode = videoCode,
                            viewModel = viewModel,
                            onNavigateToVideo = onNavigateToVideo,
                            onNavigateToSearch = onNavigateToSearch,
                            onNavigateToList = onNavigateToList,
                            onSignIn = onSignIn,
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
private fun PimpBunnyVideoContent(
    info: PimpBunnyDetail,
    listState: androidx.compose.foundation.lazy.LazyListState,
    streamState: PimpBunnyStreamState,
    playerState: PimpBunnyPlayerState,
    videoCode: String,
    viewModel: PimpBunnyVideoViewModel,
    onNavigateToVideo: (String) -> Unit,
    onNavigateToSearch: (String?) -> Unit,
    onNavigateToList: (String, String) -> Unit,
    subtitleCount: Int,
    subtitlesVisible: Boolean,
    onToggleSubtitles: (Boolean) -> Unit,
    onPickSubtitleFile: () -> Unit,
    onRemoveSubtitle: () -> Unit,
    onSignIn: () -> Unit,
) {
    // Held outside the list, so a vote is not forgotten when its row scrolls away.
    val account = rememberPimpBunnyAccountState(info, onSignIn)
    val canAct = info.videoId > 0L
    var dialog by remember(videoCode) { mutableStateOf<PimpBunnyDialog?>(null) }
    when (dialog) {
        PimpBunnyDialog.Playlists -> PimpBunnyPlaylistDialog(account) { dialog = null }
        PimpBunnyDialog.Quality -> AlertDialog(
            onDismissRequest = { dialog = null },
            title = { Text(stringResource(R.string.pimpbunny_quality_header)) },
            confirmButton = { TextButton(onClick = { dialog = null }) { Text(stringResource(android.R.string.cancel)) } },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    playerState.qualityOptions.keys.forEach { label ->
                        ListItem(
                            headlineContent = { Text(label) },
                            trailingContent = { RadioButton(selected = label == playerState.quality, onClick = null) },
                            modifier = Modifier.clickable {
                                viewModel.setQuality(label)
                                dialog = null
                            },
                        )
                    }
                }
            },
        )

        PimpBunnyDialog.Subtitles -> AlertDialog(
            onDismissRequest = { dialog = null },
            title = { Text(stringResource(R.string.pimpbunny_subtitles)) },
            confirmButton = { TextButton(onClick = { dialog = null }) { Text(stringResource(android.R.string.ok)) } },
            text = {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            if (subtitleCount > 0) stringResource(R.string.pimpbunny_subtitle_show, subtitleCount)
                            else stringResource(R.string.pimpbunny_subtitle_none),
                            Modifier.weight(1f),
                        )
                        Switch(
                            checked = subtitlesVisible && subtitleCount > 0,
                            onCheckedChange = onToggleSubtitles,
                            enabled = subtitleCount > 0,
                        )
                    }
                    TextButton(onClick = onPickSubtitleFile) {
                        Text(stringResource(R.string.pimpbunny_subtitle_load_srt))
                    }
                    if (subtitleCount > 0) {
                        TextButton(onClick = onRemoveSubtitle) { Text(stringResource(R.string.remove)) }
                    }
                }
            },
        )

        null -> Unit
    }

    val favoriteLabel = stringResource(R.string.pimpbunny_favorite)
    val watchLaterLabel = stringResource(R.string.pimpbunny_watch_later)
    val playlistsLabel = stringResource(R.string.pimpbunny_playlists)
    val qualityLabel = stringResource(R.string.pimpbunny_quality_header)
    val subtitlesLabel = stringResource(R.string.pimpbunny_subtitles)
    val siteActions = buildList {
        if (canAct) {
            add(
                SiteVideoAction(
                    iconRes = if (account.saved.favorite) R.drawable.ic_baseline_favorite_24
                    else R.drawable.ic_baseline_favorite_border_24,
                    label = favoriteLabel,
                    selected = account.saved.favorite,
                    onClick = account::toggleFavorite,
                ),
            )
            add(
                SiteVideoAction(
                    iconRes = R.drawable.ic_baseline_watch_later_24,
                    label = watchLaterLabel,
                    selected = account.saved.watchLater,
                    onClick = account::toggleWatchLater,
                ),
            )
            if (account.saved.playlists.isNotEmpty()) {
                add(
                    SiteVideoAction(
                        iconRes = R.drawable.baseline_format_list_bulleted_24,
                        label = playlistsLabel,
                        selected = account.saved.playlists.any { it.added },
                        onClick = { dialog = PimpBunnyDialog.Playlists },
                    ),
                )
            }
        }
        if (playerState.qualityOptions.isNotEmpty()) {
            add(
                SiteVideoAction(
                    iconRes = R.drawable.ic_settings_high_quality_24,
                    label = playerState.quality.ifBlank { qualityLabel },
                    onClick = { dialog = PimpBunnyDialog.Quality },
                ),
            )
        }
        add(
            SiteVideoAction(
                iconRes = R.drawable.ic_settings_notes_24,
                label = subtitlesLabel,
                selected = subtitlesVisible && subtitleCount > 0,
                onClick = { dialog = PimpBunnyDialog.Subtitles },
            ),
        )
    }

    SiteVideoBody(
        listState = listState,
        related = if (info.related.isNotEmpty()) {
            {
                item(key = "related_header") {
                    SiteVideoSectionHeader(title = stringResource(R.string.pimpbunny_related))
                }
                item(key = "related_grid") {
                    val relatedColumns = rememberVideoGridColumns()
                    val watched = com.yenaly.han1meviewer.SitesHub.PimpBunny.ui.home.rememberPimpBunnyWatched()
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
                                imageLoader = com.yenaly.han1meviewer.SitesHub.PimpBunny.common.PimpBunnyImageLoader
                                    .get(LocalContext.current),
                                subtitle = item.currentArtist?.takeIf { it.isNotBlank() },
                                reviews = item.reviews,
                                onSubtitleClick = item.artistPath?.let { path ->
                                    { onNavigateToList(item.currentArtist.orEmpty(), path) }
                                },
                                playlistCode = item.videoCode,
                                playlistSite = com.yenaly.han1meviewer.SiteType.PIMPBUNNY,
                            )
                        }
                        repeat((relatedColumns - info.related.size % relatedColumns) % relatedColumns) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        } else {
            null
        },
    ) {
        item(key = "header") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SiteVideoTitle(title = info.title)
                val votes = info.likes + info.dislikes
                // The page's counts do not include a vote cast here, so add it.
                val likes = info.likes + if (account.rated == true) 1 else 0
                val total = votes + if (account.rated != null) 1 else 0
                val ratingText = if (total > 0) "${likes * 100 / total}% ($likes)" else "0"
                SiteVideoMetaRow(
                    likeText = ratingText.takeIf { !canAct && total > 0 },
                    leading = if (!canAct) null else {
                        {
                            SiteVideoRatingButtons(
                                text = ratingText,
                                liked = account.rated == true,
                                disliked = account.rated == false,
                                enabled = account.rated == null && !account.busy,
                                onLike = { account.rate(true) },
                                onDislike = { account.rate(false) },
                            )
                        }
                    },
                    views = info.views.takeIf { it.isNotBlank() }
                        ?.let { stringResource(R.string.pimpbunny_views, it) },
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
            item(key = "description") { ExpandableRichText(info.description) }
        }

        item(key = "actions") {
            SiteVideoActionBar(
                site = SiteType.PIMPBUNNY,
                videoCode = videoCode,
                title = info.title,
                coverUrl = info.coverUrl,
                webUrl = info.pageUrl,
                downloadUrl = playerState.url.takeIf { it.isNotBlank() },
                downloadQuality = playerState.quality,
                siteActions = siteActions,
                resolveDownloadUrl = {
                    viewModel.playerState.value.url.takeIf { it.isNotBlank() }
                        ?: kotlinx.coroutines.withTimeoutOrNull(20_000L) {
                            viewModel.playerState.first { it.url.isNotBlank() }.url
                        }
                },
            )
        }

        account.error?.let { message ->
            item(key = "account_error") { Text(message, color = MaterialTheme.colorScheme.error) }
        }

        if (info.models.isNotEmpty() || info.subscriptions.isNotEmpty()) {
            item(key = "models") {
                PimpBunnyModelRow(info.models, info.subscriptions, account, onNavigateToList)
            }
        }

        if (streamState is PimpBunnyStreamState.Failed) {
            item(key = "stream_error") {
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

        if (info.categories.isNotEmpty() || info.uploader.isNotBlank()) {
            item(key = "info") {
                SiteVideoInfoBox(
                    rows = listOf(
                        SiteInfoRow(
                            label = stringResource(R.string.pimpbunny_categories),
                            values = info.categories.map { category ->
                                SiteInfoValue(
                                    text = category.title,
                                    onClick = { onNavigateToList(category.title, category.listingPath) },
                                )
                            },
                        ),
                        SiteInfoRow(
                            label = stringResource(R.string.site_uploader),
                            values = listOf(info.uploader).filter { it.isNotBlank() }
                                .map { SiteInfoValue(text = it) },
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
                            ?.let { onNavigateToList(it.title, it.listingPath) }
                    },
                )
            }
        }
    }
}

private enum class PimpBunnyDialog { Playlists, Quality, Subtitles }
