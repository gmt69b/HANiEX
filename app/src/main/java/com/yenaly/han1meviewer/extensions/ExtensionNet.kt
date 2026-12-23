package com.yenaly.han1meviewer.extensions

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import okhttp3.Cookie
import okhttp3.Dns
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import java.io.File
import java.io.IOException
import java.net.InetAddress
import java.net.UnknownHostException
import java.util.Base64
import java.util.concurrent.TimeUnit

class ParkException(val code: String, message: String, val url: String = "") : Exception(message)

/** Network access for one extension: its own cookies, its own host rules. */
class ExtensionNet(private val dir: File) {
    private val cookieFile = File(dir, "cookies.json")

    /** Set from the manifest before any source method runs. */
    @Volatile
    var manifest: JsonObject = JsonObject(emptyMap())

    private val domains get() = UrlPolicy.declaredDomains(manifest)
    private fun settings() = ExtensionStore.readObject(File(dir, "settings.json"))
    val userAgent get() = settings().str("siteUserAgent").trim().ifBlank { USER_AGENT }

    private val api by lazy {
        publicClient().newBuilder().followRedirects(false).followSslRedirects(false).build()
    }

    // region cookies

    private data class Stored(val origin: String, val cookie: Cookie)

    private fun load(): MutableList<Stored> =
        ExtensionStore.read(cookieFile)?.let { text ->
            runCatching {
                ParkJson.parseToJsonElement(text).arr().mapNotNull { it.obj() }.mapNotNull { o ->
                    Cookie.parse(o.str("origin").toHttpUrl(), o.str("value"))?.let { Stored(o.str("origin"), it) }
                }.toMutableList()
            }.getOrNull()
        } ?: mutableListOf()

    private fun save(list: List<Stored>) {
        val now = System.currentTimeMillis()
        val json = list.filter { it.cookie.expiresAt > now }.map {
            JsonObject(mapOf("origin" to JsonPrimitive(it.origin), "value" to JsonPrimitive(it.cookie.toString())))
        }
        ExtensionStore.write(cookieFile, kotlinx.serialization.json.JsonArray(json).toString())
    }

    @Synchronized
    private fun put(url: HttpUrl, cookies: List<Cookie>) {
        if (cookies.isEmpty()) return
        val list = load()
        cookies.forEach { c ->
            list.removeAll { it.cookie.name == c.name && it.cookie.domain == c.domain && it.cookie.path == c.path }
            list.add(Stored("https://${url.host}/", c))
        }
        save(list)
    }

    @Synchronized
    fun cookiesFor(url: HttpUrl): Map<String, String> {
        val now = System.currentTimeMillis()
        return load().map { it.cookie }.filter { it.expiresAt > now && it.matches(url) }
            .associate { it.name to it.value }
    }

    /** Non-zero while the source is looking up video links, which often live on third-party hosts. */
    val videoLookups = java.util.concurrent.atomic.AtomicInteger(0)

    private fun allowedUrl(value: String, video: Boolean = false): HttpUrl {
        if (!UrlPolicy.isPublicHttps(value)) throw ParkException("BLOCKED", "URL is not public HTTPS")
        val url = value.toHttpUrl()
        if (!video && !UrlPolicy.hostIn(url.host, domains)) throw ParkException("BLOCKED", "Host is not declared: ${url.host}")
        return url
    }

    /** `this.cookies.get/set/clear`: get returns a name to value map, set takes one. */
    @Synchronized
    fun cookies(op: String, args: JsonObject): JsonObject {
        val url = allowedUrl(args.str("url"))
        when (op) {
            "get" -> return JsonObject(cookiesFor(url).mapValues { JsonPrimitive(it.value) })
            "set" -> put(
                url,
                args.stringMap("cookies").mapNotNull { (name, value) ->
                    Cookie.parse(url, "$name=$value; Path=/; Secure; Max-Age=31536000")
                },
            )

            "clear" -> save(load().filterNot { it.cookie.matches(url) })
            else -> throw ParkException("UNSUPPORTED", "Cookie operation $op")
        }
        return JsonObject(emptyMap())
    }

