package com.yenaly.han1meviewer.extensions

import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import java.net.URI
import java.security.MessageDigest
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec

/* Pure Kotlin helpers (no Android types) so they can be unit tested on the JVM. */

val ParkJson = Json { ignoreUnknownKeys = true }

fun JsonElement?.obj(): JsonObject? = this as? JsonObject
fun JsonElement?.arr(): List<JsonElement> = (this as? JsonArray).orEmpty()
fun JsonElement?.text(): String = (this as? JsonPrimitive)?.contentOrNull.orEmpty()
fun JsonObject?.str(key: String): String = this?.get(key).text()
fun JsonObject?.obj(key: String): JsonObject? = this?.get(key).obj()
fun JsonObject?.arr(key: String): List<JsonElement> = this?.get(key).arr()
fun JsonObject?.objects(key: String): List<JsonObject> = arr(key).mapNotNull { it.obj() }
fun JsonObject?.flag(key: String): Boolean = (this?.get(key) as? JsonPrimitive)?.booleanOrNull == true
fun JsonObject?.strings(key: String): List<String> = arr(key).map { it.text() }.filter { it.isNotBlank() }
fun JsonObject?.stringMap(key: String): Map<String, String> =
    obj(key)?.mapValues { it.value.text() }.orEmpty()

private val HAN = Regex("\\p{script=Han}")

/** The English text if known; a name still in Chinese falls back to the extension key. */
internal fun ExtensionSource.displayName(english: Map<String, String> = emptyMap()) =
    english[name] ?: if (HAN.containsMatchIn(name)) key.replaceFirstChar { it.uppercase() } else name

data class ExtensionSource(
    val key: String,
    val name: String,
    val version: String,
    val file: String,
    val description: String = "",
    val sha256: String = "",
    val url: String = "",
    val category: String = "",
) {
    fun toJson() = JsonObject(
        mapOf(
            "key" to key, "name" to name, "version" to version, "file" to file,
            "description" to description, "sha256" to sha256, "url" to url, "category" to category,
        ).mapValues { JsonPrimitive(it.value) },
    )

    companion object {
        fun fromJson(o: JsonObject) = ExtensionSource(
            o.str("key"), o.str("name"), o.str("version"), o.str("file"),
            o.str("description"), o.str("sha256"), o.str("url"), o.str("category"),
        )
    }
}

object ExtensionIndex {
    private val KEY = Regex("[A-Za-z0-9_-]{1,100}")

    fun isValidKey(key: String) = KEY.matches(key) && key != "_app"

    /** Accepts raw.githubusercontent.com URLs and converts github.com blob URLs. */
    fun rawGithubUrl(value: String): String {
        val uri = URI(value.trim())
        require(uri.scheme == "https" && uri.userInfo == null && uri.port == -1) { "HTTPS GitHub URL required" }
        if (uri.host == "raw.githubusercontent.com") return uri.toString()
        val parts = uri.path.orEmpty().trim('/').split('/')
        require(uri.host == "github.com" && parts.size >= 5 && parts[2] == "blob") { "HTTPS GitHub URL required" }
        val path = (parts.take(2) + parts.drop(3)).joinToString("/")
        return URI("https", "raw.githubusercontent.com", "/$path", null).toASCIIString()
    }

    /** Only the fields named here are read from an index entry. Bad entries are skipped. */
    fun parse(body: String, indexUrl: String): List<ExtensionSource> {
        val root = requireNotNull(ParkJson.parseToJsonElement(body).obj()) { "index.json is not an object" }
        require((root["apiVersion"] as? JsonPrimitive)?.intOrNull == 2) { "Unsupported index apiVersion" }
        val base = URI(rawGithubUrl(indexUrl))
        return root.objects("sources").mapNotNull { o ->
            runCatching {
                val key = o.str("key")
                require(isValidKey(key))
                val file = o.str("file")
                require(file.isNotBlank() && file.split('/').none { it == ".." } && !file.startsWith("/"))
                val url = rawGithubUrl(if ("://" in file) file else base.resolve(file).toString())
                ExtensionSource(
                    key, o.str("name").ifBlank { key }, o.str("version"), file,
                    o.str("description"), o.str("sha256"), url, o.str("category"),
                )
            }.getOrNull()
        }.distinctBy { it.key }
    }

    fun compareVersions(a: String, b: String): Int {
        val x = a.split('.').map { it.toIntOrNull() ?: 0 }
        val y = b.split('.').map { it.toIntOrNull() ?: 0 }
        for (i in 0 until maxOf(x.size, y.size)) {
            val c = (x.getOrElse(i) { 0 }).compareTo(y.getOrElse(i) { 0 })
            if (c != 0) return c
        }
        return 0
    }

