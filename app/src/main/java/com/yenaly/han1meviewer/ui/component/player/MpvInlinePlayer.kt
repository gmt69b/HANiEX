@file:Suppress("DEPRECATION")

package com.yenaly.han1meviewer.ui.component.player

import android.graphics.SurfaceTexture
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.Surface
import android.view.TextureView
import android.view.ViewGroup
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.yenaly.han1meviewer.Preferences
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.USER_AGENT
import com.yenaly.han1meviewer.util.AnimeShaders.getCert
import `is`.xyz.mpv.MPVLib
import kotlinx.coroutines.delay
import com.yenaly.han1meviewer.util.ignoreErrors

private const val TAG = "MpvInlinePlayer"

@Composable
fun MpvInlinePlayer(
    url: String,
    modifier: Modifier = Modifier,
    referer: String? = null,
    startPositionMs: Long = 0L,
    isFullscreen: Boolean = false,
    onToggleFullscreen: () -> Unit = {},
    onPositionUpdate: (positionMs: Long, durationMs: Long) -> Unit = { _, _ -> },
    site: SiteType = Preferences.siteType,
    title: String = "",
    onBack: () -> Unit = {},
    speed: Float = 1f,
    onSpeedSelect: (Float) -> Unit = {},
) {
    val context = LocalContext.current
    val main = remember { Handler(Looper.getMainLooper()) }

    var positionSec by remember(url) { mutableFloatStateOf(0f) }
    var durationSec by remember(url) { mutableFloatStateOf(0f) }
    var paused by remember(url) { mutableStateOf(false) }
    var buffering by remember(url) { mutableStateOf(true) }
    var startSeen by remember(url) { mutableStateOf(false) }
    var started by remember(url) { mutableStateOf(false) }
    var failed by remember(url) { mutableStateOf(false) }
    val config = SitePlayerSettings.config(site)
    var chosenSpeed by remember(url, speed) { mutableFloatStateOf(speed) }
    var boostSpeed by remember(url) { mutableStateOf<Float?>(null) }
    var looping by remember(url) { mutableStateOf(false) }
    var stretched by remember(url) { mutableStateOf(config.stretchFullscreen) }

    fun seekTo(positionMs: Long) {
        MPVLib.command(arrayOf("seek", (positionMs / 1000.0).toString(), "absolute", "exact"))
    }

    val observer = remember(url) {
        object : MPVLib.EventObserver {
            override fun eventProperty(property: String) = Unit

            override fun eventProperty(property: String, value: Long) = Unit

            override fun eventProperty(property: String, value: Boolean) {
                main.post {
                    when (property) {
                        "pause" -> paused = value
                        "paused-for-cache" -> buffering = value
                    }
                }
            }

            override fun eventProperty(property: String, value: String) = Unit

            override fun eventProperty(property: String, value: `is`.xyz.mpv.MPVNode) = Unit

            override fun eventProperty(property: String, value: Double) {
                main.post {
                    when (property) {
                        "time-pos" -> positionSec = value.toFloat()
                        "duration" -> durationSec = value.toFloat()
                    }
                }
            }

            override fun event(eventId: Int) {
                main.post {
                    when (eventId) {
                        MPVLib.mpvEventId.MPV_EVENT_PLAYBACK_RESTART -> {
                            buffering = false
                            started = true
                        }

                        MPVLib.mpvEventId.MPV_EVENT_START_FILE -> {
                            buffering = true
                            startSeen = true
                        }

                        MPVLib.mpvEventId.MPV_EVENT_END_FILE -> if (startSeen && !started) {
                            failed = true
                            buffering = false
                        }
                    }
                }
            }
        }
    }

    DisposableEffect(url) {
        onDispose {
            runCatching {
                MPVLib.setPropertyBoolean("pause", true)
                MPVLib.command(arrayOf("loadfile", "", "replace"))
                MPVLib.setPropertyString("vo", "null")
                MPVLib.setOptionString("force-window", "no")
                MPVLib.detachSurface()
                MPVLib.removeObserver(observer)
                // mpv is shared: leave nothing of this video's choices behind.
                MPVLib.setOptionString("keep-open", "no")
                MPVLib.setOptionString("loop-file", "no")
                MPVLib.setOptionString("panscan", "0")
                MPVLib.setOptionString("speed", "1")
            }.onFailure { Log.w(TAG, "release failed", it) }
        }
    }

    LaunchedEffect(url) {
        while (true) {
            delay(1000)
            if (durationSec > 0f) {
                onPositionUpdate((positionSec * 1000).toLong(), (durationSec * 1000).toLong())
            }
        }
    }

    LaunchedEffect(started, chosenSpeed, boostSpeed) {
        if (started) MPVLib.setPropertyDouble("speed", (boostSpeed ?: chosenSpeed).toDouble())
    }

    LaunchedEffect(started, stretched, isFullscreen) {
        if (started) MPVLib.setPropertyString("panscan", if (isFullscreen && stretched) "1.0" else "0.0")
    }

    Box(
        modifier = modifier.background(Color.Black),
        contentAlignment = Alignment.Center,
    ) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                var started = false
                var surface: Surface? = null
                TextureView(ctx).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT,
                    )
                    surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                        override fun onSurfaceTextureAvailable(
                            st: SurfaceTexture,
                            width: Int,
                            height: Int,
                        ) {
                            val s = Surface(st)
                            surface = s
                            if (!started) {
                                started = true
                                initMpv(ctx, referer)
                                MPVLib.addObserver(observer)
                                if (startPositionMs > 0) {
                                    MPVLib.setOptionString("start", (startPositionMs / 1000.0).toString())
                                }
                                MPVLib.setOptionString("force-window", "yes")
                                // Stay on the last frame, so it can be seeked back or replayed.
                                MPVLib.setOptionString("keep-open", "yes")
                                MPVLib.setOptionString("loop-file", "no")
                                MPVLib.attachSurface(s)
                                MPVLib.setPropertyString("android-surface-size", "${width}x$height")
                                MPVLib.command(arrayOf("loadfile", url))
                            } else {
                                MPVLib.attachSurface(s)
                                // Video output was turned off when the old surface was destroyed.
                                MPVLib.setOptionString("force-window", "yes")
                                MPVLib.setPropertyString(
                                    "vo",
                                    if (Preferences.enableGPUNextRenderer) "gpu-next" else "gpu",
                                )
                                MPVLib.setPropertyString("android-surface-size", "${width}x$height")
                            }
                        }

                        override fun onSurfaceTextureSizeChanged(
                            st: SurfaceTexture,
                            width: Int,
                            height: Int,
                        ) {
                            MPVLib.setPropertyString("android-surface-size", "${width}x$height")
                        }

                        override fun onSurfaceTextureDestroyed(st: SurfaceTexture): Boolean {
                            // Stop rendering before the surface goes away.
                            ignoreErrors {
                                MPVLib.setPropertyString("vo", "null")
                                MPVLib.setOptionString("force-window", "no")
                                MPVLib.detachSurface()
                            }
                            surface?.release()
                            surface = null
                            return true
                        }

                        override fun onSurfaceTextureUpdated(st: SurfaceTexture) = Unit
                    }
                }
            },
        )

        // The same controls as every other player.
        SitePlayerOverlay(
            config = config,
            title = title,
            isPlaying = started && !paused,
            isBuffering = buffering,
            positionMs = (positionSec * 1000).toLong(),
            durationMs = (durationSec * 1000).toLong(),
            qualityLabel = "",
            speed = chosenSpeed,
            isFullscreen = isFullscreen,
            onPlayPause = {
                val ended = durationSec > 0f && positionSec >= durationSec - 0.5f
                if (ended) seekTo(0L)
                MPVLib.setPropertyBoolean("pause", !ended && !paused)
            },
            onSeekTo = { seekTo(it) },
            onSeekBy = {
                MPVLib.command(arrayOf("seek", (it / 1000.0).toString(), "relative", "exact"))
            },
            onToggleFullscreen = onToggleFullscreen,
            onBack = onBack,
            modifier = Modifier.fillMaxSize(),
            onSpeedSelect = {
                chosenSpeed = it
                onSpeedSelect(it)
            },
            onTemporarySpeed = { boostSpeed = it },
            stretched = stretched,
            onToggleStretch = { stretched = !stretched },
            isLooping = looping,
            onToggleLooping = {
                looping = !looping
                MPVLib.setPropertyString("loop-file", if (looping) "inf" else "no")
            },
        )

        if (failed) {
            Text(
                text = androidx.compose.ui.res.stringResource(com.yenaly.han1meviewer.R.string.mpv_fallback_unsupported),
                color = Color.White,
                modifier = Modifier
                    .padding(24.dp)
                    .background(Color.Black.copy(alpha = 0.6f), androidx.compose.foundation.shape.RoundedCornerShape(8.dp))
                    .padding(12.dp),
            )
        }
    }
}