    /** Copies cookies from the verification / login WebView into this extension's jar. */
    fun importWebCookies(domain: String, header: String) {
        if (!UrlPolicy.hostIn(domain, domains)) return
        val url = "https://$domain/".toHttpUrl()
        put(url, header.split(';').mapNotNull { pair ->
            val name = pair.substringBefore('=', "").trim()
            if (name.isEmpty()) null else Cookie.parse(
                url, "$name=${pair.substringAfter('=').trim()}; Path=/; Secure; Max-Age=2592000" +
                    if (name.startsWith("__Host-")) "" else "; Domain=$domain",
            )
        })
    }

    private fun importCookiesFromSettings() {
        val value = settings().str("siteCookieImport")
        val marker = File(dir, "cookie_import")
        if (value.isBlank() || ExtensionStore.read(marker) == ExtensionIndex.sha256(value.toByteArray())) return
        domains.forEach { domain ->
            val url = "https://$domain/".toHttpUrl()
            put(url, value.split(';').mapNotNull { pair ->
                val name = pair.substringBefore('=', "").trim()
                if (name.isEmpty()) null else Cookie.parse(
                    url, "$name=${pair.substringAfter('=').trim()}; Domain=$domain; Path=/; Secure; Max-Age=31536000",
                )
            })
        }
        ExtensionStore.write(marker, ExtensionIndex.sha256(value.toByteArray()))
    }

    // endregion

    /** `__native.request`. Blocking; call from an IO dispatcher. */
    fun request(o: JsonObject): JsonObject {
        importCookiesFromSettings()
        val video = videoLookups.get() > 0
        var url = allowedUrl(o.str("url"), video)
        var method = o.str("method").ifBlank { "GET" }.uppercase()
        if (method !in METHODS) throw ParkException("CONFIG", "Unsupported method")
        val headers = LinkedHashMap<String, String>()
        fun add(name: String, value: String) {
            val lower = name.lowercase()
            if (lower in FORBIDDEN || lower.startsWith("proxy-")) return
            headers.keys.removeAll { it.equals(name, true) }
            headers[name] = value
        }
        add("User-Agent", userAgent)
        o.stringMap("headers").forEach { (k, v) -> add(k, v) }
        // The user's site headers may hold tokens, so they only go to the source's own domains.
        val declared = UrlPolicy.hostIn(url.host, domains)
        settings().str("siteRequestHeaders").takeIf { declared && it.isNotBlank() }?.let { text ->
            runCatching { ParkJson.parseToJsonElement(text).obj() }.getOrNull()
                ?.forEach { (k, v) -> add(k, v.text()) }
        }
        var body: ByteArray? = when {
            "bodyBase64" in o -> Base64.getDecoder().decode(o.str("bodyBase64"))
            "body" in o -> o.str("body").toByteArray()
            else -> null
        }
        val timeout = (o.str("timeout").toLongOrNull() ?: 30_000L).coerceIn(1_000L, 60_000L)
        val follow = o.str("followRedirects") != "false"
        var hops = 0
        try {
            while (true) {
                val builder = Request.Builder().url(url)
                // Third-party video hosts never get credentials supplied by the source.
                if (!UrlPolicy.hostIn(url.host, domains)) {
                    headers.keys.removeAll { it.lowercase() in listOf("authorization", "cookie") }
                }
                headers.forEach { (k, v) -> builder.header(k, v) }
                val jar = cookiesFor(url)
                if (jar.isNotEmpty()) {
                    val own = headers.entries.firstOrNull { it.key.equals("cookie", true) }?.value
                    builder.header(
                        "Cookie",
                        (listOfNotNull(own) + jar.map { "${it.key}=${it.value}" }).joinToString("; "),
                    )
                }
                val requestBody = body?.toRequestBody(null)
                    ?: if (method in listOf("POST", "PUT", "PATCH")) ByteArray(0).toRequestBody(null) else null
                builder.method(method, requestBody)
                val call = api.newCall(builder.build())
                call.timeout().timeout(timeout, TimeUnit.MILLISECONDS)
                val response = call.execute()
                put(url, Cookie.parseAll(url, response.headers))
                val location = response.header("Location")
                if (follow && response.code in REDIRECTS && location != null) {
                    response.close()
                    if (++hops > 8) throw ParkException("NETWORK", "Too many redirects")
                    val next = allowedUrl(url.resolve(location)?.toString().orEmpty(), video)
                    if (response.code == 303 || (response.code in 301..302 && method == "POST")) {
                        method = "GET"
                        body = null
                        headers.keys.removeAll { it.equals("content-type", true) }
                    }
                    if (next.host != url.host) {
                        if (body != null) throw ParkException("BLOCKED", "Cross-origin redirect with a body")
                        headers.keys.removeAll { it.lowercase() in listOf("authorization", "cookie") }
                    }
                    url = next
                    continue
                }
                return response.use { toJson(it, url, o.str("responseType") == "base64") }
            }
        } catch (e: IOException) {
            throw ParkException("NETWORK", e.message ?: "Network error")
        }
    }

