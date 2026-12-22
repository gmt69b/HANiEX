package com.yenaly.han1meviewer.extensions

import kotlinx.serialization.json.JsonObject
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExtensionDownloadTest {
    private fun stream(url: String, type: String = "") =
        ParkJson.parseToJsonElement("""{"url":"$url","type":"$type"}""") as JsonObject

    @Test
    fun onlyDirectMp4IsDownloadable() {
        assertTrue(ExtensionDownloader.canDownload(stream("https://cdn.example.com/a.mp4?sig=1")))
        assertFalse(ExtensionDownloader.canDownload(stream("https://cdn.example.com/a.m3u8", "hls")))
        assertFalse(ExtensionDownloader.canDownload(stream("http://cdn.example.com/a.mp4")))
        assertFalse(ExtensionDownloader.canDownload(stream("https://127.0.0.1/a.mp4")))
    }
}
