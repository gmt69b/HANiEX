package com.yenaly.han1meviewer.SitesHub.Balbums.ui.album

import com.yenaly.han1meviewer.ui.component.player.exitSiteFullscreen
import com.yenaly.han1meviewer.ui.component.player.enterSiteFullscreen
import com.yenaly.han1meviewer.ui.component.player.SitePlayerReleaseEffect
import com.yenaly.han1meviewer.ui.component.player.SitePlayerLifecycleEffect
import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.MediaItem
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.SitesHub.Balbums.common.BalbumsDownloads
import com.yenaly.han1meviewer.SitesHub.Balbums.data.model.BalbumsFileKind
import com.yenaly.han1meviewer.SitesHub.Balbums.data.model.BalbumsMedia
import com.yenaly.han1meviewer.SitesHub.Balbums.data.remote.BalbumsNetwork
import com.yenaly.han1meviewer.ui.component.CollapsingPlayerLayout
import com.yenaly.han1meviewer.ui.component.GlobalToasts
import com.yenaly.han1meviewer.ui.component.SiteBackButton
import com.yenaly.han1meviewer.ui.component.SiteErrorContent
import com.yenaly.han1meviewer.ui.component.SiteLoadingContent
import com.yenaly.han1meviewer.ui.component.SiteTopAppBar
import com.yenaly.han1meviewer.ui.component.SiteVideoActionBar
import com.yenaly.han1meviewer.ui.component.player.PipSupport
import com.yenaly.han1meviewer.ui.component.player.SitePipEffect
import com.yenaly.han1meviewer.ui.component.player.SitePlayerSettings
import com.yenaly.han1meviewer.ui.component.player.createSitePlayer
import com.yenaly.han1meviewer.util.SiteImageSaver
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private tailrec fun Context.findHostActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findHostActivity()
    else -> null
}

private fun buildMediaSource(context: Context, url: String): MediaSource {
    val http = OkHttpDataSource.Factory(BalbumsNetwork.get().streamClient)
        .setDefaultRequestProperties(BalbumsNetwork.get().mediaHeaders())
    val dsFactory = DefaultDataSource.Factory(context, http)
    return ProgressiveMediaSource.Factory(dsFactory)
        .createMediaSource(MediaItem.Builder().setUri(url).build())
}

