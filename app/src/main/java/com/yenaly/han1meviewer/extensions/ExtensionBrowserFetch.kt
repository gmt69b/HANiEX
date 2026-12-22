package com.yenaly.han1meviewer.extensions

import android.annotation.SuppressLint
import android.content.Context
import android.webkit.CookieManager
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import okhttp3.HttpUrl.Companion.toHttpUrl

/**
 * `network.mode: 'browser'`: a hidden WebView sits on the source's origin and runs fetch() there.
 * No JavaScript interface is exposed to the site; results are polled.
 */
class BrowserFetch(
    private val context: Context,
    private val net: ExtensionNet,
    private val allowed: () -> List<String> = { UrlPolicy.declaredDomains(net.manifest) },
) {
    private val lock = Mutex()
    private var web: WebView? = null
    private var origin = ""
    private var seq = 0

    private fun checked(url: String): String {
        val host = runCatching { url.toHttpUrl().host }.getOrNull()
        if (!UrlPolicy.isPublicHttps(url) || host == null ||
            !UrlPolicy.hostIn(host, allowed())
        ) throw ParkException("BLOCKED", "Host is not allowed")
        return url
    }

    private suspend fun js(code: String): String {
        val view = web ?: throw ParkException("NETWORK", "Browser session closed")
        val result = CompletableDeferred<String>()
        view.evaluateJavascript(code) { result.complete(it ?: "null") }
        return withTimeout(10_000) { result.await() }
    }

    @SuppressLint("SetJavaScriptEnabled")
    private suspend fun open(target: String) {
        if (web != null && origin == target) return
        closeView()
        val ready = CompletableDeferred<Unit>()
        web = WebView(context).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.allowFileAccess = false
            settings.allowContentAccess = false
            settings.userAgentString = net.userAgent
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean =
                    request.isForMainFrame && runCatching { checked(request.url.toString()) }.isFailure

                override fun onPageFinished(view: WebView, url: String) {
                    ready.complete(Unit)
                }

                override fun onRenderProcessGone(view: WebView, detail: RenderProcessGoneDetail): Boolean {
                    web = null
                    ready.completeExceptionally(ParkException("NETWORK", "Browser session stopped"))
                    return true
                }
            }
            loadUrl(target)
        }
        withTimeout(30_000) { ready.await() }
        origin = target
    }

    suspend fun request(o: JsonObject): JsonObject = lock.withLock {
        withContext(Dispatchers.Main) {
            val url = checked(o.str("url"))
            val start = checked(o.str("origin").ifBlank { url })
            val cookies = CookieManager.getInstance()
            // Sessions created by native requests are made visible to the browser.
            net.cookiesFor(url.toHttpUrl()).forEach { (k, v) -> cookies.setCookie(url, "$k=$v; Path=/; Secure") }
            open(start)
            val id = ++seq
            val options = jsonOf(
                "method" to str(o.str("method").ifBlank { "GET" }),
                "headers" to (o.obj("headers") ?: JsonObject(emptyMap())),
                "body" to o["body"]?.takeIf { it != JsonNull },
                "credentials" to str(o.str("credentials").ifBlank { "include" }),
            )
            val input = o.str("bodyBase64")
            val binary = o.str("responseType") == "base64"
            js(
                """
                (()=>{const s=window.__hx=window.__hx||{};const o=$options;
                const b=${JsonPrimitive(input)};if(b)o.body=Uint8Array.from(atob(b),c=>c.charCodeAt(0));
                fetch(${JsonPrimitive(url)},o).then(async r=>{const u=new Uint8Array(await r.arrayBuffer());
                 if(u.length>8388608)throw new Error('Response is too large');
                 let body;if($binary){let t='';for(let i=0;i<u.length;i+=32768)t+=String.fromCharCode(...u.subarray(i,i+32768));body=btoa(t);}
                 else{const m=/charset=([\w-]+)/i.exec(r.headers.get('content-type')||'');body=new TextDecoder(m?m[1]:'utf-8').decode(u);}
                 s[$id]={status:r.status,headers:Object.fromEntries(r.headers),body,url:r.url};
                }).catch(e=>{s[$id]={error:String(e.message||e)};});})();0
                """.trimIndent(),
            )
            val timeout = (o.str("timeout").toLongOrNull() ?: 30_000L).coerceIn(1_000L, 60_000L)
            val result = withTimeout(timeout) {
                var value: JsonObject? = null
                while (value == null) {
                    delay(100)
                    val raw = js("(()=>{const r=window.__hx&&window.__hx[$id];if(!r)return null;delete window.__hx[$id];return JSON.stringify(r)})()")
                    if (raw != "null") {
                        value = ParkJson.parseToJsonElement(ParkJson.parseToJsonElement(raw).text()).obj()
                    }
                }
                checkNotNull(value)
            }
            if (result.str("error").isNotBlank()) throw ParkException("NETWORK", result.str("error"))
            val finalUrl = checked(result.str("url"))
            val host = finalUrl.toHttpUrl().host
            cookies.getCookie(finalUrl)?.let { net.importWebCookies(host, it) }
            result
        }
    }

    /** Logout: expire site cookies and remove the declared localStorage keys. */
    suspend fun clearSession(storageUrl: String, keys: List<String>) = lock.withLock {
        withContext(Dispatchers.Main) {
            val cookies = CookieManager.getInstance()
            UrlPolicy.declaredDomains(net.manifest).forEach { domain ->
                val urls = listOfNotNull("https://$domain/", storageUrl.takeIf { UrlPolicy.isPublicHttps(it) })
                urls.forEach { url ->
                    cookies.getCookie(url)?.split(';')?.forEach {
                        val name = it.substringBefore('=').trim()
                        val expired = "$name=; Max-Age=0; Path=/; Secure"
                        cookies.setCookie(url, expired)
                        cookies.setCookie(url, "$expired; Domain=$domain")
                    }
                }
            }
            if (keys.isNotEmpty() && UrlPolicy.isPublicHttps(storageUrl)) {
                open(checked(storageUrl))
                js("${JsonArray(keys.map(::str))}.forEach(k=>localStorage.removeItem(k));0")
            }
        }
    }

    private fun closeView() {
        web?.destroy()
        web = null
        origin = ""
    }

    /** Main thread only. */
    fun close() = closeView()
}
