package com.yenaly.han1meviewer.SitesHub.XXXParodyHD.data.remote

import android.util.Base64
import android.util.Log
import com.yenaly.han1meviewer.SitesHub.XXXParodyHD.data.model.XXXParodyHDSource

import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.math.BigInteger
import java.security.KeyFactory
import java.security.KeyPairGenerator
import java.security.interfaces.ECPublicKey
import java.security.spec.ECGenParameterSpec
import java.security.spec.ECPoint
import java.security.spec.ECPublicKeySpec
import java.util.concurrent.ConcurrentHashMap
import javax.crypto.Cipher
import javax.crypto.KeyAgreement
import javax.crypto.Mac
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * Cookies the PeePlayer host hands out (`ps_krak`). Its segment CDN wants them back, and the
 * shared OkHttp client has no jar for third-party hosts, so they are kept here and re-attached by
 * the player's HTTP interceptor.
 */
object PeePlayerSession {
    private val cookies = ConcurrentHashMap<String, ConcurrentHashMap<String, String>>()

    fun remember(host: String, setCookieHeaders: List<String>) {
        if (setCookieHeaders.isEmpty()) return
        val jar = cookies.getOrPut(host.lowercase()) { ConcurrentHashMap() }
        setCookieHeaders.forEach { header ->
            val pair = header.substringBefore(';').trim()
            val name = pair.substringBefore('=', "").trim()
            val value = pair.substringAfter('=', "").trim()
            if (name.isNotEmpty()) jar[name] = value
        }
    }

    fun cookieHeader(host: String): String? {
        val h = host.lowercase()
        val jar = cookies[h] ?: return null
        if (jar.isEmpty()) return null
        return jar.entries.joinToString("; ") { "${it.key}=${it.value}" }
    }
}

/**
 * PeePlayer (peeplayer.com / PeeStream) embeds. The page does not expose a stream URL: it builds
 * an HLS playlist in JavaScript out of segment durations, and every segment is AES-128-CBC with
 * the segment index as IV (which is exactly HLS's default IV). The key comes from an ECDH
 * handshake with `peestream.com/kx`. We do the same handshake and hand ExoPlayer a standard,
 * self-contained AES-128 playlist (as a `data:` URI) pointing at the real segment URLs.
 */
class XXXParodyHDHostException(
    val host: String,
    val httpCode: Int = 0,
    val detail: String = "",
) : IOException("$host HTTP $httpCode $detail".trim())

private fun hostOf(url: String): String =
    runCatching { java.net.URI(url).host }.getOrNull().orEmpty().lowercase().removePrefix("www.")

/** PeePlayer / PeeStream handshake shared with other sites. */
class XXXParodyHDPeePlayer(private val clientProvider: () -> OkHttpClient) {

    class PlayerResult(val sources: List<XXXParodyHDSource>)

