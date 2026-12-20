package com.yenaly.han1meviewer.ui.component.player

import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteObjectsEntryPoint
import com.yenaly.han1meviewer.util.applicationContext
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import androidx.annotation.OptIn
import androidx.core.net.toUri
import androidx.media3.common.C
import androidx.media3.common.PlaybackException
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.upstream.DefaultBandwidthMeter
import com.yenaly.han1meviewer.ui.activity.MainActivity
import com.yenaly.han1meviewer.ui.navigation.main.VideoRoute
import com.yenaly.han1meviewer.ui.player.kernel.PlayerTuning
import java.util.concurrent.ConcurrentHashMap
import com.yenaly.han1meviewer.util.ignoreErrors

@OptIn(UnstableApi::class)
fun createSitePlayer(context: Context): ExoPlayer {
    val renderers = DefaultRenderersFactory(context)

        .setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_PREFER)
        .setEnableDecoderFallback(true)
    return ExoPlayer.Builder(context, renderers)
        .setLoadControl(PlayerTuning.createLoadControl(context))
        .setBandwidthMeter(PlayerTuning.bandwidthMeter(context))
        .build()
        .also { PlayerTuning.attachPlaybackPriority(it) }
}

/** OnAir's HLS master is tuned for Tor: begin at a conservative bitrate and let ABR climb. */
@OptIn(UnstableApi::class)
fun createOnAirPlayer(context: Context): ExoPlayer {
    val renderers = DefaultRenderersFactory(context)
        .setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_PREFER)
        .setEnableDecoderFallback(true)
    val bandwidthMeter = DefaultBandwidthMeter.Builder(context)
        .setInitialBitrateEstimate(180_000L)
        .build()
    return ExoPlayer.Builder(context, renderers)
        .setLoadControl(PlayerTuning.createLoadControl(context))
        .setBandwidthMeter(bandwidthMeter)
        .build()
        .also { PlayerTuning.attachPlaybackPriority(it) }
}

fun PlaybackException.isDecoderProblem(): Boolean = when (errorCode) {
    PlaybackException.ERROR_CODE_DECODER_INIT_FAILED,
    PlaybackException.ERROR_CODE_DECODING_FAILED,
    PlaybackException.ERROR_CODE_DECODING_FORMAT_EXCEEDS_CAPABILITIES,
    PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED,
    // mkv often carries AC3/DTS/FLAC audio that the platform AudioTrack cannot take.
    PlaybackException.ERROR_CODE_DECODER_QUERY_FAILED,
    PlaybackException.ERROR_CODE_AUDIO_TRACK_INIT_FAILED,
    PlaybackException.ERROR_CODE_AUDIO_TRACK_WRITE_FAILED -> true
    else -> false
}

/**
 * Container-level failures (mkv/avi/ts variants ExoPlayer's extractors reject or choke on).
 * mpv demuxes these, so they are worth the same fallback as a decoder failure.
 */
fun PlaybackException.isContainerProblem(): Boolean = when (errorCode) {
    PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED,
    PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED,
    PlaybackException.ERROR_CODE_PARSING_MANIFEST_UNSUPPORTED -> true
    else -> false
}

/** True when ExoPlayer is allowed to hand the stream to the mpv kernel instead of failing. */
fun PlaybackException.needsMpvFallback(): Boolean = isDecoderProblem() || isContainerProblem()

/**
 * ExoPlayer does not raise an error when a file's only video track (HEVC/AV1/10-bit on a device
 * without a decoder) or only audio track (DTS/TrueHD/E-AC3 in mkv) is unsupported: it silently
 * plays audio-only (black screen) or video-only (no sound). Detect that so we can switch to mpv.
 */
fun Tracks.hasUnplayableTrack(): Boolean {
    var video = false
    var videoOk = false
    var audio = false
    var audioOk = false
    for (group in groups) {
        when (group.type) {
            C.TRACK_TYPE_VIDEO -> {
                video = true
                if (group.isSupported(false)) videoOk = true
            }
            C.TRACK_TYPE_AUDIO -> {
                audio = true
                if (group.isSupported(false)) audioOk = true
            }
        }
    }
    return (video && !videoOk) || (audio && !audioOk)
}

@Singleton
class StreamFallback @Inject constructor() {
    private val mpvUrls = ConcurrentHashMap.newKeySet<String>()
    private val referers = ConcurrentHashMap<String, String>()

    fun shouldUseMpv(url: String?): Boolean = url != null && url in mpvUrls

    fun markMpv(url: String) {
        mpvUrls += url
    }

    fun refererFor(url: String?): String? = url?.let { referers[it] }

    fun playInMpv(context: Context, url: String, referer: String? = null): Boolean {
        val activity = context.findHostActivity() as? MainActivity ?: return false
        mpvUrls += url
        if (!referer.isNullOrBlank()) referers[url] = referer
        activity.navigator.navigateSafely(
            VideoRoute(videoCode = "-1", localUri = url, autoPlay = true)
        )
        return true
    }

    companion object {
        fun instance(): StreamFallback = SiteObjectsEntryPoint.get(applicationContext).streamFallback()
    }
}

fun openInExternalPlayer(context: Context, url: String) {
    val view = Intent(Intent.ACTION_VIEW).setDataAndType(url.toUri(), "video/*")
    val chooser = Intent.createChooser(view, null)
    if (context.findHostActivity() == null) chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    ignoreErrors { context.startActivity(chooser) }
}

private tailrec fun Context.findHostActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findHostActivity()
    else -> null
}
