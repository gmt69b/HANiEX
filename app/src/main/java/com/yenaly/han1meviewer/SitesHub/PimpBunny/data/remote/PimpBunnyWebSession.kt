package com.yenaly.han1meviewer.SitesHub.PimpBunny.data.remote

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.os.Handler
import android.os.Looper
import android.util.Base64
import android.view.View
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import com.yenaly.han1meviewer.SitesHub.PimpBunny.common.PimpBunnyConstants
import com.yenaly.han1meviewer.util.applicationContext
import org.json.JSONObject
import java.io.IOException
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/**
 * A hidden WebView that passes Bunny Shield like a normal browser (proof of work and
 * fingerprint) and can run same-origin requests for OkHttp. All calls block: never call
 * them on the main thread.
 */
internal object PimpBunnyWebSession {

    private const val READY_TIMEOUT_S = 40L
    private const val FETCH_TIMEOUT_S = 40L

    class Result(val code: Int, val contentType: String, val body: ByteArray)

    private class Pending {
        val latch = CountDownLatch(1)
        @Volatile var result: Result? = null
    }

    private val main = Handler(Looper.getMainLooper())
    private val pending = ConcurrentHashMap<String, Pending>()
    private var webView: WebView? = null
    @Volatile private var readyOrigin: String? = null

    /** The WebView's own user agent without the WebView markers; OkHttp must send the same one. */
    val userAgent: String by lazy {
        WebSettings.getDefaultUserAgent(applicationContext)
            .replace("; wv", "")
            .replace(Regex("""Version/\d+(\.\d+)*\s"""), "")
    }

    private class Bridge {
        @JavascriptInterface
        fun done(id: String, code: Int, type: String, base64: String) {
            val call = pending[id] ?: return
            call.result = runCatching {
                Result(code, type, Base64.decode(base64, Base64.DEFAULT))
            }.getOrNull()
            call.latch.countDown()
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun view(): WebView = webView ?: WebView(applicationContext).also { view ->
        view.settings.javaScriptEnabled = true
        view.settings.domStorageEnabled = true
        view.settings.userAgentString = userAgent
        view.settings.blockNetworkImage = true
        CookieManager.getInstance().setAcceptCookie(true)
        CookieManager.getInstance().setAcceptThirdPartyCookies(view, true)
        view.addJavascriptInterface(Bridge(), "PbBridge")
        // A real size, so the page does not look like a zero-sized automation window.
        view.measure(
            View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(2000, View.MeasureSpec.EXACTLY),
        )
        view.layout(0, 0, 1080, 2000)
        webView = view
    }

    /** Loads the home page and waits until the shield page has given way to the real one. */
    @Synchronized
    private fun ensureReady(force: Boolean) {
        val origin = PimpBunnyConstants.BASE_URL
        if (!force && readyOrigin == origin) return
        readyOrigin = null
        val latch = CountDownLatch(1)
        main.post {
            val view = view()
            view.webViewClient = WebViewClient()
            view.loadUrl("$origin/")
            fun check() {
                if (latch.count == 0L) return
                view.evaluateJavascript(
                    "(!!document.querySelector('astro-island') && !document.querySelector('[data-pow]'))",
                ) { value ->
                    if (value == "true") {
                        readyOrigin = origin
                        latch.countDown()
                    } else {
                        main.postDelayed({ check() }, 500)
                    }
                }
            }
            main.postDelayed({ check() }, 800)
        }
        val passed = latch.await(READY_TIMEOUT_S, TimeUnit.SECONDS)
        if (!passed) {
            latch.countDown()
            throw IOException("Bunny Shield check did not finish. Retry, or try another network.")
        }
        CookieManager.getInstance().flush()
    }

    fun fetch(url: String, method: String, contentType: String?, body: String?): Result {
        check(Looper.myLooper() != Looper.getMainLooper())
        ensureReady(force = false)
        var result = run(url, method, contentType, body)
        if (result.code == 401 || result.code == 403) {
            ensureReady(force = true)
            result = run(url, method, contentType, body)
        }
        return result
    }

    private fun run(url: String, method: String, contentType: String?, body: String?): Result {
        val id = UUID.randomUUID().toString()
        val call = Pending()
        pending[id] = call
        val headers = JSONObject().put("Accept", if (method == "POST") "application/json" else "*/*")
        contentType?.let { headers.put("Content-Type", it) }
        val options = JSONObject()
            .put("method", method)
            .put("credentials", "include")
            .put("headers", headers)
        body?.let { options.put("body", it) }
        val script = """
            (async function(){
              try {
                const r = await fetch(${JSONObject.quote(url)}, $options);
                const b = new Uint8Array(await r.arrayBuffer());
                let s = '';
                for (let i = 0; i < b.length; i += 32768) s += String.fromCharCode.apply(null, b.subarray(i, i + 32768));
                PbBridge.done('$id', r.status, r.headers.get('content-type') || '', btoa(s));
              } catch (e) { PbBridge.done('$id', 0, '', ''); }
            })();
        """.trimIndent()
        main.post { view().evaluateJavascript(script, null) }
        try {
            call.latch.await(FETCH_TIMEOUT_S, TimeUnit.SECONDS)
        } finally {
            pending.remove(id)
        }
        return call.result?.takeIf { it.code > 0 } ?: throw IOException("Request through the browser failed")
    }

    /** Follows a video link in a WebView and returns the file-server address it redirects to. */
    @Synchronized
    fun resolveRedirect(url: String): String? {
        ensureReady(force = false)
        val latch = CountDownLatch(1)
        var target: String? = null
        var probe: WebView? = null
        val host = android.net.Uri.parse(url).host
        main.post {
            probe = WebView(applicationContext).apply {
                settings.javaScriptEnabled = true
                settings.userAgentString = userAgent
                webViewClient = object : WebViewClient() {
                    private fun take(next: String): Boolean {
                        if (android.net.Uri.parse(next).host == host) return false
                        target = next
                        latch.countDown()
                        return true
                    }

                    override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest) =
                        take(request.url.toString())

                    override fun onPageStarted(view: WebView, started: String, favicon: Bitmap?) {
                        if (take(started)) view.stopLoading()
                    }
                }
                loadUrl(url, mapOf("Referer" to "${PimpBunnyConstants.BASE_URL}/"))
            }
        }
        latch.await(20, TimeUnit.SECONDS)
        main.post { probe?.destroy() }
        return target
    }

    /** Forgets every cookie of the site, including the sign-in. */
    fun clearCookies() {
        val manager = CookieManager.getInstance()
        val base = PimpBunnyConstants.BASE_URL
        val host = android.net.Uri.parse(base).host.orEmpty()
        manager.getCookie(base).orEmpty().split(';')
            .map { it.substringBefore('=').trim() }
            .filter { it.isNotEmpty() }
            .forEach { name ->
                manager.setCookie(base, "$name=; Max-Age=0; Path=/")
                manager.setCookie(base, "$name=; Max-Age=0; Path=/; Domain=.$host")
            }
        manager.flush()
        readyOrigin = null
    }
}
