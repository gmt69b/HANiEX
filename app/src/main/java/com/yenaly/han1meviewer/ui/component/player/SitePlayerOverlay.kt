package com.yenaly.han1meviewer.ui.component.player

import com.yenaly.han1meviewer.ui.component.GlobalToasts
import androidx.media3.common.Player
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.media.AudioManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FastForward
import androidx.compose.material.icons.outlined.FastRewind
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.ScreenRotation
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.ui.navigation.NavigationManager
import com.yenaly.han1meviewer.ui.player.PlayerErrorReason
import com.yenaly.han1meviewer.ui.player.PlayerState
import com.yenaly.han1meviewer.ui.player.video.BubbleDismissScrim
import com.yenaly.han1meviewer.ui.player.video.CompactChip
import com.yenaly.han1meviewer.ui.player.video.GestureIndicatorData
import com.yenaly.han1meviewer.ui.player.video.GestureIndicatorOverlay
import com.yenaly.han1meviewer.ui.player.video.GestureIndicatorType
import com.yenaly.han1meviewer.ui.player.video.PlayerBottomBar
import com.yenaly.han1meviewer.ui.player.video.PlayerBottomProgress
import com.yenaly.han1meviewer.ui.player.video.PlayerBubblePopup
import com.yenaly.han1meviewer.ui.player.video.PlayerCenterArea
import com.yenaly.han1meviewer.ui.player.video.PlayerRoundButton
import com.yenaly.han1meviewer.ui.player.video.PlayerScrim
import com.yenaly.han1meviewer.ui.player.video.PlayerSheetType
import com.yenaly.han1meviewer.ui.player.video.PlayerTopBar
import com.yenaly.han1meviewer.ui.player.video.QualityBubble
import com.yenaly.han1meviewer.util.PlayerOrientation
import kotlinx.coroutines.delay

private tailrec fun Context.findPlayerActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findPlayerActivity()
    else -> null
}

internal fun formatPlayerTime(ms: Long): String {
    val total = (ms / 1000).coerceAtLeast(0L)
    val h = total / 3600
    val m = (total % 3600) / 60
    val s = total % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%d:%02d".format(m, s)
}

private fun formatSpeedLabel(speed: Float): String =
    if (speed % 1f == 0f) "${speed.toInt()}.0x" else "${speed}x"