    private fun toJson(response: Response, url: HttpUrl, base64: Boolean): JsonObject {
        val source = response.body.source()
        if (source.request(MAX_RESPONSE + 1)) throw ParkException("NETWORK", "Response is too large")
        val bytes = source.readByteArray()
        val charset = response.body.contentType()?.charset(Charsets.UTF_8) ?: Charsets.UTF_8
        val body = if (base64) Base64.getEncoder().encodeToString(bytes) else String(bytes, charset)
        val headers = response.headers.names().associate {
            it.lowercase() to JsonPrimitive(response.headers.values(it).joinToString(", "))
        }
        return JsonObject(
            mapOf(
                "status" to JsonPrimitive(response.code),
                "headers" to JsonObject(headers),
                "body" to JsonPrimitive(body),
                "url" to JsonPrimitive(url.toString()),
            ),
        )
    }

    /** Loads an image through the browser; returns null when that is not allowed or fails. */
    @Volatile
    var browserImage: ((String) -> ByteArray?)? = null

    fun imageBrowserDomains(): List<String> = manifest.obj("imageNetwork")
        ?.takeIf { it.str("mode") == "browser" }.strings("domains")

    /** Images: any public HTTPS host, never cookies; decrypts when the manifest asks for it. */
    fun imageClient(): OkHttpClient = publicClient().newBuilder().addInterceptor { chain ->
        val original = chain.request()
        val request = original.newBuilder().apply {
            removeHeader("Cookie")
            manifest.stringMap("imageHeaders").forEach { (k, v) ->
                if (original.header(k) == null) header(k, v)
            }
            header("User-Agent", userAgent)
        }.build()
        val viaBrowser = UrlPolicy.hostIn(request.url.host, imageBrowserDomains())
        // Native first; the browser is only a fallback for declared image hosts.
        var response = try {
            chain.proceed(request)
        } catch (e: IOException) {
            if (!viaBrowser) throw e
            val bytes = browserImage?.invoke(request.url.toString()) ?: throw e
            imageResponse(request, bytes)
        }
        if (viaBrowser && (!response.isSuccessful || response.header("Content-Type").orEmpty().startsWith("text/"))) {
            browserImage?.invoke(request.url.toString())?.let {
                response.close()
                response = imageResponse(request, it)
            }
        }
        val spec = manifest.obj("imageDecrypt")?.takeIf { it.str("type").isNotBlank() }
        if (spec == null || !response.isSuccessful) return@addInterceptor response
        val source = response.body.source()
        if (source.request(MAX_IMAGE + 1)) throw IOException("Image is too large")
        val bytes = source.readByteArray()
        val decoded = try {
            ImageCodec.decrypt(bytes, spec)
        } catch (e: Exception) {
            response.close()
            throw IOException("Image decryption failed", e)
        }
        response.newBuilder().body(decoded.toResponseBody("image/*".toMediaType())).build()
    }.build()

