package com.yenaly.han1meviewer.extensions

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.webkit.CookieManager
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Button
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.viewinterop.AndroidView
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.ui.theme.HanimeTheme
import java.net.URI

/**
 * Visible page where the user completes a site check or signs in. On "Done" the cookies of the
 * extension's declared domains are copied into its own jar. Nothing is solved automatically.
 */
class ExtensionWebActivity : ComponentActivity() {
    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val key = intent.getStringExtra(KEY).orEmpty()
        val url = intent.getStringExtra(URL).orEmpty()
        val domains = intent.getStringArrayListExtra(DOMAINS).orEmpty()
        val extra = intent.getStringArrayListExtra(EXTRA_DOMAINS).orEmpty()
        if (!ExtensionIndex.isValidKey(key) || !UrlPolicy.isPublicHttps(url)) return finish()
        val net = ExtensionNet(ExtensionStore.dataDir(this, key)).apply {
            manifest = jsonOf("domains" to kotlinx.serialization.json.JsonArray(domains.map(::str)))
        }
        val web = WebView(this).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.allowFileAccess = false
            settings.allowContentAccess = false
            // Verification cookies are tied to the User-Agent, so both clients must match.
            settings.userAgentString = net.userAgent
            CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                    if (!request.isForMainFrame) return false
                    val target = request.url.toString()
                    return !UrlPolicy.isPublicHttps(target) ||
                        !UrlPolicy.hostIn(request.url.host.orEmpty(), domains + extra)
                }
            }
            loadUrl(url)
        }

        fun finishWithCookies() {
            val manager = CookieManager.getInstance()
            val found = LinkedHashMap<String, String>()
            val hosts = (domains + listOfNotNull(
                runCatching { URI(url).host }.getOrNull(),
                runCatching { URI(web.url.orEmpty()).host }.getOrNull(),
            )).distinct().filter { UrlPolicy.hostIn(it, domains) }
            hosts.forEach { host ->
                val header = manager.getCookie("https://$host/") ?: return@forEach
                net.importWebCookies(host, header)
                header.split(';').forEach {
                    val name = it.substringBefore('=', "").trim()
                    if (name.isNotEmpty()) found[name] = it.substringAfter('=').trim()
                }
            }
            val data = Intent()
            found.forEach { (name, value) -> data.putExtra(COOKIE + name, value) }
            // Declared localStorage keys are read only from the site's own host.
            val keys = intent.getStringArrayListExtra(KEYS).orEmpty()
            val storageHost = runCatching { URI(intent.getStringExtra(STORAGE).orEmpty()).host }.getOrNull()
            val current = runCatching { URI(web.url.orEmpty()).host }.getOrNull()
            if (keys.isEmpty() || storageHost == null || storageHost != current) {
                setResult(RESULT_OK, data)
                finish()
                return
            }
            val list = kotlinx.serialization.json.JsonArray(keys.map(::str))
            web.evaluateJavascript(
                "JSON.stringify(Object.fromEntries($list.map(k=>[k,localStorage.getItem(k)]).filter(x=>x[1])))",
            ) { raw ->
                runCatching { ParkJson.parseToJsonElement(ParkJson.parseToJsonElement(raw).text()).obj() }
                    .getOrNull()?.forEach { (k, v) -> data.putExtra(COOKIE + k, v.text()) }
                setResult(RESULT_OK, data)
                finish()
            }
        }

        setContent {
            HanimeTheme {
                Surface(Modifier.fillMaxSize()) {
                    Column(Modifier.safeDrawingPadding()) {
                        Button(onClick = ::finishWithCookies) { Text(stringResource(R.string.ext_done)) }
                        AndroidView(factory = { web }, modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }

    companion object {
        private const val KEY = "key"
        private const val URL = "url"
        private const val DOMAINS = "domains"
        private const val EXTRA_DOMAINS = "extra_domains"
        private const val COOKIE = "cookie:"
        private const val KEYS = "storage_keys"
        private const val STORAGE = "storage_url"

        fun intent(
            context: Context, key: String, url: String, domains: List<String>, extra: List<String>,
            storageUrl: String = "", storageKeys: List<String> = emptyList(),
        ) =
            Intent(context, ExtensionWebActivity::class.java)
                .putExtra(KEY, key).putExtra(URL, url)
                .putStringArrayListExtra(DOMAINS, ArrayList(domains))
                .putStringArrayListExtra(EXTRA_DOMAINS, ArrayList(extra))
                .putExtra(STORAGE, storageUrl)
                .putStringArrayListExtra(KEYS, ArrayList(storageKeys))

        fun cookies(data: Intent?): Map<String, String> = data?.extras?.keySet().orEmpty()
            .filter { it.startsWith(COOKIE) }
            .associate { it.removePrefix(COOKIE) to data?.getStringExtra(it).orEmpty() }
    }
}
