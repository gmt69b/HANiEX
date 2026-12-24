package com.yenaly.han1meviewer.ui.component.player

import android.content.Context
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.text.CueGroup
import androidx.media3.exoplayer.ExoPlayer
import com.yenaly.han1meviewer.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume
import kotlin.math.abs

/** Lets a screen add its online subtitle search to the player's subtitle panel. */
val LocalOnlineSubtitles =
    compositionLocalOf<(@Composable (onDownloaded: (Uri) -> Unit) -> Unit)?> { null }

@Composable
fun ProvideOnlineSubtitles(
    section: @Composable (onDownloaded: (Uri) -> Unit) -> Unit,
    content: @Composable () -> Unit,
) = CompositionLocalProvider(LocalOnlineSubtitles provides section, content = content)

enum class TrackPanel { NONE, SUBTITLE, AUDIO, SKIP_TIME }

/** Track choices for one video. Kept outside composition so they survive entering fullscreen. */
class PlayerTrackSelection {
    var cues by mutableStateOf<List<TimedCue>>(emptyList())
    var subtitleName by mutableStateOf("")
    var subtitlesOff by mutableStateOf(false)
    var subtitleDelayMs by mutableLongStateOf(0L)
    var audioUri by mutableStateOf<Uri?>(null)
    var audioName by mutableStateOf("")
    var audioDelayMs by mutableLongStateOf(0L)
    var panel by mutableStateOf(TrackPanel.NONE)

    /** True when the player's own subtitle choice replaces the screen's subtitle text. */
    val overridesSubtitles: Boolean get() = subtitlesOff || cues.isNotEmpty()
}

object PlayerTracks {
    private const val MAX_ENTRIES = 24
    private val entries = LinkedHashMap<String, PlayerTrackSelection>()

    @Synchronized
    fun of(key: String): PlayerTrackSelection {
        val found = entries.remove(key) ?: PlayerTrackSelection()
        entries[key] = found
        if (entries.size > MAX_ENTRIES) entries.remove(entries.keys.first())
        return found
    }
}

private fun displayName(context: Context, uri: Uri): String = runCatching {
    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
        ?.use { if (it.moveToFirst()) it.getString(0) else null }
}.getOrNull() ?: uri.lastPathSegment.orEmpty()

/**
 * Runs [block] on the thread that owns this player. The Hanime kernel builds its player on a
 * background thread, and media3 crashes when it is touched from any other one.
 */
private fun Player.onOwnThread(block: Player.() -> Unit) {
    if (Looper.myLooper() == applicationLooper) block()
    else Handler(applicationLooper).post { block() }
}

/** Like [onOwnThread], but returns the value. Null when that thread has already stopped. */
private suspend fun <T> Player.readOnOwnThread(block: Player.() -> T): T? {
    if (Looper.myLooper() == applicationLooper) return block()
    return suspendCancellableCoroutine { continuation ->
        val posted = Handler(applicationLooper).post { continuation.resume(block()) }
        if (!posted) continuation.resume(null)
    }
}

/** What the added audio player has to follow. */
private data class VideoState(
    val isPlaying: Boolean,
    val volume: Float,
    val parameters: PlaybackParameters,
    val positionMs: Long,
)

/** Draws subtitles and plays an added audio file. Place it above the video, below the controls. */
@Composable
fun PlayerTracksLayer(
    trackKey: String,
    player: Player?,
    positionMs: Long,
    isFullscreen: Boolean,
    modifier: Modifier = Modifier,
    screenText: String = "",
) {
    val selection = remember(trackKey) { PlayerTracks.of(trackKey) }
    ExternalAudio(player, selection)

    var embedded by remember(player) { mutableStateOf("") }
    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onCues(cueGroup: CueGroup) {
                embedded = cueGroup.cues.mapNotNull { it.text?.toString() }.joinToString("\n")
            }
        }
        player?.onOwnThread { addListener(listener) }
        onDispose { player?.onOwnThread { removeListener(listener) } }
    }

    val fallback by rememberUpdatedState(positionMs)
    var external by remember(trackKey) { mutableStateOf("") }
    LaunchedEffect(player, selection.cues) {
        external = ""
        if (selection.cues.isEmpty()) return@LaunchedEffect
        while (true) {
            val at = (player?.readOnOwnThread { currentPosition } ?: fallback) - selection.subtitleDelayMs
            external = cueTextAt(selection.cues, at)
            delay(100)
        }
    }

    val text = when {
        selection.subtitlesOff -> ""
        selection.cues.isNotEmpty() -> external
        else -> screenText.ifBlank { embedded }
    }
    DraggableSubtitle(text, isFullscreen, modifier)
}

