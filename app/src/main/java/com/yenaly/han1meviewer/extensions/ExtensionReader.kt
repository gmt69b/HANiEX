package com.yenaly.han1meviewer.extensions

import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import kotlinx.coroutines.delay
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.material.icons.filled.Settings
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.material3.FilledTonalButton
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.input.pointer.PointerEventPass
import kotlin.math.roundToInt
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextOverflow
import kotlinx.coroutines.launch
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Reader(model: ExtensionViewModel, screen: Screen.Reader) {
    fun back() { model.back() }
    val data = screen.data.value
    if (data == null) {
        StateMessage(screen.data.loading, screen.data.error, false, { model.loadReader(screen) })
        return
    }
    val chapters = screen.detail.objects("chapters")
    var controls by rememberSaveable { mutableStateOf(true) }
    val context = LocalContext.current
    val prefs = remember(context) { ReaderPrefs(context) }
    // Stored, so the reading mode and direction survive leaving the reader.
    val paged = prefs.flag("paged", false)
    val rtl = prefs.flag("rtl", false)
    var fontSize by rememberSaveable { mutableIntStateOf(17) }
    var picking by remember { mutableStateOf(false) }
    val horizontal = paged && !screen.text
    val list = remember(data) { LazyListState() }
    val pager = remember(data) { PagerState { data.pages.size } }
    val scope = rememberCoroutineScope()
    var settings by remember { mutableStateOf(false) }
    var preview by remember { mutableStateOf(false) }
    val focus = remember { FocusRequester() }
    var scale by remember(data) { mutableFloatStateOf(1f) }
    var shift by remember(data) { mutableFloatStateOf(0f) }
    val zoomable = !screen.text && !horizontal
    val total = if (screen.text) data.paragraphs.size else data.pages.size
    val current = if (horizontal) pager.currentPage else list.firstVisibleItemIndex.coerceAtMost((total - 1).coerceAtLeast(0))

    fun seek(index: Int) {
        if (total == 0) return
        val target = index.coerceIn(0, total - 1)
        scope.launch { if (horizontal) pager.scrollToPage(target) else list.scrollToItem(target) }
    }
    fun open(index: Int) {
        screen.index = index
        model.loadReader(screen)
    }

    /** One tap or volume key step: a page when paged, most of a screen when scrolling. */
    fun step(forward: Boolean) {
        val delta = if (forward) 1 else -1
        // Read now: the tap detector keeps the step() of the composition that started it.
        val current = pager.currentPage
        val atEnd = if (horizontal) current + delta !in 0 until total
        else if (forward) !list.canScrollForward else !list.canScrollBackward
        if (atEnd) {
            if (screen.index + delta in chapters.indices) open(screen.index + delta)
        } else scope.launch {
            if (horizontal) pager.animateScrollToPage(current + delta)
            else list.animateScrollBy(delta * list.layoutInfo.viewportSize.height * 0.75f)
        }
    }

    val zoomOut = prefs.flag("zoomOut", true)
    LaunchedEffect(zoomOut, data) { if (!zoomOut && scale < 1f) scale = 1f }

    /** Zooms so that what was under [focus] - [pan] on screen ends up under [focus]. */
    fun zoomTo(target: Float, focus: Offset, width: Int, pan: Offset = Offset.Zero) {
        val next = target.coerceIn(if (prefs.flag("zoomOut", true)) 0.5f else 1f, 4f)
        val from = focus - pan
        // The list is screen height / scale tall, so a screen y is y / scale inside it.
        list.dispatchRawDelta(from.y / scale - focus.y / next)
        val max = (width * (next - 1) / 2).coerceAtLeast(0f)
        val middle = width / 2f
        shift = (focus.x - middle - (from.x - middle - shift) * next / scale).coerceIn(-max, max)
        scale = next
    }

    val view = LocalView.current
    val keepOn = prefs.flag("keepOn", true)
    DisposableEffect(keepOn) {
        view.keepScreenOn = keepOn
        onDispose { view.keepScreenOn = false }
    }
    // Also after a sheet closes, so the volume keys keep working.
    LaunchedEffect(data, settings, picking) {
        try {
            focus.requestFocus()
        } catch (_: IllegalStateException) {
            // Not attached yet.
        }
    }
    // Reading hides the bars, and a new tap layout is shown for a moment.
    LaunchedEffect(list.isScrollInProgress) { if (list.isScrollInProgress && list.firstVisibleItemIndex > 0) controls = false }
    LaunchedEffect(prefs.tap, prefs.invert) {
        preview = true
        delay(1500)
        preview = false
    }
    val doubleTap = zoomable && prefs.flag("doubleTap", true)

    Box(
        Modifier.fillMaxSize()
            .background(if (screen.text) MaterialTheme.colorScheme.surface else prefs.backgroundColor)
            .clipToBounds()
            .onPreviewKeyEvent {
                val down = it.key == Key.VolumeDown
                if (!prefs.flag("volume", false) || (!down && it.key != Key.VolumeUp)) false
                else {
                    if (it.type == KeyEventType.KeyDown) step(down)
                    true
                }
            }
            .focusRequester(focus)
            .focusable()
    ) {
        Box(
            Modifier.fillMaxSize()
                .pointerInput(zoomable, data) {
                    if (!zoomable) return@pointerInput
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                        do {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val pan = event.calculatePan()
                            if (event.changes.count { it.pressed } > 1) {
                                zoomTo(scale * event.calculateZoom(), event.calculateCentroid(), size.width, pan)
                                event.changes.forEach { it.consume() }
                            } else {
                                // The list scrolls itself; only sideways movement is added here.
                                val max = (size.width * (scale - 1) / 2).coerceAtLeast(0f)
                                shift = (shift + pan.x).coerceIn(-max, max)
                            }
                        } while (event.changes.any { it.pressed })
                    }
                }
                .pointerInput(horizontal, rtl, data, doubleTap) {
                    detectTapGestures(onDoubleTap = if (doubleTap) { at ->
                        zoomTo(if (scale > 1.01f || scale < 0.99f) 1f else 2f, at, size.width)
                    } else null) { tap ->
                        val column = (tap.x * 3 / size.width).toInt().coerceIn(0, 2)
                        val row = (tap.y * 3 / size.height).toInt().coerceIn(0, 2)
                        val action = prefs.action(column, row, horizontal && rtl)
                        when {
                            controls -> controls = false
                            action == 'M' -> controls = true
                            else -> step(action == 'N')
                        }
                    }
                },
        ) {
        if (horizontal) {
            HorizontalPager(pager, Modifier.fillMaxSize(), reverseLayout = rtl) { index ->
                Box(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), Alignment.Center) {
                    PageImage(model, screen, index, data.pages[index])
                }
            }
        } else BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            val zoom = if (zoomable) scale else 1f
            LazyColumn(
                state = list,
                contentPadding = PaddingValues(
                    horizontal = if (screen.text) 0.dp else maxWidth * (prefs.padding / 100f),
                ),
                // Scaled as a whole, like Mihon: pages are not laid out again while pinching.
                // The height is divided by the zoom so the scaled list always fills the screen.
                modifier = Modifier.requiredWidth(maxWidth).requiredHeight(maxHeight / zoom)
                    .graphicsLayer {
                        scaleX = zoom
                        scaleY = zoom
                        translationX = if (zoomable) shift else 0f
                    },
            ) {
            if (screen.text) {
                items(data.paragraphs) { paragraph ->
                    SelectionContainer {
                        Text(
                            paragraph, Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                            color = MaterialTheme.colorScheme.onSurface,
                            fontSize = fontSize.sp, lineHeight = (fontSize * 1.7f).sp,
                        )
                    }
                }
            } else {
                itemsIndexed(data.pages) { index, page -> PageImage(model, screen, index, page) }
            }
            }
        }
        }
        if (zoomable && (scale > 1.01f || scale < 0.99f)) {
            FilledTonalButton(
                onClick = { scale = 1f; shift = 0f },
                modifier = Modifier.align(Alignment.CenterEnd).padding(12.dp),
            ) { Text("${(scale * 100).roundToInt()}% ✕") }
        }
        if (preview && !screen.text) TapZonePreview(prefs, horizontal && rtl)
        if (!controls && !screen.text && total > 0 && prefs.flag("pageNumber", true)) Text(
            "${current + 1} / $total",
            Modifier.align(Alignment.BottomCenter).padding(8.dp)
                .background(Color.Black.copy(alpha = 0.6f)).padding(horizontal = 8.dp),
            color = Color.White, style = MaterialTheme.typography.labelMedium,
        )
        if (total == 0) StateMessage(false, null, true, {}, Modifier.align(Alignment.Center))

        if (controls) {
            Surface(
                Modifier.align(Alignment.TopCenter).fillMaxWidth(),
                color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.95f),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { back() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.ext_back))
                    }
                    Text(
                        data.title, Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.titleMedium,
                    )
                    if (screen.text) {
                        TextButton(onClick = { ExtensionLibrary.saveChapter(context.applicationContext, model, screen) }) {
                            Text("⬇")
                        }
                        TextButton(onClick = { fontSize = (fontSize - 2).coerceAtLeast(13) }) { Text("A−") }
                        TextButton(onClick = { fontSize = (fontSize + 2).coerceAtMost(29) }) { Text("A+") }
                    } else {
                        TextButton(onClick = {
                            val at = current
                            val toPaged = !paged
                            prefs.setFlag("paged", toPaged)
                            scope.launch { if (toPaged) pager.scrollToPage(at) else list.scrollToItem(at) }
                        }) { Text(stringResource(if (paged) R.string.ext_mode_paged else R.string.ext_mode_scroll)) }
                        if (paged) TextButton(onClick = { prefs.setFlag("rtl", !rtl) }) { Text(if (rtl) "←" else "→") }
                        TextButton(onClick = { ExtensionLibrary.saveChapter(context.applicationContext, model, screen) }) {
                            Text("⬇")
                        }
                        IconButton(onClick = { settings = true }) {
                            Icon(Icons.Default.Settings, stringResource(R.string.ext_settings))
                        }
                    }
                }
            }
            Surface(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth(),
                color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.95f),
            ) {
                Column(Modifier.padding(horizontal = 12.dp)) {
                    if (total > 1) Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("${current + 1} / $total", style = MaterialTheme.typography.labelMedium)
                        @Suppress("DEPRECATION")
                        Slider(
                            value = current.toFloat(), onValueChange = { seek(it.toInt()) },
                            valueRange = 0f..(total - 1).toFloat(),
                            modifier = Modifier.weight(1f).padding(start = 12.dp),
                        )
                    }
                    if (chapters.size > 1) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        TextButton(onClick = { open(screen.index - 1) }, enabled = screen.index > 0) {
                            Text(stringResource(R.string.ext_previous))
                        }
                        TextButton(onClick = { picking = true }) { Text("${screen.index + 1} / ${chapters.size} ▴") }
                        TextButton(onClick = { open(screen.index + 1) }, enabled = screen.index < chapters.lastIndex) {
                            Text(stringResource(R.string.ext_next))
                        }
                    }
                }
            }
        }
    }
    if (settings) ModalBottomSheet(onDismissRequest = { settings = false }) {
        Box(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp)) {
            ReaderSettings(prefs)
        }
    }
    if (picking) ModalBottomSheet(onDismissRequest = { picking = false }) {
        LazyColumn(state = rememberLazyListState(screen.index)) {
            itemsIndexed(chapters) { index, chapter ->
                Text(
                    chapter.str("title").ifBlank { chapter.str("id") },
                    Modifier.fillMaxWidth().clickable { picking = false; open(index) }.padding(20.dp, 14.dp),
                    color = if (index == screen.index) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                )
            }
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
        if (!url.startsWith("data:image/") && !url.startsWith("file:") && !UrlPolicy.isPublicHttps(url)) {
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

                else -> Box(Modifier.fillMaxWidth().padding(48.dp), Alignment.Center) {
                    val done = PageProgress.of(url).floatValue
                    if (done > 0f && done < 1f) {
                        CircularProgressIndicator(progress = { done })
                        Text("${(done * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = Color.Gray)
                    } else CircularProgressIndicator()
                }
            }
        }
    }
}

/**
 * Restricted WebView for `webVideo`: no bridge, no file access. The page stays on declared hosts;
 * embedded players may come from any public HTTPS host.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun WebPlayer(screen: Screen.Web) {
    val host = remember(screen) { Uri.parse(screen.url).host.orEmpty() }
    // Like Hentai-Park, the whole site of the player page is allowed, not only its exact host.
    val site = remember(screen) { screen.url.toHttpUrlOrNull()?.topPrivateDomain() }
    val main = listOfNotNull(host, site) + screen.domains
    val activity = LocalContext.current.hostActivity() ?: return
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
                            (!request.isForMainFrame || UrlPolicy.hostIn(request.url.host.orEmpty(), main))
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
