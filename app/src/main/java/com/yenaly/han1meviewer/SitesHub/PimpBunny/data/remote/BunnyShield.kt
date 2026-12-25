package com.yenaly.han1meviewer.SitesHub.PimpBunny.data.remote

import okhttp3.Interceptor
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import org.bouncycastle.crypto.generators.Argon2BytesGenerator
import org.bouncycastle.crypto.params.Argon2Parameters
import java.io.IOException

/** Adds the age-gate cookie after the cookie jar has written its own header. */
internal object AgeCookieInterceptor : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val cookie = request.header("Cookie")
        val age = "is_age_ok=1; ageVerified=true"
        val value = if (cookie.isNullOrBlank()) age else "$cookie; $age"
        return chain.proceed(request.newBuilder().header("Cookie", value).build())
    }
}

/** Solves the Bunny Shield proof-of-work page and repeats the blocked request. */
internal class BunnyShieldInterceptor : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val response = chain.proceed(request)
        if (request.method != "GET") return response
        val pow = powOf(response) ?: return response
        response.close()
        synchronized(this) {
            // Another request may have passed the check while this one was waiting.
            val retry = chain.proceed(request)
            val freshPow = powOf(retry) ?: return retry
            retry.close()
            verify(chain, request, freshPow.ifBlank { pow })
        }
        return chain.proceed(request)
    }

    private fun powOf(response: Response): String? {
        val type = response.header("Content-Type").orEmpty()
        if (response.code != 403 && !type.contains("text/html", ignoreCase = true)) return null
        val body = response.peekBody(PEEK_LIMIT).string()
        return POW.find(body)?.groupValues?.get(1)
    }

    private fun verify(chain: Interceptor.Chain, original: Request, pow: String) {
        val answer = solve(pow) ?: throw IOException("Bunny Shield check could not be solved")
        val url = original.url.resolve("/.bunny-shield/verify-pow") ?: return
        val verify = Request.Builder()
            .url(url)
            .post(ByteArray(0).toRequestBody(null))
            .header("Content-Type", "application/json")
            .header("BunnyShield-Challenge-Response", "$pow#$answer")
            .header("Referer", "${url.scheme}://${url.host}/")
            .header("Origin", "${url.scheme}://${url.host}")
            .header("Accept", "*/*")
            .build()
        // The cookie jar stores the pass cookie from this response.
        chain.proceed(verify).close()
    }

    private fun solve(pow: String): String? {
        val parts = pow.split("#")
        if (parts.size < 2) return null
        val generator = Argon2BytesGenerator().apply {
            init(
                Argon2Parameters.Builder(Argon2Parameters.ARGON2_id)
                    .withVersion(Argon2Parameters.ARGON2_VERSION_13)
                    .withIterations(2)
                    .withMemoryAsKB(512)
                    .withParallelism(1)
                    .withSalt(parts[0].toByteArray())
                    .build()
            )
        }
        val out = ByteArray(32)
        for (i in 0..MAX_TRIES) {
            generator.generateBytes((parts[1] + i).toByteArray(), out)
            // Difficulty 13 as in the reference solver: first hash byte must be zero.
            if (out[0] == 0.toByte()) return i.toString()
        }
        return null
    }

    private companion object {
        const val PEEK_LIMIT = 20_000L
        const val MAX_TRIES = 100_000
        val POW = Regex("""data-pow="([^"]+)"""")
    }
}
