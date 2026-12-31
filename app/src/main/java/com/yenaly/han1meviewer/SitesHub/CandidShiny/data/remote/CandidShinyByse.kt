package com.yenaly.han1meviewer.SitesHub.CandidShiny.data.remote

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.util.Base64
import android.util.Log
import android.webkit.WebSettings
import com.yenaly.han1meviewer.SitesHub.CandidShiny.common.CandidShinyConstants
import com.yenaly.han1meviewer.SitesHub.CandidShiny.data.model.CandidShinySource
import com.yenaly.han1meviewer.util.applicationContext
import okhttp3.MediaType
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.MessageDigest
import java.security.Signature
import java.security.interfaces.ECPublicKey
import java.security.spec.ECGenParameterSpec
import java.util.Locale
import java.util.TimeZone
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * Byse-family players (`bysevepoin.com`, and the mirrors that serve the same "Byse Frontend" SPA).
 *
 * The embed page `/e/{code}` is an empty shell, so the stream comes from a small API. Since the
 * player started gating it, a plain `GET .../embed/playback` no longer works. The browser does:
 *
 * 1. `GET  {embedHost}/api/videos/{code}/embed/details`   -> `embed_frame_url` (the real player
 *    frame, a different domain such as `bxpway.org`; every later call goes to that origin)
 * 2. `GET  /embed/settings`                                -> `captcha_required`
 * 3. `POST /api/videos/access/challenge`                   -> `challenge_id`, `nonce`
 * 4. `POST /api/videos/access/attest`                      -> ECDSA P-256 signature over `nonce`
 *    + device description, answer is a `token` / `viewer_id` / `device_id` / `confidence`
 * 5. `POST /embed/captcha`                                 -> proof-of-work (`pow_nonce`,
 *    `pow_difficulty`, `pow_token`)
 * 6. `POST /embed/captcha/verify`                          -> `token` (sent as `X-Captcha-Token`)
 * 7. `POST /embed/playback`                                -> AES-256-GCM encrypted sources
 *
 * When `details` also names a `direct_base_url` (a subdomain of the frame domain), the browser
 * sends steps 3, 4 and 7 there instead, as `text/plain` POSTs that wrap the request in a
 * `{"headers": .., "body": ..}` envelope. Steps 1, 2, 5 and 6 stay on their usual hosts. The
 * frame origin is still the fallback when the direct host fails, as it is in the web player.
 *
 * Every embed call carries `X-Embed-Origin` (parent host), `X-Embed-Referer` (parent origin) and
 * `X-Embed-Parent` (the `/e/{code}` url). The stream is an HLS master with a signed query that
 * the CDN only serves with `Referer`/`Origin` = the player frame origin.
 */
class CandidShinyByse(private val clientProvider: () -> OkHttpClient) {

    class Result(val sources: List<CandidShinySource>, val title: String)

    private class Access(
        val viewerId: String,
        val deviceId: String,
        val token: String,
        val confidence: Double,
    ) {
        fun fingerprint(): JSONObject = JSONObject()
            .put("token", token)
            .put("viewer_id", viewerId)
            .put("device_id", deviceId)
            .put("confidence", confidence)
    }

    private class Session(
        val code: String,
        val embedUrl: String,
        val parentHost: String,
        val parentReferrer: String,
        val userAgent: String,
        var frameUrl: String,
        var apiOrigin: String,
        var title: String = "",
        var directOrigin: String? = null,
    )

    @Volatile
    private var keyPair: KeyPair? = null

    @Volatile
    private var viewerId: String = ""

    @Volatile
    private var deviceId: String = ""

