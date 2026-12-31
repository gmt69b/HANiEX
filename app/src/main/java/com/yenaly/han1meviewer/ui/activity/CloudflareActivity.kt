package com.yenaly.han1meviewer.ui.activity

import android.annotation.SuppressLint
import java.util.concurrent.ConcurrentHashMap
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import com.yenaly.han1meviewer.util.cloudflare.CloudflareSites
import com.yenaly.han1meviewer.util.cloudflare.CloudflareSite
import android.content.Intent
import android.content.Context
import android.graphics.Bitmap
import android.os.Bundle
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.setContent
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import com.yenaly.han1meviewer.Preferences.Companion.cloudFlareCookie
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.USER_AGENT
import com.yenaly.han1meviewer.base.BaseActivity
import com.yenaly.han1meviewer.ui.screen.web.CloudflareScreen
import com.yenaly.han1meviewer.ui.theme.HanimeTheme
import com.yenaly.han1meviewer.util.CookieString
import com.yenaly.han1meviewer.util.HAnalytics
import dagger.hilt.android.AndroidEntryPoint

/**
 * The only Cloudflare verification screen. [EXTRA_SITE] names an entry of [CloudflareSites];
 * without it the screen verifies Hanime1.
 */
@AndroidEntryPoint
class CloudflareActivity : BaseActivity() {

