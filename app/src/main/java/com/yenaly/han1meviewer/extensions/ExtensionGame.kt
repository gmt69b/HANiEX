package com.yenaly.han1meviewer.extensions

import android.content.ContextWrapper
import android.content.Context
import android.annotation.SuppressLint
import android.app.Activity
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.yenaly.han1meviewer.R
import kotlinx.serialization.json.JsonPrimitive

/** Full-screen player for HTML games, and for SWF games through the source's Ruffle script. */
@SuppressLint("SetJavaScriptEnabled", "SourceLockedOrientationActivity")
@Composable
internal fun GamePlayer(screen: Screen.Game, onExit: () -> Unit) {
    val activity = LocalContext.current.hostActivity() ?: return
    var customView by remember { mutableStateOf<Pair<View, WebChromeClient.CustomViewCallback>?>(null) }

    fun exitCustomView() {
        customView?.let { (view, callback) ->
            (view.parent as? ViewGroup)?.removeView(view)
            callback.onCustomViewHidden()
        }
        customView = null
    }

    fun load(web: WebView) {
        val player = screen.flashPlayer
        if (player == null) {
            web.loadUrl(screen.url)
            return
        }
        val page = """
            <!doctype html><meta name="viewport" content="width=device-width,initial-scale=1">
            <body style="margin:0;background:#000;overflow:hidden"><script src=${JsonPrimitive(player)}></script>
            <script>const p=window.RufflePlayer.newest().createPlayer();p.style.width='100vw';p.style.height='100vh';
            document.body.appendChild(p);p.load(${JsonPrimitive(screen.url)});</script></body>
        """.trimIndent()
        web.loadDataWithBaseURL(screen.url, page, "text/html", "UTF-8", null)
    }

    val web = remember(screen) {
        val hosts = screen.domains + android.net.Uri.parse(screen.url).host.orEmpty()
        WebView(activity).apply {
            // Without an explicit size, games that fill 100% height can render blank.
            layoutParams = ViewGroup.LayoutParams(-1, -1)
            setBackgroundColor(android.graphics.Color.BLACK)
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.allowFileAccess = false
            settings.allowContentAccess = false
            settings.useWideViewPort = true
            settings.loadWithOverviewMode = true
            settings.mediaPlaybackRequiresUserGesture = false
            setDownloadListener { _, _, _, _, _ -> }
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                    val url = request.url.toString()
                    if (!request.isForMainFrame && url.startsWith("about:")) return false
                    return !(UrlPolicy.isPublicHttps(url) && UrlPolicy.hostIn(request.url.host.orEmpty(), hosts))
                }
            }
            webChromeClient = object : WebChromeClient() {
                override fun onShowCustomView(view: View, callback: CustomViewCallback) {
                    (activity.window.decorView as ViewGroup).addView(view, FrameLayout.LayoutParams(-1, -1))
                    customView = view to callback
                }

                override fun onHideCustomView() = exitCustomView()
            }
            load(this)
        }
    }

    DisposableEffect(web) {
        val window = activity.window
        val bars = WindowCompat.getInsetsController(window, window.decorView)
        bars.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        bars.hide(WindowInsetsCompat.Type.systemBars())
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose {
            exitCustomView()
            bars.show(WindowInsetsCompat.Type.systemBars())
            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            web.destroy()
        }
    }
    // Stops sound and animation while the app is in the background.
    LifecycleResumeEffect(web) {
        web.onResume()
        onPauseOrDispose { web.onPause() }
    }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        AndroidView(factory = { web }, modifier = Modifier.fillMaxSize().safeDrawingPadding())
        Row(Modifier.safeDrawingPadding().padding(4.dp)) {
            val button = Modifier.padding(2.dp).background(Color.Black.copy(alpha = 0.45f), CircleShape)
            IconButton(onClick = onExit, modifier = button) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.ext_back), tint = Color.White)
            }
            IconButton(
                onClick = {
                    val landscape =
                        activity.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
                    activity.requestedOrientation =
                        if (landscape) ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
                        else ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                },
                modifier = button,
            ) { Icon(Icons.Default.ScreenRotation, null, tint = Color.White) }
            IconButton(onClick = { load(web) }, modifier = button) {
                Icon(Icons.Default.Refresh, stringResource(R.string.ext_refresh), tint = Color.White)
            }
        }
    }
}

/** Compose may hand out a wrapper (the app's language context), so walk down to the Activity. */
internal tailrec fun Context.hostActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.hostActivity()
    else -> null
}