/** A second player for the added audio file, kept in step with the video player. */
@Composable
private fun ExternalAudio(player: Player?, selection: PlayerTrackSelection) {
    val context = LocalContext.current
    val uri = selection.audioUri
    var audio by remember { mutableStateOf<ExoPlayer?>(null) }

    DisposableEffect(player, uri) {
        if (player == null || uri == null) return@DisposableEffect onDispose {}
        val second = ExoPlayer.Builder(context.applicationContext).build().apply {
            setMediaItem(MediaItem.fromUri(uri))
            prepare()
        }
        fun muteVideoAudio(mute: Boolean) = player.onOwnThread {
            trackSelectionParameters = trackSelectionParameters.buildUpon()
                .setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, mute)
                .build()
        }
        // The added audio player belongs to the main thread, the video player may not.
        val mainHandler = Handler(Looper.getMainLooper())
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                mainHandler.post { if (audio === second) second.playWhenReady = isPlaying }
            }
        }
        muteVideoAudio(true)
        player.onOwnThread { addListener(listener) }
        audio = second
        onDispose {
            player.onOwnThread { removeListener(listener) }
            muteVideoAudio(false)
            audio = null
            second.release()
        }
    }

    LaunchedEffect(audio, player) {
        val second = audio ?: return@LaunchedEffect
        val main = player ?: return@LaunchedEffect
        while (true) {
            val video = main.readOnOwnThread {
                VideoState(isPlaying, volume, playbackParameters, currentPosition)
            } ?: break
            second.playWhenReady = video.isPlaying
            second.volume = video.volume
            if (second.playbackParameters.speed != video.parameters.speed) {
                second.playbackParameters = video.parameters
            }
            val target = (video.positionMs - selection.audioDelayMs).coerceAtLeast(0L)
            if (abs(second.currentPosition - target) > 300L) second.seekTo(target)
            delay(250)
        }
    }
}