private fun initMpv(context: android.content.Context, referer: String?) {
    val opts = linkedMapOf(
        "vo" to if (Preferences.enableGPUNextRenderer) "gpu-next" else "gpu",
        "profile" to when (Preferences.mpvProfile) {
            "gpu-hq" -> "gpu-hq"
            "fast" -> "fast"
            else -> "default"
        },
        "hwdec" to when (Preferences.mpvHwdec) {
            "Auto" -> "auto"
            "HW" -> "mediacodec-copy"
            "HW+" -> "mediacodec"
            "Vulkan" -> "vulkan-copy"
            "vulkan+" -> "vulkan"
            "SW" -> "no"
            else -> "auto"
        },
        "msg-level" to "all=warn",
        "cache" to "yes",
        "cache-secs" to Preferences.mpvCacheSecs.toString(),
        "vd-lavc-threads" to Runtime.getRuntime().availableProcessors().toString(),
        "framedrop" to if (Preferences.mpvFramedrop) "vo" else "no",
        "cache-pause" to "no",
        "network-timeout" to Preferences.mpvNetworkTimeout.toString(),
        "tls-ca-file" to getCert(context),
        "tls-verify" to if (Preferences.mpvTlsVerify) "no" else "yes",
        "user-agent" to USER_AGENT,
    )
    opts.forEach { (k, v) -> MPVLib.setOptionString(k, v) }
    if (!referer.isNullOrBlank()) MPVLib.setOptionString("referrer", referer)

    mapOf(
        "time-pos" to MPVLib.mpvFormat.MPV_FORMAT_DOUBLE,
        "duration" to MPVLib.mpvFormat.MPV_FORMAT_DOUBLE,
        "pause" to MPVLib.mpvFormat.MPV_FORMAT_FLAG,
        "paused-for-cache" to MPVLib.mpvFormat.MPV_FORMAT_FLAG,
    ).forEach { (name, type) -> MPVLib.observeProperty(name, type) }
}
