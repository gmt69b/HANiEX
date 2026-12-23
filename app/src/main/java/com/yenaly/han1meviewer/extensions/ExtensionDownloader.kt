package com.yenaly.han1meviewer.extensions

import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request

/** Direct MP4 files only, handed to the system DownloadManager (notification, resume, background). */
object ExtensionDownloader {
    fun canDownload(stream: kotlinx.serialization.json.JsonObject): Boolean {
        val url = stream.str("url")
        val hint = (stream.str("type") + " " + stream.str("mimeType") + " " + url.substringBefore('?')).lowercase()
        return stream.str("format") in listOf("hls", "mp4", "") &&
            ("mp4" in hint || "m3u8" in hint || "hls" in hint || "mpegurl" in hint) && UrlPolicy.isPublicHttps(url)
    }

    /** Game files: cookie-free, public HTTPS, redirects checked before the hand-off. */
    suspend fun enqueueFile(context: Context, url: String, filename: String) {
        if (!UrlPolicy.isPublicHttps(url)) throw ParkException("BLOCKED", "")
        val request = Request.Builder().url(url).header("Range", "bytes=0-0").build()
        val finalUrl = withContext(Dispatchers.IO) {
            ExtensionNet.publicClient().newCall(request).execute().use {
                if (!it.isSuccessful) throw ParkException("HTTP", "HTTP ${it.code}")
                it.request.url.toString()
            }
        }
        val name = filename.replace(Regex("[\\\\/:*?\"<>|\\p{Cntrl}]"), "_").trim('.', ' ').takeLast(100)
            .ifBlank { "file_" + System.currentTimeMillis() }
        val download = DownloadManager.Request(Uri.parse(finalUrl))
            .setTitle(name)
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            download.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, "HANiEX/$name")
        } else {
            download.setDestinationInExternalFilesDir(context, Environment.DIRECTORY_DOWNLOADS, name)
        }
        context.getSystemService(DownloadManager::class.java).enqueue(download)
    }

    suspend fun enqueue(context: Context, net: ExtensionNet, stream: kotlinx.serialization.json.JsonObject, title: String) {
        val headers = net.mediaHeaders(stream)
        // Follow redirects here first, so every hop goes through the public-HTTPS checks.
        val request = Request.Builder().url(stream.str("url")).header("Range", "bytes=0-0")
        headers.forEach { (k, v) -> request.header(k, v) }
        val (finalUrl, host) = withContext(Dispatchers.IO) {
            net.mediaClient(stream).newCall(request.build()).execute().use {
                if (!it.isSuccessful) throw ParkException("HTTP", "HTTP ${it.code}")
                it.request.url.toString() to it.request.url.host
            }
        }
        val sameHost = Uri.parse(stream.str("url")).host == host
        val name = title.replace(Regex("[\\\\/:*?\"<>|\\p{Cntrl}]"), "_").trim('.', ' ').take(80)
            .ifBlank { "video" } + "_" + System.currentTimeMillis() + ".mp4"
        val download = DownloadManager.Request(Uri.parse(finalUrl))
            .setTitle(title)
            .setMimeType("video/mp4")
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
        headers.filterKeys { sameHost || !it.startsWith("x-", true) }
            .forEach { (k, v) -> download.addRequestHeader(k, v) }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            download.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, "HANiEX/$name")
        } else {
            download.setDestinationInExternalFilesDir(context, Environment.DIRECTORY_DOWNLOADS, name)
        }
        context.getSystemService(DownloadManager::class.java).enqueue(download)
    }
}
