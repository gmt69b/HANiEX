package com.yenaly.han1meviewer.SitesHub.Balbums

import com.yenaly.han1meviewer.SitesHub.Balbums.data.model.BalbumsFileKind
import com.yenaly.han1meviewer.SitesHub.Balbums.data.parser.BalbumsParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

/** Bunkr labels mkv as a plain "File"; the album must still treat it as a video. */
class BalbumsKindTest {

    private fun row(name: String, type: String) =
        """<div class="theItem" title="$name"><a href="/f/${name.hashCode().toUInt()}"></a>
           <span class="type-$type"></span><p class="theName">$name</p></div>"""

    @Test
    fun mkvTaggedAsFileIsVideo() {
        val page = BalbumsParser.parseAlbum(
            "<html><body>${row("movie.mkv", "File")}${row("doc.zip", "File")}${row("a.mp4", "Video")}</body></html>",
            "code", 1,
        )
        assertNotNull(page)
        val kinds = page!!.files.associate { it.name to it.kind }
        assertEquals(BalbumsFileKind.VIDEO, kinds["movie.mkv"])
        assertEquals(BalbumsFileKind.FILE, kinds["doc.zip"])
        assertEquals(BalbumsFileKind.VIDEO, kinds["a.mp4"])
    }
}
