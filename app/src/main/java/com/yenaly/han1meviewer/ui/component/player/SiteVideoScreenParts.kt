package com.yenaly.han1meviewer.ui.component.player

import android.app.Activity
import android.content.Context
import android.content.pm.ActivityInfo
import android.net.Uri
import android.os.Build
import android.util.Log
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.MediaSource
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SitesHub.MissAV.ui.video.SubtitleCue
import com.yenaly.han1meviewer.SitesHub.MissAV.ui.video.SubtitleParser
import com.yenaly.han1meviewer.util.PlayerOrientation
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/*
 * The parts every site video screen needs: subtitle files, fullscreen, the player's
 * lifecycle and saving how far a video was watched.
 */

/** A subtitle file the user loaded for the current screen. */
class SiteSubtitles internal constructor(
    private val context: Context,
    private val scope: CoroutineScope,
) {
    private var cues by mutableStateOf<List<SubtitleCue>>(emptyList())
    var visible by mutableStateOf(true)
    internal var pick: () -> Unit = {}

    val count: Int get() = cues.size

    fun textAt(positionMs: Long): String =
        if (!visible || cues.isEmpty()) ""
        else cues.findLast { positionMs >= it.startTime }
            ?.takeIf { positionMs <= it.endTime }?.text.orEmpty()

    fun pickFile() = pick()

    internal fun load(uri: Uri) {
        scope.launch {
            try {
                val loaded = withContext(Dispatchers.IO) { SubtitleParser.parseSRT(uri, context) }
                cues = loaded
                if (loaded.isNotEmpty()) {
                    visible = true
                    toast(context.getString(R.string.site_subtitle_loaded, loaded.size), Toast.LENGTH_SHORT)
                } else {
                    toast(context.getString(R.string.site_subtitle_none), Toast.LENGTH_LONG)
                }
            } catch (e: Exception) {
                cues = emptyList()
                toast(
                    context.getString(R.string.site_subtitle_load_failed, e.message.orEmpty()),
                    Toast.LENGTH_LONG,
                )
            }
        }
    }

    fun remove() {
        cues = emptyList()
        toast(context.getString(R.string.site_subtitle_removed), Toast.LENGTH_SHORT)
    }

    private fun toast(text: String, length: Int) = Toast.makeText(context, text, length).show()
}

@Composable
fun rememberSiteSubtitles(): SiteSubtitles {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val subtitles = remember { SiteSubtitles(context, scope) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) subtitles.load(uri)
    }
    subtitles.pick = { picker.launch("*/*") }
    return subtitles
}

private fun showSystemBars(activity: Activity?) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        activity?.window?.insetsController?.show(
            android.view.WindowInsets.Type.statusBars() or
                    android.view.WindowInsets.Type.navigationBars()
        )
    } else {
        @Suppress("DEPRECATION")
        activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN)
    }
}

/** Turns the screen for fullscreen and hides the system bars. */
fun enterSiteFullscreen(activity: Activity?) {
    PlayerOrientation.instance().enterFullscreen(activity)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        activity?.window?.insetsController?.hide(
            android.view.WindowInsets.Type.statusBars() or
                    android.view.WindowInsets.Type.navigationBars()
        )
    } else {
        @Suppress("DEPRECATION")
        activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN)
    }
}

fun exitSiteFullscreen(activity: Activity?) {
    activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
    showSystemBars(activity)
}

/** Pauses when the app leaves the screen, and undoes fullscreen when the screen is closed. */
@Composable
fun SitePlayerLifecycleEffect(
    activity: Activity?,
    isPlaying: () -> Boolean,
    isFullscreen: () -> Boolean,
    onPause: () -> Unit,
    onLeaveFullscreen: () -> Unit,
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP && !PipSupport.instance().inPip && isPlaying()) {
                onPause()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            if (isFullscreen()) {
                exitSiteFullscreen(activity)
                onLeaveFullscreen()
            }
        }
    }
}

@Composable
fun SitePlayerReleaseEffect(
    exoPlayer: MutableState<ExoPlayer?>,
    currentMediaUrl: MutableState<String?>,
    logTag: String? = null,
) {
    DisposableEffect(Unit) {
        onDispose {
            if (logTag != null) Log.d(logTag, "Screen disposing: releasing player")
            exoPlayer.value?.release()
            exoPlayer.value = null
            currentMediaUrl.value = null
        }
    }
}

/** Creates the player for [url], or moves it to a new one while keeping the position. */
@Composable
fun SitePlayerSourceEffect(
    url: String,
    isReady: Boolean,
    speed: Float,
    exoPlayer: MutableState<ExoPlayer?>,
    currentMediaUrl: MutableState<String?>,
    source: (String) -> MediaSource,
) {
    val context = LocalContext.current
    LaunchedEffect(url) {
        if (!isReady || url.isBlank()) return@LaunchedEffect
        val existing = exoPlayer.value
        if (existing != null && currentMediaUrl.value == url) return@LaunchedEffect

        if (existing == null) {
            val player = createSitePlayer(context)
            player.setMediaSource(source(url))
            player.prepare()
            player.setPlaybackSpeed(speed)
            exoPlayer.value = player
            currentMediaUrl.value = url
        } else {
            val wasPlaying = existing.playWhenReady
            val pos = existing.currentPosition
            existing.setMediaSource(source(url))
            existing.prepare()
            existing.seekTo(pos)
            existing.playWhenReady = wasPlaying
            currentMediaUrl.value = url
        }
    }
}

/** While playing, saves the watch position every [intervalMs], skipping jumps from seeking. */
@Composable
fun SiteProgressSaveEffect(
    isPlaying: Boolean,
    contentKey: Any?,
    position: () -> Long,
    duration: () -> Long,
    intervalMs: Long,
    maxStepMs: Long,
    save: suspend (position: Long, total: Long) -> Unit,
) {
    LaunchedEffect(isPlaying, contentKey) {
        if (!isPlaying) return@LaunchedEffect
        var lastSavedPosition = position()
        while (isActive) {
            delay(intervalMs)
            val pos = position()
            val delta = pos - lastSavedPosition
            lastSavedPosition = pos
            val total = duration()
            if (total > 0L && pos > 0L && delta in 0L..maxStepMs) {
                withContext(Dispatchers.IO) {
                    val _ = runCatching { save(pos, total) }
                }
            }
        }
    }
}
