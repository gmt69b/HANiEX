package com.yenaly.han1meviewer.extensions

import android.annotation.SuppressLint
import android.app.Activity
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Rect
import android.net.Uri
import android.view.View
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.graphics.createBitmap
import coil3.compose.AsyncImagePainter
import coil3.compose.SubcomposeAsyncImage
import coil3.compose.SubcomposeAsyncImageContent
import coil3.network.NetworkHeaders
import coil3.network.httpHeaders
import coil3.request.ImageRequest
import coil3.request.transformations
import coil3.size.Size
import coil3.transform.Transformation
import com.yenaly.han1meviewer.R
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.JsonObject

@Composable
fun Reader(model: ExtensionViewModel, screen: Screen.Reader) {
    val data = screen.data.value
    if (data == null) {
        StateMessage(screen.data.loading, screen.data.error, false, { model.loadReader(screen) })
        return
    }
    val chapters = screen.detail.objects("chapters")
    val state = rememberLazyListState()

    @Composable
    fun Navigation() {
        if (chapters.size < 2) return
        fun go(index: Int) {
            screen.index = index
            model.loadReader(screen)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            TextButton(onClick = { go(screen.index - 1) }, enabled = screen.index > 0) {
                Text(stringResource(R.string.ext_previous))
            }
            TextButton(onClick = { go(screen.index + 1) }, enabled = screen.index < chapters.lastIndex) {
                Text(stringResource(R.string.ext_next))
            }
        }
    }

    LazyColumn(
        state = state,
        contentPadding = PaddingValues(bottom = 24.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item {
            Text(data.title, Modifier.padding(16.dp), style = MaterialTheme.typography.titleMedium)
            Navigation()
        }
        if (screen.text) {
            items(data.paragraphs) { paragraph ->
                SelectionContainer {
                    Text(paragraph, Modifier.padding(horizontal = 16.dp, vertical = 8.dp), fontSize = 17.sp, lineHeight = 28.sp)
                }
            }
        } else {
            itemsIndexed(data.pages) { index, page -> PageImage(model, screen, index, page) }
        }
        item {
            StateMessage(false, null, data.pages.isEmpty() && data.paragraphs.isEmpty(), {})
            Navigation()
        }
    }
}

private class Unscramble(private val segments: Int) : Transformation() {
    override val cacheKey = "unscramble-strips-$segments"

    override suspend fun transform(input: Bitmap, size: Size): Bitmap {
        if (segments !in 2..minOf(4096, input.height)) return input
        val output = createBitmap(input.width, input.height)
        val canvas = Canvas(output)
        ImageCodec.strips(input.height, segments).forEach {
            canvas.drawBitmap(
                input,
                Rect(0, it.sourceY, input.width, it.sourceY + it.height),
                Rect(0, it.targetY, input.width, it.targetY + it.height),
                null,
            )
        }
        return output
    }
}

/** Resolves lazy pages, then tries the primary address followed by its fallbacks. */
@Composable
private fun PageImage(model: ExtensionViewModel, screen: Screen.Reader, index: Int, page: JsonObject) {
    var attempt by remember(page) { mutableIntStateOf(0) }
    var resolved by remember(page) { mutableStateOf(page.takeIf { it.str("url").isNotBlank() }) }
    var failed by remember(page, attempt) { mutableStateOf<Throwable?>(null) }
    val token = page.str("token")
    LaunchedEffect(page, attempt) {
        if (page.str("url").isBlank()) {
            resolved = try {
                model.resolvePage(screen, index, token, attempt)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                failed = e
                null
            }
        }
    }
    val current = resolved
    Box(Modifier.fillMaxWidth().heightIn(min = 240.dp), contentAlignment = Alignment.Center) {
        val retry = @Composable {
            Button(onClick = { attempt++ }) { Text(stringResource(R.string.ext_retry)) }
        }
        if (current == null) {
            if (failed == null) CircularProgressIndicator() else retry()
            return@Box
        }
        val urls = listOf(current.str("url")) + current.strings("fallbacks")
        val url = urls[attempt % urls.size]
        if (!url.startsWith("data:image/") && !UrlPolicy.isPublicHttps(url)) {
            retry()
            return@Box
        }
        val context = LocalContext.current
        val transform = current.obj("transform")
        val request = remember(url, attempt) {
            val headers = NetworkHeaders.Builder()
            (page.stringMap("headers") + current.stringMap("headers")).forEach { (k, v) -> headers.set(k, v) }
            ImageRequest.Builder(context).data(url).httpHeaders(headers.build()).apply {
                if (transform.str("type") == "unscramble-strips") {
                    size(Size.ORIGINAL)
                    transformations(Unscramble(transform.str("segments").toIntOrNull() ?: 0))
                }
            }.build()
        }
        SubcomposeAsyncImage(
            model = request,
            contentDescription = stringResource(R.string.ext_page, index + 1),
            imageLoader = model.imageLoader,
            contentScale = ContentScale.FillWidth,
            modifier = Modifier.fillMaxWidth(),
        ) {
            val painterState by painter.state.collectAsState()
            when (painterState) {
                is AsyncImagePainter.State.Success -> SubcomposeAsyncImageContent()
                is AsyncImagePainter.State.Error -> Column(
                    Modifier.padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally,
                ) { retry() }

                else -> Box(Modifier.fillMaxWidth().padding(48.dp), Alignment.Center) { CircularProgressIndicator() }
            }
        }
    }
}

/** Restricted WebView for `webVideo`: no bridge, no file access, navigation limited to declared hosts. */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun WebPlayer(screen: Screen.Web) {
    val host = remember(screen) { Uri.parse(screen.url).host.orEmpty() }
    val main = listOf(host) + screen.domains
    val frames = main + screen.frameDomains + "challenges.cloudflare.com"
    val activity = LocalContext.current as Activity
    var fullscreen by remember { mutableStateOf<Pair<View, WebChromeClient.CustomViewCallback>?>(null) }
    fun exitFullscreen() {
        fullscreen?.let { (view, callback) ->
            (view.parent as? ViewGroup)?.removeView(view)
            callback.onCustomViewHidden()
        }
        fullscreen = null
    }
    BackHandler(enabled = fullscreen != null) { exitFullscreen() }
    AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { context ->
            WebView(context).apply {
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.allowFileAccess = false
                settings.allowContentAccess = false
                setDownloadListener { _, _, _, _, _ -> }
                webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                        val url = request.url.toString()
                        val allowed = UrlPolicy.isPublicHttps(url) &&
                            UrlPolicy.hostIn(request.url.host.orEmpty(), if (request.isForMainFrame) main else frames)
                        return !allowed
                    }
                }
                webChromeClient = object : WebChromeClient() {
                    override fun onShowCustomView(view: View, callback: CustomViewCallback) {
                        (activity.window.decorView as ViewGroup).addView(view, FrameLayout.LayoutParams(-1, -1))
                        fullscreen = view to callback
                    }

                    override fun onHideCustomView() = exitFullscreen()
                }
                loadUrl(screen.url)
            }
        },
        onRelease = {
            exitFullscreen()
            it.destroy()
        },
    )
}
