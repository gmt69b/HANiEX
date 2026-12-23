package com.yenaly.han1meviewer.ui.component.player

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yenaly.han1meviewer.Preferences
import kotlin.math.roundToInt

/**
 * Where the user dragged the subtitles, as a share of the player size, so one choice
 * fits both the small and the fullscreen player. Shared by every video.
 */
object SubtitlePosition {
    private const val KEY_X = "player_subtitle_offset_x"
    private const val KEY_Y = "player_subtitle_offset_y"

    var x by mutableFloatStateOf(Preferences.preferenceSp.getFloat(KEY_X, 0f))
        private set
    var y by mutableFloatStateOf(Preferences.preferenceSp.getFloat(KEY_Y, 0f))
        private set

    val moved: Boolean get() = x != 0f || y != 0f

    fun move(newX: Float, newY: Float) {
        x = newX
        y = newY
    }

    fun save() {
        Preferences.preferenceSp.edit().putFloat(KEY_X, x).putFloat(KEY_Y, y).apply()
    }

    fun reset() {
        move(0f, 0f)
        save()
    }
}

/** Subtitle text at the bottom of the player. Long press it, then drag to move it. */
@Composable
internal fun DraggableSubtitle(text: String, isFullscreen: Boolean, modifier: Modifier = Modifier) {
    var dragging by remember { mutableStateOf(false) }
    var lastText by remember { mutableStateOf("") }
    if (text.isNotBlank()) lastText = text
    // Kept on screen during a drag, so a gap between two lines does not end the gesture.
    val shown = if (text.isBlank() && dragging) lastText else text
    if (shown.isBlank()) return

    val haptics = LocalHapticFeedback.current
    val bottom = if (isFullscreen) 56.dp else 12.dp
    val bottomPx = with(LocalDensity.current) { bottom.toPx() }

    BoxWithConstraints(modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
        var size by remember { mutableStateOf(IntSize.Zero) }
        val width = constraints.maxWidth.toFloat()
        val height = constraints.maxHeight.toFloat()
        val bounds by rememberUpdatedState(Pair(width, height))

        fun clampX(px: Float): Float {
            val limit = ((bounds.first - size.width) / 2f).coerceAtLeast(0f)
            return px.coerceIn(-limit, limit)
        }

        fun clampY(px: Float): Float {
            val up = (bounds.second - bottomPx - size.height).coerceAtLeast(0f)
            return px.coerceIn(-up, bottomPx)
        }

        Box(
            Modifier
                .padding(start = 16.dp, end = 16.dp, bottom = bottom)
                .offset {
                    IntOffset(
                        clampX(SubtitlePosition.x * bounds.first).roundToInt(),
                        clampY(SubtitlePosition.y * bounds.second).roundToInt(),
                    )
                }
                .onSizeChanged { size = it }
                .pointerInput(bottomPx) {
                    var px = 0f
                    var py = 0f
                    detectDragGesturesAfterLongPress(
                        onDragStart = {
                            dragging = true
                            px = clampX(SubtitlePosition.x * bounds.first)
                            py = clampY(SubtitlePosition.y * bounds.second)
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        },
                        onDragEnd = {
                            dragging = false
                            SubtitlePosition.save()
                        },
                        onDragCancel = {
                            dragging = false
                            SubtitlePosition.save()
                        },
                        onDrag = { change, amount ->
                            change.consume()
                            px = clampX(px + amount.x)
                            py = clampY(py + amount.y)
                            SubtitlePosition.move(
                                px / bounds.first.coerceAtLeast(1f),
                                py / bounds.second.coerceAtLeast(1f),
                            )
                        },
                    )
                }
                .background(
                    if (dragging) Color.Black.copy(alpha = 0.5f) else Color.Transparent,
                    RoundedCornerShape(8.dp),
                )
                .padding(horizontal = 8.dp, vertical = 4.dp),
        ) {
            Text(
                text = shown,
                color = Color.White,
                textAlign = TextAlign.Center,
                style = TextStyle(
                    fontSize = if (isFullscreen) 20.sp else 14.sp,
                    shadow = Shadow(color = Color.Black, blurRadius = 8f),
                ),
            )
        }
    }
}
