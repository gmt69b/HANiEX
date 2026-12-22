package com.yenaly.han1meviewer.extensions

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.ListItem
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import coil3.compose.AsyncImage
import com.yenaly.han1meviewer.R
import kotlinx.serialization.json.JsonPrimitive

/** Messages only; the source contract has no way to post. */
@Composable
internal fun ChatScreen(model: ExtensionViewModel, screen: Screen.Chat) {
    // Leaving the screen cancels the connection.
    LaunchedEffect(screen, screen.attempt) { model.runChat(screen) }
    LazyColumn(Modifier.fillMaxSize(), reverseLayout = true, contentPadding = PaddingValues(12.dp)) {
        item {
            screen.error?.let {
                Text(stringResource(ExtensionViewModel.errorText(it)))
                Button(onClick = { screen.attempt++ }) { Text(stringResource(R.string.ext_retry_chat)) }
            }
        }
        items(screen.messages.asReversed()) { message ->
            Text(
                listOf(message.str("author"), message.str("text")).filter { it.isNotBlank() }.joinToString(": "),
                Modifier.padding(vertical = 2.dp),
            )
        }
    }
}

@Composable
internal fun ReverseSearchScreen(model: ExtensionViewModel, screen: Screen.Reverse) {
    val context = LocalContext.current
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) model.reverseSearch(context.applicationContext, screen, uri)
    }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp)) {
        item {
            // Nothing is uploaded until a picture is chosen here.
            Button(onClick = { picker.launch("image/*") }) { Text(stringResource(R.string.ext_pick_image)) }
            StateMessage(
                screen.results.loading, screen.results.error, screen.results.value?.isEmpty() == true,
                { picker.launch("image/*") },
            )
        }
        items(screen.results.value.orEmpty()) { match ->
            ListItem(
                content = { Text(translated(match.str("title"), "title")) },
                supportingContent = {
                    Column {
                        Text(
                            listOf(match.str("similarity"), match.str("episode"), match.str("description"))
                                .filter { it.isNotBlank() }.joinToString(" · "),
                        )
                        match.objects("images").take(3).forEach {
                            val url = it.str("url")
                            if (UrlPolicy.isPublicHttps(url)) AsyncImage(
                                model = url, contentDescription = it.str("label"),
                                imageLoader = model.imageLoader, modifier = Modifier.heightIn(max = 160.dp),
                            )
                        }
                    }
                },
                modifier = Modifier.clickable {
                    val url = match.str("url")
                    if (url.startsWith("https://") || url.startsWith("http://")) {
                        val _ = runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                        }
                    }
                },
            )
        }
        if (screen.continuation != null) item {
            TextButton(onClick = { model.moreMatches(screen) }) { Text(stringResource(R.string.ext_more)) }
        }
    }
}

/** A SWF played by the Ruffle script the source names, which must be on the same host. */
@SuppressLint("SetJavaScriptEnabled")
@Composable
internal fun FlashPlayer(screen: Screen.Flash) {
    val context = LocalContext.current
    val web = androidx.compose.runtime.remember(screen) {
        WebView(context).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.allowFileAccess = false
            settings.allowContentAccess = false
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest) = true
            }
            val page = """
                <!doctype html><meta name="viewport" content="width=device-width">
                <body style="margin:0;background:#000"><script src=${JsonPrimitive(screen.player)}></script>
                <script>const p=window.RufflePlayer.newest().createPlayer();p.style.width='100vw';p.style.height='100vh';
                document.body.appendChild(p);p.load(${JsonPrimitive(screen.url)});</script></body>
            """.trimIndent()
            loadDataWithBaseURL(screen.url, page, "text/html", "UTF-8", null)
        }
    }
    DisposableEffect(web) { onDispose { web.destroy() } }
    AndroidView(factory = { web }, modifier = Modifier.fillMaxSize())
}