    fun resolve(embedUrl: String, pageUrl: String, firstHtml: String? = null): PlayerResult {
        val host = hostOf(embedUrl)
        var html = firstHtml.orEmpty()
        var attempt = 0
        while (true) {
            if (html.isBlank() || !isReady(html)) {
                html = fetchPage(embedUrl, pageUrl)
            }
            if (isReady(html)) break
            if (attempt >= PLACEHOLDER_RETRIES) {
                throw XXXParodyHDHostException(
                    host = host,
                    detail = "the host is still preparing this video, try again in a minute",
                )
            }
            attempt++
            Log.i(TAG, "peeplayer placeholder, retry $attempt")
            Thread.sleep(PLACEHOLDER_WAIT_MS)
            html = ""
        }

        val origin = originOf(embedUrl)
        val msg = MSG_REGEX.find(html)?.groupValues?.get(1)
            ?: throw XXXParodyHDHostException(host = host, detail = "player page has no video id")
        val kart = KART_REGEX.find(html)?.groupValues?.get(1)
            ?: throw XXXParodyHDHostException(host = host, detail = "player page has no key ticket")
        val nonce = NONCE_REGEX.find(html)?.groupValues?.get(1)
            ?: kart.split('.').getOrNull(2).orEmpty()
        val kxHosts = LinkedHashSet<String>()
        KX_HOST_REGEX.find(html)?.groupValues?.get(1)?.let { kxHosts += it.trimEnd('/') }
        kxHosts += origin.trimEnd('/')

        val videoDurs = parseDurations(VID_DURS_REGEX.find(html)?.groupValues?.get(1).orEmpty())
        if (videoDurs.isEmpty()) {
            throw XXXParodyHDHostException(host = host, detail = "player page has no segment list")
        }
        val videoTd = VID_TD_REGEX.find(html)?.groupValues?.get(1)?.toIntOrNull() ?: 6
        val auds = parseAuds(html)
        val strimBase = STRIM_BASE_REGEX.find(html)?.groupValues?.get(1)?.trimEnd('/') ?: origin.trimEnd('/')
        val title = TITLE_REGEX.find(html)?.groupValues?.get(1).orEmpty()

        val key = fetchKey(kxHosts.toList(), msg, kart, nonce, origin, host)
        val keyUri = "data:application/octet-stream;base64," +
            Base64.encodeToString(key, Base64.NO_WRAP)

        val segBase = "${origin.trimEnd('/')}/b/$msg"
        val videoPlaylist = mediaPlaylist(videoDurs, videoTd, keyUri) { i ->
            "$segBase/seg${i.toString().padStart(5, '0')}.ts"
        }

        val hasAud = auds.size > 1 || (auds.size == 1 && auds[0].id.isNotEmpty())
        val master = if (!hasAud) {
            videoPlaylist
        } else {
            val defaultIndex = auds.indexOfFirst { it.lang.equals("en", true) }.takeIf { it >= 0 } ?: 0
            val sb = StringBuilder("#EXTM3U\n#EXT-X-VERSION:3\n")
            auds.forEachIndexed { index, a ->
                val flag = if (index == defaultIndex) "YES" else "NO"
                sb.append("#EXT-X-MEDIA:TYPE=AUDIO,GROUP-ID=\"aud\",NAME=\"")
                    .append(a.label.replace('"', '\''))
                    .append("\",LANGUAGE=\"").append(a.lang.ifBlank { "und" })
                    .append("\",DEFAULT=").append(flag)
                    .append(",AUTOSELECT=").append(flag)
                if (a.id.isNotEmpty() && a.durs.isNotEmpty()) {
                    val audioBase = if (a.tg) {
                        "$segBase/${a.id}"
                    } else {
                        "$strimBase/aud/$msg" + if (a.id == "eng") "" else "/${a.id}"
                    }
                    val pl = mediaPlaylist(a.durs, a.td, keyUri) { i ->
                        "$audioBase/seg${i.toString().padStart(5, '0')}.ts"
                    }
                    sb.append(",URI=\"").append(dataUri(pl)).append('"')
                }
                sb.append('\n')
            }
            sb.append("#EXT-X-STREAM-INF:BANDWIDTH=4500000,AUDIO=\"aud\"\n")
            sb.append(dataUri(videoPlaylist)).append('\n')
            sb.toString()
        }

        val source = XXXParodyHDSource(
            label = "PeeStream",
            url = dataUri(master),
            height = 0,
            referer = embedUrl,
        )
        return PlayerResult(listOf(source))
    }

    private fun isReady(html: String): Boolean =
        html.contains("var MSG_ID") && html.contains("VID_DURS")

    private fun fetchPage(url: String, pageUrl: String): String {
        val host = hostOf(url)
        val builder = Request.Builder().url(url)
            .header("Referer", pageUrl)
            .header("Accept", "text/html,application/xhtml+xml,*/*;q=0.8")
            .header("Accept-Language", "en-US,en;q=0.9")
        PeePlayerSession.cookieHeader(host)?.let { builder.header("Cookie", it) }
        try {
            clientProvider().newCall(builder.build()).execute().use { resp ->
                PeePlayerSession.remember(host, resp.headers("Set-Cookie"))
                val body = runCatching { resp.body.string() }.getOrDefault("")
                if (!resp.isSuccessful) throw XXXParodyHDHostException(host, resp.code)
                return body
            }
        } catch (e: XXXParodyHDHostException) {
            throw e
        } catch (e: IOException) {
            throw XXXParodyHDHostException(host, 0, e.message ?: e.javaClass.simpleName)
        }
    }

