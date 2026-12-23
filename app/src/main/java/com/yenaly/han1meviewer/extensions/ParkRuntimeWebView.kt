package com.yenaly.han1meviewer.extensions

import android.annotation.SuppressLint
import android.content.Context
import android.util.Log
import android.webkit.JavascriptInterface
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import java.io.File
import java.security.SecureRandom
import java.util.Base64
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import javax.crypto.Cipher
import javax.crypto.Mac
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * Headless host of the unmodified upstream `park_runtime.js`: one hidden WebView per extension.
 * The page itself has no network access; everything goes through the ParkAndroid bridge.
 */
class ParkEngine private constructor(
    private val context: Context,
    val key: String,
    private val script: String,
    dir: File,
) {
    val net = ExtensionNet(dir)
    private val storeFile = File(dir, "store.json")
    private val settingsFile = File(dir, "settings.json")
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val pending = ConcurrentHashMap<Int, CompletableDeferred<JsonElement>>()
    private val ids = AtomicInteger()
    private val startLock = Mutex()
    private var web: WebView? = null
    private var manifest: JsonObject? = null
    val browser = BrowserFetch(context, net)
    private val images = BrowserFetch(context, net) { net.imageBrowserDomains() + UrlPolicy.declaredDomains(net.manifest) }

    init {
        // Called from an image loader thread, never from the main thread.
        net.browserImage = { url ->
            runCatching {
                kotlinx.coroutines.runBlocking {
                    val sameSite = UrlPolicy.hostIn(java.net.URI(url).host, UrlPolicy.declaredDomains(net.manifest))
                    val result = images.request(
                        jsonOf(
                            "url" to str(url), "origin" to str(net.manifest.obj("imageNetwork").str("origin")),
                            "responseType" to str("base64"),
                            "credentials" to str(if (sameSite) "include" else "omit"),
                        ),
                    )
                    check(result.str("status") == "200")
                    Base64.getDecoder().decode(result.str("body"))
                }
            }.getOrNull()
        }
    }

    private inner class Bridge {
        @JavascriptInterface
        fun call(id: Int, op: String, argsJson: String) {
            scope.launch {
                val reply = try {
                    mapOf("ok" to JsonPrimitive(true), "value" to native(op, ParkJson.parseToJsonElement(argsJson)))
                } catch (e: Exception) {
                    mapOf(
                        "ok" to JsonPrimitive(false),
                        "code" to JsonPrimitive((e as? ParkException)?.code ?: "PARSE"),
                        "message" to JsonPrimitive(e.message ?: e.javaClass.simpleName),
                    )
                }
                val text = JsonPrimitive(JsonObject(reply).toString()).toString()
                withContext(Dispatchers.Main) { web?.evaluateJavascript("__resolve($id,$text)", null) }
            }
        }

        @JavascriptInterface
        fun done(id: Int, resultJson: String) {
            val deferred = pending.remove(id) ?: return
            runCatching { ParkJson.parseToJsonElement(resultJson) }
                .onSuccess { deferred.complete(it) }
                .onFailure { deferred.completeExceptionally(it) }
        }
    }

    private suspend fun native(op: String, args: JsonElement): JsonElement {
        val o = args.obj() ?: JsonObject(emptyMap())
        return when (op) {
            "request" -> if (o.str("mode") == "browser") browser.request(o) else net.request(o)
            "crypto" -> crypto(o.str("op"), o.obj("args") ?: JsonObject(emptyMap()))
            "chat" -> ExtensionChat.call(net, o)
            "cookies" -> net.cookies(o.str("op"), o.obj("args") ?: JsonObject(emptyMap()))
            "persist" -> {
                ExtensionStore.write(storeFile, (o["data"] ?: JsonObject(emptyMap())).toString())
                JsonNull
            }

            else -> throw ParkException("UNSUPPORTED", "Unsupported host call $op")
        }
    }

    private suspend fun evaluate(code: String): String = withContext(Dispatchers.Main) {
        val view = web ?: throw ParkException("CONFIG", "Runtime is not running")
        val result = CompletableDeferred<String>()
        view.evaluateJavascript(code) { result.complete(it ?: "null") }
        withTimeout(20_000) { result.await() }
    }

    /** Runs a promise expression and waits for its value. */
    private suspend fun await(expression: String): JsonElement {
        val id = ids.incrementAndGet()
        val deferred = CompletableDeferred<JsonElement>()
        pending[id] = deferred
        try {
            evaluate(
                "($expression).then(r=>ParkAndroid.done($id,JSON.stringify(r)),e=>ParkAndroid.done($id," +
                    "JSON.stringify({ok:false,error:{code:e.code||'PARSE',message:String(e.message||e)}})));0",
            )
            return withTimeout(90_000) { deferred.await() }
        } finally {
            pending.remove(id)
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    private suspend fun load(): JsonObject = withContext(Dispatchers.Main) {
        val ready = CompletableDeferred<Unit>()
        web = WebView(context).apply {
            settings.javaScriptEnabled = true
            settings.allowFileAccess = false
            settings.allowContentAccess = false
            settings.blockNetworkLoads = true
            addJavascriptInterface(Bridge(), "ParkAndroid")
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest) = true
                override fun onPageFinished(view: WebView, url: String) {
                    ready.complete(Unit)
                }

                override fun onRenderProcessGone(view: WebView, detail: RenderProcessGoneDetail): Boolean {
                    reset(ParkException("CONFIG", "Extension runtime stopped"))
                    return true
                }
            }
            loadDataWithBaseURL("https://extension.invalid/", HOST_PAGE, "text/html", "UTF-8", null)
        }
        withTimeout(20_000) { ready.await() }
        val runtime = withContext(Dispatchers.IO) {
            context.assets.open("extension_runtime/park_runtime.js").bufferedReader().use { it.readText() }
        }
        evaluate(runtime)
        evaluate(script)
        // Read the manifest before setup so host rules exist when init() sends its first request.
        val text = evaluate(
            "(Park.__pending&&Park.__pending.key===${JsonPrimitive(key)})?Park.manifest(${JsonPrimitive(key)}):null",
        )
        ParkJson.parseToJsonElement(text).obj()
            ?: throw ParkException("CONFIG", "Script did not register the source '$key'")
    }

    suspend fun start(): JsonObject = startLock.withLock {
        manifest?.let { return@withLock it }
        try {
            val meta = load()
            check(meta.str("apiVersion") == "2") { "Unsupported source apiVersion" }
            net.manifest = meta
            val state = JsonObject(
                mapOf(
                    "data" to ExtensionStore.readObject(storeFile),
                    "settings" to ExtensionStore.readObject(settingsFile),
                ),
            )
            val result = await("Park.setup(${JsonPrimitive(key)},$state).then(m=>({ok:true,value:m}))")
            unwrap(result)
            manifest = meta
            meta
        } catch (e: Exception) {
            reset(e)
            throw e
        }
    }

    suspend fun invoke(method: String, vararg args: JsonElement): JsonElement {
        start()
        val list = kotlinx.serialization.json.JsonArray(args.toList())
        val video = method == "videos" || method == "webVideo"
        if (video) net.videoLookups.incrementAndGet()
        try {
            return unwrap(await("Park.invoke(${JsonPrimitive(key)},${JsonPrimitive(method)},$list)"))
        } finally {
            if (video) net.videoLookups.decrementAndGet()
        }
    }

    private fun unwrap(result: JsonElement): JsonElement {
        val o = result.obj()
        if (o.flag("ok")) return o?.get("value") ?: JsonNull
        val error = o.obj("error")
        var message = error.str("message")
        error.stringMap("params").forEach { (k, v) -> message = message.replace("{$k}", v) }
        Log.w(TAG, "$key: ${error.str("code")}")
        throw ParkException(error.str("code").ifBlank { "PARSE" }, message, error.str("url"))
    }

    fun settings(): JsonObject = ExtensionStore.readObject(settingsFile)

    suspend fun updateSettings(value: JsonObject) {
        ExtensionStore.write(settingsFile, value.toString())
        start()
        evaluate("Park.updateSettings(${JsonPrimitive(key)},$value);0")
    }

    private fun reset(cause: Throwable) {
        pending.values.forEach { it.completeExceptionally(cause) }
        pending.clear()
        web?.destroy()
        web = null
        manifest = null
    }

    /** Main thread only. */
    fun close() {
        reset(ParkException("CONFIG", "Runtime closed"))
        browser.close()
        images.close()
        scope.cancel()
    }

    private fun crypto(op: String, a: JsonObject): JsonElement {
        fun hex(b: ByteArray) = JsonPrimitive(b.joinToString("") { "%02x".format(it) })
        fun bytes(b: ByteArray) = kotlinx.serialization.json.JsonArray(b.map { JsonPrimitive(it.toInt() and 0xff) })
        fun unhex(s: String) = ByteArray(s.length / 2) { s.substring(it * 2, it * 2 + 2).toInt(16).toByte() }
        fun digest(name: String, data: ByteArray) = java.security.MessageDigest.getInstance(name).digest(data)
        return when (op) {
            "uuid" -> JsonPrimitive(UUID.randomUUID().toString())
            "md5Hex" -> a["text"].let { text ->
                if (text is kotlinx.serialization.json.JsonArray) {
                    kotlinx.serialization.json.JsonArray(text.map { hex(digest("MD5", it.text().toByteArray())) })
                } else hex(digest("MD5", text.text().toByteArray()))
            }

            "sha256Hex" -> hex(digest("SHA-256", a.str("text").toByteArray()))
            "hmacSha256Hex" -> Mac.getInstance("HmacSHA256").run {
                init(SecretKeySpec(a.str("key").toByteArray(), "HmacSHA256"))
                hex(doFinal(a.str("text").toByteArray()))
            }

            "aesEcbDecrypt" -> Cipher.getInstance("AES/ECB/PKCS5Padding").run {
                init(Cipher.DECRYPT_MODE, SecretKeySpec(a.str("key").toByteArray(), "AES"))
                JsonPrimitive(String(doFinal(Base64.getMimeDecoder().decode(a.str("base64")))))
            }

            "aesGcmEncrypt", "aesGcmDecrypt" -> Cipher.getInstance("AES/GCM/NoPadding").run {
                val encrypt = op == "aesGcmEncrypt"
                init(
                    if (encrypt) Cipher.ENCRYPT_MODE else Cipher.DECRYPT_MODE,
                    SecretKeySpec(unhex(a.str("key")), "AES"), GCMParameterSpec(128, unhex(a.str("iv"))),
                )
                if (a.str("aad").isNotEmpty()) updateAAD(unhex(a.str("aad")))
                bytes(doFinal(unhex(a.str(if (encrypt) "plaintext" else "ciphertext"))))
            }

            "digestBytes" -> {
                val input = a.arr("bytes").map { it.text().toInt().toByte() }.toByteArray()
                require(input.size <= 2 * 1024 * 1024)
                bytes(digest(if (a.str("algorithm").equals("sha1", true)) "SHA-1" else "SHA-256", input))
            }

            "randomBytes" -> bytes(ByteArray(a.str("length").toInt().coerceIn(1, 65536)).also(SecureRandom()::nextBytes))
            else -> throw ParkException("UNSUPPORTED", "Crypto operation $op")
        }
    }

    companion object {
        private const val TAG = "ParkEngine"

        private val HOST_PAGE = """
            <!doctype html><html><head>
            <meta http-equiv="Content-Security-Policy" content="default-src 'none'; script-src 'unsafe-inline' 'unsafe-eval'">
            <script>
            (()=>{const wait=new Map();let seq=0;
            window.__resolve=(id,text)=>{const p=wait.get(id);if(!p)return;wait.delete(id);const r=JSON.parse(text);
              r.ok?p[0](r.value):p[1](Object.assign(new Error(r.message),{code:r.code}));};
            const call=(op,args)=>new Promise((a,b)=>{const id=++seq;wait.set(id,[a,b]);ParkAndroid.call(id,op,JSON.stringify(args));});
            window.Park={__native:{
              request:o=>call('request',o),
              crypto:(op,args)=>call('crypto',{op,args}),
              cookies:(op,args)=>call('cookies',{op,args}),
              persist:(key,data,flush)=>call('persist',{data,flush}),
              chatRequest:o=>call('chat',o),
              log:()=>{}
            }};})();
            </script></head><body></body></html>
        """.trimIndent()

        fun create(context: Context, key: String): ParkEngine = ParkEngine(
            context.applicationContext, key,
            ExtensionStore.scriptFile(context, key).readText(),
            ExtensionStore.dataDir(context, key),
        )

        /** Loads a downloaded script without running init(), to check it before activation. */
        suspend fun validate(context: Context, key: String, script: String) = withContext(Dispatchers.Main) {
            val dir = File(context.cacheDir, "extension_validate/$key").apply { mkdirs() }
            val engine = ParkEngine(context.applicationContext, key, script, dir)
            try {
                check(engine.load().str("apiVersion") == "2") { "Unsupported source apiVersion" }
            } finally {
                engine.close()
                dir.deleteRecursively()
            }
        }
    }
}
