package com.yenaly.han1meviewer.SitesHub.PornHub.common

import android.annotation.SuppressLint
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.webkit.CookieManager
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import com.yenaly.han1meviewer.DESKTOP_USER_AGENT
import com.yenaly.han1meviewer.Preferences
import com.yenaly.han1meviewer.SitesHub.PornHub.data.remote.PornHubNetwork
import com.yenaly.han1meviewer.util.applicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

/**
 * Gives a visitor who never signed in the same cookies a real browser would hold.
 *
 * Plain HTTP requests only receive the cookies the server sends in its headers. Pornhub also sets
 * cookies from its page scripts, and pages answer differently (for example without playable
 * sources) when those are missing. That is why videos only loaded after signing in, which went
 * through a WebView. This loads the site once in an invisible WebView, copies the resulting
 * cookies into the app's cookie store and remembers them, so no account is needed.
 */
object PornHubSessionWarmup {

    private const val KEY_DONE = "pornhub_session_warmed"
    private const val TIMEOUT_MS = 12_000L
    private const val SETTLE_MS = 2_000L
    private const val FORCE_COOLDOWN_MS = 60_000L

    private val mutex = Mutex()

    @Volatile
    private var triedThisProcess = false

    @Volatile
    private var lastForcedAt = 0L

    private fun markedDone(): Boolean =
        runCatching { Preferences.preferenceSp.getBoolean(KEY_DONE, false) }.getOrDefault(true)

    /** First request of an anonymous install: fetch the browser cookies once. */
    suspend fun warmUpIfFirstRun(): Boolean {
        if (triedThisProcess || PornHubAuth.isLoggedIn || markedDone()) return false
        return run(PornHubConstants.BASE_URL + "/")
    }

    /**
     * Called when a page came back without playable sources: reload the page in a WebView and
     * take over its cookies. Rate limited so a broken video cannot trigger it in a loop.
     */
    suspend fun refresh(url: String): Boolean {
        val now = SystemClock.elapsedRealtime()
        if (lastForcedAt != 0L && now - lastForcedAt < FORCE_COOLDOWN_MS) return false
        lastForcedAt = now
        return run(url)
    }

    private suspend fun run(url: String): Boolean = mutex.withLock {
        triedThisProcess = true
        val ok = withTimeoutOrNull(TIMEOUT_MS) { loadInWebView(url) } ?: false
        if (ok) {
            runCatching { PornHubNetwork.get().applyBrowserCookies() }
            runCatching { Preferences.preferenceSp.edit().putBoolean(KEY_DONE, true).apply() }
        }
        ok
    }

    @SuppressLint("SetJavaScriptEnabled")
    private suspend fun loadInWebView(url: String): Boolean = withContext(Dispatchers.Main) {
        suspendCancellableCoroutine<Boolean> { cont ->
            val handler = Handler(Looper.getMainLooper())
            val webView = try {
                WebView(applicationContext)
            } catch (e: Throwable) {
                cont.resume(false)
                return@suspendCancellableCoroutine
            }
            var finished = false
            fun complete(ok: Boolean) {
                if (finished) return
                finished = true
                handler.removeCallbacksAndMessages(null)
                runCatching { CookieManager.getInstance().flush() }
                runCatching {
                    webView.stopLoading()
                    webView.destroy()
                }
                if (cont.isActive) cont.resume(ok)
            }
            cont.invokeOnCancellation { handler.post { complete(false) } }
            runCatching {
                webView.settings.apply {
                    javaScriptEnabled = true
                    domStorageEnabled = true
                    userAgentString = DESKTOP_USER_AGENT
                    mediaPlaybackRequiresUserGesture = true
                }
                CookieManager.getInstance().apply {
                    setAcceptCookie(true)
                    setAcceptThirdPartyCookies(webView, true)
                    // Same age/consent cookies the sign-in page uses, so the real page loads.
                    PornHubConstants.GATE_COOKIES.forEach { (name, value) ->
                        setCookie(PornHubConstants.BASE_URL, "$name=$value; Path=/")
                    }
                    flush()
                }
                webView.webViewClient = object : WebViewClient() {
                    override fun onPageFinished(view: WebView?, url: String?) {
                        // Give the page scripts a moment to set their cookies.
                        handler.postDelayed({ complete(true) }, SETTLE_MS)
                    }

                    override fun onReceivedError(
                        view: WebView?,
                        request: WebResourceRequest?,
                        error: WebResourceError?,
                    ) {
                        if (request?.isForMainFrame == true) complete(false)
                    }
                }
                webView.loadUrl(url)
            }.onFailure { complete(false) }
        }
    }
}
