package com.yenaly.han1meviewer.util.cloudflare

import android.content.Context
import com.yenaly.han1meviewer.SitesHub.AzNude.common.AzNudeConstants
import com.yenaly.han1meviewer.SitesHub.Balbums.common.BalbumsConstants
import com.yenaly.han1meviewer.SitesHub.BestBondageVideos.common.BestBondageVideosConstants
import com.yenaly.han1meviewer.SitesHub.Blinkgirl.common.BlinkgirlConstants
import com.yenaly.han1meviewer.SitesHub.Buondua.common.BuonduaConstants
import com.yenaly.han1meviewer.SitesHub.CamCaps.common.CamCapsConstants
import com.yenaly.han1meviewer.SitesHub.CandidShiny.common.CandidShinyConstants
import com.yenaly.han1meviewer.SitesHub.Coser.common.CoserConstants
import com.yenaly.han1meviewer.SitesHub.CosplayPornTube.common.CosplayPornTubeConstants
import com.yenaly.han1meviewer.SitesHub.Cosplayboobs.common.CosplayboobsConstants
import com.yenaly.han1meviewer.SitesHub.Cosplaytele.common.CosplayteleConstants
import com.yenaly.han1meviewer.SitesHub.FuckingSession.common.FuckingSessionConstants
import com.yenaly.han1meviewer.SitesHub.FullVideos.common.FullVideosConstants
import com.yenaly.han1meviewer.SitesHub.HentaiMama.common.HentaiMamaConstants
import com.yenaly.han1meviewer.SitesHub.HentaiMama.data.remote.HentaiMamaNetwork
import com.yenaly.han1meviewer.SitesHub.HornySimp.common.HornySimpConstants
import com.yenaly.han1meviewer.SitesHub.JavDock.common.JavDockConstants
import com.yenaly.han1meviewer.SitesHub.JavGuru.common.JavGuruConstants
import com.yenaly.han1meviewer.SitesHub.JavMost.common.JavMostConstants
import com.yenaly.han1meviewer.SitesHub.LatestLeaks.common.LatestLeaksConstants
import com.yenaly.han1meviewer.SitesHub.MissAV.common.MissAvConstants
import com.yenaly.han1meviewer.SitesHub.PerverZija.common.PerverZijaConstants
import com.yenaly.han1meviewer.SitesHub.PornHoarder.common.PornHoarderConstants
import com.yenaly.han1meviewer.SitesHub.PornOne.common.PornOneConstants
import com.yenaly.han1meviewer.SitesHub.RouVideo.common.RouVideoConstants
import com.yenaly.han1meviewer.SitesHub.SupJav.common.SupJavConstants
import com.yenaly.han1meviewer.SitesHub.Sxyprn.common.SxyprnConstants
import com.yenaly.han1meviewer.SitesHub.Thotvid.common.ThotvidConstants
import com.yenaly.han1meviewer.SitesHub.Wumaobi.common.WumaobiConstants
import com.yenaly.han1meviewer.SitesHub.XFetish.common.XFetishConstants
import com.yenaly.han1meviewer.SitesHub.XHamster.common.XHamsterConstants
import com.yenaly.han1meviewer.SitesHub.XXXTube.common.XXXTubeConstants

/** Cloudflare handling for one site: its cookies, verification manager and interceptor. */
class CloudflareSite internal constructor(
    val key: String,
    tag: String,
    prefix: String,
    private val hostnames: () -> Array<String>,
    private val baseUrl: () -> String,
    private val extraBaseUrls: () -> List<String>,
) {
    private val interceptorTag = "${tag}CloudflareInterceptor"

    val cookies = CloudflareCookieStore(
        tag = "${tag}CloudflareCookie",
        cookiePrefix = "${prefix}_cf_cookie",
        expiryPrefix = "${prefix}_cf_expiry",
    )

    private val manager = CloudflareVerificationManager(
        tag = "${tag}CloudflareManager",
        cookieStore = cookies,
        siteKey = key,
        baseUrl = baseUrl,
    )

    fun interceptor(context: Context) = CloudflareChallengeInterceptor(
        context = context,
        tag = interceptorTag,
        cookieStore = cookies,
        manager = manager,
        hostnames = hostnames,
        baseUrls = { listOf(baseUrl()) + extraBaseUrls() },
    )
}

