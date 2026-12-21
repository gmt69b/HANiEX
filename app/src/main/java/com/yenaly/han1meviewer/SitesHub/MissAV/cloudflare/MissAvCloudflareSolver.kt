package com.yenaly.han1meviewer.SitesHub.MissAV.cloudflare

import android.content.Context
import android.util.Log
import com.yenaly.han1meviewer.ui.activity.CloudflareActivity
import com.yenaly.han1meviewer.util.cloudflare.CloudflareSites
import com.yenaly.han1meviewer.SitesHub.MissAV.common.MissAvConstants
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import kotlin.coroutines.resume

object MissAvCloudflareSolver {

    private const val TAG = "MissAvCfSolver"
    private const val TIMEOUT_MS = 120_000L

    fun hasClearance(): Boolean {
        val host = MissAvConstants.getPrimaryUrl().toHttpUrlOrNull()?.host ?: return false
        return CloudflareSites.missAv.cookies.hasValidCookieForHost(host)
    }

    suspend fun solve(context: Context): Boolean {
        val app = context.applicationContext
        withContext(Dispatchers.Main) {
            withTimeoutOrNull(TIMEOUT_MS) {
                suspendCancellableCoroutine<Unit> { cont ->
                    val key = CloudflareSites.missAv.key
                    val url = MissAvConstants.getPrimaryUrl()
                    // The app was just blocked with the stored cookie, so wait for a new one.
                    url.toHttpUrlOrNull()?.host?.let {
                        CloudflareSites.missAv.cookies.markCurrentCookieRejected(it)
                    }
                    CloudflareActivity.setOnFinished(key) {
                        if (cont.isActive) cont.resume(Unit)
                    }
                    cont.invokeOnCancellation { CloudflareActivity.setOnFinished(key, null) }
                    try {
                        app.startActivity(CloudflareActivity.intent(app, url, key))
                    } catch (e: Exception) {
                        Log.e(TAG, "Failed to open verification screen", e)
                        CloudflareActivity.setOnFinished(key, null)
                        if (cont.isActive) cont.resume(Unit)
                    }
                }
            }
        }
        return hasClearance()
    }
}
