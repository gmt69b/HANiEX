package com.yenaly.han1meviewer.util

import android.app.ActivityManager
import android.app.ApplicationExitInfo
import android.content.Context
import android.os.Build
import android.util.Log
import androidx.annotation.RequiresApi
import com.google.firebase.crashlytics.FirebaseCrashlytics
import java.io.DataInputStream
import java.io.EOFException
import java.io.InputStream

/**
 * Crashlytics' native stack traces carry no abort message. Android 12+ keeps the system
 * tombstone of the last native crash; on the next start its abort message is read and sent
 * to Crashlytics as a non-fatal report.
 */
object NativeCrashReporter {

    private const val TAG = "NativeCrashReporter"
    private const val ABORT_MESSAGE_FIELD = 14
    private const val MAX_MESSAGE = 4_000

    private class NativeAbort(message: String) : RuntimeException(message)

    fun reportLast(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        val app = context.applicationContext
        Thread({
            runCatching { report(app) }.onFailure { Log.w(TAG, "could not read the last crash", it) }
        }, "native-crash-report").start()
    }

    @RequiresApi(Build.VERSION_CODES.S)
    private fun report(context: Context) {
        val manager = context.getSystemService(ActivityManager::class.java) ?: return
        val exit = manager.getHistoricalProcessExitReasons(context.packageName, 0, 10)
            .firstOrNull { it.reason == ApplicationExitInfo.REASON_CRASH_NATIVE } ?: return
        val prefs = context.getSharedPreferences("native_crash_report", Context.MODE_PRIVATE)
        if (prefs.getLong("reported", 0L) == exit.timestamp) return
        val message = exit.traceInputStream?.use(::abortMessage).orEmpty()
            .ifBlank { exit.description.orEmpty() }
            .ifBlank { "no abort message" }
        Log.e(TAG, "last native crash: $message")
        FirebaseCrashlytics.getInstance().apply {
            log("native crash at ${exit.timestamp}, process ${exit.processName}: $message")
            recordException(NativeAbort(message))
        }
        prefs.edit().putLong("reported", exit.timestamp).apply()
    }

    /** Walks the top-level fields of the tombstone protobuf until the abort message. */
    private fun abortMessage(stream: InputStream): String {
        val input = DataInputStream(stream.buffered())
        try {
            while (true) {
                val tag = varint(input)
                val field = (tag ushr 3).toInt()
                when ((tag and 7L).toInt()) {
                    0 -> varint(input)
                    1 -> skip(input, 8)
                    5 -> skip(input, 4)
                    2 -> {
                        val length = varint(input)
                        if (field == ABORT_MESSAGE_FIELD) {
                            val bytes = ByteArray(length.coerceIn(0, MAX_MESSAGE.toLong()).toInt())
                            input.readFully(bytes)
                            return String(bytes)
                        }
                        skip(input, length)
                    }
                    else -> return ""
                }
            }
        } catch (_: EOFException) {
            return ""
        }
    }

    private fun varint(input: DataInputStream): Long {
        var result = 0L
        var shift = 0
        while (shift < 64) {
            val byte = input.readByte().toInt()
            result = result or ((byte and 0x7F).toLong() shl shift)
            if (byte and 0x80 == 0) break
            shift += 7
        }
        return result
    }

    private fun skip(input: DataInputStream, count: Long) {
        var left = count
        while (left > 0) {
            val skipped = input.skip(left)
            if (skipped <= 0) {
                input.readByte()
                left--
            } else {
                left -= skipped
            }
        }
    }
}
