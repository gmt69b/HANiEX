package com.yenaly.han1meviewer.SitesHub.LatestLeaks

import com.yenaly.han1meviewer.SitesHub.LatestLeaks.data.parser.LatestLeaksParser
import com.yenaly.han1meviewer.SitesHub.LatestLeaks.data.remote.LatestLeaksExtractors
import org.junit.Assert.assertEquals
import org.junit.Test

class LatestLeaksParsingTest {

    @Test
    fun streamtapeAppliesChainedSubstrings() {
        val html = """
            <script>
            document.getElementById('robotlink').innerHTML = '//streamtape'+ ('xcd.com/get_video?id=abc&expires=1&ip=2&token=3').substring(2).substring(1);
            </script>
        """.trimIndent()

        assertEquals(
            "https://streamtape.com/get_video?id=abc&expires=1&ip=2&token=3&stream=1",
            LatestLeaksExtractors.streamtape(html, "https://streamtape.com"),
        )
    }

    @Test
    fun pixhostImageFixesSpaceSeparatorInFilename() {
        assertEquals(
            "https://t3.pixhost.cc/thumbs/8178/834060580_nubiles-26-12-25-nanami-delish-1080p.jpg",
            LatestLeaksParser.normalizeImageUrl(
                "https://t3.pixhost.cc/thumbs/8178/834060580 nubiles-26-12-25-nanami-delish-1080p.jpg"
            ),
        )
        assertEquals(
            "https://t3.pixhost.cc/thumbs/8178/834060580_nubiles-26-12-25-nanami-delish-1080p.jpg",
            LatestLeaksParser.normalizeImageUrl(
                "https://t3.pixhost.cc/thumbs/8178/834060580%20nubiles-26-12-25-nanami-delish-1080p.jpg"
            ),
        )
    }

    @Test
    fun nonPixhostImageStillEncodesSpaces() {
        assertEquals(
            "https://img.example/thumb%20a.jpg",
            LatestLeaksParser.normalizeImageUrl("https://img.example/thumb a.jpg"),
        )
    }
}
