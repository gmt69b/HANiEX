package com.yenaly.han1meviewer.SitesHub.PornHoarder

import com.yenaly.han1meviewer.SitesHub.PornHoarder.common.PornHoarderConstants
import com.yenaly.han1meviewer.SitesHub.PornHoarder.common.PornHoarderDescriptor
import com.yenaly.han1meviewer.SitesHub.PornHoarder.common.PornHoarderSession
import com.yenaly.han1meviewer.SitesHub.PornHoarder.data.model.PornHoarderChannelKind
import com.yenaly.han1meviewer.SitesHub.PornHoarder.data.parser.PornHoarderParser
import com.yenaly.han1meviewer.SitesHub.PornHoarder.data.remote.PornHoarderExtractors
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PornHoarderParsingTest {

    private val card = """
        <div class="video">
          <article>
            <a class="video-link" href="/video/tabooheat-cory-chase-bbc-championship-season-3-christmas/VjdyU0xHYkEzR0hmN0NydUdTUE4rWDRtKzR3Wm1rMnV4TnZwS20vWGxSOD0=">
              <div class="video-image-container">
                <div class="video-image primary b-lazy" data-src="https://pornhoarder.pics/img/small/92/927986b30805f45919_1.jpg"></div>
                <div class="video-length">38:31</div>
              </div>
              <div class="video-content">
                <h1>Tabooheat Cory Chase Bbc Championship Season 3 Christmas</h1>
                <div class="video-meta">
                  <div class="item"><img alt="ico" src="/img/server_icons/25.png" /> streamtape</div>
                  <div class="item">28 minutes ago</div>
                  <div class="item">505.3 MB</div>
                </div>
              </div>
            </a>
          </article>
        </div>
    """.trimIndent()

    @Test
    fun codeAndPathHelpers() {
        assertEquals(
            "tabooheat-cory-chase-bbc-championship-season-3-christmas/VjdyU0xHYkEzR0hmN0NydUdTUE4rWDRtKzR3Wm1rMnV4TnZwS20vWGxSOD0=",
            PornHoarderConstants.codeFromPath(
                "/video/tabooheat-cory-chase-bbc-championship-season-3-christmas/VjdyU0xHYkEzR0hmN0NydUdTUE4rWDRtKzR3Wm1rMnV4TnZwS20vWGxSOD0="
            ),
        )
        assertEquals(
            "slug/tok+1=",
            PornHoarderConstants.codeFromUrl("https://ww8.pornhoarder.org/video/slug/tok%2B1%3D?utm=1"),
        )
        assertNull(PornHoarderConstants.codeFromUrl("https://ww8.pornhoarder.org/categories/"))
        assertNull(PornHoarderConstants.codeFromUrl("https://ww8.pornhoarder.org/video/only-slug/"))

        assertEquals(
            "slug/tok+1=",
            PornHoarderConstants.codeFromPath("/pornvideo/slug/tok%2B1%3D"),
        )
        assertEquals(
            "slug/tok+1=",
            PornHoarderConstants.codeFromUrl("https://pornhoarder.st/pornvideo/slug/tok%2B1%3D?utm=1"),
        )
        assertEquals(
            "slug/tok+1=",
            PornHoarderConstants.parseVideoReference("https://pornhoarder.gd/pornvideo/slug/tok%2B1%3D"),
        )
        assertNull(PornHoarderConstants.parseVideoReference("https://example.com/pornvideo/slug/tok"))
        assertTrue(PornHoarderConstants.isPornHoarderHost("pornhoarder.gd"))
        assertTrue(PornHoarderConstants.isPornHoarderHost("ww8.pornhoarder.org"))
        assertTrue(PornHoarderConstants.isModernHost("https://pornhoarder.st"))
        assertFalse(PornHoarderConstants.isModernHost("https://ww8.pornhoarder.org"))
        assertEquals("/welcome/", PornHoarderConstants.sectionsFor("https://pornhoarder.st").first().path)
        assertEquals("/hp/", PornHoarderConstants.sectionsFor("https://ww8.pornhoarder.org").first().path)

        assertTrue(PornHoarderConstants.isTermsPath("/categories/"))
        assertTrue(PornHoarderConstants.isTermsPath("/pornstars/?page=2"))
        assertTrue(PornHoarderConstants.isTermsPath("/porn-stars/"))
        assertTrue(PornHoarderConstants.isTermsPath("/porn-studios/?page=2"))
        assertFalse(PornHoarderConstants.isTermsPath("/tag/milf/"))
        assertTrue(PornHoarderConstants.isChannelPath("/tag/milf/"))
        assertTrue(PornHoarderConstants.isChannelPath("/pornstar/angela-white/videos/page/2/"))
        assertTrue(PornHoarderConstants.isChannelPath("/porn-tag/onlyfans/"))
        assertTrue(PornHoarderConstants.isChannelPath("/porn-star/angela-white/videos/page/2/"))
        assertTrue(PornHoarderConstants.isChannelPath("/porn-studio/brazzers/videos/"))
        assertEquals("/pornstar/angela-white/", PornHoarderConstants.normalizeListPath("/pornstar/angela-white/"))
        assertEquals("/studio/1000facials/videos/", PornHoarderConstants.normalizeListPath("/studio/1000facials/videos"))
        assertEquals("/porn-tag/onlyfans/", PornHoarderConstants.normalizeListPath("/porn-tag/onlyfans/"))
        assertEquals("/porn-star/angela-white/videos/", PornHoarderConstants.normalizeListPath("/porn-star/angela-white/videos"))
        assertEquals(
            "/pornstar/angela-white/popular-videos/",
            PornHoarderConstants.normalizeListPath("/pornstar/angela-white/popular-videos"),
        )
        assertTrue(PornHoarderConstants.isChannelPath("/pornstar/angela-white/popular-videos/"))
        assertEquals("anal", PornHoarderConstants.searchQueryFromPath("/search/?search=anal&sort=2"))
        assertEquals("77", PornHoarderConstants.pathQueryParams("/search/?search=&sort=2&page=77")["page"])
    }

    @Test
    fun descriptorAndPaginationContracts() {
        val d = PornHoarderDescriptor.descriptor
        assertEquals("PornHoarder", d.downloadFolder)
        assertEquals("pornhoarder", d.checkInKey)
        assertEquals(
            listOf(
                "https://ww8.pornhoarder.org",
                "https://pornhoarder.st",
                "https://pornhoarder.gd",
                "https://pornhoarder.tv",
            ),
            d.defaultUrls,
        )
        assertTrue(d.cloudflareFronted)

        assertEquals(
            "https://ww8.pornhoarder.org/trending-videos/?page=3",
            PornHoarderConstants.pagedUrl("/trending-videos/", 3),
        )
        assertEquals(
            "https://ww8.pornhoarder.org/pornstars/?page=2",
            PornHoarderConstants.pagedUrl("/pornstars/", 2),
        )
        assertEquals(
            "https://ww8.pornhoarder.org/tag/milf/",
            PornHoarderConstants.pagedUrl("/tag/milf/", 1),
        )
        assertEquals(
            "https://ww8.pornhoarder.org/tag/milf/page/2/",
            PornHoarderConstants.pagedUrl("/tag/milf/", 2),
        )
        assertEquals(
            "https://ww8.pornhoarder.org/tag/milf/videos/",
            PornHoarderConstants.pagedUrl("/tag/milf/videos/", 1),
        )
        assertEquals(
            "https://ww8.pornhoarder.org/tag/milf/videos/page/2/",
            PornHoarderConstants.pagedUrl("/tag/milf/videos/", 2),
        )
        assertEquals(
            "https://ww8.pornhoarder.org/tag/milf/popular-videos/",
            PornHoarderConstants.pagedUrl("/tag/milf/popular-videos/", 1),
        )
        assertEquals(
            "https://ww8.pornhoarder.org/tag/milf/popular-videos/page/2/",
            PornHoarderConstants.pagedUrl("/tag/milf/popular-videos/", 2),
        )
        assertEquals(
            "https://ww8.pornhoarder.org/studios/",
            PornHoarderConstants.pagedUrl("/studios/", 2),
        )
        // Account lists paginate with ?page=N on the live site, not /page/N/.
        assertEquals(
            "https://ww8.pornhoarder.org/subscriptions/",
            PornHoarderConstants.pagedUrl("/subscriptions/", 1),
        )
        assertEquals(
            "https://ww8.pornhoarder.org/subscriptions/?page=2",
            PornHoarderConstants.pagedUrl("/subscriptions/", 2),
        )
        assertEquals(
            "https://ww8.pornhoarder.org/watchlist/?page=3",
            PornHoarderConstants.pagedUrl("/watchlist/", 3),
        )
        assertEquals(
            "https://ww8.pornhoarder.org/favourite-videos/?page=2",
            PornHoarderConstants.pagedUrl("/favourite-videos/", 2),
        )

        val modern = "https://pornhoarder.st"
        assertEquals(modern + "/welcome/", PornHoarderConstants.pagedUrl("/welcome/", 2, modern))
        assertEquals(
            modern + "/trending-videos/?page=3",
            PornHoarderConstants.pagedUrl("/trending-videos/", 3, modern),
        )
        assertEquals(
            modern + "/porn-stars/?page=2",
            PornHoarderConstants.pagedUrl("/porn-stars/", 2, modern),
        )
        assertEquals(
            modern + "/porn-studios/",
            PornHoarderConstants.pagedUrl("/porn-studios/", 2, modern),
        )
        assertEquals(
            modern + "/porn-tag/onlyfans/",
            PornHoarderConstants.pagedUrl("/porn-tag/onlyfans/", 1, modern),
        )
        assertEquals(
            modern + "/porn-tag/onlyfans/page/2/",
            PornHoarderConstants.pagedUrl("/porn-tag/onlyfans/", 2, modern),
        )
        assertEquals(
            modern + "/porn-star/angela-white/page/2/",
            PornHoarderConstants.pagedUrl("/porn-star/angela-white/", 2, modern),
        )
        assertEquals(
            modern + "/porn-star/angela-white/popular-videos/",
            PornHoarderConstants.pagedUrl("/porn-star/angela-white/popular-videos/", 1, modern),
        )
        assertEquals(
            modern + "/porn-star/angela-white/popular-videos/page/2/",
            PornHoarderConstants.pagedUrl("/porn-star/angela-white/popular-videos/", 2, modern),
        )
        assertEquals(
            modern + "/user/PornHoarder&action=videos&page=2",
            PornHoarderConstants.pagedUrl("/user/PornHoarder/", 2, modern),
        )
        assertEquals(
            modern + "/watchlist/?page=3",
            PornHoarderConstants.pagedUrl("/watchlist/", 3, modern),
        )
        assertEquals(modern + "/pornvideo/slug/token", PornHoarderConstants.videoUrl("slug/token", modern))
        assertEquals(
            "https://ww8.pornhoarder.org/video/slug/token",
            PornHoarderConstants.videoUrl("slug/token", "https://ww8.pornhoarder.org"),
        )
        assertEquals(
            modern + "/welcome/",
            PornHoarderConstants.pagedUrl("/hp/", 1, modern),
        )
        assertEquals(
            "https://ww8.pornhoarder.org/hp/",
            PornHoarderConstants.pagedUrl("/welcome/", 1, "https://ww8.pornhoarder.org"),
        )
        assertEquals(
            modern + "/porn-tag/onlyfans/",
            PornHoarderConstants.pagedUrl("/tag/onlyfans/", 0, modern),
        )
        assertEquals(
            modern + "/porn-tag/onlyfans/videos/page/2/",
            PornHoarderConstants.pagedUrl("/porn-tag/onlyfans/videos/page/2/", 2, modern),
        )
        assertEquals(
            "https://ww8.pornhoarder.org/tag/onlyfans/page/2/",
            PornHoarderConstants.pagedUrl("/porn-tag/onlyfans/", 2),
        )
    }

    @Test
    fun parsesSubscriptionFeedAndRecognisesEmptyAccountPages() {
        val feed = """
            <main>
              <div class="page-header"><h1>My Subscriptions Feed</h1></div>
              <div class="container">
                <div class="video-list">
                  <div class="video">
                    <div class="video-options-list">
                      <ul>
                        <li class="js_options_watchlist_add" data-id="TOKEN" data-action="add"></li>
                        <li class="js_options_favourites_add" data-id="TOKEN" data-action="add"></li>
                      </ul>
                    </div>
                    <article>
                      <a href="/video/sexmex-paola-rubie-ln-insatiable-milf/TOKEN" class="video-link">
                        <div class="video-image-container double-image">
                          <div class="video-image primary b-lazy" data-src="https://pornhoarder.pics/img/small/50/demo_1.jpg"></div>
                          <div class="video-length">31:10</div>
                        </div>
                        <div class="video-content">
                          <h1>SexMex Paola Rubiel N Insatiable Milf</h1>
                          <div class="video-meta">
                            <div class="item"><img src="/img/server_icons/45.png" alt="ico" /> lulustream</div>
                            <div class="item">3 weeks ago</div>
                            <div class="item">304.5 MB</div>
                          </div>
                        </div>
                      </a>
                    </article>
                  </div>
                </div>
                <ul class="pagination">
                  <li><a href="/subscriptions/?page=1" class="pagination-button" data-page="1">1</a></li>
                  <li><a href="/subscriptions/?page=2" class="pagination-button" data-page="2">2</a></li>
                  <li class="next"><a href="/subscriptions/?page=2" data-page="2">Next</a></li>
                </ul>
              </div>
            </main>
        """.trimIndent()
        val page = PornHoarderParser.parseListPage(feed, 1)
        assertEquals(1, page.items.size)
        assertEquals("sexmex-paola-rubie-ln-insatiable-milf/TOKEN", page.items.first().videoCode)
        assertEquals("SexMex Paola Rubiel N Insatiable Milf", page.items.first().title)
        assertEquals("31:10", page.items.first().duration)
        assertTrue(page.hasNext)
        assertFalse(PornHoarderParser.isAccountEmptyPage(feed))

        val empty = """
            <main><div class="page-header"><h1>My Subscriptions Feed</h1></div>
            <div class="container">There are no videos. Subscribe to some channels to see their videos here.</div>
            </main>
        """.trimIndent()
        assertTrue(PornHoarderParser.isAccountEmptyPage(empty))
        val emptyPage = PornHoarderParser.parseListPage(empty, 1)
        assertTrue(emptyPage.items.isEmpty())
        assertFalse(emptyPage.hasNext)
        assertFalse(PornHoarderParser.isAccountEmptyPage("<html><body>Just a moment...</body></html>"))
    }

    @Test
    fun parsesChannelSubscriptionAndDetailActions() {
        val channelHtml = """
            <div class="video-list"></div>
            <div class="video-option channel-option js_channel_favourites_add remove"
                 data-action="remove" data-id="34" data-channel-type="3" title="Unsubscribe"></div>
        """.trimIndent()
        val page = PornHoarderParser.parseListPage(channelHtml, 1)
        val channel = page.channel
        assertNotNull(channel)
        assertEquals("34", channel!!.id)
        assertEquals("3", channel.type)
        assertTrue(channel.subscribed)

        val detailHtml = """
            <h1>Video</h1>
            <div class="video-option js_detail_options_favourites_add remove"
                 data-action="remove" data-id="TOKEN"></div>
            <div class="video-option js_detail_options_thumbs_up remove" data-id="TOKEN"></div>
        """.trimIndent()
        val actions = PornHoarderParser.parseDetailActions(detailHtml, "slug/TOKEN")
        assertEquals("TOKEN", actions.actionId)
        assertEquals("remove", actions.favouriteAction)
        assertTrue(actions.liked)

        val detail = PornHoarderParser.parseDetail(detailHtml, "slug/TOKEN")
        assertNotNull(detail)
        assertEquals("TOKEN", detail!!.actionId)
        assertEquals("remove", detail.favouriteAction)
        assertTrue(detail.liked)
    }

    @Test
    fun parsesChannelProfileMetadataAndTabs() {
        val studioHtml = """
            <div class="page-header channel-header channel-header-tag">
              <div class="channel-jumbo-background">
                <div class="item b-lazy" data-src="https://pornhoarder.pics/img/small/1.jpg"></div>
                <div class="item b-lazy" data-src="https://pornhoarder.pics/img/small/2.jpg"></div>
              </div>
              <div class="channel-jumbo-title"><h1>BrandNewAmateurs</h1></div>
            </div>
            <ul class="aside-nav channel-nav">
              <li><a href="/porn-studio/brandnewamateurs/">Channel Home</a></li>
              <li class="active"><a href="/porn-studio/brandnewamateurs/videos/">All Videos</a></li>
              <li><a href="/porn-studio/brandnewamateurs/popular-videos/">Popular Videos</a></li>
              <li><a href="/search/?search=brandnewamateurs">Search</a></li>
            </ul>
            <div class="video-block-header">
              <h3>All Videos</h3>
              <p>All porn videos by BrandNewAmateurs.</p>
            </div>
            <div class="video-option channel-option js_channel_favourites_add add"
                 data-action="add" data-id="432" data-channel-type="2"></div>
        """.trimIndent()
        val studio = PornHoarderParser.parseListPage(studioHtml, 1).channel
        assertNotNull(studio)
        assertEquals(PornHoarderChannelKind.STUDIO, studio!!.kind)
        assertEquals("BrandNewAmateurs", studio.name)
        assertEquals(2, studio.coverUrls.size)
        assertEquals("https://pornhoarder.pics/img/small/1.jpg", studio.coverUrl)
        assertEquals("All Videos", studio.summaryTitle)
        assertEquals("All porn videos by BrandNewAmateurs.", studio.summaryText)
        assertEquals(4, studio.tabs.size)
        assertEquals("/porn-studio/brandnewamateurs/videos/", studio.tabs[1].path)
        assertTrue(studio.tabs[1].active)
        assertEquals("/search/?search=brandnewamateurs", studio.tabs[3].path)
        assertTrue(studio.canSubscribe)
        assertFalse(studio.subscribed)

        val userHtml = """
            <div class="page-header channel-header">
              <div class="channel-header-bg b-lazy" data-src="/img/user/background/Alice.jpg?v=1"></div>
              <div class="user-avatar">
                <div class="user-avatar-image b-lazy" data-src="/img/user/avatar/Alice.jpg?v=2"></div>
              </div>
              <h1 class="channel-name">Alice</h1>
            </div>
            <div class="alert alert-info alert-fullwidth">Channel bio text.</div>
            <ul class="channel-nav">
              <li class="active"><a href="/user/Alice/">Channel Home</a></li>
              <li><a href="/user/Alice&amp;action=videos">All Videos</a></li>
            </ul>
        """.trimIndent()
        val user = PornHoarderParser.parseListPage(userHtml, 1).channel
        assertNotNull(user)
        assertEquals(PornHoarderChannelKind.USER, user!!.kind)
        assertEquals("Alice", user.name)
        assertFalse(user.canSubscribe)
        assertTrue(user.avatarUrl.endsWith("/img/user/avatar/Alice.jpg?v=2"))
        assertTrue(user.coverUrl.endsWith("/img/user/background/Alice.jpg?v=1"))
        assertEquals("Channel bio text.", user.description)
        assertEquals("/user/Alice&action=videos", user.tabs[1].path)
    }

    @Test
    fun parsesListingCardAndIgnoresCategoryCards() {
        val category = """
            <div class="video category pornstar">
              <article><a class="video-link" href="/pornstar/angela-white/"><div class="video-content"><h2>Angela White</h2></div></a></article>
            </div>
        """.trimIndent()
        val html = """
            <div class="video-list">$category$card</div>
            <ul class="pagination" id="search-pagination">
              <li class="currentpage"><span data-page="1">1</span></li>
              <li class="next"><span data-page="2">Next</span></li>
              <li class="end"><span data-page="100">100</span></li>
            </ul>
        """.trimIndent()
        val page = PornHoarderParser.parseListPage(html, 1)
        assertEquals(1, page.items.size)
        assertTrue(page.hasNext)
        val item = page.items.first()
        assertEquals(
            "tabooheat-cory-chase-bbc-championship-season-3-christmas/VjdyU0xHYkEzR0hmN0NydUdTUE4rWDRtKzR3Wm1rMnV4TnZwS20vWGxSOD0=",
            item.videoCode,
        )
        assertEquals("Tabooheat Cory Chase Bbc Championship Season 3 Christmas", item.title)
        assertEquals("streamtape", item.currentArtist)
        assertEquals("28 minutes ago", item.uploadTime)
        assertEquals("38:31", item.duration)
        assertTrue(item.coverUrl.startsWith("https://pornhoarder.pics/"))

        assertFalse(PornHoarderParser.parseListPage(html, 100).hasNext)
    }

    @Test
    fun parsesAjaxSearchPage() {
        val html = """
            <div class="video-list">${card.replace("38:31", "12:34")}</div>
            <ul class="pagination" id="search-pagination">
              <li class="currentpage"><span data-page="1">1</span></li>
              <li class="next"><span data-page="2">Next</span></li>
            </ul>
        """.trimIndent()
        val page = PornHoarderParser.parseSearchPage(html, 1)
        assertEquals(1, page.items.size)
        assertEquals("12:34", page.items.first().duration)
        assertTrue(page.hasNext)
    }

    @Test
    fun sessionProbeUsesTrailingSlashAndClassifiesOnlyDefinitiveAnswers() {
        assertEquals("https://ww8.pornhoarder.org/watchlist/", PornHoarderSession.probeUrl())
        assertTrue(PornHoarderSession.probeUrl().endsWith("/watchlist/"))

        assertEquals(false, PornHoarderSession.classifyResponse(200, "/login/", "any body"))
        assertEquals(
            false,
            PornHoarderSession.classifyResponse(
                200,
                "/watchlist/",
                """<form method="post"><input name="username"><div class="h-captcha"></div></form>""",
            ),
        )
        assertEquals(
            true,
            PornHoarderSession.classifyResponse(
                200,
                "/watchlist/",
                """<div class="page-header"><h1>Watchlist</h1></div><div class="video-list"></div>""",
            ),
        )
        assertNull(PornHoarderSession.classifyResponse(200, "/watchlist/", ""))
        assertNull(PornHoarderSession.classifyResponse(404, "/watchlist", ""))
        assertNull(PornHoarderSession.classifyResponse(403, "/watchlist/", ""))
        assertNull(PornHoarderSession.classifyResponse(500, "/watchlist/", ""))
    }

    @Test
    fun parsesDetailMetadataTokenLinksAndRelated() {
        val html = """
            <script type="application/ld+json">{"@context":"https://schema.org","@type":"VideoObject",
              "name":"Tabooheat Cory Chase | PornHoarder.tv",
              "thumbnailUrl":["https://pornhoarder.pics/img/large/92/927986b30805f45919_1.jpg"],
              "uploadDate":"2026-12-27T03:05:03+00:00",
              "embedUrl":"https://pornhoarder.net/player.php?video=TOK%2B1%3D"}</script>
            <div class="video-detail-meta">
              <div class="video-author">
                <a class="user-avatar-link" href="/user/PornHoarder/">
                  <div class="user-avatar">
                    <div class="user-avatar-image b-lazy" data-src="https://pornhoarder.pics/img/user/PornHoarder.jpg"></div>
                  </div>
                </a>
                <div class="author-name"><a href="/user/PornHoarder/">PornHoarder</a></div>
              </div>
            </div>
            <div class="video-detail-content">
              <h1>Tabooheat Cory Chase</h1>
              <div class="video-info">
                <div class="item" title="found 5 months ago">5 months ago</div>
                <div class="item" title="hosted on doodstream">doodstream</div>
                <div class="item" title="video size is 537.3 MB">537.3 MB</div>
                <div class="item" title="video duration is 38:31">38:31</div>
              </div>
              <div class="video-player">
                <iframe src="https://pornhoarder.net/player.php?video=TOK%2B1%3D"></iframe>
              </div>
              <a href="https://pornhoarder.net/download.php?video=TOK%2B1%3D" title="Download video">Download video</a>
              <div class="video-detail-description">
                <h3>Servers</h3>
                <div class="video-detail-servers">
                  <ul>
                    <li><a href="/video/other-one/TOKEN1=" title="Watch this video on doodstream"><img alt="doodstream" src="/img/server_icons/21.png" /> doodstream</a></li>
                    <li><a href="/video/other-two/TOKEN2=" title="Watch this video on streamtape"><img alt="streamtape" src="/img/server_icons/25.png" /> streamtape</a></li>
                    <li><a href="/video/other-three/TOKEN3=" title="Watch this video on doodstream"><img alt="doodstream" src="/img/server_icons/21.png" /> doodstream</a></li>
                  </ul>
                </div>
                <h3>Description</h3>
                <p>tabooheat cory chase scene description</p>
                <h3>Pornstars</h3>
                <ul class="video-detail-list">
                  <li><a class="video-pornstar" href="/pornstar/cory-chase/"><h4 class="video-pornstar-title">Cory Chase</h4></a></li>
                </ul>
                <h3>Tags</h3>
                <a href="/tag/big-dick/">big dick</a>
                <a href="/tag/blonde/">blonde</a>
                <h3>Studios</h3>
                <a href="/studio/tabooheat/">TabooHeat</a>
              </div>
            </div>
            <div class="video-list">${card.replace("tabooheat-cory-chase-bbc-championship-season-3-christmas", "related-video")}</div>
        """.trimIndent()
        val code = "tabooheat-cory-chase-bbc-championship-season-3-christmas/VjdyU0xHYkEzR0hmN0NydUdTUE4rWDRtKzR3Wm1rMnV4TnZwS20vWGxSOD0="
        val detail = PornHoarderParser.parseDetail(html, code)!!
        assertEquals("Tabooheat Cory Chase", detail.title)
        assertEquals(code, detail.code)
        assertEquals("2026-12-27", detail.date)
        assertEquals("5 months ago", detail.age)
        assertEquals("doodstream", detail.host)
        assertEquals("537.3 MB", detail.size)
        assertEquals("PornHoarder", detail.authorName)
        assertEquals("https://ww8.pornhoarder.org/user/PornHoarder/", detail.authorUrl)
        assertEquals("/user/PornHoarder/", detail.authorPath)
        assertEquals("https://pornhoarder.pics/img/user/PornHoarder.jpg", detail.authorAvatarUrl)
        assertEquals(38 * 60 + 31L, detail.durationSeconds)
        assertEquals("tabooheat cory chase scene description", detail.description)
        assertEquals("TOK+1=", detail.playerToken)
        assertEquals("https://pornhoarder.net/player.php?video=TOK%2B1%3D", detail.embedUrl)
        assertEquals(1, detail.downloads.size)
        assertEquals("Download", detail.downloads.first().label)
        assertEquals("Cory Chase", detail.pornstars.first().title)
        assertEquals("/pornstar/cory-chase/", detail.pornstars.first().path)
        assertEquals(listOf("big dick", "blonde"), detail.tags.map { it.title })
        assertEquals("TabooHeat", detail.studios.first().title)
        assertEquals(3, detail.servers.size)
        assertEquals(listOf("doodstream", "streamtape", "doodstream"), detail.servers.map { it.host })
        assertEquals(
            listOf("other-one/TOKEN1=", "other-two/TOKEN2=", "other-three/TOKEN3="),
            detail.servers.map { it.code },
        )
        assertEquals(1, detail.related.size)
        assertEquals(
            "related-video/VjdyU0xHYkEzR0hmN0NydUdTUE4rWDRtKzR3Wm1rMnV4TnZwS20vWGxSOD0=",
            detail.related.first().videoCode,
        )
        assertTrue(detail.coverUrl.startsWith("https://pornhoarder.pics/"))
    }

    @Test
    fun parsesTermsDirectoriesAndChannelPagination() {
        val categories = """
            <div class="page-header"><h1>Categories</h1></div>
            <div class="video-list">
              <div class="video category">
                <article><a class="video-link" href="/search/?search=anal" title="Anal porn videos">
                  <div class="video-image-container"><div class="video-image primary b-lazy" data-src="/img/categories/anal.jpg"></div></div>
                  <div class="video-content"><h2>Anal</h2></div>
                </a></article>
              </div>
            </div>
        """.trimIndent()
        val categoryPage = PornHoarderParser.parseTermsPage(categories)
        assertEquals("Categories", categoryPage.title)
        assertFalse(categoryPage.hasNext)
        assertEquals(1, categoryPage.terms.size)
        assertEquals("Anal", categoryPage.terms.first().title)
        assertEquals("/search/?search=anal", categoryPage.terms.first().path)
        assertTrue(categoryPage.terms.first().coverUrl.contains("/img/categories/anal.jpg"))

        val pornstars = """
            <div class="page-header"><h1>Pornstars</h1></div>
            <div class="video-list">
              <div class="video category pornstar">
                <article><a class="video-link" href="/pornstar/angela-white/" title="Angela White porn videos">
                  <div class="video-image-container"><div class="video-image primary b-lazy" data-src="https://pornhoarder.pictures/img/pornstars/angela-white.jpg"></div></div>
                  <div class="video-content"><h2>Angela White</h2><div class="video-content-meta">12384 videos</div></div>
                </a></article>
              </div>
            </div>
            <ul class="pagination">
              <li class="currentpage"><a data-page="1" href="/pornstars/?page=1">1</a></li>
              <li><a data-page="2" href="/pornstars/?page=2">2</a></li>
              <li class="end"><a data-page="123" href="/pornstars/?page=123">123</a></li>
              <li class="next"><a data-page="2" href="/pornstars/?page=2">Next</a></li>
            </ul>
        """.trimIndent()
        val starPage = PornHoarderParser.parseTermsPage(pornstars, "Pornstars", 1)
        assertEquals("Pornstars", starPage.title)
        assertTrue(starPage.hasNext)
        assertEquals("Angela White", starPage.terms.first().title)
        assertEquals("12384 videos", starPage.terms.first().count)
        val lastStarPage = pornstars.replace(Regex("""<li class="next">[\s\S]*?</li>"""), "")
        assertFalse(PornHoarderParser.parseTermsPage(lastStarPage, "Pornstars", 123).hasNext)

        val channel = """
            <div class="page-header"><h1>Milf</h1></div>
            <div class="video-list">$card</div>
            <ul class="pagination">
              <li class="currentpage"><a data-page="1" href="/tag/milf/videos/page/1/">1</a></li>
              <li class="next"><a data-page="2" href="/tag/milf/videos/page/2/">Next</a></li>
            </ul>
        """.trimIndent()
        val channelPage = PornHoarderParser.parseListPage(channel, 1)
        assertEquals(1, channelPage.items.size)
        assertTrue(channelPage.hasNext)
        assertEquals("/tag/milf/", PornHoarderConstants.normalizeListPath("/tag/milf/"))

        val modernStars = """
            <div class="page-header"><h1>Pornstars</h1></div>
            <div class="video-list">
              <div class="video category pornstar">
                <article><a class="video-link" href="/porn-star/angela-white/" title="Angela White porn videos">
                  <div class="video-image-container"><div class="video-image primary b-lazy" data-src="https://pornhoarder.pictures/img/pornstars/angela-white.jpg"></div></div>
                  <div class="video-content"><h2>Angela White</h2><div class="video-content-meta">12384 videos</div></div>
                </a></article>
              </div>
            </div>
            <ul class="pagination">
              <li class="currentpage"><a data-page="1" href="/porn-stars/?page=1">1</a></li>
              <li class="next"><a data-page="2" href="/porn-stars/?page=2">Next</a></li>
            </ul>
        """.trimIndent()
        val modernPage = PornHoarderParser.parseTermsPage(modernStars, "Pornstars", 1)
        assertEquals("Pornstars", modernPage.title)
        assertTrue(modernPage.hasNext)
        assertEquals("Angela White", modernPage.terms.first().title)
        assertEquals("/porn-star/angela-white/", modernPage.terms.first().path)
        assertEquals("12384 videos", modernPage.terms.first().count)

        val modernStudio = """
            <div class="page-header"><h1>Studios</h1></div>
            <div class="video-list">
              <div class="video category studio">
                <article><a class="video-link" href="/porn-studio/brazzers/" title="Brazzers porn videos">
                  <div class="video-content"><h2>Brazzers</h2><div class="video-content-meta">999 videos</div></div>
                </a></article>
              </div>
            </div>
        """.trimIndent()
        val studioPage = PornHoarderParser.parseTermsPage(modernStudio, "Studios", 1)
        assertFalse(studioPage.hasNext)
        assertEquals("/porn-studio/brazzers/", studioPage.terms.first().path)
    }

    @Test
    fun parsesUserChannelPathsAndPagination() {
        assertTrue(PornHoarderConstants.isChannelPath("/user/milon99/"))
        assertTrue(PornHoarderConstants.isChannelPath("/user/milon99&action=videos"))
        assertEquals("/user/milon99/", PornHoarderConstants.normalizeListPath("/user/milon99/"))
        assertEquals(
            "https://ww8.pornhoarder.org/user/milon99&action=videos&page=2",
            PornHoarderConstants.pagedUrl("/user/milon99/", 2),
        )
        assertEquals(
            "https://ww8.pornhoarder.org/user/PornHoarder&action=videos&page=1",
            PornHoarderConstants.pagedUrl("/user/PornHoarder&action=videos", 1),
        )
    }

    @Test
    fun parsesCardActionsAndAccountSettings() {
        val html = """
            <div class="video-list">
              <div class="video">
                <a class="video-link" href="/video/demo-slug/TOKEN1=">
                  <div class="video-image-container">
                    <div class="video-image primary b-lazy" data-src="https://pornhoarder.pics/img/demo.jpg"></div>
                    <div class="video-length">10:00</div>
                  </div>
                  <div class="video-content"><h1>Demo</h1></div>
                </a>
                <div class="video-options">
                  <ul class="video-options-list">
                    <li class="js_options_watchlist_add" data-id="TOKEN1=" data-action="remove"></li>
                    <li class="js_options_favourites_add" data-id="TOKEN1=" data-action="add"></li>
                  </ul>
                </div>
              </div>
            </div>
        """.trimIndent()
        val page = PornHoarderParser.parseListPage(html, 1)
        val actions = page.cardActions["demo-slug/TOKEN1="]
        assertNotNull(actions)
        assertEquals("remove", actions!!.watchlistAction)
        assertEquals("add", actions.favouriteAction)
        assertTrue(actions.inWatchlist)
        assertFalse(actions.favourite)

        val settingsHtml = """
            <form>
              <input type="radio" name="sexual-orientation" value="2" checked="checked">
              <input type="radio" name="sexual-orientation" value="0">
              <input type="radio" name="theme" value="1" checked="checked">
              <input type="radio" name="size" value="1" checked="checked">
              <input type="radio" name="web_size" value="2" checked="checked">
              <input type="text" name="email" value="me@example.com">
              <textarea name="keywords">milf
anal</textarea>
            </form>
            <div class="alert alert-success">General preferences have been updated.</div>
        """.trimIndent()
        val settings = PornHoarderParser.parseAccountSettings(settingsHtml)
        assertEquals(2, settings.orientation)
        assertEquals(1, settings.theme)
        assertEquals(1, settings.imageSize)
        assertEquals(2, settings.interfaceSize)
        assertEquals("me@example.com", settings.email)
        assertEquals("milf\nanal", settings.feedKeywords)

        val ok = PornHoarderParser.parseFormMessage(settingsHtml)
        assertTrue(ok.ok)
        assertEquals("General preferences have been updated.", ok.message)
        val error = PornHoarderParser.parseFormMessage(
            """<div class="alert alert-error">E-mail address is in wrong format.</div>"""
        )
        assertFalse(error.ok)
        assertEquals("E-mail address is in wrong format.", error.message)
    }

    @Test
    fun parsesModernMirrorCardsDetailAndSignedOutMarkers() {
        val token = "d2F2bVYwUFQ5OVpibTBkMDlmcVFwMndHNXI2dm9vOTl3cnZVMCt6aEE4bz0="
        val modernCard = """
            <div class="video-list">
              <div class="video">
                <div class="video-options-list">
                  <ul>
                    <li class="js_options_watchlist_add remove" data-id="$token" data-action="remove"></li>
                    <li class="js_options_favourites_add" data-id="$token" data-action="add"></li>
                  </ul>
                </div>
                <article>
                  <a class="video-link" href="/pornvideo/modern-demo/$token">
                    <div class="video-image-container">
                      <div class="video-image primary b-lazy" data-src="https://pornhoarder.pics/img/small/1/demo_1.jpg"></div>
                      <div class="video-length">12:34</div>
                    </div>
                    <div class="video-content">
                      <h1>Modern Demo</h1>
                      <div class="video-meta">
                        <div class="item">streamtape</div>
                        <div class="item">2 hours ago</div>
                      </div>
                    </div>
                  </a>
                </article>
              </div>
            </div>
            <ul class="pagination">
              <li class="currentpage"><span data-page="1">1</span></li>
              <li class="next"><span data-page="2">Next</span></li>
            </ul>
        """.trimIndent()
        val modernList = PornHoarderParser.parseListPage(modernCard, 1)
        assertEquals(1, modernList.items.size)
        assertEquals("modern-demo/$token", modernList.items.first().videoCode)
        assertEquals("Modern Demo", modernList.items.first().title)
        assertTrue(modernList.hasNext)
        val actions = modernList.cardActions["modern-demo/$token"]
        assertNotNull(actions)
        assertTrue(actions!!.inWatchlist)
        assertFalse(actions.favourite)

        val modernDetail = """
            <div class="video-detail-content">
              <h1>Modern Demo</h1>
              <div class="video-detail-meta">
                <div class="author-name"><a href="/user/PornHoarder/">PornHoarder</a></div>
              </div>
              <div class="video-player">
                <iframe src="https://pornhoarder.net/player.php?video=TOK%2B1%3D"></iframe>
              </div>
              <div class="video-detail-description">
                <h3>Servers</h3>
                <div class="video-detail-servers">
                  <a href="/pornvideo/server-demo/SERVER1=" title="Watch this video on streamtape"><img alt="streamtape" /> streamtape</a>
                </div>
                <h3>Description</h3>
                <p>Modern mirror description</p>
                <h3>Tags</h3>
                <a href="/porn-star/angela-white/"><h4 class="video-pornstar-title">Angela White</h4></a>
                <a href="/porn-tag/onlyfans/">onlyfans</a>
                <a href="/porn-studio/brazzers/">Brazzers</a>
              </div>
            </div>
            <div class="video-list">
              <div class="video">
                <div class="video-options-list">
                  <ul>
                    <li class="js_options_watchlist_add" data-id="RELATED" data-action="add"></li>
                    <li class="js_options_favourites_add remove" data-id="RELATED" data-action="remove"></li>
                  </ul>
                </div>
                <a class="video-link" href="/pornvideo/related-demo/RELATED">
                  <div class="video-content"><h1>Related Demo</h1></div>
                </a>
              </div>
            </div>
        """.trimIndent()
        val detail = PornHoarderParser.parseDetail(modernDetail, "modern-demo/$token")
        assertNotNull(detail)
        detail!!
        assertEquals("Modern Demo", detail.title)
        assertEquals("PornHoarder", detail.authorName)
        assertEquals("/user/PornHoarder/", detail.authorPath)
        assertEquals("Modern mirror description", detail.description)
        assertEquals(listOf("Angela White"), detail.pornstars.map { it.title })
        assertEquals("/porn-star/angela-white/", detail.pornstars.first().path)
        assertEquals(listOf("onlyfans"), detail.tags.map { it.title })
        assertEquals("/porn-tag/onlyfans/", detail.tags.first().path)
        assertEquals(listOf("Brazzers"), detail.studios.map { it.title })
        assertEquals("/porn-studio/brazzers/", detail.studios.first().path)
        assertEquals(listOf("server-demo/SERVER1="), detail.servers.map { it.code })
        assertEquals(1, detail.related.size)
        assertEquals("related-demo/RELATED", detail.related.first().videoCode)
        val relatedAction = detail.relatedActions["related-demo/RELATED"]
        assertNotNull(relatedAction)
        assertFalse(relatedAction!!.inWatchlist)
        assertTrue(relatedAction.favourite)

        assertTrue(
            PornHoarderParser.isSignedOutPage(
                """
                <header><div class="header-user-nav">
                  <a href="/login/">Log In</a>
                  <a href="/login/?action=signup">Sign Up</a>
                </div></header>
                <form>
                  <input type="radio" name="theme" value="0" checked>
                  <input type="password" name="password">
                </form>
                """.trimIndent()
            )
        )
        assertTrue(
            PornHoarderParser.isSignedOutPage(
                """<form method="post"><input name="username"><input type="password" name="password"><div class="h-captcha"></div></form>"""
            )
        )
        assertTrue(
            PornHoarderParser.isSignedOutPage(
                """<form method="post"><input type="email" name="email"><input type="hidden" name="reset" value="1"><div class="h-captcha"></div></form>"""
            )
        )
        assertTrue(
            PornHoarderParser.isSignedOutPage(
                """<form method="post"><input type="hidden" name="signup" value="1"></form>"""
            )
        )
        assertFalse(
            PornHoarderParser.isSignedOutPage(
                """
                <header><div class="header-user-nav">
                  <a href="/user/PornHoarder/">PornHoarder</a>
                  <a href="/login/?action=logout">Log Out</a>
                </div></header>
                <form>
                  <input type="password" name="password">
                  <input type="password" name="password_new">
                  <input type="password" name="password_new2">
                </form>
                """.trimIndent()
            )
        )
    }

    @Test
    fun rejectsNotFoundDetailPages() {
        val html = """
            <html><head>
              <title>Video Not Found | Pornhoarder.tv</title>
              <meta property="og:title" content="Video Not Found | Pornhoarder.tv">
            </head><body>
              <header><h1 class="logo"><a href="/welcome/">Porn<span class="space"></span>Hoarder</a></h1></header>
              <div class="video-block-header">
                <h1>Sorry! This video was not found.</h1>
                <h3>This video does not exist. It has been removed or you're trying to access wrong video id.</h3>
              </div>
              <div class="video-list">$card</div>
            </body></html>
        """.trimIndent()
        assertNull(PornHoarderParser.parseDetail(html, "missing-slug/MISSING"))
        assertNull(
            PornHoarderParser.parseDetail(
                html.replace("Video Not Found | Pornhoarder.tv", "Error"),
                "missing-slug/MISSING",
            )
        )
    }

    @Test
    fun extractsGatewayEmbedAndStreamtapeLink() {
        val gateway = """
            <html><body>
              <iframe src="https://doubleclick.net/banner"></iframe>
              <iframe src="https://streamtape.to/e/abc123/"></iframe>
            </body></html>
        """.trimIndent()
        assertEquals("https://streamtape.to/e/abc123/", PornHoarderExtractors.gatewayEmbedUrl(gateway))

        val streamtape = """
            <script>
            document.getElementById('robotlink').innerHTML = '//streamtape'+ ('xcd.com/get_video?id=abc&expires=1&ip=2&token=3').substring(2).substring(1);
            </script>
        """.trimIndent()
        assertEquals(
            "https://streamtape.com/get_video?id=abc&expires=1&ip=2&token=3",
            PornHoarderExtractors.streamtape(streamtape, "https://streamtape.to"),
        )
    }

    @Test
    fun unpacksLongLuluPackedPlayer() {
        val stream =
            "https://cdn1015.cdn-tnmr.org/hls2/01/03964/demo_h/master.m3u8?t=token&s=1&e=28800"
        val padding = "a".repeat(4096)
        val payload = "var pad=\"$padding\";0:\"1\""
        val words = "file|$stream"
        val packed = """
            <html><body>
            <script type='text/javascript'>eval(function(p,a,c,k,e,d){while(c--)if(k[c])p=p.replace(new RegExp('\\b'+c.toString(a)+'\\b','g'),k[c]);return p}('$payload',36,2,'$words'.split('|')))
            </script></body></html>
        """.trimIndent()
        assertEquals(stream, PornHoarderExtractors.lulu(packed))
        assertEquals(1, PornHoarderExtractors.unpackAll(packed).size)
    }

    @Test
    fun extractsEscapedLuluStreamUrl() {
        val html = """
            <script>
            jwplayer("vplayer").setup({sources:[{file:"https:\/\/cdn1015.cdn-tnmr.org\/hls2\/demo_h\/master.m3u8?t=token\u0026e=28800"}]})
            </script>
        """.trimIndent()
        assertEquals(
            "https://cdn1015.cdn-tnmr.org/hls2/demo_h/master.m3u8?t=token&e=28800",
            PornHoarderExtractors.lulu(html),
        )
    }
}