    private fun fetchKey(
        kxHosts: List<String>,
        msg: String,
        kart: String,
        nonce: String,
        origin: String,
        host: String,
    ): ByteArray {
        var last = "key exchange failed"
        for (kx in kxHosts) {
            try {
                return exchange(kx, msg, kart, nonce, origin)
            } catch (e: XXXParodyHDHostException) {
                last = "key server ${e.host} HTTP ${e.httpCode}"
            } catch (e: Exception) {
                Log.w(TAG, "kx failed on ${kx.substringAfter("://")}", e)
                last = "key exchange failed (${e.message ?: e.javaClass.simpleName})"
            }
        }
        throw XXXParodyHDHostException(host = host, detail = last)
    }

    private fun exchange(kxHost: String, msg: String, kart: String, nonce: String, origin: String): ByteArray {
        val generator = KeyPairGenerator.getInstance("EC")
        generator.initialize(ECGenParameterSpec("secp256r1"))
        val pair = generator.generateKeyPair()
        val pub = pair.public as ECPublicKey
        val rawPub = byteArrayOf(4) + fixed32(pub.w.affineX) + fixed32(pub.w.affineY)

        val body = JSONObject()
            .put("m", msg.toLongOrNull() ?: msg)
            .put("k", kart)
            .put("p", Base64.encodeToString(rawPub, Base64.NO_WRAP))
            .toString()
        val request = Request.Builder()
            .url("$kxHost/kx")
            .header("Origin", origin.trimEnd('/'))
            .header("Referer", origin)
            .header("Accept", "*/*")
            .post(body.toRequestBody("text/plain".toMediaType()))
            .build()
        val json = clientProvider().newCall(request).execute().use { resp ->
            val text = runCatching { resp.body.string() }.getOrDefault("")
            if (!resp.isSuccessful) {
                throw XXXParodyHDHostException(hostOf(kxHost), resp.code)
            }
            JSONObject(text)
        }

        val serverRaw = Base64.decode(json.getString("s"), Base64.DEFAULT)
        require(serverRaw.size == 65 && serverRaw[0].toInt() == 4) { "bad server key" }
        val point = ECPoint(
            BigInteger(1, serverRaw.copyOfRange(1, 33)),
            BigInteger(1, serverRaw.copyOfRange(33, 65)),
        )
        val serverKey = KeyFactory.getInstance("EC").generatePublic(ECPublicKeySpec(point, pub.params))
        val agreement = KeyAgreement.getInstance("ECDH")
        agreement.init(pair.private)
        agreement.doPhase(serverKey, true)
        val shared = agreement.generateSecret()

        val info = "pp-kx-v1|$msg".toByteArray(Charsets.UTF_8)
        val salt = hexToBytes(nonce)
        val prk = hmac(salt, shared)
        val wrapKey = hmac(prk, info + byteArrayOf(1))

        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(
            Cipher.DECRYPT_MODE,
            SecretKeySpec(wrapKey, "AES"),
            GCMParameterSpec(128, Base64.decode(json.getString("i"), Base64.DEFAULT)),
        )
        cipher.updateAAD(info)
        val key = cipher.doFinal(Base64.decode(json.getString("c"), Base64.DEFAULT))
        require(key.size == 16) { "unexpected key length ${key.size}" }
        return key
    }

    private fun hmac(key: ByteArray, data: ByteArray): ByteArray {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(if (key.isEmpty()) ByteArray(32) else key, "HmacSHA256"))
        return mac.doFinal(data)
    }

    private fun fixed32(value: BigInteger): ByteArray {
        val raw = value.toByteArray()
        return when {
            raw.size == 32 -> raw
            raw.size > 32 -> raw.copyOfRange(raw.size - 32, raw.size)
            else -> ByteArray(32 - raw.size) + raw
        }
    }

