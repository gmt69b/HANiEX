package com.yenaly.han1meviewer.ui.component.player

import androidx.compose.ui.res.painterResource
import com.yenaly.han1meviewer.ui.navigation.NavigationManager
import com.yenaly.han1meviewer.util.PlayerOrientation
import androidx.compose.material.icons.outlined.ScreenRotation
import android.app.Activity
import android.content.Context
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import android.content.res.Configuration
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.FastForward
import androidx.compose.material.icons.outlined.FastRewind
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.outlined.FullscreenExit
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.ui.player.video.BatteryTimeChip
import com.yenaly.han1meviewer.SitesHub.Hanime1.ui.screen.video.GestureIndicatorOverlay
import com.yenaly.han1meviewer.SitesHub.Hanime1.ui.screen.video.GestureIndicatorType
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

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
    var menuOpen by remember { mutableStateOf(false) }
    var boosted by remember { mutableStateOf(false) }

    var indicatorVisible by remember { mutableStateOf(false) }
    var indicatorType by remember { mutableStateOf(GestureIndicatorType.Progress) }
    var indicatorPercent by remember { mutableFloatStateOf(0f) }
    var indicatorText by remember { mutableStateOf("") }
    var indicatorTick by remember { mutableLongStateOf(0L) }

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

    LaunchedEffect(controlsVisible, isPlaying, scrubbing, menuOpen, locked, config.controlsHideMs, config.autoHideControls) {
        if (config.autoHideControls && controlsVisible && isPlaying && !scrubbing && !menuOpen) {
            delay(config.controlsHideMs)
            controlsVisible = false
        }
    }

    LaunchedEffect(indicatorTick) {
        if (indicatorVisible) {
            delay(600)
            indicatorVisible = false
        }
    }

    fun showIndicator(type: GestureIndicatorType, percent: Float, text: String) {
        indicatorType = type
        indicatorPercent = percent.coerceIn(0f, 1f)
        indicatorText = text
        indicatorVisible = true
        indicatorTick = System.nanoTime()
    }

    Box(modifier = modifier.fillMaxSize()) {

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
            Box(Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp)
                        .align(Alignment.TopCenter)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Black.copy(alpha = 0.75f), Color.Transparent)
                            )
                        )
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.82f))
                            )
                        )
                )
            }
        }

        AnimatedVisibility(
            visible = controlsVisible && !locked,
            enter = fadeIn() + slideInVertically { -it },
            exit = fadeOut() + slideOutVertically { -it },
            modifier = Modifier.align(Alignment.TopCenter),
        ) {
            if (isFullscreen) {
                val portrait = LocalConfiguration.current.orientation ==
                    Configuration.ORIENTATION_PORTRAIT
                val actions: @Composable RowScope.() -> Unit = {
                    if (tracksKey != null) FullscreenTrackButtons(tracksKey, onSeekBy)
                    extraActions()
                    if (config.showSpeedButton) {
                        SpeedMenuChip(
                            speed = speed,
                            options = speedOptions,
                            onSelect = onSpeedSelect,
                            onMenuChange = { menuOpen = it },
                        )
                    }
                    if (config.showClock && !portrait) {
                        Spacer(Modifier.width(10.dp))
                        BatteryTimeChip()
                    }
                }
                GlassBar(
                    modifier = Modifier
                        .statusBarsPadding()
                        .displayCutoutPadding()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    corner = 20.dp,
                    alpha = config.controlsOpacity,
                ) {
                    Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(onClick = onBack, modifier = Modifier.size(40.dp)) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = stringResource(R.string.back),
                                tint = Color.White,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                        IconButton(
                            onClick = { NavigationManager.navigateToHome() },
                            modifier = Modifier.size(40.dp),
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.outline_home_24),
                                contentDescription = stringResource(R.string.site_home),
                                tint = Color.White,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        if (config.showTitle) {
                            Text(
                                text = title,
                                color = Color.White.copy(alpha = 0.95f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.titleSmall,
                                modifier = Modifier.weight(1f),
                            )
                        } else {
                            Spacer(Modifier.weight(1f))
                        }
                        Spacer(Modifier.width(10.dp))
                        if (!portrait) actions()
                    }
                    if (portrait) {
                        Row(
                            modifier = Modifier
                                .align(Alignment.End)
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) { actions() }
                    }
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.size(40.dp)) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(R.string.back),
                            tint = Color.White,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                    Spacer(Modifier.width(2.dp))
                    IconButton(
                        onClick = { NavigationManager.navigateToHome() },
                        modifier = Modifier.size(40.dp),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.outline_home_24),
                            contentDescription = stringResource(R.string.site_home),
                            tint = Color.White,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    extraActions()
                    if (config.showSpeedButton) {
                        SpeedMenuChip(
                            speed = speed,
                            options = speedOptions,
                            onSelect = onSpeedSelect,
                            onMenuChange = { menuOpen = it },
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                }
            }
        }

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
                FilledIconButton(
                    onClick = { seekByNow(-config.doubleTapSeekMs) },
                    modifier = Modifier.size(48.dp),
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = Color.Black.copy(alpha = 0.45f),
                    ),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.FastRewind,
                        contentDescription = null,
                        tint = Color.White,
                    )
                }
                FilledIconButton(
                    onClick = { seekByNow(config.doubleTapSeekMs) },
                    modifier = Modifier.size(48.dp),
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = Color.Black.copy(alpha = 0.45f),
                    ),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.FastForward,
                        contentDescription = null,
                        tint = Color.White,
                    )
                }
            }
        }

        if (locked) {
            if (isBuffering) {
                Box(Modifier.align(Alignment.Center)) {
                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(48.dp))
                }
            }
        } else if (isBuffering) {
            Box(Modifier.align(Alignment.Center)) {
                CircularProgressIndicator(
                    color = Color.White,
                    strokeWidth = 3.dp,
                    modifier = Modifier.size(56.dp),
                )
            }
        } else if (!isPlaying) {
            FilledIconButton(
                onClick = onPlayPause,
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(84.dp),
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.92f),
                ),
            ) {
                Icon(
                    imageVector = Icons.Outlined.PlayArrow,
                    contentDescription = stringResource(R.string.site_play),
                    tint = Color.White,
                    modifier = Modifier.size(48.dp),
                )
            }
        } else if (controlsVisible) {
            IconButton(
                onClick = onPlayPause,
                modifier = Modifier.align(Alignment.Center),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Pause,
                    contentDescription = stringResource(R.string.site_pause),
                    tint = Color.White,
                    modifier = Modifier.size(56.dp),
                )
            }
        }

        AnimatedVisibility(
            visible = controlsVisible && config.showLockButton,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.CenterEnd),
        ) {
            FilledIconButton(
                onClick = {
                    locked = !locked
                    controlsVisible = true
                },
                modifier = Modifier
                    .padding(end = 16.dp)
                    .size(48.dp),
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = Color.Black.copy(alpha = 0.45f),
                ),
            ) {
                Icon(
                    imageVector = if (locked) Icons.Outlined.Lock else Icons.Outlined.LockOpen,
                    contentDescription = if (locked) stringResource(R.string.site_unlock) else stringResource(R.string.site_lock),
                    tint = Color.White,
                )
            }
        }

        AnimatedVisibility(
            visible = controlsVisible && !locked,
            enter = fadeIn() + slideInVertically { it },
            exit = fadeOut() + slideOutVertically { it },
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            GlassBar(
                modifier = Modifier
                    .then(if (isFullscreen) Modifier.navigationBarsPadding().displayCutoutPadding() else Modifier)
                    .padding(horizontal = 18.dp, vertical = 10.dp),
                corner = 18.dp,
                alpha = config.controlsOpacity,
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    var scrub by remember { mutableStateOf<Float?>(null) }
                    val fraction = if (durationMs > 0) {
                        (positionMs.toFloat() / durationMs).coerceIn(0f, 1f)
                    } else 0f
                    val buffered = if (durationMs > 0) {
                        (bufferedMs.toFloat() / durationMs).coerceIn(0f, 1f)
                    } else 0f
                    SitePlayerSlider(
                        value = scrub ?: fraction,
                        buffered = buffered,
                        onValueChange = {
                            scrubbing = true
                            scrub = it
                        },
                        onValueChangeFinished = {
                            scrub?.let { if (durationMs > 0) onSeekTo((it * durationMs).toLong()) }
                            scrub = null
                            scrubbing = false
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(16.dp),
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(36.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val shownPos = scrub?.let { (it * durationMs).toLong() } ?: positionMs
                        Text(
                            text = "${formatPlayerTime(shownPos)} / " + if (config.showRemainingTime) {
                                "-" + formatPlayerTime((durationMs - shownPos).coerceAtLeast(0L))
                            } else {
                                formatPlayerTime(durationMs)
                            },
                            color = Color.White.copy(alpha = 0.88f),
                            style = MaterialTheme.typography.labelMedium,
                        )
                        Spacer(Modifier.weight(1f))
                        if (config.showQualityButton && qualityLabel.isNotBlank()) {
                            Box {
                                var open by remember { mutableStateOf(false) }
                                Text(
                                    text = qualityLabel,
                                    color = Color.White.copy(alpha = 0.72f),
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .then(
                                            if (qualityOptions.size > 1) Modifier.clickable {
                                                open = true
                                                menuOpen = true
                                            } else Modifier
                                        )
                                        .padding(horizontal = 6.dp, vertical = 4.dp),
                                )
                                DropdownMenu(
                                    expanded = open,
                                    onDismissRequest = {
                                        open = false
                                        menuOpen = false
                                    },
                                ) {
                                    qualityOptions.forEach { option ->
                                        DropdownMenuItem(
                                            text = { Text(option) },
                                            onClick = {
                                                open = false
                                                menuOpen = false
                                                onQualitySelect(option)
                                            },
                                        )
                                    }
                                }
                            }
                        }
                        if (isFullscreen && config.showStretchButton) {
                            StretchCropButton(stretched, onToggleStretch)
                        }
                        IconButton(onClick = rotateAction, modifier = Modifier.size(34.dp)) {
                            Icon(
                                imageVector = Icons.Outlined.ScreenRotation,
                                contentDescription = stringResource(R.string.site_rotate),
                                tint = Color.White,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        if (config.showFullscreenButton || isFullscreen) {
                            IconButton(onClick = onToggleFullscreen, modifier = Modifier.size(34.dp)) {
                                Icon(
                                    imageVector = if (isFullscreen) Icons.Outlined.FullscreenExit
                                    else Icons.Outlined.Fullscreen,
                                    contentDescription = stringResource(R.string.site_fullscreen),
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        if (config.showBottomProgress && !controlsVisible && durationMs > 0) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .height(2.dp)
                    .background(Color.White.copy(alpha = 0.2f)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth((positionMs.toFloat() / durationMs).coerceIn(0f, 1f))
                        .height(2.dp)
                        .background(MaterialTheme.colorScheme.primary),
                )
            }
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

        GestureIndicatorOverlay(
            visible = indicatorVisible,
            type = indicatorType,
            percent = indicatorPercent,
            modifier = Modifier.align(Alignment.Center),
            text = indicatorText,
        )
    }
}

@Composable
private fun GlassBar(
    modifier: Modifier = Modifier,
    corner: androidx.compose.ui.unit.Dp,
    alpha: Float = 0.32f,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(corner))
            .background(Color.Black.copy(alpha = alpha))
            .border(1.dp, Color.White.copy(alpha = 0.06f), RoundedCornerShape(corner)),
    ) {
        content()
    }
}

@Composable
private fun ChipText(text: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color.White.copy(alpha = 0.08f))
            .border(1.dp, Color.White.copy(alpha = 0.06f), RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            color = Color.White.copy(alpha = 0.88f),
            style = MaterialTheme.typography.labelMedium,
        )
    }
}

@Composable
private fun SpeedMenuChip(
    speed: Float,
    options: List<Float>,
    onSelect: (Float) -> Unit,
    onMenuChange: (Boolean) -> Unit,
) {
    Box {
        var open by remember { mutableStateOf(false) }
        ChipText(formatSpeedLabel(speed)) {
            open = true
            onMenuChange(true)
        }
        DropdownMenu(
            expanded = open,
            onDismissRequest = {
                open = false
                onMenuChange(false)
            },
        ) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(formatSpeedLabel(option)) },
                    onClick = {
                        open = false
                        onMenuChange(false)
                        onSelect(option)
                    },
                )
            }
        }
    }
}

