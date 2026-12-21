package com.yenaly.han1meviewer.SitesHub.Coser.data.remote

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.webkit.CookieManager
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.USER_AGENT
import com.yenaly.han1meviewer.base.AppLocale
import com.yenaly.han1meviewer.util.applicationContext
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Shows the embed player so the user can solve Cloudflare/Turnstile or press play.
 * Closes itself as soon as the video link is requested, even if the page then reports an error.
 */
class CoserStreamVerifyActivity : AppCompatActivity() {

    private var webView: WebView? = null
    private var result: CompletableDeferred<CoserSniffed?>? = null

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val url = intent.getStringExtra(EXTRA_URL)
        val target = pending
        if (url == null || target == null || !target.isActive) {
            finish()
            return
        }
        result = target
        target.invokeOnCompletion { runOnUiThread { finish() } }

        val web = WebView(this).also { webView = it }
        val root = FrameLayout(this).apply { addView(web) }
        ViewCompat.setOnApplyWindowInsetsListener(root) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }
        setContentView(root)
        web.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            userAgentString = USER_AGENT
        }
        CookieManager.getInstance().setAcceptThirdPartyCookies(web, true)
        web.webViewClient = object : WebViewClient() {
            @Volatile var pageUrl: String = url

            override fun onPageStarted(view: WebView, url: String?, favicon: android.graphics.Bitmap?) {
                if (url != null) pageUrl = url
            }

            // Follow server redirects (dood.to -> mirror domain) but block ad navigations.
            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean =
                request.isForMainFrame && !request.isRedirect &&
                        request.url.host != android.net.Uri.parse(pageUrl).host

            override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? {
                val media = request.url.toString()
                if (CoserMediaDetector.isMedia(media)) {
                    target.complete(CoserSniffed(media, request.requestHeaders["Referer"] ?: pageUrl))
                }
                return null
            }
        }
        web.loadUrl(url, mapOf("Referer" to intent.getStringExtra(EXTRA_REFERER).orEmpty()))
        Toast.makeText(this, R.string.complete_cloudflare_verification_with_warning, Toast.LENGTH_LONG).show()
        lifecycleScope.launch {
            while (true) {
                delay(700)
                CoserMediaDetector.poll(web) { target.complete(it) }
            }
        }
    }

    override fun onDestroy() {
        if (isFinishing) result?.complete(null)
        webView?.destroy()
        webView = null
        super.onDestroy()
    }

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLocale.wrap(newBase))
    }

    companion object {
        private const val EXTRA_URL = "embed_url"
        private const val EXTRA_REFERER = "embed_referer"

        @Volatile
        private var pending: CompletableDeferred<CoserSniffed?>? = null

        /** Returns null if the user closes the screen. */
        suspend fun request(url: String, referer: String): CoserSniffed? = withContext(Dispatchers.Main) {
            pending?.complete(null)
            val deferred = CompletableDeferred<CoserSniffed?>()
            pending = deferred
            try {
                applicationContext.startActivity(
                    Intent(applicationContext, CoserStreamVerifyActivity::class.java)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        .putExtra(EXTRA_URL, url)
                        .putExtra(EXTRA_REFERER, referer),
                )
                deferred.await()
            } finally {
                deferred.cancel()
            }
        }
    }
}
