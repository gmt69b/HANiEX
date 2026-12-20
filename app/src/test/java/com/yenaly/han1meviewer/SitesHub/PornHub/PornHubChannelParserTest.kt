package com.yenaly.han1meviewer.SitesHub.PornHub

import com.yenaly.han1meviewer.SitesHub.PornHub.data.parser.PornHubParser
import org.jsoup.Jsoup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Uploader box + subscribe button of the watch page (synthetic markup, fake ids and tokens). */
class PornHubChannelParserTest {

    private fun doc(subscribed: Int, withButton: Boolean = true) = Jsoup.parse(
        """
        <div class="categoryRow userContainer"><div class="fromRow"><div class="userBoxWrapper">
          <div class="imageContainer"><a href="/model/some-model">
            <img class="userAvatar" src="https://img.example/avatar.jpg" alt="Avatar"></a></div>
          <div class="userInfoContainer">
            <span class="usernameWrapper"><a href="/model/some-model">Some Model</a></span>
            <div class="userInfo">
              <span class="subscribersCount">93.3K Subscribers</span>
              <span class="videosCount">47 Videos</span>
            </div>
          </div></div></div></div>
        ${if (withButton) """
        <div class="videoSubscribeButton subscribeButton subscribe_12345">
          <button data-id="12345" data-subscribed="$subscribed"
            data-subscribe-url="/user/subscribe_add_json?id=12345&amp;token=ADD-TOKEN"
            data-unsubscribe-url="/user/subscribe_remove_json?id=12345&amp;token=REMOVE-TOKEN"
            type="button"><span class="buttonLabel">Subscribe</span></button>
        </div>""" else ""}
        """.trimIndent(),
        "https://www.pornhub.com",
    )

    @Test
    fun readsNameAvatarCountsAndPath() {
        val channel = PornHubParser.parseChannel(doc(subscribed = 0), uploader = null)
        assertNotNull(channel)
        channel!!
        assertEquals("Some Model", channel.name)
        assertEquals("/model/some-model", channel.profilePath)
        assertEquals("https://img.example/avatar.jpg", channel.avatarUrl)
        assertEquals("93.3K", channel.subscribers)
        assertEquals("47", channel.videoCount)
    }

    @Test
    fun readsSubscribeStateAndBothEndpoints() {
        val off = PornHubParser.parseChannel(doc(subscribed = 0), uploader = null)!!
        assertFalse(off.isSubscribed)
        assertEquals("12345", off.subscribeId)
        assertEquals(
            "https://www.pornhub.com/user/subscribe_add_json?id=12345&token=ADD-TOKEN",
            off.subscribeUrl,
        )
        assertEquals(
            "https://www.pornhub.com/user/subscribe_remove_json?id=12345&token=REMOVE-TOKEN",
            off.unsubscribeUrl,
        )
        assertTrue(PornHubParser.parseChannel(doc(subscribed = 1), uploader = null)!!.isSubscribed)
    }

    @Test
    fun withoutSubscribeButtonTheChannelStillOpens() {
        val channel = PornHubParser.parseChannel(doc(subscribed = 0, withButton = false), uploader = null)!!
        assertEquals("", channel.subscribeId)
        assertEquals("", channel.subscribeUrl)
        assertEquals("/model/some-model", channel.profilePath)
    }

    @Test
    fun noUploaderBoxMeansNoChannel() {
        assertNull(PornHubParser.parseChannel(Jsoup.parse("<p>nothing</p>"), uploader = null))
    }
}
