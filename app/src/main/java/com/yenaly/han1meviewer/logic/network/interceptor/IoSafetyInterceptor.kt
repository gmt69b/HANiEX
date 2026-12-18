package com.yenaly.han1meviewer.logic.network.interceptor

import okhttp3.Interceptor
import okhttp3.Response
import java.io.IOException
import java.io.InterruptedIOException

/**
 * Safety net: OkHttp only hands IOExceptions thrown inside an interceptor chain to the caller.
 * Any other exception (RuntimeException, InterruptedException ...) escapes on the OkHttp
 * Dispatcher thread during an async call and crashes the whole app.
 *
 * Install this as the FIRST (outermost) interceptor of a client so everything that runs after it
 * is covered; non-IO failures are converted to an IOException with the original as the cause.
 */
object IoSafetyInterceptor : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response =
        try {
            chain.proceed(chain.request())
        } catch (e: IOException) {
            throw e
        } catch (e: InterruptedException) {
            Thread.currentThread().interrupt()
            throw InterruptedIOException("Interrupted").also { it.initCause(e) }
        } catch (e: RuntimeException) {
            throw IOException("${e.javaClass.simpleName}: ${e.message}", e)
        }
}