/**
 * Every Cloudflare protected site. A new site only needs one entry here: no activity,
 * manifest entry or Hilt binding of its own.
 */
object CloudflareSites {

    private val byKey = mutableMapOf<String, CloudflareSite>()

    private fun site(
        key: String,
        tag: String,
        prefix: String,
        hostnames: () -> Array<String>,
        baseUrl: () -> String,
        extraBaseUrls: () -> List<String> = { emptyList() },
    ) = CloudflareSite(key, tag, prefix, hostnames, baseUrl, extraBaseUrls)
        .also { byKey[key] = it }

    fun find(key: String): CloudflareSite? = byKey[key]

    val azNude = site(
        key = "azNude", tag = "CC", prefix = "aznude",
        hostnames = { AzNudeConstants.HOSTNAME },
        baseUrl = { AzNudeConstants.BASE_URL },
    )

    val balbums = site(
        key = "balbums", tag = "Balbums", prefix = "balbums",
        hostnames = { BalbumsConstants.HOSTNAME + BalbumsConstants.BUNKR_HOSTS },
        baseUrl = { BalbumsConstants.BASE_URL },
    )

    val bestBondageVideos = site(
        key = "bestBondageVideos", tag = "BBV", prefix = "bbv",
        hostnames = { BestBondageVideosConstants.HOSTNAME },
        baseUrl = { BestBondageVideosConstants.BASE_URL },
    )

    val blinkgirl = site(
        key = "blinkgirl", tag = "BL", prefix = "bl",
        hostnames = { BlinkgirlConstants.HOSTNAME },
        baseUrl = { BlinkgirlConstants.BASE_URL },
    )

    val buondua = site(
        key = "buondua", tag = "BD", prefix = "bd",
        hostnames = { BuonduaConstants.HOSTNAME },
        baseUrl = { BuonduaConstants.BASE_URL },
    )

    val camCaps = site(
        key = "camCaps", tag = "CC", prefix = "camcaps",
        hostnames = { CamCapsConstants.HOSTNAME },
        baseUrl = { CamCapsConstants.BASE_URL },
    )

    val candidShiny = site(
        key = "candidShiny", tag = "CS", prefix = "cs",
        hostnames = { CandidShinyConstants.HOSTNAME },
        baseUrl = { CandidShinyConstants.BASE_URL },
    )

    val coser = site(
        key = "coser", tag = "Coser", prefix = "coser",
        hostnames = { CoserConstants.HOSTNAME },
        baseUrl = { CoserConstants.BASE_URL },
    )

    val cosplayPornTube = site(
        key = "cosplayPornTube", tag = "CosplayPornTube", prefix = "cosplayporntube",
        hostnames = { CosplayPornTubeConstants.HOSTNAME },
        baseUrl = { CosplayPornTubeConstants.BASE_URL },
    )

    val cosplayboobs = site(
        key = "cosplayboobs", tag = "CT", prefix = "ct",
        hostnames = { CosplayboobsConstants.HOSTNAME },
        baseUrl = { CosplayboobsConstants.BASE_URL },
    )

    val cosplaytele = site(
        key = "cosplaytele", tag = "CT", prefix = "ct",
        hostnames = { CosplayteleConstants.HOSTNAME },
        baseUrl = { CosplayteleConstants.BASE_URL },
    )

    val fuckingSession = site(
        key = "fuckingSession", tag = "FS", prefix = "fs",
        hostnames = { FuckingSessionConstants.HOSTNAME },
        baseUrl = { FuckingSessionConstants.BASE_URL },
    )

    val fullVideos = site(
        key = "fullVideos", tag = "FV", prefix = "fv",
        hostnames = { FullVideosConstants.HOSTNAME },
        baseUrl = { FullVideosConstants.BASE_URL },
    )