@SuppressLint("UnsafeOptInUsageError")
@Composable
fun BalbumsFileScreen(
    code: String,
    onBack: () -> Unit,
    onOpenAlbum: (String) -> Unit,
    viewModel: BalbumsFileViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val playerState by viewModel.playerState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val activity = remember(context) { context.findHostActivity() }
    val scope = rememberCoroutineScope()

    val exoPlayer = remember { mutableStateOf<ExoPlayer?>(null) }
    val currentMediaUrl = remember { mutableStateOf<String?>(null) }

    LaunchedEffect(code) { viewModel.load(code) }

    SitePlayerLifecycleEffect(
        activity = activity,
        isPlaying = { viewModel.playerState.value.isPlaying },
        isFullscreen = { viewModel.playerState.value.isFullscreen },
        onPause = { viewModel.setPlaying(false) },
        onLeaveFullscreen = { viewModel.setFullscreen(false) },
    )

    SitePlayerReleaseEffect(exoPlayer, currentMediaUrl)

    LaunchedEffect(playerState.url) {
        val url = playerState.url
        if (!playerState.isReady || url.isBlank()) return@LaunchedEffect
        val existing = exoPlayer.value
        if (existing != null && currentMediaUrl.value == url) return@LaunchedEffect
        if (existing == null) {
            val player = createSitePlayer(context)
            player.setMediaSource(buildMediaSource(context, url))
            player.prepare()
            player.setPlaybackSpeed(playerState.speed)
            exoPlayer.value = player
        } else {
            existing.setMediaSource(buildMediaSource(context, url))
            existing.prepare()
            existing.playWhenReady = false
        }
        currentMediaUrl.value = url
    }

    val playerConfig = SitePlayerSettings.config(SiteType.BALBUMS)
    val inPip = PipSupport.instance().inPip
    SitePipEffect(site = SiteType.BALBUMS, isPlaying = playerState.isPlaying)
    LaunchedEffect(playerConfig.defaultSpeed) { viewModel.setSpeed(playerConfig.defaultSpeed) }
    LaunchedEffect(playerState.isReady, playerState.url, playerConfig.autoPlay) {
        if (playerConfig.autoPlay && playerState.isReady && playerState.url.isNotBlank()) {
            delay(500)
            if (!viewModel.playerState.value.isPlaying) viewModel.setPlaying(true)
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

    val media = state.media

    @Composable
    fun Player(fullscreen: Boolean, modifier: Modifier) {
        BalbumsVideoPlayer(
            state = playerState,
            exoPlayer = exoPlayer.value,
            coverUrl = media?.posterUrl.orEmpty(),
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
            title = media?.name.orEmpty(),
            onBack = { if (fullscreen) exitFullscreen() else onBack() },
            onSpeedSelect = { viewModel.setSpeed(it) },
        )
    }

    if (playerState.isFullscreen) {
        Dialog(
            onDismissRequest = { exitFullscreen() },
            properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
        ) { Player(fullscreen = true, modifier = Modifier.fillMaxSize()) }
    }

    Scaffold(
        topBar = {
            if (!inPip) SiteTopAppBar(
                title = { Text(media?.name ?: stringResource(R.string.balbums_file), maxLines = 1) },
                navigationIcon = { SiteBackButton(onClick = onBack) },
            )
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when {
                state.isLoading -> SiteLoadingContent()
                state.error != null || media == null -> SiteErrorContent(
                    message = state.error.orEmpty(),
                    onRetry = { viewModel.retry() },
                )
                media.kind == BalbumsFileKind.VIDEO || media.kind == BalbumsFileKind.AUDIO -> {
                    val details: @Composable () -> Unit = {
                        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                            FileDetails(
                                media = media,
                                onOpenAlbum = onOpenAlbum,
                                onDownload = {
                                    BalbumsDownloads.enqueueVideo(context, null, media, media.posterUrl)
                                },
                            )
                        }
                    }
                    CollapsingPlayerLayout(
                        pip = inPip,
                        pinEnabled = playerConfig.pinVideo,
                        pinActive = playerState.isPlaying,
                        onPinClose = { viewModel.setPlaying(false) },
                        modifier = Modifier.fillMaxSize(),
                        player = {
                            if (!playerState.isFullscreen) Player(fullscreen = false, modifier = Modifier.fillMaxWidth())
                        },
                        content = details,
                    )
                }
                media.kind == BalbumsFileKind.IMAGE -> Column(Modifier.fillMaxSize()) {
                    Box(Modifier.weight(1f).fillMaxWidth()) {
                        ZoomablePhoto(
                            slug = media.slug,
                            isActive = true,
                            onZoomChange = {},
                            onTap = {},
                        )
                    }
                    FileDetails(
                        media = media,
                        onOpenAlbum = onOpenAlbum,
                        onDownload = {
                            scope.launch {
                                when (val r = BalbumsDownloads.saveImage(context, "Files", media)) {
                                    is SiteImageSaver.SaveResult.Error -> GlobalToasts.show(
                                        r.message, level = GlobalToasts.ToastLevel.ERROR,
                                    )
                                    is SiteImageSaver.SaveResult.Saved -> GlobalToasts.show(
                                        context.getString(R.string.fap_photo_saved),
                                        level = GlobalToasts.ToastLevel.SUCCESS,
                                    )
                                }
                            }
                        },
                    )
                }
                else -> Column(
                    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                ) {
                    Text(
                        text = stringResource(R.string.balbums_no_preview),
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.padding(16.dp),
                    )
                    FileDetails(media = media, onOpenAlbum = onOpenAlbum, onDownload = null)
                }
            }
        }
    }
}

@Composable
private fun FileDetails(
    media: BalbumsMedia,
    onOpenAlbum: (String) -> Unit,
    onDownload: (() -> Unit)?,
) {
    val uriHandler = LocalUriHandler.current
    Column(
        modifier = Modifier.fillMaxWidth().padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = media.name,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
        )
        if (media.sizeText.isNotBlank()) {
            Text(
                text = media.sizeText,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        SiteVideoActionBar(
            site = SiteType.BALBUMS,
            videoCode = "f/${media.slug}",
            title = media.name,
            coverUrl = media.posterUrl,
            webUrl = media.pageUrl,
            onDownloadClick = onDownload,
        )
        media.albumCode?.let { albumCode ->
            OutlinedButton(onClick = { onOpenAlbum(albumCode) }) {
                Text(stringResource(R.string.balbums_more_in_album))
            }
        }
        OutlinedButton(onClick = { uriHandler.openUri(media.pageUrl) }) {
            Text(stringResource(R.string.balbums_open_in_browser))
        }
    }
}