    fun sha256(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
}

object UrlPolicy {
    // Underscores occur in real CDN host names. The last label must be a name, so IP addresses never match.
    private val HOST = Regex("^(?:[a-z0-9_](?:[a-z0-9_-]*[a-z0-9_])?\\.)+(?:[a-z]{2,}|xn--[a-z0-9-]+)$")
    private val PRIVATE = setOf("local", "localhost", "internal", "test", "invalid")

    /**
     * A public HTTPS host on the default port, without credentials. DNS results are checked separately.
     * Parsed like a browser does: signed media addresses often hold characters `java.net.URI` rejects.
     */
    fun isPublicHttps(url: String): Boolean {
        val u = url.toHttpUrlOrNull() ?: return false
        return u.isHttps && u.username.isEmpty() && u.password.isEmpty() && u.port == 443 &&
            HOST.matches(u.host) && u.host.substringAfterLast('.') !in PRIVATE
    }

    /** A domain covers its subdomains; `*.zone` covers exactly one label below the zone. */
    fun hostIn(host: String, domains: Collection<String>): Boolean {
        val h = host.lowercase().trimEnd('.')
        return domains.any {
            val d = it.lowercase().trimEnd('.')
            if (d.startsWith("*.")) {
                val zone = d.substring(1)
                h.length > zone.length && h.endsWith(zone) && '.' !in h.dropLast(zone.length)
            } else d.isNotBlank() && (h == d || h.endsWith(".$d"))
        }
    }

    /** Declared domains, or the hosts of the manifest's own addresses when none are declared. */
    fun declaredDomains(manifest: JsonObject): List<String> {
        val declared = manifest.strings("domains")
        if (declared.isNotEmpty()) return declared
        val account = manifest.obj("account")
        return listOf(
            manifest.str("homepage"), manifest.obj("network").str("origin"),
            account.str("cookieUrl"), account.str("loginUrl"),
        ).mapNotNull { runCatching { URI(it).host?.lowercase() }.getOrNull() }.distinct()
    }
}

object ImageCodec {
    fun isImage(b: ByteArray): Boolean {
        fun at(offset: Int, s: String) = b.size >= offset + s.length &&
            s.indices.all { b[offset + it] == s[it].code.toByte() }
        return (b.size > 8 && b[0] == 0x89.toByte() && at(1, "PNG")) ||
            (b.size > 3 && b[0] == 0xFF.toByte() && b[1] == 0xD8.toByte()) ||
            at(0, "GIF8") || (at(0, "RIFF") && at(8, "WEBP")) || at(4, "ftyp")
    }

    /** Implements the three `imageDecrypt` types of the source contract. */
    fun decrypt(input: ByteArray, spec: JsonObject?): ByteArray {
        if (spec == null || isImage(input)) return input
        return when (spec.str("type")) {
            "aes-cbc" -> Cipher.getInstance("AES/CBC/PKCS5Padding").run {
                init(
                    Cipher.DECRYPT_MODE, SecretKeySpec(spec.str("key").toByteArray(), "AES"),
                    IvParameterSpec(spec.str("iv").toByteArray()),
                )
                doFinal(input)
            }

            "xor" -> {
                val key = spec.str("key").toByteArray()
                require(key.isNotEmpty())
                val data = Base64.getMimeDecoder().decode(String(input).filterNot { it.isWhitespace() })
                ByteArray(data.size) { (data[it].toInt() xor key[it % key.size].toInt()).toByte() }
            }

            "base-envelope" -> {
                val parts = String(input).trim().split(':')
                require(parts.size == 4 && parts[0] == "base")
                val key = MessageDigest.getInstance("SHA-256").digest(parts[1].toByteArray())
                Cipher.getInstance("AES/ECB/PKCS5Padding").run {
                    init(Cipher.DECRYPT_MODE, SecretKeySpec(key, "AES"))
                    doFinal(Base64.getUrlDecoder().decode(parts[3].trimEnd('=').replace('+', '-').replace('/', '_')))
                }
            }

            else -> input
        }
    }

    data class Strip(val sourceY: Int, val targetY: Int, val height: Int)

    /** `unscramble-strips` geometry, identical to the upstream web client. */
    fun strips(height: Int, segments: Int): List<Strip> {
        require(segments in 1..height)
        val base = height / segments
        val rest = height % segments
        return List(segments) { i ->
            Strip(
                sourceY = height - base * (i + 1) - rest,
                targetY = base * i + if (i == 0) 0 else rest,
                height = base + if (i == 0) rest else 0,
            )
        }
    }
}