/** Side panel for subtitles, audio tracks and the + button time. Place it above the controls. */
@Composable
fun PlayerTracksPanel(trackKey: String, player: Player?) {
    val selection = remember(trackKey) { PlayerTracks.of(trackKey) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    fun loadSubtitle(uri: Uri) {
        scope.launch {
            val name = withContext(Dispatchers.IO) { displayName(context, uri) }
            val cues = withContext(Dispatchers.IO) { readSubtitleFile(context, uri) }
            if (cues.isEmpty()) {
                Toast.makeText(context, R.string.site_subtitle_none, Toast.LENGTH_LONG).show()
            } else {
                selection.cues = cues
                selection.subtitleName = name
                selection.subtitlesOff = false
                Toast.makeText(
                    context, context.getString(R.string.site_subtitle_loaded, cues.size), Toast.LENGTH_SHORT,
                ).show()
            }
        }
    }

    // Registered even while the panel is closed, so a file picked after a redraw still arrives.
    val subtitlePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) {
        if (it != null) loadSubtitle(it)
    }
    val audioPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) {
        if (it != null) {
            selection.audioName = displayName(context, it)
            selection.audioUri = it
        }
    }

    val panel = selection.panel
    if (panel == TrackPanel.NONE || LocalPlayerCompact.current || PipSupport.instance().inPip) return
    if (panel == TrackPanel.SKIP_TIME) {
        SkipTimePanel { selection.panel = TrackPanel.NONE }
        return
    }
    BackHandler { selection.panel = TrackPanel.NONE }
    val isSubtitle = panel == TrackPanel.SUBTITLE
    val type = if (isSubtitle) C.TRACK_TYPE_TEXT else C.TRACK_TYPE_AUDIO

    var tracks by remember(player) { mutableStateOf(Tracks.EMPTY) }
    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onTracksChanged(changed: Tracks) {
                tracks = changed
            }
        }
        player?.onOwnThread {
            addListener(listener)
            tracks = currentTracks
        }
        onDispose { player?.onOwnThread { removeListener(listener) } }
    }

    fun select(group: Tracks.Group?, index: Int = 0) {
        player?.onOwnThread {
            val builder = trackSelectionParameters.buildUpon().clearOverridesOfType(type)
            builder.setTrackTypeDisabled(type, group == null)
            if (group != null) builder.addOverride(TrackSelectionOverride(group.mediaTrackGroup, index))
            trackSelectionParameters = builder.build()
        }
    }

    SidePanel(
        title = stringResource(if (isSubtitle) R.string.player_subtitles else R.string.player_audio_tracks),
        onClose = { selection.panel = TrackPanel.NONE },
    ) {
        PanelItem(stringResource(if (isSubtitle) R.string.player_add_subtitle else R.string.player_add_audio)) {
            if (isSubtitle) subtitlePicker.launch("*/*") else audioPicker.launch("audio/*")
        }
        if (isSubtitle) {
            PanelItem(stringResource(R.string.player_off), selected = selection.subtitlesOff) {
                selection.cues = emptyList()
                selection.subtitlesOff = true
                select(null)
            }
            if (selection.cues.isNotEmpty()) PanelItem(selection.subtitleName, selected = true) {}
            if (SubtitlePosition.moved) {
                PanelItem(stringResource(R.string.player_reset_subtitle_position)) {
                    SubtitlePosition.reset()
                }
            }
        } else if (selection.audioUri != null) {
            PanelItem(selection.audioName, selected = true) {}
        }

        var number = 0
        tracks.groups.filter { it.type == type }.forEach { group ->
            for (index in 0 until group.length) {
                if (!group.isTrackSupported(index)) continue
                number++
                val format = group.getTrackFormat(index)
                val label = listOfNotNull(format.label, format.language).joinToString(" · ")
                    .ifBlank { stringResource(R.string.player_track_number, number) }
                val external = if (isSubtitle) selection.cues.isNotEmpty() else selection.audioUri != null
                PanelItem(label, selected = !external && group.isTrackSelected(index)) {
                    if (isSubtitle) {
                        selection.cues = emptyList()
                        selection.subtitlesOff = false
                    } else {
                        selection.audioUri = null
                    }
                    select(group, index)
                }
            }
        }

        val adjustable = if (isSubtitle) selection.cues.isNotEmpty() else selection.audioUri != null
        if (adjustable) {
            val value = if (isSubtitle) selection.subtitleDelayMs else selection.audioDelayMs
            fun change(by: Long) {
                if (isSubtitle) selection.subtitleDelayMs += by else selection.audioDelayMs += by
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(stringResource(R.string.player_delay, value / 1000f), color = Color.White)
                TextButton(onClick = { change(-500L) }) { Text("−0.5") }
                TextButton(onClick = { change(500L) }) { Text("+0.5") }
            }
        }

        if (isSubtitle) {
            LocalOnlineSubtitles.current?.invoke { uri -> loadSubtitle(uri) }
        }
    }
}

/** Drawn inside the player, not as a dialog, so it never brings the system bars back. */
@Composable
internal fun SidePanel(title: String, onClose: () -> Unit, content: @Composable () -> Unit) {
    // The panel is always dark, so content from other screens gets dark-theme colours.
    MaterialTheme(colorScheme = darkColorScheme(primary = MaterialTheme.colorScheme.primary)) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.4f))
            .clickable(onClick = onClose),
        contentAlignment = Alignment.CenterEnd,
    ) {
        Surface(
            color = Color.Black.copy(alpha = 0.92f),
            contentColor = Color.White,
            modifier = Modifier
                .fillMaxHeight()
                .widthIn(max = 320.dp)
                .fillMaxWidth(0.8f)
                .clickable(enabled = false) {},
        ) {
            Column(
                modifier = Modifier
                    .displayCutoutPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                content()
            }
        }
    }
    }
}

@Composable
private fun PanelItem(label: String, selected: Boolean = false, onClick: () -> Unit) {
    Text(
        text = label,
        color = if (selected) MaterialTheme.colorScheme.primary else Color.White,
        style = MaterialTheme.typography.bodyMedium,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
    )
}
