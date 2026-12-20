package com.yenaly.han1meviewer.SitesHub.PornHub

import com.yenaly.han1meviewer.SitesHub.PornHub.data.parser.PornHubParser
import org.jsoup.Jsoup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Profile header and card markup of the current layout (synthetic, trimmed). */
class PornHubProfileParserTest {

    private val profile = Jsoup.parse(
        """
        <div id="communityProfileWrapper">
          <div class="imageWrapper"><img src="https://img.example/cover.jpg"></div>
          <div class="avatarWrapper"><img id="getAvatar" src="https://img.example/avatar.jpg"></div>
          <h1><span class="title js-profile-header-title">Some Model</span>
            <span class="userBadges"><i class="verified-icon"></i></span></h1>
          <div class="mobileRanks">
            <div class="rankInfo"><span class="big">1.9B</span><span>Views</span></div>
            <div class="rankInfo"><span class="big">55K</span><span>Subscribers</span></div>
          </div>
          <div class="subscribeButton"><button data-id="42" data-subscribed="0"
            data-subscribe-url="/user/subscribe_add_json?id=42&amp;token=T"
            data-unsubscribe-url="/user/subscribe_remove_json?id=42&amp;token=T"></button></div>
        </div>
        <div class="profileReadMoreExcerpt">Hello there</div>
        <div class="infoBlock"><span>Height:</span><span class="smallInfo">165 cm</span></div>
        <nav><a href="/model/some-model/gifs">GIFs</a><a href="/model/some-model/about">About</a></nav>
        """.trimIndent(),
        "https://www.pornhub.com",
    )

    @Test
    fun readsHeaderCountsAndTabs() {
        val p = PornHubParser.parseProfile(profile)
        assertNotNull(p)
        p!!
        assertEquals("Some Model", p.name)
        assertEquals("https://img.example/cover.jpg", p.coverUrl)
        assertEquals("https://img.example/avatar.jpg", p.avatarUrl)
        assertTrue(p.verified)
        assertEquals(listOf("1.9B Views", "55K Subscribers"), p.stats)
        assertEquals("Hello there", p.bio)
        assertEquals("Height", p.details.first().label)
        assertTrue("gifs" in p.tabs && "about" in p.tabs)
    }

    @Test
    fun readsSubscribeButtonOfHeader() {
        val channel = PornHubParser.parseProfile(profile)!!.channel
        assertNotNull(channel)
        assertEquals("42", channel!!.subscribeId)
        assertTrue(channel.subscribeUrl.endsWith("token=T"))
    }

    @Test
    fun cardKeepsDurationViewsAndChannelOfNewLayout() {
        val li = Jsoup.parse(
            """
            <ul><li data-video-vkey="abc123">
              <a href="/view_video.php?viewkey=abc123"><img alt="A title" src="https://img.example/t.jpg"></a>
              <div class="duration"><span class="time">12:34</span></div>
              <div class="views">285K Views</div>
              <div class="usernameWrap"><a href="/model/some-model">Some Model</a></div>
            </li></ul>
            """.trimIndent(),
            "https://www.pornhub.com",
        ).selectFirst("li")!!
        val card = PornHubParser.parseCard(li)!!
        assertEquals("12:34", card.duration)
        assertEquals("285K", card.views)
        assertEquals("Some Model", card.currentArtist)
    }
}
