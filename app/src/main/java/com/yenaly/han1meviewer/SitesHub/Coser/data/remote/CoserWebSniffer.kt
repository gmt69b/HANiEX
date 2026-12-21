package com.yenaly.han1meviewer.SitesHub.Coser.data.remote

import javax.inject.Inject
import javax.inject.Singleton
import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import com.yenaly.han1meviewer.USER_AGENT
import com.yenaly.han1meviewer.util.applicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

data class CoserSniffed(val url: String, val pageUrl: String)

/** Shared by the hidden sniffer and the visible verification screen. */
internal object CoserMediaDetector {
    private val AD_HOSTS = listOf(
        "doubleclick", "googlesyndication", "tsyndicate", "onclckstr", "superbdish",
        "fozekikikiminu", "werefilledwit", "vinnyvower", "dadgah",
    )

    const val VIDEO_SRC_JS =
        "(function(){var v=document.querySelector('video');return v?(v.currentSrc||v.src||''):'';})()"

    fun isMedia(url: String): Boolean {
        if (!url.startsWith("http")) return false
        val lower = url.lowercase()
        val path = lower.substringBefore('?')
        if (AD_HOSTS.any { path.substringAfter("://").substringBefore('/').contains(it) }) return false
        // DoodStream CDN links have no extension: .../name~xxxx?token=..&expiry=..
        val dood = lower.contains("token=") && lower.contains("expiry=") &&
                (path.contains("cloudatacdn.") || path.contains('~'))
        return dood || path.endsWith(".m3u8") || path.endsWith(".mp4") || path.endsWith(".webm") ||
                path.contains("/get_video")
    }

    /** Reads the <video> source, which catches requests that are never intercepted. */
    fun poll(view: WebView, onFound: (CoserSniffed) -> Unit) {
        view.evaluateJavascript(VIDEO_SRC_JS) { raw ->
            val src = raw.orEmpty().trim('"').replace("\\/", "/").replace("\\u0026", "&")
            if (isMedia(src)) onFound(CoserSniffed(src, view.url.orEmpty()))
        }
    }
}

@Singleton
class CoserWebSniffer @Inject constructor() {

    @SuppressLint("SetJavaScriptEnabled")
    suspend fun sniff(embedUrl: String, referer: String): CoserSniffed? =
        withTimeoutOrNull(TIMEOUT_MS) {
            withContext(Dispatchers.Main) {
                val webView = WebView(applicationContext)
                try {
                    coroutineScope {
                        val result = kotlinx.coroutines.CompletableDeferred<CoserSniffed>()
                        var pageUrl = embedUrl
                        webView.settings.apply {
                            javaScriptEnabled = true
                            domStorageEnabled = true
                            mediaPlaybackRequiresUserGesture = false
                            userAgentString = USER_AGENT
                            mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                        }
                        webView.webViewClient = object : WebViewClient() {
                            override fun shouldInterceptRequest(
                                view: WebView,
                                request: WebResourceRequest,
                            ): WebResourceResponse? {
                                val url = request.url.toString()
                                if (CoserMediaDetector.isMedia(url)) {
                                    result.complete(CoserSniffed(url, request.requestHeaders["Referer"] ?: pageUrl))
                                }
                                return null
                            }

                            override fun onPageStarted(view: WebView, url: String?, favicon: Bitmap?) {
                                if (url != null) pageUrl = url
                            }

                            override fun onPageFinished(view: WebView, url: String?) {
                                view.evaluateJavascript(
                                    "(function(){try{var v=document.querySelector('video');" +
                                        "if(v){v.muted=true;v.play();}" +
                                        "var b=document.querySelector('.plyr__control--overlaid,.jw-icon-display,.play-btn,.vjs-big-play-button,#videoplayer,button');" +
                                        "if(b)b.click();}catch(e){}})()",
                                    null,
                                )
                            }
                        }
                        webView.loadUrl(embedUrl, mapOf("Referer" to referer))
                        val poller = launch {
                            while (true) {
                                delay(700)
                                CoserMediaDetector.poll(webView) { result.complete(it) }
                            }
                        }
                        result.await().also { poller.cancel() }
                    }
                } finally {
                    webView.stopLoading()
                    webView.destroy()
                }
            }
        }

    companion object {
        private const val TIMEOUT_MS = 15_000L
    }
}