    fun resolve(embedUrl: String, pageUrl: String): Result {
        val host = CandidShinyConstants.hostOf(embedUrl)
        val code = embedUrl.substringBefore('?').substringBefore('#')
            .trimEnd('/').substringAfterLast('/')
        if (code.isBlank()) throw CandidShinyUnsupportedHostException(host)

        val ctx = Session(
            code = code,
            embedUrl = embedUrl.substringBefore('?').substringBefore('#'),
            parentHost = CandidShinyConstants.hostOf(pageUrl).removePrefix("www."),
            parentReferrer = originOf(pageUrl) + "/",
            userAgent = userAgent(),
            frameUrl = embedUrl,
            apiOrigin = originOf(embedUrl),
        )

        loadDetails(ctx)
        // The frame origin is where the API lives; the embed host is the fallback.
        val bases = listOf(ctx.apiOrigin, originOf(embedUrl)).distinct()
        var last: Exception? = null
        for ((index, base) in bases.withIndex()) {
            ctx.apiOrigin = base
            try {
                return Result(play(ctx), ctx.title)
            } catch (e: CandidShinyUnsupportedHostException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "byse flow failed on ${CandidShinyConstants.hostOf(base)}", e)
                last = e
                if (index < bases.lastIndex) continue
            }
        }
        throw last ?: CandidShinyUnsupportedHostException(host)
    }

    // ---------------------------------------------------------------- flow

    private fun loadDetails(ctx: Session) {
        val host = CandidShinyConstants.hostOf(ctx.embedUrl)
        val body = runCatching {
            request(
                url = "${originOf(ctx.embedUrl)}/api/videos/${ctx.code}/embed/details",
                ctx = ctx,
                referer = ctx.embedUrl,
                origin = null,
            )
        }.getOrElse {
            Log.w(TAG, "details failed on $host: ${it.message}")
            return
        }
        ctx.title = body.optString("title").trim()
        val frame = body.optString("embed_frame_url").trim()
        if (frame.startsWith("http")) {
            ctx.frameUrl = frame
            ctx.apiOrigin = originOf(frame)
        }
        val direct = originOf(body.optString("direct_base_url").trim())
        val frameHost = CandidShinyConstants.hostOf(ctx.frameUrl).removePrefix("www.")
        // Same rule as the web player: only a direct subdomain of the frame domain is trusted.
        ctx.directOrigin = direct.takeIf {
            it.startsWith("https://") &&
                CandidShinyConstants.hostOf(it).substringAfter('.') == frameHost
        }
        Log.i(TAG, "details ok: frame=${CandidShinyConstants.hostOf(ctx.frameUrl)}")
    }

    private fun play(ctx: Session): List<CandidShinySource> {
        val host = CandidShinyConstants.hostOf(ctx.apiOrigin)
        val api = "${ctx.apiOrigin}/api/videos"

        val settings = runCatching {
            request("$api/${ctx.code}/embed/settings", ctx, ctx.frameUrl, null)
        }.getOrNull()
        if (settings?.optBoolean("premium_only", false) == true) {
            throw CandidShinyUnsupportedHostException(host, "premium-only video")
        }
        val captchaRequired = settings?.optBoolean("captcha_required", true) ?: true

        var lastError: Exception? = null
        repeat(ATTEMPTS) { attempt ->
            try {
                val access = attest(ctx, api)
                val fingerprint = access.fingerprint()
                val captchaToken = if (captchaRequired) solveCaptcha(ctx, api, fingerprint) else null

                val headers = LinkedHashMap<String, String>()
                if (!captchaToken.isNullOrBlank()) headers["X-Captcha-Token"] = captchaToken
                val payload = JSONObject().put("fingerprint", fingerprint)
                val root = directOrNull(ctx) { direct ->
                    directRequest(
                        url = "$direct/api/videos/${ctx.code}/embed/playback?pass=loader",
                        ctx = ctx,
                        headers = embedHeaders(ctx) + headers,
                        body = payload,
                    ).also { check(it.has("playback")) { "no playback data" } }
                } ?: request(
                    url = "$api/${ctx.code}/embed/playback",
                    ctx = ctx,
                    referer = ctx.frameUrl,
                    origin = ctx.apiOrigin,
                    json = payload,
                    extraHeaders = headers,
                )
                val playback = root.optJSONObject("playback")
                    ?: throw CandidShinyUnsupportedHostException(
                        host,
                        root.optString("error").ifBlank { "no playback data" },
                    )
                val decrypted = decrypt(host, playback)
                val sources = toSources(decrypted, "${ctx.apiOrigin}/")
                if (sources.isEmpty()) throw CandidShinyUnsupportedHostException(host)
                Log.i(TAG, "byse ok: ${sources.size} source(s), attempt ${attempt + 1}")
                return sources
            } catch (e: CandidShinyUnsupportedHostException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "byse attempt ${attempt + 1} failed: ${e.message}")
                lastError = e
                // A rejected device/captcha token is re-issued on the next round.
                if (e is CandidShinyHostException && e.httpCode in 400..499) keyPair = null
            }
        }
        throw lastError ?: CandidShinyUnsupportedHostException(host)
    }

    private fun attest(ctx: Session, api: String): Access {
        val pair = keyPair ?: newKeyPair().also { keyPair = it }
        val answer = directOrNull(ctx) { direct ->
            val started = System.currentTimeMillis()
            val challenge = directRequest("$direct/api/videos/access/challenge", ctx)
            val waited = System.currentTimeMillis() - started
            directRequest(
                url = "$direct/api/videos/access/attest?waited=$waited",
                ctx = ctx,
                headers = emptyMap(),
                body = attestBody(ctx, pair, challenge),
            ).also { check(it.optString("token").isNotBlank()) { "no token" } }
        } ?: run {
            val challenge = request(
                url = "$api/access/challenge",
                ctx = ctx,
                referer = ctx.frameUrl,
                origin = ctx.apiOrigin,
                embedHeaders = false,
                emptyPost = true,
            )
            request(
                url = "$api/access/attest",
                ctx = ctx,
                referer = ctx.frameUrl,
                origin = ctx.apiOrigin,
                embedHeaders = false,
                json = attestBody(ctx, pair, challenge),
            )
        }
        val token = answer.optString("token")
        if (token.isBlank()) {
            throw CandidShinyUnsupportedHostException(
                CandidShinyConstants.hostOf(ctx.apiOrigin),
                answer.optString("error").ifBlank { "device check rejected" },
            )
        }
        val access = Access(
            viewerId = answer.optString("viewer_id"),
            deviceId = answer.optString("device_id"),
            token = token,
            confidence = answer.optDouble("confidence", 0.0),
        )
        viewerId = access.viewerId
        deviceId = access.deviceId
        Log.i(TAG, "attest ok: confidence=${access.confidence}")
        return access
    }

    private fun attestBody(ctx: Session, pair: KeyPair, challenge: JSONObject): JSONObject {
        val challengeId = challenge.optString("challenge_id")
        val nonce = challenge.optString("nonce")
        if (challengeId.isBlank() || nonce.isBlank()) {
            throw CandidShinyUnsupportedHostException(
                CandidShinyConstants.hostOf(ctx.apiOrigin),
                "device check unavailable",
            )
        }
        return JSONObject()
            .put("purpose", "watch")
            .put("viewer_id", viewerId)
            .put("device_id", deviceId)
            .put("challenge_id", challengeId)
            .put("nonce", nonce)
            .put("signature", sign(pair, nonce))
            .put("public_key", publicJwk(pair))
            .put("client", clientInfo(ctx.userAgent))
            .put("storage", JSONObject())
            .put("attributes", JSONObject().put("entropy", "high"))
    }

    /** Runs [block] against the direct host; null means "use the frame origin instead". */
    private fun <T> directOrNull(ctx: Session, block: (String) -> T): T? {
        val direct = ctx.directOrigin ?: return null
        return runCatching { block(direct) }
            .onFailure {
                Log.w(TAG, "direct host failed, using the frame origin: ${it.message}")
                ctx.directOrigin = null
            }
            .getOrNull()
    }

    /** POST to the direct host. With a [body], it is wrapped in the text/plain envelope. */
    private fun directRequest(
        url: String,
        ctx: Session,
        headers: Map<String, String> = emptyMap(),
        body: JSONObject? = null,
    ): JSONObject {
        val envelope = body?.let {
            JSONObject().put("headers", JSONObject(headers)).put("body", it)
        }
        return request(
            url = url,
            ctx = ctx,
            referer = ctx.frameUrl,
            origin = ctx.apiOrigin,
            json = envelope,
            embedHeaders = false,
            emptyPost = envelope == null,
            contentType = TEXT_TYPE,
        )
    }

    private fun embedHeaders(ctx: Session): Map<String, String> = mapOf(
        "X-Embed-Origin" to ctx.parentHost,
        "X-Embed-Referer" to ctx.parentReferrer,
        "X-Embed-Parent" to ctx.embedUrl,
    )

    private fun solveCaptcha(ctx: Session, api: String, fingerprint: JSONObject): String {
        val host = CandidShinyConstants.hostOf(ctx.apiOrigin)
        val start = request(
            url = "$api/${ctx.code}/embed/captcha",
            ctx = ctx,
            referer = ctx.frameUrl,
            origin = ctx.apiOrigin,
            json = JSONObject().put("fingerprint", fingerprint),
        )
        val nonce = start.optString("pow_nonce")
        val powToken = start.optString("pow_token")
        if (nonce.isBlank() || powToken.isBlank()) {
            // Low-confidence devices get an image check instead; that cannot be automated.
            Log.w(TAG, "captcha did not return a proof of work: keys=${start.keys().asSequence().toList()}")
            throw CandidShinyUnsupportedHostException(host, "player asked for a manual check")
        }
        val difficulty = start.optInt("pow_difficulty", 12)
        val solution = BysePow.solve(nonce, difficulty, POW_BUDGET_MS)
            ?: throw CandidShinyUnsupportedHostException(host, "player check timed out")
        val verified = request(
            url = "$api/${ctx.code}/embed/captcha/verify",
            ctx = ctx,
            referer = ctx.frameUrl,
            origin = ctx.apiOrigin,
            json = JSONObject()
                .put("pow_token", powToken)
                .put("solution", solution)
                .put("fingerprint", fingerprint),
        )
        val token = verified.optString("token")
        if (verified.optString("status") != "ok" || token.isBlank()) {
            throw CandidShinyUnsupportedHostException(
                host,
                verified.optString("reason").ifBlank { "player check rejected" },
            )
        }
        return token
    }

    // ---------------------------------------------------------------- http

    /** Every request is a browser-like fetch; a non-2xx answer becomes a [CandidShinyHostException]. */
    private fun request(
        url: String,
        ctx: Session,
        referer: String,
        origin: String?,
        json: JSONObject? = null,
        extraHeaders: Map<String, String> = emptyMap(),
        embedHeaders: Boolean = true,
        emptyPost: Boolean = false,
        contentType: MediaType = JSON_TYPE,
    ): JSONObject {
        val host = CandidShinyConstants.hostOf(url)
        val builder = Request.Builder().url(url)
            .header("User-Agent", ctx.userAgent)
            .header("Accept", "*/*")
            .header("Referer", referer)
        if (origin != null) builder.header("Origin", origin)
        if (embedHeaders) {
            embedHeaders(ctx).forEach { (k, v) -> builder.header(k, v) }
        }
        extraHeaders.forEach { (k, v) -> builder.header(k, v) }
        when {
            json != null -> builder.post(json.toString().toByteArray().toRequestBody(contentType))
            emptyPost -> builder.post(ByteArray(0).toRequestBody(null))
        }
        val text = try {
            clientProvider().newCall(builder.build()).execute().use { resp ->
                val body = runCatching { resp.body.string() }.getOrDefault("")
                if (!resp.isSuccessful) {
                    val api = runCatching { JSONObject(body).optString("error") }.getOrDefault("")
                    throw CandidShinyHostException(host, resp.code, api)
                }
                body
            }
        } catch (e: CandidShinyHostException) {
            throw e
        } catch (e: IOException) {
            throw CandidShinyHostException(host, 0, e.message ?: e.javaClass.simpleName)
        }
        return runCatching { JSONObject(text) }.getOrElse {
            throw CandidShinyHostException(host, 0, "unexpected answer")
        }
    }

    private fun originOf(url: String): String {
        val u = runCatching { java.net.URI(url) }.getOrNull() ?: return ""
        val host = u.host ?: return ""
        val port = if (u.port > 0) ":${u.port}" else ""
        return "${u.scheme ?: "https"}://$host$port"
    }

    // ---------------------------------------------------------------- crypto

    private fun b64url(bytes: ByteArray): String =
        Base64.encodeToString(bytes, Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP)

    private fun b64urlDecode(value: String): ByteArray =
        Base64.decode(value, Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP)

    private fun newKeyPair(): KeyPair =
        KeyPairGenerator.getInstance("EC").apply { initialize(ECGenParameterSpec("secp256r1")) }
            .generateKeyPair()

    private fun fixed32(value: ByteArray): ByteArray {
        var start = 0
        while (start < value.size - 1 && value[start] == 0.toByte()) start++
        val trimmed = value.copyOfRange(start, value.size)
        require(trimmed.size <= 32) { "integer too large" }
        return ByteArray(32).also { trimmed.copyInto(it, 32 - trimmed.size) }
    }

    private fun publicJwk(pair: KeyPair): JSONObject {
        val point = (pair.public as ECPublicKey).w
        return JSONObject()
            .put("crv", "P-256")
            .put("ext", true)
            .put("key_ops", JSONArray().put("verify"))
            .put("kty", "EC")
            .put("x", b64url(fixed32(point.affineX.toByteArray())))
            .put("y", b64url(fixed32(point.affineY.toByteArray())))
    }

    /** ECDSA P-256 / SHA-256 over the UTF-8 nonce, as the raw 64 byte `r || s` WebCrypto form. */
    private fun sign(pair: KeyPair, message: String): String {
        val der = Signature.getInstance("SHA256withECDSA").run {
            initSign(pair.private)
            update(message.toByteArray(Charsets.UTF_8))
            sign()
        }
        return b64url(derToRaw(der))
    }

    private fun derToRaw(der: ByteArray): ByteArray {
        var i = 2
        if (der[1].toInt() and 0x80 != 0) i = 2 + (der[1].toInt() and 0x7f)
        require(der[i] == 0x02.toByte()) { "bad signature" }
        val rLen = der[i + 1].toInt() and 0xff
        val r = der.copyOfRange(i + 2, i + 2 + rLen)
        i += 2 + rLen
        require(der[i] == 0x02.toByte()) { "bad signature" }
        val sLen = der[i + 1].toInt() and 0xff
        val s = der.copyOfRange(i + 2, i + 2 + sLen)
        return fixed32(r) + fixed32(s)
    }

    private fun decrypt(host: String, playback: JSONObject): JSONObject {
        val partsJson = playback.optJSONArray("key_parts")
            ?: throw CandidShinyUnsupportedHostException(host)
        val parts = List(partsJson.length()) { partsJson.optString(it) }
        val version = playback.opt("version")?.toString()?.trim()?.toIntOrNull()
        val picked = if (version != null && version in 1..20) {
            val b = 31 - version
            if (version in 1..parts.size && b in 1..parts.size) {
                listOf(parts[version - 1], parts[b - 1])
            } else {
                parts
            }
        } else {
            parts
        }.filter { it.isNotEmpty() }
        val key = picked.map(::b64urlDecode).fold(ByteArray(0)) { acc, bytes -> acc + bytes }
        val iv = b64urlDecode(playback.getString("iv"))
        val payload = b64urlDecode(playback.getString("payload"))
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(128, iv))
        return JSONObject(String(cipher.doFinal(payload), Charsets.UTF_8))
    }

    // ---------------------------------------------------------------- sources

    private fun toSources(decrypted: JSONObject, referer: String): List<CandidShinySource> {
        val array = decrypted.optJSONArray("sources") ?: return emptyList()
        val list = ArrayList<CandidShinySource>()
        for (i in 0 until array.length()) {
            val s = array.optJSONObject(i) ?: continue
            val url = s.optString("url").replace("\\/", "/")
            if (!url.startsWith("http") || CandidShinyConstants.isIgnoredMediaHost(url)) continue
            val height = s.optInt("height", 0).takeIf { it > 0 }
                ?: Regex("""(\d{3,4})\s*p""", RegexOption.IGNORE_CASE)
                    .find(s.optString("label"))?.groupValues?.get(1)?.toIntOrNull()
                ?: 0
            val label = when {
                height > 0 -> "${height}p"
                s.optString("label").isNotBlank() -> s.optString("label")
                else -> "Source ${list.size + 1}"
            }
            list += CandidShinySource(label = label, url = url, height = height, referer = referer)
        }
        // One adaptive master playlist listed once per quality: offer it once and let HLS choose.
        if (list.size > 1 && list.map { it.url }.distinct().size == 1) {
            val best = list.maxBy { it.height }
            return listOf(best.copy(label = "Auto"))
        }
        return list.distinctBy { it.label }.sortedByDescending { it.height }
    }

    // ---------------------------------------------------------------- device description

    private fun userAgent(): String = runCatching {
        WebSettings.getDefaultUserAgent(applicationContext)
    }.getOrDefault(FALLBACK_UA)

    private fun hash(name: String): String {
        val seed = "byse|$name|${Build.FINGERPRINT}|${Build.MODEL}|${Build.BOARD}"
        return b64url(MessageDigest.getInstance("SHA-256").digest(seed.toByteArray()))
    }

    private fun clientInfo(ua: String): JSONObject {
        val metrics = applicationContext.resources.displayMetrics
        val density = metrics.density.takeIf { it > 0f } ?: 1f
        val chrome = Regex("""Chrome/(\d+(?:\.\d+){0,3})""").find(ua)?.groupValues?.get(1)
            ?: "120.0.0.0"
        val locale = Locale.getDefault().toLanguageTag()
        val languages = JSONArray().put(locale)
        if (!locale.startsWith("en")) languages.put("en-US")
        val memory = (applicationContext.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager)
            ?.let { am -> ActivityManager.MemoryInfo().also(am::getMemoryInfo).totalMem }
            ?.let { it / (1024.0 * 1024.0 * 1024.0) } ?: 4.0
        val deviceMemory = listOf(0.25, 0.5, 1.0, 2.0, 4.0, 8.0).lastOrNull { it <= memory + 0.5 } ?: 4.0
        return JSONObject()
            .put("user_agent", ua)
            .put("architecture", "arm")
            .put("bitness", "64")
            .put("platform", "Android")
            .put("platform_version", "${Build.VERSION.RELEASE}.0.0")
            .put("model", Build.MODEL)
            .put("ua_full_version", chrome)
            .put(
                "brand_full_versions",
                JSONArray()
                    .put(JSONObject().put("brand", "Google Chrome").put("version", chrome))
                    .put(JSONObject().put("brand", "Not/A)Brand").put("version", "8.0.0.0"))
                    .put(JSONObject().put("brand", "Chromium").put("version", chrome)),
            )
            .put("pixel_ratio", density.toDouble())
            .put("screen_width", (metrics.widthPixels / density).toInt())
            .put("screen_height", (metrics.heightPixels / density).toInt())
            .put("color_depth", 24)
            .put("languages", languages)
            .put("timezone", TimeZone.getDefault().id)
            .put("hardware_concurrency", Runtime.getRuntime().availableProcessors().coerceAtLeast(2))
            .put("device_memory", deviceMemory)
            .put("touch_points", 5)
            .put("webgl_vendor", "ARM")
            .put("webgl_renderer", "Mali-G52 MC2")
            .put("canvas_hash", hash("canvas"))
            .put("audio_hash", hash("audio"))
            .put("webgl_params_hash", hash("webgl"))
            .put("fonts_hash", hash("fonts"))
            .put("codecs_hash", hash("codecs"))
            .put("media_devices", "ai1ao1vi1")
            .put("pointer_type", "coarse,hover,touch")
            .put(
                "extra",
                JSONObject().put("vendor", "Google Inc.").put("appVersion", ua.removePrefix("Mozilla/")),
            )
    }

    companion object {
        private const val TAG = "CandidShinyByse"
        private const val ATTEMPTS = 2
        private const val POW_BUDGET_MS = 30_000L
        private val JSON_TYPE = "application/json".toMediaType()
        private val TEXT_TYPE = "text/plain".toMediaType()
        private const val FALLBACK_UA =
            "Mozilla/5.0 (Linux; Android 10; K) AppleWebKit/537.36 (KHTML, like Gecko) " +
                "Chrome/120.0.0.0 Mobile Safari/537.36"
    }
}

