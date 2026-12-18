package com.yenaly.han1meviewer.SitesHub.MissAV.cloudflare
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import com.yenaly.han1meviewer.R
import java.io.IOException
import okhttp3.Interceptor
import okhttp3.Response

import com.yenaly.han1meviewer.SitesHub.MissAV.common.MissAvConstants
class MissAvCloudflareInterceptor(
    private val context: Context
) : Interceptor {

    companion object {
        @Volatile
        var pendingUrl: String? = null
    }

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val response = chain.proceed(request)

        if (response.code == 403 && response.header("cf-mitigated") == "challenge") {
            response.close()
            val url = request.url.toString()
            if (MissAvConstants.MISSAV_HOSTNAME.any { url.contains(it) }) {
                throw CloudflareChallengeException(url)
            }
        }

        if (response.code == 403) {
            val body = response.peekBody(1024).string()
            if (body.contains("Just a moment") || body.contains("Cloudflare") || body.contains("cf_")) {
                response.close()
                val url = request.url.toString()
                if (MissAvConstants.MISSAV_HOSTNAME.any { url.contains(it) }) {
                    throw CloudflareChallengeException(url)
                }
            }
        }

        return response
    }
}

/**
 * Must extend [IOException]: OkHttp only reports IOExceptions thrown by an interceptor through
 * onFailure / the caller. Any other exception type escapes on the OkHttp Dispatcher thread
 * (async Call.enqueue, Coil, Retrofit) and crashes the whole app.
 */
class CloudflareChallengeException(val url: String) : IOException("Cloudflare challenge required for $url")
