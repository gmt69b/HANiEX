package com.yenaly.han1meviewer.SitesHub.XXXParodyHD

import com.yenaly.han1meviewer.SitesHub.XXXParodyHD.common.XXXParodyHDConstants
import com.yenaly.han1meviewer.SitesHub.XXXParodyHD.data.parser.XXXParodyHDParser
import com.yenaly.han1meviewer.SitesHub.XXXParodyHD.data.remote.XXXParodyHDExtractors
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class XXXParodyHDParsingTest {

    private val card = """
        <article class="card">
          <a class="card__th" href="https://xxxparodyhd.net/pl4y-8/" tabindex="-1">
            <img class="card__img" src="https://i0.wp.com/pandanetwork.club/movies/wp-content/uploads/2026/10/16/18/4969332.jpg?resize=360,540" alt="Watch Pl4y" />
            <span class="card__q">2025</span><span class="card__dur">2:52:00</span>
          </a>
          <div class="card__b">
            <h3 class="card__t"><a href="https://xxxparodyhd.net/pl4y-8/">Pl4y - XXX Parody</a></h3>
            <span class="card__by">DORCEL (English)</span>
            <div class="card__m"><span class="m-v">63</span></div>
          </div>
        </article>
    """.trimIndent()

    @Test
    fun parsesListingCardAndPagination() {
        val html = """
            <main>
              <article class="spot__i"><span class="spot__t">Featured</span></article>
              $card
            </main>
            <nav class="pgb"><a class="pgb__n" href="https://xxxparodyhd.net/page/2/" rel="next">Next</a></nav>
        """.trimIndent()
        val page = XXXParodyHDParser.parseListPage(html)
        assertEquals(1, page.items.size)
        assertTrue(page.hasNext)
        val item = page.items.first()
        assertEquals("pl4y-8", item.videoCode)
        assertEquals("Pl4y - XXX Parody", item.title)
        assertEquals("2025", item.uploadTime)
        assertEquals("2:52:00", item.duration)
        assertEquals("DORCEL (English)", item.currentArtist)
        assertTrue(item.coverUrl.contains("resize=360,540"))
    }

    @Test
    fun searchPaginationBuildsExpectedUrls() {
        assertEquals("https://xxxparodyhd.net/?s=havoc", XXXParodyHDConstants.searchUrl("havoc", 1))
        assertEquals("https://xxxparodyhd.net/page/2/?s=havoc", XXXParodyHDConstants.searchUrl("havoc", 2))
        assertEquals("https://xxxparodyhd.net/category/gay-porn-movies/page/3/",
            XXXParodyHDConstants.pagedUrl("/category/gay-porn-movies/", 3))
    }

    @Test
    fun codeFromUrlRejectsRouteSegments() {
        assertEquals("pl4y-8", XXXParodyHDConstants.codeFromUrl("https://xxxparodyhd.net/pl4y-8/"))
        assertEquals(null, XXXParodyHDConstants.codeFromUrl("https://xxxparodyhd.net/movies/"))
        assertEquals(null, XXXParodyHDConstants.codeFromUrl("https://xxxparodyhd.net/category/gay-porn-movies/"))
        assertEquals("pl4y-8",
            XXXParodyHDConstants.parseVideoReference("https://xxxparodyhd.net/pl4y-8/?utm=1"))
    }

    @Test
    fun parsesDetailMetadataServersAndDownloads() {
        val servers = (
            "[{\"u\":\"https://seen.st/e/xtFYiglFD5zz\",\"t\":\"iframe\",\"l\":\"Seen\",\"h\":\"056da492a6\",\"g\":\"top\",\"x\":\"seen\"}," +
                "{\"u\":\"https://flyfile.app/embed/KIzcoaESkQ05Spq\",\"t\":\"iframe\",\"l\":\"FlyFile\",\"h\":\"7faf74dfaf\",\"g\":\"top\",\"x\":\"flyfile\"}]"
            ).replace("\"", "&quot;")
        val html = """
            <script type="application/ld+json">{"@context":"https://schema.org","@graph":[
              {"@type":"VideoObject","name":"Pl4y XXX Parody HD","duration":"PT2H52M",
               "thumbnailUrl":"https://i0.wp.com/pandanetwork.club/movies/wp-content/uploads/2026/10/16/18/4969332.jpg?resize=720,1080",
               "uploadDate":"2026-12-25T05:06:15+00:00"}
            ]}</script>
            <meta name="description" content="Pl4y is a 2025 XXX parody from DORCEL.">
            <article class="vid post-133394">
              <span class="vid__k">4K Ultra HD</span>
              <h1 class="vid__t">Pl4y - XXX Parody</h1>
              <div class="vid__bar">
                <span class="st st--views"><b data-views>42</b> views</span>
                <span class="st st--duration">2:52:00</span>
                <time datetime="2026-12-25T05:06:15+00:00">December 25, 2026</time>
                <span class="st st--year">2025</span>
              </div>
              <div class="vote" data-id="133394"><span data-c="up">7</span><span data-c="down">3</span><span data-c="pct">70%</span></div>
              <div class="embx" data-u="https://xxxparodyhd.net/video-embed/133394/">
                <textarea class="embx__code">&lt;iframe src="https://xxxparodyhd.net/video-embed/133394/"&gt;&lt;/iframe&gt;</textarea>
              </div>
              <section class="hlm" data-post="133394" data-servers="$servers"></section>
              <div class="hlm-row hlm-row--download">
                <a class="hlm-btn" href="https://rapidgator.net/file/84f534f982910d73fa3294edf4c5107b" data-x="rapidgator">
                  <span class="hlm-btn__label">Rapidgator</span>
                </a>
              </div>
              <div class="info">
                <div class="row row--stars"><b>Pornstars</b><div class="row__v"><a class="chip chip--star" href="https://xxxparodyhd.net/pornstar/alex-charger/">Alex Charger</a></div></div>
                <div class="row"><b>Studio</b><div class="row__v"><a class="chip" href="https://xxxparodyhd.net/director/dorcel-english/">DORCEL (English)</a></div></div>
                <div class="row"><b>Genres</b><div class="row__v"><a class="chip" href="https://xxxparodyhd.net/genre/4k-ultra-hd/">4K Ultra HD</a></div></div>
                <div class="row"><b>Category</b><div class="row__v"><a class="chip" href="https://xxxparodyhd.net/category/porn-movies/">Porn Movies</a></div></div>
                <div class="row"><b>Director</b><div class="row__v"><a class="chip" href="https://xxxparodyhd.net/directors/frank-major/">Frank Major</a></div></div>
                <div class="row"><b>Release Year</b><div class="row__v"><a class="chip" href="https://xxxparodyhd.net/release-year/2025/">2025</a></div></div>
              </div>
            </article>
            <section class="rs rs--single"><div class="rs__l"><a class="chip" href="https://xxxparodyhd.net/?s=havoc+studio">havoc studio</a></div></section>
            <section class="sec"><h2>Related Movies</h2>${card.replace("pl4y-8", "iconic-eve-sweet")}</section>
        """.trimIndent()
        val detail = XXXParodyHDParser.parseDetail(html, "pl4y-8")!!
        assertEquals("Pl4y - XXX Parody", detail.title)
        assertEquals("4K Ultra HD", detail.resolution)
        assertEquals("DORCEL (English)", detail.studio)
        assertEquals("2026-12-25", detail.date)
        assertEquals(10320L, detail.durationSeconds)
        assertEquals(2, detail.embeds.size)
        assertEquals("Seen", detail.embeds.first().label)
        assertEquals("seen", detail.embeds.first().key)
        assertEquals(1, detail.downloads.size)
        assertEquals("Rapidgator", detail.downloads.first().label)
        assertEquals(1, detail.categories.size)
        assertEquals(1, detail.tags.size)
        assertEquals(1, detail.related.size)
        assertEquals("133394", detail.postId)
        assertEquals("42", detail.views)
        assertEquals("2025", detail.year)
        assertEquals("7", detail.likes)
        assertEquals("3", detail.dislikes)
        assertEquals("70", detail.ratingPercent)
        assertEquals("Pl4y is a 2025 XXX parody from DORCEL.", detail.description)
        assertEquals("https://xxxparodyhd.net/video-embed/133394/", detail.embedUrl)
        assertTrue(detail.embedCode.contains("<iframe"))
        assertEquals("Frank Major", detail.director.first().title)
        assertEquals("2025", detail.releaseYear.first().title)
        assertEquals("havoc studio", detail.recentSearches.first().title)
        assertFalse(detail.coverUrl.isBlank())
    }

    @Test
    fun parsesTermDirectoriesAndLetterIndex() {
        val studios = """
            <article class="page-c page-c--terms">
              <h1 class="page-c__t">Porn Studios</h1>
              <div class="tbar">
                <form class="tsearch" method="get" action="https://xxxparodyhd.net/parody-studios/"><input name="ts"></form>
                <nav class="az"><a href="https://xxxparodyhd.net/parody-studios/" class="on">All</a>
                  <a href="https://xxxparodyhd.net/parody-studios/?l=a">A</a></nav>
                <div class="tabs"><a href="https://xxxparodyhd.net/parody-studios/?sort=pop" class="on">Popular</a>
                  <a href="https://xxxparodyhd.net/parody-studios/?sort=az">A-Z</a></div>
              </div>
              <div class="tgrid tgrid--logos">
                <a class="tcard" href="https://xxxparodyhd.net/director/elegant-angel/">
                  <span class="tcard__l"><img src="https://i0.wp.com/example.com/1.jpg?resize=160,240" alt="Elegant Angel"></span>
                  <b>Elegant Angel</b><small>2,019 movies</small>
                </a>
              </div>
            </article>
        """.trimIndent()
        val studioPage = XXXParodyHDParser.parseTermsPage(studios)
        assertEquals("Porn Studios", studioPage.title)
        assertEquals(1, studioPage.terms.size)
        assertEquals("Elegant Angel", studioPage.terms.first().title)
        assertEquals("2,019 movies", studioPage.terms.first().count)
        assertEquals("/director/elegant-angel/", studioPage.terms.first().path)
        assertEquals(2, studioPage.letters.size)
        assertEquals(2, studioPage.sorts.size)
        assertTrue(studioPage.hasSearch)

        val genres = """
            <article class="page-c page-c--terms"><h1 class="page-c__t">Porn Genres</h1>
              <div class="chips chips--lg">
                <a class="chip" href="https://xxxparodyhd.net/genre/70s/">&#039;70s <small>733</small></a>
              </div>
            </article>
        """.trimIndent()
        val genrePage = XXXParodyHDParser.parseTermsPage(genres)
        assertEquals("'70s", genrePage.terms.first().title)
        assertEquals("733", genrePage.terms.first().count)

        val az = """
            <nav class="azb azb--big"><a href="https://xxxparodyhd.net/parody-a-z/a/"><b>A</b><small>10,202 movies</small></a></nav>
        """.trimIndent()
        val azPage = XXXParodyHDParser.parseTermsPage(az)
        assertEquals("A", azPage.terms.first().title)
        assertEquals("/parody-a-z/a/", azPage.terms.first().path)

        assertTrue(XXXParodyHDConstants.isTermsPath("/parody-studios/"))
        assertFalse(XXXParodyHDConstants.isTermsPath("/movies/"))
        assertEquals(
            "https://xxxparodyhd.net/parody-studios/?l=a&sort=az&ts=private",
            XXXParodyHDConstants.termsUrl("/parody-studios/", "a", "az", "private"),
        )
    }

    @Test
    fun extractsSeenAndMixDropAndVinovo() {
        assertEquals(
            "https://cdn.seen.st/m/xtFYiglFD5zz/index.m3u8?e=1&s=x",
            XXXParodyHDExtractors.seen("""{"id":"xtFYiglFD5zz","src":"https://cdn.seen.st/m/xtFYiglFD5zz/index.m3u8?e=1&s=x"}"""),
        )
        val packed = """eval(function(p,a,c,k,e,d){while(c--)if(k[c])p=p.replace(new RegExp('\b'+c.toString(a)+'\b','g'),k[c]);return p}('1.9="//3.8.2/5/4.6?s=7";',10,10,'|MDCore|net|cdn|677ko6olbz6e09|v2|mp4|sig|mxcontent|wurl'.split('|'),0,{}))"""
        assertEquals(
            "https://cdn.mxcontent.net/v2/677ko6olbz6e09.mp4?s=sig",
            XXXParodyHDExtractors.mixdrop(packed),
        )
        val vinovo = """<meta name="token" content="abc123"><meta name="file_code" content="9qq37jj6sy76qv"><div data-base="https://fs-af093e.vincdn.net">"""
        assertEquals("abc123", XXXParodyHDExtractors.vinovoMeta(vinovo)?.token)
        assertEquals("9qq37jj6sy76qv", XXXParodyHDExtractors.vinovoMeta(vinovo)?.fileCode)
        assertEquals("https://fs-af093e.vincdn.net", XXXParodyHDExtractors.vinovoMeta(vinovo)?.base)
        assertEquals("KIzcoaESkQ05Spq", XXXParodyHDExtractors.flyfileCode("https://flyfile.app/embed/KIzcoaESkQ05Spq"))
        assertEquals("/pass_md5/abc/token123", XXXParodyHDExtractors.doodPass("var url='/pass_md5/abc/token123';"))
    }
}