    private fun hexToBytes(hex: String): ByteArray {
        val clean = hex.trim()
        if (clean.length % 2 != 0) return ByteArray(0)
        return ByteArray(clean.length / 2) { clean.substring(it * 2, it * 2 + 2).toInt(16).toByte() }
    }

    private class Audio(
        val id: String,
        val label: String,
        val lang: String,
        val durs: List<String>,
        val td: Int,
        val tg: Boolean,
    )

    private fun parseAuds(html: String): List<Audio> {
        val raw = AUDS_REGEX.find(html)?.groupValues?.get(1) ?: return emptyList()
        val array = runCatching { JSONArray(raw) }.getOrNull() ?: return emptyList()
        return (0 until array.length()).mapNotNull { i ->
            val o = array.optJSONObject(i) ?: return@mapNotNull null
            val durs = o.optJSONArray("durs")
            Audio(
                id = o.optString("id"),
                label = o.optString("label").ifBlank { o.optString("lang") }.ifBlank { "Audio ${i + 1}" },
                lang = o.optString("lang"),
                durs = if (durs == null) emptyList() else (0 until durs.length()).map { durs.optString(it) },
                td = o.optInt("td", 8),
                tg = o.optBoolean("tg", false),
            )
        }
    }

    private fun parseDurations(raw: String): List<String> =
        raw.split(',').map { it.trim() }.filter { it.isNotEmpty() && it.toDoubleOrNull() != null }

    private fun mediaPlaylist(
        durs: List<String>,
        td: Int,
        keyUri: String,
        urlFor: (Int) -> String,
    ): String {
        val sb = StringBuilder()
        sb.append("#EXTM3U\n#EXT-X-VERSION:3\n#EXT-X-TARGETDURATION:").append(td)
        sb.append("\n#EXT-X-MEDIA-SEQUENCE:0\n#EXT-X-PLAYLIST-TYPE:VOD\n")
        sb.append("#EXT-X-KEY:METHOD=AES-128,URI=\"").append(keyUri).append("\"\n")
        durs.forEachIndexed { i, d ->
            sb.append("#EXTINF:").append(d).append(",\n").append(urlFor(i)).append('\n')
        }
        sb.append("#EXT-X-ENDLIST\n")
        return sb.toString()
    }

    private fun dataUri(playlist: String): String =
        "data:application/vnd.apple.mpegurl;base64," +
            Base64.encodeToString(playlist.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)

    private fun originOf(url: String): String {
        val u = runCatching { java.net.URI(url) }.getOrNull() ?: return ""
        val host = u.host ?: return ""
        return "${u.scheme ?: "https"}://$host/"
    }

    companion object {
        private const val TAG = "XXXParodyHDPeePlayer"
        private const val PLACEHOLDER_RETRIES = 3
        private const val PLACEHOLDER_WAIT_MS = 10_000L

        private val MSG_REGEX = Regex("""var\s+MSG_ID\s*=\s*(\d+)""")
        private val KART_REGEX = Regex("""KART\s*=\s*"([^"]+)"""")
        private val NONCE_REGEX = Regex("""NONCE\s*=\s*"([0-9a-fA-F]+)"""")
        private val KX_HOST_REGEX = Regex("""HOSTOVI\s*=\s*\[\s*"([^"]+)"""")
        private val VID_DURS_REGEX = Regex("""var\s+VID_DURS\s*=\s*\[([^\]]*)\]""")
        private val VID_TD_REGEX = Regex("""var\s+VID_TD\s*=\s*(\d+)""")
        private val AUDS_REGEX = Regex("""var\s+AUDS\s*=\s*(\[.*?\]);""")
        private val STRIM_BASE_REGEX = Regex("""var\s+STRIM_BASE\s*=\s*"([^"]+)"""")
        private val TITLE_REGEX = Regex("""var\s+INFO_TITLE\s*=\s*"([^"]*)"""")
    }
}
