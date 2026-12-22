package com.yenaly.han1meviewer.extensions

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExtensionModelsTest {
    private val index = "https://raw.githubusercontent.com/o/r/main/assets/sources/index.json"

    private fun body(extra: String) =
        """{"apiVersion":2,"sources":[{"key":"a","name":"A","version":"1.0.0","file":"a.js"$extra}]}"""

    @Test
    fun indexTypeFieldHasNoEffect() {
        val plain = ExtensionIndex.parse(body(""), index)
        assertEquals(plain, ExtensionIndex.parse(body(""","type":{"unexpected":[1]}"""), index))
        assertEquals("https://raw.githubusercontent.com/o/r/main/assets/sources/a.js", plain.single().url)
    }

    @Test
    fun unsafeAndDuplicateEntriesAreSkipped() {
        val json = """{"apiVersion":2,"sources":[
            {"key":"../x","file":"a.js"},
            {"key":"b","file":"../../b.js"},
            {"key":"c","file":"https://evil.example/c.js"},
            {"key":"d","file":"d.js"},{"key":"d","file":"e.js"}]}"""
        assertEquals(listOf("d"), ExtensionIndex.parse(json, index).map { it.key })
    }

    @Test
    fun blobUrlsBecomeRawUrls() = assertEquals(
        "https://raw.githubusercontent.com/o/r/main/x/index.json",
        ExtensionIndex.rawGithubUrl("https://github.com/o/r/blob/main/x/index.json"),
    )

    @Test
    fun onlyPublicHttpsAndDeclaredHostsPass() {
        assertTrue(UrlPolicy.isPublicHttps("https://cdn.example.com/a.jpg"))
        listOf("http://example.com", "https://127.0.0.1/", "https://localhost/", "https://a.local/",
            "https://u:p@example.com/", "https://example.com:8443/", "file:///etc/hosts")
            .forEach { assertFalse(it, UrlPolicy.isPublicHttps(it)) }
        assertTrue(UrlPolicy.hostIn("a.example.com", listOf("example.com")))
        assertFalse(UrlPolicy.hostIn("notexample.com", listOf("example.com")))
    }

    @Test
    fun versionsCompareNumerically() {
        assertTrue(ExtensionIndex.compareVersions("0.0.10", "0.0.9") > 0)
        assertEquals(0, ExtensionIndex.compareVersions("1.0", "1.0.0"))
    }

    @Test
    fun stripsCoverEveryRowOnce() {
        val strips = ImageCodec.strips(103, 10)
        assertEquals((0 until 103).toList(), strips.flatMap { it.targetY until it.targetY + it.height }.sorted())
        assertEquals((0 until 103).toList(), strips.flatMap { it.sourceY until it.sourceY + it.height }.sorted())
    }

    @Test
    fun xorImagesAreDecrypted() {
        val plain = byteArrayOf(1, 2, 3, 4)
        val key = "k".toByteArray()
        val encoded = java.util.Base64.getEncoder()
            .encode(ByteArray(plain.size) { (plain[it].toInt() xor key[0].toInt()).toByte() })
        val spec = ParkJson.parseToJsonElement("""{"type":"xor","key":"k"}""").obj()
        assertArrayEquals(plain, ImageCodec.decrypt(encoded, spec))
    }
}
