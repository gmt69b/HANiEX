package com.yenaly.han1meviewer.extensions

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.source.MediaSource
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.ui.component.player.SitePlayerState
import com.yenaly.han1meviewer.ui.component.player.SiteVideoPlayer
import com.yenaly.han1meviewer.ui.theme.HanimeTheme

/** Plays extension streams in HANiEX's own site player. */
@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
class ExtensionMediaPlayerActivity : ComponentActivity() {
    private var player: ExoPlayer? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Held in memory: HLS manifests are too large for an Intent, and links expire anyway.
        val request = current ?: return finish()
        val options = LinkedHashMap<String, Int>()
        request.streams.forEachIndexed { index, stream ->
            val label = stream.str("label").ifBlank { stream.str("quality") }.ifBlank { "#${index + 1}" }
            if (label !in options) options[label] = index
        }
        val labels = options.keys.toList()

        fun source(index: Int): MediaSource {
            val stream = request.streams[index]
            // Saved files are read directly; only online streams need the extension's HTTP client.
            val data = if (stream.str("url").startsWith("file:")) {
                DefaultDataSource.Factory(this)
            } else {
                val http = OkHttpDataSource.Factory(request.net.mediaClient(stream))
                    .setDefaultRequestProperties(request.net.mediaHeaders(stream))
                DefaultDataSource.Factory(this, http)
            }
            val item = MediaItem.Builder().setUri(stream.str("url")).apply {
                if (stream.str("format") == "hls") setMimeType(MimeTypes.APPLICATION_M3U8)
            }.build()
            return DefaultMediaSourceFactory(data).createMediaSource(item)
        }

        val exo = ExoPlayer.Builder(this).build()
        player = exo
        var state by mutableStateOf(
            SitePlayerState(
                url = request.streams[0].str("url"),
                quality = labels.first(),
                qualityOptions = options.mapValues { request.streams[it.value].str("url") },
                isPlaying = true,
                isReady = true,
            ),
        )
        var fullscreen by mutableStateOf(false)
        var index = 0
        val failed = HashSet<Int>()

        fun switch(next: Int, keepPosition: Boolean) {
            val position = exo.currentPosition
            index = next
            exo.setMediaSource(source(next), if (keepPosition) position else 0L)
            exo.prepare()
            exo.playWhenReady = true
            val label = labels.firstOrNull { options[it] == next } ?: state.quality
            state = state.copy(url = request.streams[next].str("url"), quality = label)
        }

        exo.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                state = state.copy(isPlaying = isPlaying)
            }

            override fun onPlayerError(error: PlaybackException) {
                // Try the remaining sources in order; the player shows its error after the last one.
                failed += index
                request.streams.indices.firstOrNull { it !in failed }?.let { switch(it, keepPosition = true) }
            }
        })
        switch(0, keepPosition = false)

        setContent {
            HanimeTheme {
                SiteVideoPlayer(
                    siteType = SiteType.HANIME,
                    playerTag = "extension:${request.key}",
                    state = state,
                    exoPlayer = exo,
                    coverUrl = "",
                    isFullscreen = fullscreen,
                    onPlayPause = { if (exo.isPlaying) exo.pause() else exo.play() },
                    onSeek = { exo.seekTo(it) },
                    onSkip = { exo.seekTo((exo.currentPosition + it).coerceAtLeast(0L)) },
                    onToggleFullscreen = { fullscreen = !fullscreen },
                    onPositionUpdate = { position, duration ->
                        state = state.copy(position = position, duration = duration.coerceAtLeast(0L))
                    },
                    modifier = Modifier.fillMaxSize(),
                    title = request.title,
                    onBack = { finish() },
                    onSpeedSelect = {
                        exo.setPlaybackSpeed(it)
                        state = state.copy(speed = it)
                    },
                    onQualitySelect = { label ->
                        options[label]?.let {
                            failed.clear()
                            switch(it, keepPosition = true)
                        }
                    },
                )
            }
        }
    }

    override fun onStop() {
        super.onStop()
        player?.pause()
    }

    override fun onDestroy() {
        player?.release()
        player = null
        super.onDestroy()
    }

    companion object {
        private var current: PlayRequest? = null

        fun start(context: Context, request: PlayRequest) {
            current = request
            context.startActivity(Intent(context, ExtensionMediaPlayerActivity::class.java))
        }
    }
}