@Composable
fun SitePlayerOverlay(
    config: SitePlayerConfig,
    title: String,
    isPlaying: Boolean,
    isBuffering: Boolean,
    positionMs: Long,
    durationMs: Long,
    qualityLabel: String,
    speed: Float,
    isFullscreen: Boolean,
    onPlayPause: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSeekBy: (Long) -> Unit,
    onToggleFullscreen: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    bufferedMs: Long = 0L,
    speedOptions: List<Float> = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f),
    onSpeedSelect: (Float) -> Unit = {},
    qualityOptions: List<String> = emptyList(),
    onQualitySelect: (String) -> Unit = {},
    stretched: Boolean = false,
    onToggleStretch: (() -> Unit)? = null,
    onRotate: (() -> Unit)? = null,
    onMediaPrevious: (() -> Unit)? = null,
    onMediaNext: (() -> Unit)? = null,
    onTemporarySpeed: (Float?) -> Unit = {},
    extraActions: @Composable RowScope.() -> Unit = {},
    tracksKey: String? = null,
    isLooping: Boolean = false,
    onToggleLooping: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findPlayerActivity() }
    val mediaTitle by rememberUpdatedState(title)
    val mediaPlaying by rememberUpdatedState(isPlaying)
    val mediaPosition by rememberUpdatedState(positionMs)
    val mediaDuration by rememberUpdatedState(durationMs)
    val mediaPlayPause by rememberUpdatedState(onPlayPause)
    val mediaSeekBy by rememberUpdatedState(onSeekBy)
    val mediaPrevious by rememberUpdatedState(onMediaPrevious)
    val mediaNext by rememberUpdatedState(onMediaNext)
    DisposableEffect(Unit) {

        val controller = PlayerMediaControl.Controller(
            title = { mediaTitle },
            isPlaying = { mediaPlaying },
            positionMs = { mediaPosition },
            durationMs = { mediaDuration },
            play = { if (!mediaPlaying) mediaPlayPause() },
            pause = { if (mediaPlaying) mediaPlayPause() },
            seekBy = { mediaSeekBy(it) },
            previous = if (onMediaPrevious != null) ({ mediaPrevious?.invoke() }) else null,
            next = if (onMediaNext != null) ({ mediaNext?.invoke() }) else null,
        )
        PlayerMediaControl.register(controller)
        onDispose { PlayerMediaControl.unregister(controller) }
    }
    LaunchedEffect(isPlaying, title, durationMs) { PlayerMediaControl.update() }
    DisposableEffect(Unit) {
        PlayerOrientation.instance().overlayEntered()
        onDispose { PlayerOrientation.instance().overlayLeft(activity) }
    }
    val rotateAction: () -> Unit = onRotate ?: {
        activity?.let { act ->

            if (!isFullscreen) onToggleFullscreen()
            PlayerOrientation.instance().rotate(act)
        }
    }

    var controlsVisible by remember { mutableStateOf(true) }
    var locked by remember { mutableStateOf(false) }
    var scrubbing by remember { mutableStateOf(false) }
    var boosted by remember { mutableStateOf(false) }

    var gestureIndicator by remember { mutableStateOf<GestureIndicatorData?>(null) }
    var indicatorTick by remember { mutableLongStateOf(0L) }

    var bubble by remember { mutableStateOf<PlayerSheetType?>(null) }
    var bubbleAnchor by remember { mutableStateOf(Rect.Zero) }
    var rootCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    LaunchedEffect(isFullscreen, locked) { bubble = null }

    fun openBubble(type: PlayerSheetType, coords: LayoutCoordinates) {
        val root = rootCoords ?: return
        bubbleAnchor = coords.boundsInRoot().translate(-root.boundsInRoot().topLeft)
        bubble = type
        controlsVisible = true
    }

    val isPlayingNow by rememberUpdatedState(isPlaying)
    val positionNow by rememberUpdatedState(positionMs)
    val durationNow by rememberUpdatedState(durationMs)
    val seekToNow by rememberUpdatedState(onSeekTo)
    val seekByNow by rememberUpdatedState(onSeekBy)
    val tempSpeedNow by rememberUpdatedState(onTemporarySpeed)
    val playPauseNow by rememberUpdatedState(onPlayPause)

    val view = LocalView.current
    DisposableEffect(config.keepScreenOn, isPlaying) {
        val keepOn = config.keepScreenOn && isPlaying
        if (keepOn) view.keepScreenOn = true
        onDispose { if (keepOn) view.keepScreenOn = false }
    }

    LaunchedEffect(controlsVisible, isPlaying, scrubbing, bubble, locked, config.controlsHideMs, config.autoHideControls) {
        if (config.autoHideControls && controlsVisible && isPlaying && !scrubbing && bubble == null) {
            delay(config.controlsHideMs)
            controlsVisible = false
        }
    }

    LaunchedEffect(indicatorTick) {
        if (gestureIndicator != null) {
            delay(600)
            gestureIndicator = null
        }
    }

    fun showIndicator(type: GestureIndicatorType, percent: Float, text: String) {
        gestureIndicator = GestureIndicatorData(type, percent.coerceIn(0f, 1f), text)
        indicatorTick = System.nanoTime()
    }

    Box(modifier = modifier.fillMaxSize().onGloballyPositioned { rootCoords = it }) {

        Box(
            modifier = Modifier
                .matchParentSize()
                .pointerInput(
                    locked, config.doubleTapSeekMs, config.longPressSpeed, config.doubleTapEnabled,
                    config.doubleTapCenterPause, config.longPressEnabled,
                ) {
                    detectTapGestures(
                        onTap = { controlsVisible = !controlsVisible },
                        onDoubleTap = if (config.doubleTapEnabled) {
                            { offset ->
                                if (!locked) {
                                    val third = size.width / 3f
                                    if (config.doubleTapCenterPause &&
                                        offset.x in third..(third * 2f)
                                    ) {
                                        playPauseNow()
                                    } else {
                                        val back = offset.x < size.width / 2f
                                        seekByNow(if (back) -config.doubleTapSeekMs else config.doubleTapSeekMs)
                                        showIndicator(
                                            GestureIndicatorType.Progress,
                                            if (durationNow > 0) positionNow.toFloat() / durationNow else 0f,
                                            (if (back) "-" else "+") + (config.doubleTapSeekMs / 1000) + "s",
                                        )
                                    }
                                }
                            }
                        } else {
                            null
                        },
                        onLongPress = if (config.longPressEnabled) {
                            {
                                if (!locked && isPlayingNow) {
                                    boosted = true
                                    tempSpeedNow(config.longPressSpeed)
                                }
                            }
                        } else {
                            null
                        },
                        onPress = {
                            tryAwaitRelease()
                            if (boosted) {
                                boosted = false
                                tempSpeedNow(null)
                            }
                        },
                    )
                }
                .pointerInput(
                    locked, config.gesturesEnabled, config.slideSensitivity, config.gestureSeek,
                    config.gestureBrightness, config.gestureVolume,
                    isFullscreen, config.swipeUpFullscreen,
                ) {
                    if (locked || !config.gesturesEnabled) return@pointerInput
                    val factor = 0.5f + config.slideSensitivity * 0.15f
                    val audio = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                    var mode = 0
                    var dx = 0f
                    var dy = 0f
                    var startPos = 0L
                    var startBrightness = 0.5f
                    var startVolume = 0
                    var target = 0L
                    detectDragGestures(
                        onDragStart = { offset ->
                            mode = 0
                            dx = 0f
                            dy = 0f
                            startPos = positionNow
                            target = startPos
                            val w = activity?.window
                            val current = w?.attributes?.screenBrightness ?: -1f
                            startBrightness = if (current < 0f) 0.5f else current
                            startVolume = audio?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: 0

                            mode = if (offset.x < size.width / 2f) -2 else -3
                        },
                        onDragEnd = {
                            if (mode == 1 && config.gestureSeek && durationNow > 0) seekToNow(target)
                            mode = 0
                        },
                        onDragCancel = { mode = 0 },
                        onDrag = { change, drag ->
                            change.consume()
                            dx += drag.x
                            dy += drag.y
                            if (mode < 0) {

                                if (kotlin.math.abs(dx) > 24f && kotlin.math.abs(dx) > kotlin.math.abs(dy)) {
                                    mode = 1
                                } else if (kotlin.math.abs(dy) > 24f) {
                                    if (!isFullscreen && config.swipeUpFullscreen) {

                                        if (dy < 0f) onToggleFullscreen()
                                        mode = 4
                                    } else {
                                        mode = if (mode == -2) 2 else 3
                                    }
                                }
                            }
                            when (mode) {
                                1 -> if (config.gestureSeek && durationNow > 0) {
                                    val range = 30_000L + config.slideSensitivity * 15_000L
                                    target = (startPos + (dx / size.width * range).toLong())
                                        .coerceIn(0L, durationNow)
                                    showIndicator(
                                        GestureIndicatorType.Progress,
                                        target.toFloat() / durationNow,
                                        "${formatPlayerTime(target)} / ${formatPlayerTime(durationNow)}",
                                    )
                                }

                                2 -> if (config.gestureBrightness) {
                                    val value = (startBrightness - dy / size.height * factor)
                                        .coerceIn(0.02f, 1f)
                                    activity?.window?.let { w ->
                                        val attrs = w.attributes
                                        attrs.screenBrightness = value
                                        w.attributes = attrs
                                    }
                                    showIndicator(
                                        GestureIndicatorType.Brightness, value,
                                        "${(value * 100).toInt()}%",
                                    )
                                }

                                3 -> if (audio != null && config.gestureVolume) {
                                    val max = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
                                        .coerceAtLeast(1)
                                    val value = (startVolume.toFloat() / max - dy / size.height * factor)
                                        .coerceIn(0f, 1f)
                                    audio.setStreamVolume(
                                        AudioManager.STREAM_MUSIC, (value * max).toInt(), 0,
                                    )
                                    showIndicator(
                                        GestureIndicatorType.Volume, value,
                                        "${(value * 100).toInt()}%",
                                    )
                                }
                            }
                        },
                    )
                },
        )

        AnimatedVisibility(
            visible = controlsVisible && !locked,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.matchParentSize(),
        ) {
            PlayerScrim()
        }

        AnimatedVisibility(
            visible = controlsVisible && !locked,
            enter = fadeIn() + slideInVertically { -it },
            exit = fadeOut() + slideOutVertically { -it },
            modifier = Modifier.align(Alignment.TopCenter),
        ) {
            val speedLabel = formatSpeedLabel(speed)
            PlayerTopBar(
                isFullscreen = isFullscreen,
                title = title,
                speedLabel = speedLabel,
                onBack = onBack,
                onGoHome = { NavigationManager.navigateToHome() },
                onSpeedClick = { openBubble(PlayerSheetType.Speed, it) },
                modifier = if (isFullscreen) Modifier.statusBarsPadding() else Modifier,
                trackButtons = {
                    if (tracksKey != null) FullscreenTrackButtons(tracksKey, onSeekBy)
                    Row(verticalAlignment = Alignment.CenterVertically, content = extraActions)
                },
                showSpeed = config.showSpeedButton,
                showTitle = config.showTitle,
                showClock = config.showClock,
                homeInFullscreen = true,
                glassAlpha = config.controlsOpacity,
                compactActions = {
                    Row(verticalAlignment = Alignment.CenterVertically, content = extraActions)
                    if (config.showSpeedButton) {
                        CompactChip(text = speedLabel, onClick = { openBubble(PlayerSheetType.Speed, it) })
                        Spacer(Modifier.width(8.dp))
                    }
                },
            )
        }

        PlayerCenterArea(
            state = when {
                isBuffering -> PlayerState.BUFFERING
                isPlaying -> PlayerState.PLAYING
                else -> PlayerState.PAUSED
            },
            controlsVisible = controlsVisible && !locked,
            gestureLocked = locked,
            onPlayClick = onPlayPause,
            onPauseClick = onPlayPause,
            errorReason = PlayerErrorReason.UNKNOWN,
            onRetry = {},
            modifier = Modifier.fillMaxSize(),
        )

        AnimatedVisibility(
            visible = config.showSkipButtons && controlsVisible && !locked && !isBuffering,
            modifier = Modifier.align(Alignment.Center),
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(104.dp),
            ) {
                PlayerRoundButton(Icons.Outlined.FastRewind, null, { seekByNow(-config.doubleTapSeekMs) })
                PlayerRoundButton(Icons.Outlined.FastForward, null, { seekByNow(config.doubleTapSeekMs) })
            }
        }

        AnimatedVisibility(
            visible = controlsVisible && config.showLockButton,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.CenterEnd),
        ) {
            PlayerRoundButton(
                icon = if (locked) Icons.Outlined.Lock else Icons.Outlined.LockOpen,
                contentDescription = stringResource(if (locked) R.string.site_unlock else R.string.site_lock),
                onClick = {
                    locked = !locked
                    controlsVisible = true
                },
                modifier = Modifier.padding(end = 16.dp),
            )
        }

        AnimatedVisibility(
            visible = controlsVisible && !locked,
            enter = fadeIn() + slideInVertically { it },
            exit = fadeOut() + slideOutVertically { it },
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            var scrub by remember { mutableStateOf<Float?>(null) }
            val shownPos = scrub?.let { (it * durationMs).toLong() } ?: positionMs
            PlayerBottomBar(
                currentTime = formatPlayerTime(shownPos),
                totalTime = if (config.showRemainingTime) {
                    "-" + formatPlayerTime((durationMs - shownPos).coerceAtLeast(0L))
                } else {
                    formatPlayerTime(durationMs)
                },
                progress = scrub
                    ?: if (durationMs > 0) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f,
                buffered = if (durationMs > 0) (bufferedMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f,
                qualityLabel = if (config.showQualityButton) qualityLabel else "",
                isFullscreen = isFullscreen,
                onProgressChange = {
                    scrubbing = true
                    scrub = it
                },
                onProgressChangeFinished = {
                    if (durationMs > 0) onSeekTo((it * durationMs).toLong())
                    scrub = null
                    scrubbing = false
                },
                onProgressDragCancelled = {
                    scrub = null
                    scrubbing = false
                },
                onQualityClick = {
                    if (qualityOptions.size > 1) openBubble(PlayerSheetType.Quality, it)
                },
                onToggleFullscreen = onToggleFullscreen,
                modifier = if (isFullscreen) Modifier.navigationBarsPadding() else Modifier,
                stretchButton = {
                    if (config.showStretchButton) StretchCropButton(stretched, onToggleStretch)
                },
                rotateButton = {
                    IconButton(onClick = rotateAction, modifier = Modifier.size(34.dp)) {
                        Icon(
                            imageVector = Icons.Outlined.ScreenRotation,
                            contentDescription = stringResource(R.string.site_rotate),
                            tint = Color.White,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                },
                showFullscreenButton = config.showFullscreenButton || isFullscreen,
                isLooping = isLooping,
                onToggleLooping = onToggleLooping?.let { toggle ->
                    {
                        toggle()
                        GlobalToasts.show(
                            context.getString(if (isLooping) R.string.loop_play_off else R.string.loop_play_on),
                            level = if (isLooping) GlobalToasts.ToastLevel.INFO else GlobalToasts.ToastLevel.SUCCESS,
                        )
                    }
                },
                glassAlpha = config.controlsOpacity,
            )
        }

        if (config.showBottomProgress && !controlsVisible && durationMs > 0) {
            PlayerBottomProgress(positionMs.toFloat() / durationMs, Modifier.align(Alignment.BottomCenter))
        }

        if (boosted) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .then(if (isFullscreen) Modifier.statusBarsPadding() else Modifier)
                    .padding(top = 12.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.Black.copy(alpha = 0.55f))
                    .border(1.dp, Color.White.copy(alpha = 0.06f), RoundedCornerShape(16.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            ) {
                Text(
                    text = "${formatSpeedLabel(config.longPressSpeed)} ▶▶",
                    color = Color.White,
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }

        GestureIndicatorOverlay(data = gestureIndicator, modifier = Modifier.fillMaxSize())

        bubble?.let { open ->
            BubbleDismissScrim(onDismiss = { bubble = null }, modifier = Modifier.fillMaxSize())
            val isSpeed = open == PlayerSheetType.Speed
            val labels = if (isSpeed) speedOptions.map(::formatSpeedLabel) else qualityOptions
            PlayerBubblePopup(
                anchorX = bubbleAnchor.center.x,
                anchorEdgeY = if (isSpeed) bubbleAnchor.bottom else bubbleAnchor.top,
                preferAbove = !isSpeed,
                playerWidthPx = rootCoords?.size?.width ?: 0,
                itemCount = labels.size.coerceAtLeast(1),
                onDismiss = { bubble = null },
                modifier = Modifier.fillMaxSize(),
            ) {
                QualityBubble(
                    qualities = labels,
                    currentIndex = if (isSpeed) speedOptions.indexOf(speed) else qualityOptions.indexOf(qualityLabel),
                    onSelect = { index ->
                        bubble = null
                        if (isSpeed) onSpeedSelect(speedOptions[index]) else onQualitySelect(qualityOptions[index])
                    },
                )
            }
        }
    }
}

/** Loop switch kept on the player itself, so it stays set when going in or out of fullscreen. */
@Composable
internal fun rememberPlayerLoop(player: Player?): Pair<Boolean, (() -> Unit)?> {
    var looping by remember(player) { mutableStateOf(player?.repeatMode == Player.REPEAT_MODE_ONE) }
    if (player == null) return false to null
    return looping to {
        looping = !looping
        player.repeatMode = if (looping) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
    }
}
