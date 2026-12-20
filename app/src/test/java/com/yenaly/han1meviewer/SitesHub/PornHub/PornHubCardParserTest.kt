package com.yenaly.han1meviewer.SitesHub.PornHub

import com.yenaly.han1meviewer.SitesHub.PornHub.data.parser.PornHubParser
import org.jsoup.Jsoup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

/** Video cards of the home / related layout and the channel layout (synthetic markup). */
class PornHubCardParserTest {

    private fun card(html: String) =
        PornHubParser.parseCard(Jsoup.parse(html, "https://www.pornhub.com").selectFirst("li")!!)

    @Test
    fun homeLayoutReadsChannelViewsDateAndLanguage() {
        val info = card(
            """<li data-video-vkey="abc123def4567">
              <a class="imageLink" href="/view_video.php?viewkey=abc123def4567"
                 data-poster="https://ei.example/videos/202411/21/460814311/original/0.jpg">
                <img alt="Some title" data-path="https://ei.example/videos/202411/21/460814311/original/{index}.jpg"
                     src="https://ei.example/videos/202411/21/460814311/original/0.jpg"></a>
              <div class="duration"><span class="time">13:47</span></div>
              <span class="languageType">ES</span>
              <div class="videoUploaderBlock"><a class="uploaderLink" href="/channels/petite-pov">Petite POV</a></div>
              <div class="videoViews"><i></i>52.1K</div>
              <a class="thumbnailTitle" title="Some title" href="/view_video.php?viewkey=abc123def4567">Some title</a>
            </li>""",
        )
        assertNotNull(info)
        info!!
        assertEquals("52.1K", info.views)
        assertEquals("13:47", info.duration)
        assertEquals("2024-11-21", info.uploadTime)
        assertEquals("Petite POV", info.currentArtist)
        assertEquals("/channels/petite-pov", info.artistPath)
        assertEquals("ES", info.genre)
    }

    @Test
    fun channelLayoutReadsChannelFromMenuJson() {
        val info = card(
            """<li data-video-vkey="ph5f4e58e83c2e3">
              <a href="/view_video.php?viewkey=ph5f4e58e83c2e3">
                <img alt="Other title" src="https://ei.example/videos/202009/01/347857971/original/9.jpg"></a>
              <div class="duration"><span class="time">10:30</span></div>
              <div class="title"><a title="Other title" href="/view_video.php?viewkey=ph5f4e58e83c2e3">Other title</a></div>
              <div class="views">1.3M Views</div>
              <div class="moreActionKebabMenuButton"
                data-more-action='{"title":"Its POV","performerUrl":"\/channels\/its-pov"}'></div>
            </li>""",
        )!!
        assertEquals("1.3M", info.views)
        assertEquals("2020-09-01", info.uploadTime)
        assertEquals("Its POV", info.currentArtist)
        assertEquals("/channels/its-pov", info.artistPath)
    }
}
