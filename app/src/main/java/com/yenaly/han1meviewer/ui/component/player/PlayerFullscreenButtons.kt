package com.yenaly.han1meviewer.ui.component.player

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AspectRatio
import androidx.compose.material.icons.outlined.Audiotrack
import androidx.compose.material.icons.outlined.Subtitles
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.yenaly.han1meviewer.Preferences
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.ui.component.PlayerViewMode

/** Seconds the + button jumps forward. */
object CustomSkip {
    private const val KEY = "player_custom_skip_seconds"
    private const val DEFAULT = 85
    const val MAX = 3600

    private var cached by mutableIntStateOf(-1)

    var seconds: Int
        get() = cached.takeIf { it > 0 } ?: Preferences.preferenceSp.getInt(KEY, DEFAULT)
        set(value) {
            val safe = value.coerceIn(1, MAX)
            cached = safe
            Preferences.preferenceSp.edit().putInt(KEY, safe).apply()
        }
}

/** Tap jumps forward by the set time; hold to change that time. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CustomSkipButton(onSkip: (Long) -> Unit, onEdit: () -> Unit) {
    val haptics = LocalHapticFeedback.current
    val seconds = CustomSkip.seconds
    Text(
        text = "+${seconds}s",
        color = Color.White,
        style = MaterialTheme.typography.labelMedium,
        modifier = Modifier
            .padding(horizontal = 4.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(Color.White.copy(alpha = 0.12f))
            .combinedClickable(
                onClick = { onSkip(seconds * 1000L) },
                onLongClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onEdit()
                },
            )
            .padding(horizontal = 10.dp, vertical = 6.dp),
    )
}

@Composable
internal fun SkipTimePanel(onClose: () -> Unit) {
    var value by remember { mutableIntStateOf(CustomSkip.seconds) }
    BackHandler(onBack = onClose)
    SidePanel(title = stringResource(R.string.player_skip_time), onClose = onClose) {
        Text("${value}s", color = Color.White, style = MaterialTheme.typography.headlineMedium)
        listOf(1, 10, 60).forEach { step ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = { value = (value - step).coerceAtLeast(1) }) { Text("−${step}s") }
                TextButton(onClick = { value = (value + step).coerceAtMost(CustomSkip.MAX) }) { Text("+${step}s") }
            }
        }
        TextButton(onClick = { CustomSkip.seconds = value; onClose() }) {
            Text(stringResource(R.string.player_save))
        }
    }
}

/** Subtitle, audio track and + buttons for the fullscreen top bar. */
@Composable
fun FullscreenTrackButtons(trackKey: String, onSkip: (Long) -> Unit, showAudio: Boolean = true) {
    val selection = remember(trackKey) { PlayerTracks.of(trackKey) }
    CustomSkipButton(onSkip = onSkip, onEdit = { selection.panel = TrackPanel.SKIP_TIME })
    IconButton(onClick = { selection.panel = TrackPanel.SUBTITLE }, modifier = Modifier.size(36.dp)) {
        Icon(
            Icons.Outlined.Subtitles,
            contentDescription = stringResource(R.string.player_subtitles),
            tint = if (selection.cues.isNotEmpty()) MaterialTheme.colorScheme.primary else Color.White,
        )
    }
    if (showAudio) {
        IconButton(onClick = { selection.panel = TrackPanel.AUDIO }, modifier = Modifier.size(36.dp)) {
            Icon(
                Icons.Outlined.Audiotrack,
                contentDescription = stringResource(R.string.player_audio_tracks),
                tint = if (selection.audioUri != null) MaterialTheme.colorScheme.primary else Color.White,
            )
        }
    }
}

/** Tap: stretch (or leave crop). Double tap: crop the video to fill the whole screen. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun StretchCropButton(stretched: Boolean, onToggleStretch: (() -> Unit)?) {
    val cropped = PlayerViewMode.cropped
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .combinedClickable(
                onClick = {
                    if (cropped) PlayerViewMode.cropped = false else onToggleStretch?.invoke()
                },
                onDoubleClick = { PlayerViewMode.cropped = !cropped },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Outlined.AspectRatio,
            contentDescription = stringResource(R.string.site_stretch),
            tint = if (stretched || cropped) MaterialTheme.colorScheme.primary else Color.White,
            modifier = Modifier.size(20.dp),
        )
    }
}