    private fun imageResponse(request: Request, bytes: ByteArray) = Response.Builder()
        .request(request).protocol(Protocol.HTTP_1_1).code(200).message("OK")
        .body(bytes.toResponseBody("image/*".toMediaType())).build()

    /**
     * Media: public HTTPS, no cookies, limited headers. Custom `x-` headers only reach the
     * playback origin. An inline HLS manifest and its keys are served from memory.
     */
    fun mediaClient(stream: JsonObject): OkHttpClient {
        val streamUrl = stream.str("url").toHttpUrl()
        val inline = stream.obj("hls")
        val keys = inline.stringMap("keys")
        val custom = manifest.obj("media").obj("requestHeaders")?.keys.orEmpty().map { it.lowercase() }
        return publicClient().newBuilder().addInterceptor { chain ->
            val url = chain.request().url.toString()
            val data = when {
                inline != null && url == streamUrl.toString() -> inline.str("manifest").toByteArray()
                url in keys -> Base64.getDecoder().decode(keys.getValue(url))
                else -> null
            }
            if (data == null) chain.proceed(chain.request())
            else Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1).code(200)
                .message("OK").body(data.toResponseBody(null)).build()
        }.addNetworkInterceptor { chain ->
            val request = chain.request()
            val builder = request.newBuilder().removeHeader("Cookie").removeHeader("Authorization")
            if (request.url.host != streamUrl.host) custom.forEach { builder.removeHeader(it) }
            chain.proceed(builder.build())
        }.build()
    }

    fun mediaHeaders(stream: JsonObject): Map<String, String> {
        val custom = manifest.obj("media").obj("requestHeaders")?.keys.orEmpty().map { it.lowercase() }
        val safe = stream.stringMap("headers").filterKeys {
            it.lowercase() in MEDIA_HEADERS || it.lowercase() in custom
        }
        return if (safe.keys.any { it.equals("user-agent", true) }) safe else safe + ("User-Agent" to userAgent)
    }

    companion object {
        private const val USER_AGENT =
            "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0 Mobile Safari/537.36"
        private const val MAX_RESPONSE = 16L * 1024 * 1024
        private const val MAX_IMAGE = 20L * 1024 * 1024
        private val METHODS = setOf("GET", "HEAD", "POST", "PUT", "PATCH", "DELETE", "OPTIONS")
        private val REDIRECTS = setOf(301, 302, 303, 307, 308)
        private val FORBIDDEN = setOf(
            "host", "content-length", "connection", "transfer-encoding", "upgrade", "te", "trailer",
            "accept-encoding",
        )
        private val MEDIA_HEADERS = setOf("referer", "origin", "accept", "accept-language", "user-agent")

        private val publicDns = object : Dns {
            override fun lookup(hostname: String): List<InetAddress> {
                val all = Dns.SYSTEM.lookup(hostname)
                if (all.any { it.isLoopbackAddress || it.isSiteLocalAddress || it.isLinkLocalAddress ||
                        it.isAnyLocalAddress || it.isMulticastAddress }
                ) throw UnknownHostException("Local network address blocked: $hostname")
                return all
            }
        }

        /** Every hop, including redirects, must be public HTTPS. */
        fun publicClient(): OkHttpClient = OkHttpClient.Builder()
            .dns(publicDns)
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(45, TimeUnit.SECONDS)
            .addNetworkInterceptor { chain ->
                if (!UrlPolicy.isPublicHttps(chain.request().url.toString())) throw IOException("Blocked URL")
                chain.proceed(chain.request())
            }
            .build()
    }
}
