package com.yenaly.han1meviewer.extensions

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import okio.ByteString
import okio.ByteString.Companion.encodeUtf8
import java.io.IOException
import java.net.URI
import java.util.concurrent.TimeUnit

/** Read-only live chat: its own host list, HTTPS/SSE or WSS only, nothing is stored. */
object ExtensionChat {
    private const val FRAME = 65536L

    /** `host` means port 443; `host:port` and `*.host:port` match exactly that port. */
    fun allowed(url: String, rules: List<String>): Boolean = runCatching {
        val u = URI(url)
        val host = u.host.lowercase()
        val port = if (u.port == -1) 443 else u.port
        u.userInfo == null && u.fragment == null && (u.scheme == "https" || u.scheme == "wss") &&
            UrlPolicy.isPublicHttps("https://$host/") && rules.any { rule ->
            val name = rule.substringBefore(':').lowercase()
            val wanted = rule.substringAfter(':', "443").toIntOrNull()
            port == wanted && if (name.startsWith("*.")) {
                host.substringAfter('.') == name.drop(2)
            } else host == name
        }
    }.getOrDefault(false)

    private fun rules(net: ExtensionNet) = net.manifest.obj("chat").strings("domains")

    private fun client() = ExtensionNet.publicClient().newBuilder()
        .followRedirects(false).followSslRedirects(false)
        .readTimeout(90, TimeUnit.SECONDS)
        // The shared client only accepts port 443; chat hosts are checked against their own list.
        .apply { networkInterceptors().clear() }
        .build()

    private fun request(net: ExtensionNet, url: String, headers: Map<String, String>): Request.Builder {
        if (!allowed(url, rules(net))) throw ParkException("BLOCKED", "Chat host is not declared")
        val builder = Request.Builder().url(url.replaceFirst("wss://", "https://")).header("User-Agent", net.userAgent)
        headers.filterKeys { it.lowercase() !in listOf("host", "cookie", "content-length") }
            .forEach { (k, v) -> builder.header(k, v) }
        return builder
    }

    /** `__native.chatRequest`: the guest handshake. */
    fun call(net: ExtensionNet, o: JsonObject): JsonObject {
        val method = o.str("method").ifBlank { "GET" }.uppercase()
        val builder = request(net, o.str("url"), o.stringMap("headers"))
        val body = o.str("body").toByteArray().takeIf { method == "POST" }?.toRequestBody(null)
        client().newCall(builder.method(method, body).build()).execute().use {
            val source = it.body.source()
            if (source.request(FRAME * 16)) throw ParkException("NETWORK", "Response is too large")
            return jsonOf("status" to JsonPrimitive(it.code), "body" to str(source.readUtf8()))
        }
    }

    /**
     * Runs one connection until it ends. Events go to the source one at a time.
     * `handle` receives an event and returns the source's answer.
     */
    suspend fun connect(
        net: ExtensionNet,
        spec: JsonObject,
        handle: suspend (JsonObject) -> JsonObject?,
    ) = coroutineScope {
        val url = spec.str("url")
        val events = Channel<JsonObject>(capacity = 256)
        var socket: WebSocket? = null
        val builder = request(net, url, spec.stringMap("headers"))
        val binary = spec.flag("binary")
        val protocols = spec.strings("protocols")
        if (protocols.isNotEmpty()) builder.header("Sec-WebSocket-Protocol", protocols.joinToString(", "))

        fun message(data: String, name: String = "") = jsonOf(
            "type" to str("message"), "data" to str(data), "event" to name.takeIf { it.isNotBlank() }?.let(::str),
        )

        var sse: okhttp3.Call? = null
        if (spec.str("transport") == "websocket") {
            socket = client().newWebSocket(
                builder.build(),
                object : WebSocketListener() {
                    override fun onOpen(webSocket: WebSocket, response: Response) {
                        events.trySend(jsonOf("type" to str("open")))
                    }

                    override fun onMessage(webSocket: WebSocket, text: String) {
                        if (text.length <= FRAME) events.trySend(message(text))
                    }

                    override fun onMessage(webSocket: WebSocket, bytes: ByteString) {
                        if (bytes.size <= FRAME) events.trySend(message(bytes.utf8()))
                    }

                    override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                        events.close()
                    }

                    override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                        events.close(ParkException("NETWORK", "Chat connection failed"))
                    }
                },
            )
        } else {
            val call = client().newCall(builder.header("Accept", "text/event-stream").build())
            sse = call
            launch(Dispatchers.IO) {
                try {
                    call.execute().use { response ->
                        if (!response.isSuccessful) throw IOException("HTTP ${response.code}")
                        events.send(jsonOf("type" to str("open")))
                        val source = response.body.source()
                        var name = ""
                        val data = StringBuilder()
                        while (!source.exhausted()) {
                            val line = source.readUtf8LineStrict(FRAME)
                            when {
                                line.startsWith("event:") -> name = line.drop(6).trim()
                                line.startsWith("data:") -> {
                                    if (data.isNotEmpty()) data.append('\n')
                                    data.append(line.drop(5).removePrefix(" "))
                                    check(data.length <= FRAME)
                                }

                                line.isEmpty() -> {
                                    if (data.isNotEmpty()) events.send(message(data.toString(), name))
                                    data.clear()
                                    name = ""
                                }
                            }
                        }
                    }
                    events.close()
                } catch (e: Exception) {
                    events.close(ParkException("NETWORK", "Chat connection failed"))
                }
            }
        }
        val interval = spec.str("heartbeatIntervalMs").toLongOrNull()?.coerceIn(10_000, 60_000)
        val ticker = interval?.let {
            launch {
                while (true) {
                    delay(it)
                    events.trySend(jsonOf("type" to str("tick")))
                }
            }
        }
        try {
            var next: JsonObject? = withTimeout(25_000) { events.receive() }
            while (next != null) {
                val answer = handle(next)
                if (answer.flag("error")) throw ParkException("NETWORK", "Chat connection failed")
                answer?.strings("send").orEmpty().forEach {
                    if (binary) socket?.send(it.encodeUtf8()) else socket?.send(it)
                }
                next = events.receiveCatching().let { result ->
                    result.exceptionOrNull()?.let { throw it }
                    result.getOrNull()
                }
            }
        } finally {
            ticker?.cancel()
            socket?.cancel()
            sse?.cancel()
            events.close()
        }
    }
}
