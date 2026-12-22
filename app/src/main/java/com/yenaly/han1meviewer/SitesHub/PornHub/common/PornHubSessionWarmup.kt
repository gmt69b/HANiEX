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

    private const val KEY_WARMED_AT = "pornhub_session_warmed_at"
    private const val TIMEOUT_MS = 12_000L
    private const val SETTLE_MS = 2_000L
    private const val FORCE_COOLDOWN_MS = 20_000L

    /** Browser cookies (anti-bot keys, session) go stale; reload the site in a WebView this often. */
    private const val MAX_AGE_MS = 6L * 60 * 60 * 1000

    /** After a failed warm-up, do not hold up every request: try again after this long. */
    private const val RETRY_AFTER_FAIL_MS = 2L * 60 * 1000

    private val mutex = Mutex()

    @Volatile
    private var syncedThisProcess = false

    @Volatile
    private var lastAttemptAt = 0L

    @Volatile
    private var lastForcedAt = 0L

    private fun warmedAt(): Long =
        runCatching { Preferences.preferenceSp.getLong(KEY_WARMED_AT, 0L) }.getOrDefault(0L)

    /**
     * Called before every page request. Makes sure the cookies the site expects are fresh:
     *
     * 1. Once per app start, the WebView's cookies replace the ones kept by the HTTP client. The
     *    WebView store is what a real browser session (a sign-in, an earlier warm-up) refreshed,
     *    while the HTTP client's copy can be stale after a restart. This is what signing in again
     *    used to fix by accident.
     * 2. When the last browser warm-up is older than [MAX_AGE_MS] (or never happened), the site is
     *    loaded once in an invisible WebView so scripted cookies are renewed. Signed-in users
     *    included, anonymous visitors do not need an account.
     */
    suspend fun prepare() {
        if (!syncedThisProcess) {
            syncedThisProcess = true
            // The saved session is the newer one at app start: bring it back into the WebView
            // (which lost its session cookies with the process) and let the WebView only fill
            // gaps, instead of replacing a signed-in session with whatever it holds.
            val _ = runCatching { PornHubAuth.restoreWebViewSession() }
            val _ = runCatching { PornHubNetwork.get().applyBrowserCookies(preferBrowser = false) }
        }
        val now = System.currentTimeMillis()
        val stale = warmedAt().let { it == 0L || now - it > MAX_AGE_MS || it > now }
        if (!stale) return
        if (lastAttemptAt != 0L && now - lastAttemptAt < RETRY_AFTER_FAIL_MS) return
        run(PornHubConstants.BASE_URL + "/")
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
        lastAttemptAt = System.currentTimeMillis()
        val ok = withTimeoutOrNull(TIMEOUT_MS) { loadInWebView(url) } ?: false
        if (ok) {
            val _ = runCatching { PornHubNetwork.get().applyBrowserCookies() }
            val _ = runCatching {
                Preferences.preferenceSp.edit().putLong(KEY_WARMED_AT, System.currentTimeMillis()).apply()
            }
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
                val _ = runCatching { CookieManager.getInstance().flush() }
                val _ = runCatching {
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
                // Load the page as the signed-in user, not as a stranger, so the cookies it hands
                // back belong to the same session as the ones the app already holds.
                PornHubAuth.restoreWebViewSession()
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
