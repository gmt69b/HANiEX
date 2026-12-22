package com.yenaly.han1meviewer.extensions

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.OutputStream
import java.util.Base64

object ExtensionFiles {
    /** Public Downloads/HANiEX on Android 10+, the app's own downloads folder before that. */
    suspend fun save(context: Context, filename: String, mime: String, write: suspend (OutputStream) -> Unit) =
        withContext(Dispatchers.IO) {
            val name = filename.replace(Regex("[\\\\/:*?\"<>|\\p{Cntrl}]"), "_").trim('.', ' ').takeLast(100)
                .ifBlank { "file_" + System.currentTimeMillis() }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val resolver = context.contentResolver
                val values = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, name)
                    put(MediaStore.MediaColumns.MIME_TYPE, mime)
                    put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/HANiEX")
                }
                val uri = checkNotNull(resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values))
                try {
                    checkNotNull(resolver.openOutputStream(uri)).use { write(it) }
                } catch (e: Throwable) {
                    resolver.delete(uri, null, null)
                    throw e
                }
            } else {
                val file = File(context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), name)
                try {
                    file.outputStream().use { write(it) }
                } catch (e: Throwable) {
                    file.delete()
                    throw e
                }
            }
            Unit
        }

    /** Decodes, shrinks and re-encodes a picked picture, so no file name or metadata is uploaded. */
    suspend fun searchImage(context: Context, uri: Uri): JsonObject = withContext(Dispatchers.IO) {
        fun open() = checkNotNull(context.contentResolver.openInputStream(uri))
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        open().use { BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / sample > 2048) sample *= 2
        var bitmap = checkNotNull(open().use {
            BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
        })
        while (true) {
            val out = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            if (out.size() <= 1_800_000) {
                return@withContext jsonOf(
                    "base64" to str(Base64.getEncoder().encodeToString(out.toByteArray())),
                    "mimeType" to str("image/png"),
                )
            }
            bitmap = Bitmap.createScaledBitmap(
                bitmap, (bitmap.width * 3 / 4).coerceAtLeast(1), (bitmap.height * 3 / 4).coerceAtLeast(1), true,
            )
        }
        @Suppress("UNREACHABLE_CODE")
        error("unreachable")
    }
}
