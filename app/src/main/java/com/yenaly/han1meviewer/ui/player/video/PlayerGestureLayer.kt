package com.yenaly.han1meviewer.ui.player.video

import android.app.Activity
import android.content.Context
import android.media.AudioManager
import android.provider.Settings
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import com.yenaly.han1meviewer.ui.player.PlayerDefaults
import com.yenaly.han1meviewer.ui.player.PlayerUtils
import com.yenaly.han1meviewer.util.appScreenWidth
import com.yenaly.han1meviewer.util.findActivityOrNull
import com.yenaly.han1meviewer.util.statusBarHeight
import kotlin.math.abs

data class GestureIndicatorData(
    val type: GestureIndicatorType,
    val percent: Float,
    val text: String,
    val subtitle: String? = null,
)

enum class GestureIndicatorType { Progress, Volume, Brightness }

@Composable
fun Modifier.playerGestures(
    enabled: Boolean,
    dragEnabled: Boolean,
    seekEnabled: Boolean,
    sensitivity: Int,
    durationMsProvider: () -> Long,
    positionMsProvider: () -> Long,
    onTap: () -> Unit,
    onDoubleTap: (xFraction: Float) -> Unit,
    onLongPressStart: () -> Unit,
    onLongPressEnd: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onIndicator: (GestureIndicatorData?) -> Unit,
    swipeUpFullscreenEnabled: Boolean = false,
    onSwipeUpFullscreen: () -> Unit = {},
    doubleTapEnabled: Boolean = true,
    brightnessEnabled: Boolean = true,
    volumeEnabled: Boolean = true,
): Modifier {
    val view = LocalView.current
    val window = remember(view) {
        view.context.findActivityOrNull<Activity>()?.window
    }
    val audioManager = remember(view) {
        view.context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    }

    val currentOnTap by rememberUpdatedState(onTap)
    val currentOnDoubleTap by rememberUpdatedState(onDoubleTap)
    val currentOnLongPressStart by rememberUpdatedState(onLongPressStart)
    val currentOnLongPressEnd by rememberUpdatedState(onLongPressEnd)
    val currentOnSeekTo by rememberUpdatedState(onSeekTo)
    val currentOnIndicator by rememberUpdatedState(onIndicator)
    val currentDuration by rememberUpdatedState(durationMsProvider)
    val currentPosition by rememberUpdatedState(positionMsProvider)
    val currentSeekEnabled by rememberUpdatedState(seekEnabled)
    val currentOnSwipeUp by rememberUpdatedState(onSwipeUpFullscreen)

    return this
        .pointerInput(enabled, doubleTapEnabled) {
            if (!enabled) return@pointerInput
            detectTapGestures(
                onDoubleTap = if (doubleTapEnabled) {
                    { offset -> currentOnDoubleTap(offset.x / size.width) }
                } else {
                    null
                },
                onTap = { currentOnTap() },
                onLongPress = { currentOnLongPressStart() },
                onPress = {
                    tryAwaitRelease()

                    currentOnLongPressEnd()
                },
            )
        }
        .pointerInput(
            enabled, dragEnabled, sensitivity, swipeUpFullscreenEnabled,
            brightnessEnabled, volumeEnabled,
        ) {
            if (!enabled || !dragEnabled) return@pointerInput
            val threshold = maxOf(
                PlayerDefaults.GESTURE_THRESHOLD.toFloat(),
                viewConfiguration.touchSlop,
            )
            awaitEachGesture {
                val down = awaitFirstDown()
                val downX = down.position.x
                val downY = down.position.y

                if (downY < statusBarHeight || downX > appScreenWidth) {
                    return@awaitEachGesture
                }

                var dragging = false
                var horizontal = false
                var changeBrightness = false
                var gestureDownPosition = 0L
                var gestureDownVolume = 0
                var gestureDownBrightness = 0f
                var targetPosition = 0L

                var targetPositionValid = false

                try {
                while (true) {
                    val event = awaitPointerEvent()
                    val change = event.changes.firstOrNull { it.id == down.id } ?: break

                    if (change.isConsumed) return@awaitEachGesture
                    if (!change.pressed) break

                    val dx = change.position.x - downX
                    val dy = change.position.y - downY

                    if (!dragging) {
                        val absDx = abs(dx)
                        val absDy = abs(dy)
                        if (absDx > threshold || absDy > threshold) {
                            if (absDx >= threshold) {

                                if (!currentSeekEnabled) return@awaitEachGesture
                                horizontal = true
                                dragging = true
                                gestureDownPosition = currentPosition()
                            } else {
                                if (swipeUpFullscreenEnabled) {

                                    if (dy < 0f) currentOnSwipeUp()
                                    change.consume()
                                    while (true) {
                                        val e = awaitPointerEvent()
                                        val c = e.changes.firstOrNull { it.id == down.id } ?: break
                                        if (!c.pressed) break
                                        c.consume()
                                    }
                                    return@awaitEachGesture
                                }
                                dragging = true
                                if (downX < appScreenWidth * 0.5f) {

                                    changeBrightness = true
                                    gestureDownBrightness = readCurrentBrightness(window)
                                } else {

                                    gestureDownVolume =
                                        audioManager?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: 0
                                }
                            }
                        }
                    }

                    if (dragging) {
                        if (horizontal) {
                            val duration = currentDuration()
                            if (duration > 0) {
                                targetPositionValid = true
                                val delta = dx * duration / (size.width * sensitivity)
                                targetPosition = (gestureDownPosition + delta.toLong())
                                    .coerceIn(0L, duration)
                                currentOnIndicator(
                                    GestureIndicatorData(
                                        type = GestureIndicatorType.Progress,
                                        percent = targetPosition.toFloat() / duration,
                                        text = PlayerUtils.stringForTime(targetPosition),
                                        subtitle = PlayerUtils.stringForTime(duration),
                                    )
                                )
                            }
                        } else if (if (changeBrightness) brightnessEnabled else volumeEnabled) {
                            val deltaY = -dy
                            if (changeBrightness) {
                                val deltaV = 255f * deltaY * 3f / size.height
                                val newBrightness =
                                    ((gestureDownBrightness + deltaV) / 255f).coerceIn(0.01f, 1f)
                                window?.let { w ->
                                    w.attributes = w.attributes.apply {
                                        screenBrightness = newBrightness
                                    }
                                }
                                val percent =
                                    ((gestureDownBrightness + deltaV) / 255f).coerceIn(0f, 1f)
                                currentOnIndicator(
                                    GestureIndicatorData(
                                        type = GestureIndicatorType.Brightness,
                                        percent = percent,
                                        text = "${(percent * 100).toInt()}%",
                                    )
                                )
                            } else {
                                val max =
                                    audioManager?.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
                                        ?: break
                                val deltaV = (max * deltaY * 3f / size.height).toInt()
                                val newVolume = (gestureDownVolume + deltaV).coerceIn(0, max)
                                audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, newVolume, 0)
                                val percent =
                                    ((gestureDownVolume + deltaV).coerceIn(0, max)).toFloat() / max
                                currentOnIndicator(
                                    GestureIndicatorData(
                                        type = GestureIndicatorType.Volume,
                                        percent = percent,
                                        text = "${(percent * 100).toInt()}%",
                                    )
                                )
                            }
                        }
                        change.consume()
                    }
                }

                if (dragging && horizontal && targetPositionValid) {
                    currentOnSeekTo(targetPosition)
                }
                } finally {
                    if (dragging) currentOnIndicator(null)
                }
            }
        }
}

private fun readCurrentBrightness(window: android.view.Window?): Float {
    val lp = window?.attributes
    if (lp != null && lp.screenBrightness >= 0) {
        return lp.screenBrightness * 255f
    }
    return try {
        Settings.System.getInt(
            window?.context?.contentResolver,
            Settings.System.SCREEN_BRIGHTNESS,
        ).toFloat()
    } catch (_: Settings.SettingNotFoundException) {
        128f
    }
}
