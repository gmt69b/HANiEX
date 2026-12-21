package com.yenaly.han1meviewer.logic.network.interceptor

import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import com.yenaly.han1meviewer.FirebaseConstants
import com.yenaly.han1meviewer.ui.activity.CloudflareActivity
import com.yenaly.han1meviewer.ui.component.GlobalToasts
import com.yenaly.han1meviewer.util.HAnalytics
import com.yenaly.han1meviewer.util.offline.OfflinePlaybackGuard
import okhttp3.Interceptor
import okhttp3.Response
import java.io.InterruptedIOException
import java.util.concurrent.CountDownLatch

class CloudflareInterceptor(
    private val context: Context
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val response = chain.proceed(request)

        if (response.code == 403 && response.header("cf-mitigated") == "challenge") {
            if (OfflinePlaybackGuard.instance().active) return response
            response.close()
            val url = request.url.toString()

            HAnalytics.logEvent(
                FirebaseConstants.EVENT_CLOUDFLARE_CHALLENGE,
                FirebaseConstants.PARAM_SOURCE to request.url.host,
            )

            val latch = CountDownLatch(1)

            CloudflareActivity.onFinished = {
                latch.countDown()
            }

            val intent = Intent(context, CloudflareActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            intent.putExtra(CloudflareActivity.EXTRA_URL, url)
            try {
                context.startActivity(intent)
            } catch (e: Exception){
                Handler(Looper.getMainLooper()).post {
                    GlobalToasts.show("cf启动失败错误: ${e.javaClass.simpleName}", level = GlobalToasts.ToastLevel.ERROR)
                }
                CloudflareActivity.onFinished?.invoke()
            }

            try {
                latch.await()
            } catch (e: InterruptedException) {
                Thread.currentThread().interrupt()
                CloudflareActivity.onFinished = null
                throw InterruptedIOException("Cloudflare verification interrupted").also { it.initCause(e) }
            }
            return chain.proceed(request)
        }
        return response
    }
}
