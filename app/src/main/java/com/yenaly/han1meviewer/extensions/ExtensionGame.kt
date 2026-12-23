package com.yenaly.han1meviewer.extensions

import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.Alignment
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.material3.Text
import androidx.compose.material3.Surface
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Button
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.border
import androidx.activity.compose.BackHandler
import android.view.KeyEvent
import android.view.KeyCharacterMap
import android.view.InputDevice
import android.os.SystemClock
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

    var fullscreen by rememberSaveable { mutableStateOf(false) }
    var keysVisible by rememberSaveable { mutableStateOf(false) }
    var loading by remember(screen) { mutableStateOf(true) }
    var failed by remember(screen) { mutableStateOf(false) }
    val keys = remember(screen) { GameKeys() }

    fun exitCustomView() {
        customView?.let { (view, callback) ->
            (view.parent as? ViewGroup)?.removeView(view)
            callback.onCustomViewHidden()
        }
        customView = null
    }

    fun load(web: WebView) {
        keys.release()
        loading = true
        failed = false
        val player = screen.flashPlayer
        if (player == null) {
            web.loadUrl(screen.url)
            return
        }
        val page = """
            <!doctype html><meta name="viewport" content="width=device-width,initial-scale=1">
            <style>html,body{margin:0;width:100%;height:100%;overflow:hidden;background:#000}
            ruffle-player{display:block;width:100%;height:100%}</style><body><script>
            const config={polyfills:false};
            const gl=document.createElement('canvas').getContext('webgl2');
            if(gl&&gl.getParameter(gl.MAX_VERTEX_UNIFORM_VECTORS)<=256)config.preferredRenderer='webgl';
            window.RufflePlayer={config};
            const s=document.createElement('script');s.src=${JsonPrimitive(player)};
            s.onload=()=>{const p=window.RufflePlayer.newest().createPlayer();
            const fit=()=>{p.style.height=window.innerHeight+'px'};fit();window.addEventListener('resize',fit);
            document.body.appendChild(p);p.load(${JsonPrimitive(screen.url)});};
            document.head.appendChild(s);</script></body>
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
            settings.setSupportMultipleWindows(true) // pop-ups are refused by the default onCreateWindow
            isFocusable = true
            isFocusableInTouchMode = true
            setDownloadListener { _, _, _, _, _ -> }
            webViewClient = object : WebViewClient() {
                override fun onPageStarted(view: WebView, url: String, favicon: android.graphics.Bitmap?) {
                    keys.release()
                    loading = true
                }

                override fun onPageFinished(view: WebView, url: String) {
                    loading = false
                }

                override fun onReceivedError(
                    view: WebView,
                    request: WebResourceRequest,
                    error: android.webkit.WebResourceError,
                ) {
                    if (request.isForMainFrame) failed = true
                }

                override fun onRenderProcessGone(
                    view: WebView,
                    detail: android.webkit.RenderProcessGoneDetail,
                ): Boolean {
                    onExit()
                    return true
                }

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
            keys.view = this
            load(this)
        }
    }

    DisposableEffect(web) {
        val window = activity.window
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose {
            keys.release()
            keys.view = null
            exitCustomView()
            WindowCompat.getInsetsController(window, window.decorView).show(WindowInsetsCompat.Type.systemBars())
            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            web.destroy()
        }
    }
    DisposableEffect(fullscreen) {
        val window = activity.window
        val bars = WindowCompat.getInsetsController(window, window.decorView)
        bars.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        if (fullscreen) bars.hide(WindowInsetsCompat.Type.systemBars())
        else bars.show(WindowInsetsCompat.Type.systemBars())
        onDispose { }
    }
    // Releases held keys and stops sound while the app is in the background.
    LifecycleResumeEffect(web) {
        web.onResume()
        onPauseOrDispose {
            keys.release()
            web.onPause()
        }
    }

    fun exitFullscreen() {
        fullscreen = false
        activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
    }
    BackHandler(enabled = fullscreen || customView != null) {
        if (customView != null) exitCustomView() else exitFullscreen()
    }

    val actions: @Composable (Color) -> Unit = { tint ->
        Row {
            IconButton(onClick = { load(web) }) {
                Icon(Icons.Default.Refresh, stringResource(R.string.ext_refresh), tint = tint)
            }
            IconButton(onClick = {
                keys.release()
                keysVisible = !keysVisible
            }) {
                Icon(
                    Icons.Default.SportsEsports, "Virtual keys",
                    tint = if (keysVisible) MaterialTheme.colorScheme.primary else tint,
                )
            }
            IconButton(onClick = {
                keys.release()
                val landscape = activity.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
                fullscreen = true
                activity.requestedOrientation =
                    if (landscape) ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
                    else ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            }) { Icon(Icons.Default.ScreenRotation, "Rotate", tint = tint) }
            IconButton(onClick = { if (fullscreen) exitFullscreen() else fullscreen = true }) {
                Icon(
                    if (fullscreen) Icons.Default.FullscreenExit else Icons.Default.Fullscreen,
                    "Fullscreen", tint = tint,
                )
            }
        }
    }

    Column(Modifier.fillMaxSize().background(Color.Black)) {
        if (!fullscreen) Surface {
            Row(
                Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onExit) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.ext_back))
                }
                Text(
                    stringResource(R.string.ext_play_game),
                    Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                )
                actions(MaterialTheme.colorScheme.onSurface)
            }
        }
        Box(Modifier.fillMaxWidth().weight(1f).navigationBarsPadding()) {
            AndroidView(factory = { web }, modifier = Modifier.fillMaxSize())
            if (loading && !failed) LinearProgressIndicator(Modifier.align(Alignment.TopCenter).fillMaxWidth())
            if (failed) Button(onClick = { load(web) }, modifier = Modifier.align(Alignment.Center)) {
                Text(stringResource(R.string.ext_refresh))
            }
            if (fullscreen) Surface(
                color = Color.Black.copy(alpha = 0.6f),
                modifier = Modifier.align(Alignment.TopEnd),
            ) { actions(Color.White) }
            if (keysVisible) GameKeyboard(keys, Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(8.dp))
        }
    }
}

private class GameKeyspec(val label: String, val code: Int, val scan: Int)

/** Sends real Android key events, so the page sees the same thing as from a hardware keyboard. */
private class GameKeys {
    var view: WebView? = null
    private val held = mutableMapOf<GameKeyspec, Long>()

    fun send(key: GameKeyspec, down: Boolean) {
        val web = view ?: return
        val now = SystemClock.uptimeMillis()
        val start = if (down) {
            if (key in held) return
            held[key] = now
            now
        } else {
            held.remove(key) ?: return
        }
        val meta = if (held.keys.any { it.code == KeyEvent.KEYCODE_CTRL_LEFT }) {
            KeyEvent.META_CTRL_ON or KeyEvent.META_CTRL_LEFT_ON
        } else 0
        web.requestFocus()
        web.dispatchKeyEvent(
            KeyEvent(
                start, now, if (down) KeyEvent.ACTION_DOWN else KeyEvent.ACTION_UP, key.code, 0, meta,
                KeyCharacterMap.VIRTUAL_KEYBOARD, key.scan, 0, InputDevice.SOURCE_KEYBOARD,
            )
        )
    }

    fun release() = held.keys.toList().forEach { send(it, false) }
}

/** Left thumb: arrows. Right thumb: the keys browser games use most. */
@Composable
private fun GameKeyboard(keys: GameKeys, modifier: Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            GameKeyButton(keys, GameKeyspec("↑", KeyEvent.KEYCODE_DPAD_UP, 103))
            Row {
                GameKeyButton(keys, GameKeyspec("←", KeyEvent.KEYCODE_DPAD_LEFT, 105))
                GameKeyButton(keys, GameKeyspec("↓", KeyEvent.KEYCODE_DPAD_DOWN, 108))
                GameKeyButton(keys, GameKeyspec("→", KeyEvent.KEYCODE_DPAD_RIGHT, 106))
            }
        }
        Column {
            Row {
                GameKeyButton(keys, GameKeyspec("Z", KeyEvent.KEYCODE_Z, 44))
                GameKeyButton(keys, GameKeyspec("Enter", KeyEvent.KEYCODE_ENTER, 28))
                GameKeyButton(keys, GameKeyspec("Space", KeyEvent.KEYCODE_SPACE, 57))
            }
            Row {
                GameKeyButton(keys, GameKeyspec("X", KeyEvent.KEYCODE_X, 45))
                GameKeyButton(keys, GameKeyspec("Esc", KeyEvent.KEYCODE_ESCAPE, 1))
                GameKeyButton(keys, GameKeyspec("Ctrl", KeyEvent.KEYCODE_CTRL_LEFT, 29))
            }
        }
    }
}

@Composable
private fun GameKeyButton(keys: GameKeys, spec: GameKeyspec) {
    val key = remember(spec.code) { spec }
    val shape = RoundedCornerShape(6.dp)
    Box(
        Modifier
            .padding(1.dp)
            .size(48.dp)
            .background(Color.Black.copy(alpha = 0.72f), shape)
            .border(1.dp, Color.White.copy(alpha = 0.7f), shape)
            .pointerInput(keys, key) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    keys.send(key, true)
                    try {
                        while (true) {
                            val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id }
                            if (change == null || !change.pressed) break
                            change.consume()
                        }
                    } finally {
                        keys.send(key, false)
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(spec.label, color = Color.White, style = MaterialTheme.typography.labelMedium, maxLines = 1)
    }
}

/** Compose may hand out a wrapper (the app's language context), so walk down to the Activity. */
internal tailrec fun Context.hostActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.hostActivity()
    else -> null
}