@Composable
fun SitePlayerSlider(
    value: Float,
    buffered: Float,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val sliderState = androidx.compose.runtime.remember { androidx.compose.material3.SliderState(value = value) }
    androidx.compose.runtime.LaunchedEffect(value) {
        if (!sliderState.isDragging) sliderState.value = value.coerceIn(0f, 1f)
    }
    Slider(
        state = sliderState,
        onValueChange = onValueChange,
        onValueChangeFinished = onValueChangeFinished,
        modifier = modifier,
        thumb = {
            Box(modifier = Modifier.size(18.dp), contentAlignment = Alignment.Center) {
                Box(
                    modifier = Modifier
                        .size(18.dp)
                        .background(Color.White.copy(alpha = 0.22f), CircleShape)
                )
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .background(Color.White, CircleShape)
                )
            }
        },
        track = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(22.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(100))
                        .background(Color.White.copy(alpha = 0.14f))
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth(buffered.coerceIn(0f, 1f))
                        .height(4.dp)
                        .clip(RoundedCornerShape(100))
                        .background(Color.White.copy(alpha = 0.32f))
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth(value.coerceIn(0f, 1f))
                        .height(4.dp)
                        .clip(RoundedCornerShape(100))
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    MaterialTheme.colorScheme.primary,
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.82f),
                                )
                            )
                        )
                )
            }
        },
    )
}