/**
 * The player's "sha256-leading-zero-bits" check. Despite the label the hash is a small custom
 * ChaCha-style mixer (see the player's `pow` chunk): feed the bytes of `"{nonce}:{counter}"`,
 * count the leading zero bits of the 8 word result, and return the first counter that reaches
 * `difficulty` bits. All arithmetic is unsigned 32 bit, which is plain wrapping `Int` math.
 */
internal object BysePow {
    private const val SIZE = 512
    private const val MASK = SIZE - 1
    private const val MIX_A = 2654435761L
    private const val MIX_B = 2246822519L
    private val A = MIX_A.toInt()
    private val B = MIX_B.toInt()

    private fun rotl(value: Int, bits: Int): Int = Integer.rotateLeft(value, bits)

    private fun quarter(t: IntArray) {
        t[0] += t[1]; t[3] = rotl(t[3] xor t[0], 16)
        t[2] += t[3]; t[1] = rotl(t[1] xor t[2], 12)
        t[0] += t[1]; t[3] = rotl(t[3] xor t[0], 8)
        t[2] += t[3]; t[1] = rotl(t[1] xor t[2], 7)
    }

    fun hash(input: IntArray): IntArray {
        val e = intArrayOf(
            1779033703,
            3144134277L.toInt(),
            1013904242,
            2773480762L.toInt(),
        )
        for (v in input) {
            e[0] += v
            e[0] = rotl(e[0], 7)
            quarter(e)
        }
        repeat(8) { quarter(e) }
        val r = IntArray(SIZE)
        for (i in 0 until SIZE) {
            quarter(e)
            r[i] = e[0] xor e[2]
        }
        repeat(2) {
            for (s in 0 until SIZE) {
                val a = r[s] and MASK
                var c = r[s] + r[a]
                c = rotl(c, 13)
                c = c xor (r[(s + 1) and MASK] * A)
                r[s] = c
                e[0] = e[0] xor c
                quarter(e)
            }
        }
        val out = IntArray(8)
        val chunk = SIZE / 8
        for (i in 0 until 8) {
            quarter(e)
            var s = e[0]
            val base = i * chunk
            for (c in 0 until chunk) {
                val d = r[base + c]
                s += d
                s = rotl(s, 5)
                s = s xor (d * B)
            }
            out[i] = s xor e[2]
        }
        return out
    }

    fun leadingZeroBits(words: IntArray): Int {
        var total = 0
        for (w in words) {
            if (w == 0) {
                total += 32
                continue
            }
            return total + Integer.numberOfLeadingZeros(w)
        }
        return total
    }

    fun solve(nonce: String, difficulty: Int, budgetMs: Long): String? {
        if (difficulty <= 0) return "0"
        val prefix = "$nonce:"
        val deadline = System.currentTimeMillis() + budgetMs
        var counter = 0L
        while (true) {
            val text = prefix + counter
            val bytes = IntArray(text.length) { text[it].code and 0xff }
            if (leadingZeroBits(hash(bytes)) >= difficulty) return counter.toString()
            counter++
            if ((counter and 0x3ffL) == 0L && System.currentTimeMillis() > deadline) return null
        }
    }
}