    val hentaiMama = site(
        key = "hentaiMama", tag = "HM", prefix = "hm",
        hostnames = { HentaiMamaConstants.HOSTNAME },
        baseUrl = { HentaiMamaNetwork.get().baseUrl },
        extraBaseUrls = { listOf(HentaiMamaConstants.BASE_URL) },
    )

    val hornySimp = site(
        key = "hornySimp", tag = "HSimp", prefix = "hsimp",
        hostnames = { HornySimpConstants.HOSTNAME },
        baseUrl = { HornySimpConstants.BASE_URL },
    )

    val javDock = site(
        key = "javDock", tag = "JD", prefix = "jd",
        hostnames = { JavDockConstants.HOSTNAME },
        baseUrl = { JavDockConstants.BASE_URL },
    )

    val javGuru = site(
        key = "javGuru", tag = "JG", prefix = "jg",
        hostnames = { JavGuruConstants.HOSTNAME },
        baseUrl = { JavGuruConstants.BASE_URL },
    )

    val javMost = site(
        key = "javMost", tag = "SJ", prefix = "sj",
        hostnames = { JavMostConstants.HOSTNAME },
        baseUrl = { JavMostConstants.BASE_URL },
    )

    val perverZija = site(
        key = "perverZija", tag = "PZ", prefix = "pz",
        hostnames = { PerverZijaConstants.HOSTNAME },
        baseUrl = { PerverZijaConstants.BASE_URL },
    )

    val pornHoarder = site(
        key = "pornHoarder", tag = "PornHoarder", prefix = "ph",
        hostnames = { PornHoarderConstants.HOSTNAME },
        baseUrl = { PornHoarderConstants.BASE_URL },
    )

    val pornOne = site(
        key = "pornOne", tag = "PornOne", prefix = "pornone",
        hostnames = { PornOneConstants.HOSTNAME },
        baseUrl = { PornOneConstants.BASE_URL },
    )

    val rouVideo = site(
        key = "rouVideo", tag = "RV", prefix = "rv",
        hostnames = { RouVideoConstants.HOSTNAME },
        baseUrl = { RouVideoConstants.BASE_URL },
    )

    val supJav = site(
        key = "supJav", tag = "SJ", prefix = "sj",
        hostnames = { SupJavConstants.HOSTNAME },
        baseUrl = { SupJavConstants.BASE_URL },
    )

    val thotvid = site(
        key = "thotvid", tag = "Thotvid", prefix = "thotvid",
        hostnames = { ThotvidConstants.HOSTNAME },
        baseUrl = { ThotvidConstants.BASE_URL },
    )

    val wumaobi = site(
        key = "wumaobi", tag = "WMB", prefix = "wmb",
        hostnames = { WumaobiConstants.HOSTNAME },
        baseUrl = { WumaobiConstants.BASE_URL },
    )

    val xFetish = site(
        key = "xFetish", tag = "XFetish", prefix = "xfetish",
        hostnames = { XFetishConstants.HOSTNAME },
        baseUrl = { XFetishConstants.BASE_URL },
    )

    val xHamster = site(
        key = "xHamster", tag = "XH", prefix = "xh",
        hostnames = { XHamsterConstants.HOSTNAME },
        baseUrl = { XHamsterConstants.BASE_URL },
    )

    val xxxTube = site(
        key = "xxxTube", tag = "XXX", prefix = "xxx",
        hostnames = { XXXTubeConstants.HOSTNAME },
        baseUrl = { XXXTubeConstants.BASE_URL },
    )

    val sxyprn = site(
        key = "sxyprn", tag = "SXY", prefix = "sxy",
        hostnames = { SxyprnConstants.HOSTNAME },
        baseUrl = { SxyprnConstants.BASE_URL },
    )

    val latestLeaks = site(
        key = "latestLeaks", tag = "LL", prefix = "ll",
        hostnames = { LatestLeaksConstants.HOSTNAME },
        baseUrl = { LatestLeaksConstants.BASE_URL },
    )

    val missAv = site(
        key = "missAv", tag = "MissAv", prefix = "missav",
        hostnames = { MissAvConstants.MISSAV_HOSTNAME },
        baseUrl = { MissAvConstants.getPrimaryUrl() },
    )
}