    companion object {
        const val EXTRA_URL = "request_url"
        private const val EXTRA_SITE = "cloudflare_site"
        private const val MIN_DWELL_MS = 4_000L

        /** Hanime1 completion callback. Other sites use [setOnFinished]. */
        var onFinished: (() -> Unit)? = null

        private val siteCallbacks = ConcurrentHashMap<String, () -> Unit>()

        fun setOnFinished(siteKey: String, callback: (() -> Unit)?) {
            if (callback == null) siteCallbacks.remove(siteKey)
            else siteCallbacks[siteKey] = callback
        }

        fun intent(context: Context, url: String, siteKey: String): Intent =
            Intent(context, CloudflareActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                .putExtra(EXTRA_URL, url)
                .putExtra(EXTRA_SITE, siteKey)
    }

    private var site: CloudflareSite? = null
    private val activityStartMs = System.currentTimeMillis()
    private var persistedOnce = false

    private val progressState = mutableIntStateOf(0)
    private val tipTextState = mutableStateOf("")
    private val isRefreshingState = mutableStateOf(false)
    private var webView: WebView? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val url = intent.getStringExtra(EXTRA_URL) ?: run {
            finish()
            return
        }
        site = intent.getStringExtra(EXTRA_SITE)?.let(CloudflareSites::find)
        if (site == null) {
            HAnalytics.logScreenView("CloudflareVerification", "CloudflareActivity")
        }

        tipTextState.value = getString(R.string.complete_cloudflare_verification_with_warning)

        setContent {
            HanimeTheme {
                CloudflareScreen(
                    progress = progressState.intValue,
                    tipText = tipTextState.value,
                    isRefreshing = isRefreshingState.value,
                    onRefresh = {
                        webView?.let { view ->
                            isRefreshingState.value = true
                            view.reload()
                        }
                    },
                    onClose = { finish() },
                    webViewFactory = {
                        val target = site
                        if (target == null) createWebView(url) else createSiteWebView(url, target)
                    },
                )
            }
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun createWebView(url: String): WebView {
        return WebView(this).apply {
            val wv = this
            webView = wv
            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                javaScriptCanOpenWindowsAutomatically = true
                userAgentString = USER_AGENT
            }

            val cookieMgr = CookieManager.getInstance().apply {
                setAcceptCookie(true)
                setAcceptThirdPartyCookies(wv, true)
            }

            webViewClient = object : WebViewClient() {
                override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                    progressState.intValue = 0
                    super.onPageStarted(view, url, favicon)
                }

                override fun onPageFinished(view: WebView?, url: String?) {
                    progressState.intValue = 100
                    isRefreshingState.value = false
                    super.onPageFinished(view, url)
                }

                override fun onReceivedError(
                    view: WebView?,
                    request: WebResourceRequest?,
                    error: WebResourceError?,
                ) {
                    if (request?.isForMainFrame == true) {
                        progressState.intValue = 100
                        isRefreshingState.value = false
                    }
                }

                override fun shouldOverrideUrlLoading(
                    view: WebView?,
                    request: WebResourceRequest?,
                ): Boolean = false
            }

            evaluateJavascript("navigator.userAgent") { output ->
                val userAgent = output
                    .removeSurrounding("\"")
                    .replace("\\\"", "\"")
                    .replace("\\\\", "\\")
                val chromePattern = "Chrome/(\\d+\\.\\d+\\.\\d+\\.\\d+)".toRegex()
                val versionCode =
                    chromePattern.find(userAgent)?.groupValues?.getOrNull(1) ?: userAgent
                runOnUiThread {
                    var t = getString(R.string.complete_cloudflare_verification_with_warning)
                    t += getString(R.string.current_webview_version, versionCode)
                    try {
                        val parts = versionCode.split(".").map { it.toIntOrNull() ?: 0 }
                        if (parts.size >= 4) {
                            if (parts[0] < 120) {
                                t += getString(R.string.webview_version_too_low)
                            }
                        } else {
                            t += getString(R.string.webview_version_unknown)
                        }
                    } catch (_: Exception) {
                        t += getString(R.string.version_check_failed)
                    }
                    tipTextState.value = t
                }
            }

            webChromeClient = object : WebChromeClient() {
                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                    progressState.intValue = newProgress
                    if (newProgress >= 90) {
                        view?.postDelayed({
                            view.evaluateJavascript("document.head.innerHTML") { html ->
                                if (!html.contains("#challenge-form") &&
                                    !html.contains("#challenge-success-text") &&
                                    !html.contains("#challenge-error-text")
                                ) {
                                    val cookies = cookieMgr.getCookie(url) ?: ""
                                    if (cookies.contains("cf_clearance")) {
                                        cloudFlareCookie = CookieString(cookies)
                                        cookieMgr.flush()
                                        onFinished?.invoke()
                                        onFinished = null
                                        finish()
                                    }
                                }
                            }
                        }, 1000)
                    }
                }
            }
            loadUrl(url)
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun createSiteWebView(url: String, site: CloudflareSite): WebView {
        return WebView(this).apply {
            val wv = this
            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                javaScriptCanOpenWindowsAutomatically = true
                userAgentString = USER_AGENT
                cacheMode = WebSettings.LOAD_NO_CACHE
            }

            val cookieMgr = CookieManager.getInstance().apply {
                setAcceptCookie(true)
                setAcceptThirdPartyCookies(wv, true)
            }

            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(
                    view: WebView?,
                    request: WebResourceRequest?,
                ): Boolean = false

                override fun onPageFinished(view: WebView?, loadedUrl: String?) {
                    super.onPageFinished(view, loadedUrl)
                    view?.evaluateJavascript(
                        "document.querySelector('#challenge-form, #challenge-success-text, #challenge-error-text')"
                    ) { result ->
                        if (result == "null") {
                            persistSiteCookie(site, url, cookieMgr.getCookie(loadedUrl).orEmpty())
                        }
                    }
                }
            }

            webChromeClient = object : WebChromeClient() {
                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                    progressState.intValue = newProgress
                    if (newProgress >= 90) {
                        view?.postDelayed({
                            view.evaluateJavascript("document.documentElement.outerHTML") { html ->
                                val hasChallenge = html.contains("#challenge-form") ||
                                        html.contains("cf-challenge") ||
                                        html.contains("Just a moment") ||
                                        html.contains("challenge-platform")
                                if (!hasChallenge) {
                                    persistSiteCookie(site, url, cookieMgr.getCookie(url).orEmpty())
                                }
                            }
                        }, 1500)
                    }
                }
            }

            val separator = if (url.contains("?")) "&" else "?"
            loadUrl("$url${separator}_=${System.currentTimeMillis()}")
        }
    }

    private fun persistSiteCookie(site: CloudflareSite, url: String, cookies: String) {
        if (persistedOnce) return
        val fresh = Regex("cf_clearance=([^;]+)").find(cookies)?.groupValues?.get(1)
        if (fresh.isNullOrBlank()) return
        if (System.currentTimeMillis() - activityStartMs < MIN_DWELL_MS) return

        val host = url.toHttpUrlOrNull()?.host ?: return
        if (site.cookies.getCloudflareCookie(host) == fresh) return

        persistedOnce = true
        site.cookies.saveCloudflareCookie(host, cookies)
        CookieManager.getInstance().flush()
        finish()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        // This screen is busy with another site: open a second one for the new request.
        if (intent.getStringExtra(EXTRA_SITE) != site?.key) {
            startActivity(Intent(intent).setFlags(0))
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        if (!isChangingConfigurations) {
            site?.let { siteCallbacks.remove(it.key)?.invoke() }
        }
    }
}
