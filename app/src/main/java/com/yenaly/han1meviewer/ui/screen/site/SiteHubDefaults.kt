package com.yenaly.han1meviewer.ui.screen.site

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.navigation3.runtime.NavKey
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.SitesHub.AzNude.ui.navigation.AzNudeHistoryRoute
import com.yenaly.han1meviewer.SitesHub.Balbums.ui.navigation.BalbumsHistoryRoute
import com.yenaly.han1meviewer.SitesHub.BestBondageVideos.ui.navigation.BestBondageVideosHistoryRoute
import com.yenaly.han1meviewer.SitesHub.Blinkgirl.ui.navigation.BlinkgirlHistoryRoute
import com.yenaly.han1meviewer.SitesHub.Buondua.ui.navigation.BuonduaHistoryRoute
import com.yenaly.han1meviewer.SitesHub.CamCaps.ui.navigation.CamCapsHistoryRoute
import com.yenaly.han1meviewer.SitesHub.CandidShiny.ui.navigation.CandidShinyHistoryRoute
import com.yenaly.han1meviewer.SitesHub.Coomer.ui.navigation.CoomerHistoryRoute
import com.yenaly.han1meviewer.SitesHub.Coser.ui.navigation.CoserHistoryRoute
import com.yenaly.han1meviewer.SitesHub.CosplayPornTube.ui.navigation.CosplayPornTubeHistoryRoute
import com.yenaly.han1meviewer.SitesHub.Cosplayboobs.ui.navigation.CosplayboobsHistoryRoute
import com.yenaly.han1meviewer.SitesHub.Cosplaytele.ui.navigation.CosplayteleHistoryRoute
import com.yenaly.han1meviewer.SitesHub.FapFolder.ui.navigation.FapFolderHistoryRoute
import com.yenaly.han1meviewer.SitesHub.FuckingSession.ui.navigation.FuckingSessionHistoryRoute
import com.yenaly.han1meviewer.SitesHub.FullVideos.ui.navigation.FullVideosHistoryRoute
import com.yenaly.han1meviewer.SitesHub.HentaiMama.ui.navigation.HentaiMamaHistoryRoute
import com.yenaly.han1meviewer.SitesHub.HornySimp.ui.navigation.HornySimpHistoryRoute
import com.yenaly.han1meviewer.SitesHub.JavDock.ui.navigation.JavDockHistoryRoute
import com.yenaly.han1meviewer.SitesHub.JavGuru.ui.navigation.JavGuruHistoryRoute
import com.yenaly.han1meviewer.SitesHub.JavMost.ui.navigation.JavMostHistoryRoute
import com.yenaly.han1meviewer.SitesHub.LatestLeaks.ui.navigation.LatestLeaksHistoryRoute
import com.yenaly.han1meviewer.SitesHub.PornHoarder.ui.navigation.PornHoarderHistoryRoute
import com.yenaly.han1meviewer.SitesHub.XXXParodyHD.ui.navigation.XXXParodyHDHistoryRoute
import com.yenaly.han1meviewer.SitesHub.LeakGallery.ui.navigation.LeakGalleryHistoryRoute
import com.yenaly.han1meviewer.SitesHub.MissAV.ui.navigation.MissAvHistoryRoute
import com.yenaly.han1meviewer.SitesHub.OnAir.ui.navigation.OnAirHistoryRoute
import com.yenaly.han1meviewer.SitesHub.PerverZija.ui.navigation.PerverZijaHistoryRoute
import com.yenaly.han1meviewer.SitesHub.PornHub.ui.navigation.PornHubHistoryRoute
import com.yenaly.han1meviewer.SitesHub.PornOne.ui.navigation.PornOneHistoryRoute
import com.yenaly.han1meviewer.SitesHub.RouVideo.ui.navigation.RouVideoHistoryRoute
import com.yenaly.han1meviewer.SitesHub.Strawberry.ui.navigation.StrawberryHistoryRoute
import com.yenaly.han1meviewer.SitesHub.StrawberryFields.ui.navigation.StrawberryFieldsHistoryRoute
import com.yenaly.han1meviewer.SitesHub.SupJav.ui.navigation.SupJavHistoryRoute
import com.yenaly.han1meviewer.SitesHub.Thotvid.ui.navigation.ThotvidHistoryRoute
import com.yenaly.han1meviewer.SitesHub.Wumaobi.ui.navigation.WumaobiHistoryRoute
import com.yenaly.han1meviewer.SitesHub.XFetish.ui.navigation.XFetishHistoryRoute
import com.yenaly.han1meviewer.SitesHub.XXXTube.ui.navigation.XXXTubeHistoryRoute
import com.yenaly.han1meviewer.SitesHub.PimpBunny.ui.navigation.PimpBunnyHistoryRoute
import com.yenaly.han1meviewer.SitesHub.Sxyprn.ui.navigation.SxyprnHistoryRoute
import com.yenaly.han1meviewer.ui.navigation.CrossSiteNavigator
import com.yenaly.han1meviewer.ui.navigation.Navigator

/*
 * The default cards of the Library and My Account bottom tabs, for every site.
 * A site's hub config only lists what is special to that site.
 */

/** The on-device watch history screen of each site. A site without one gets no History card. */
private fun localHistoryRoute(site: SiteType): NavKey? = when (site) {
    SiteType.AZNUDE -> AzNudeHistoryRoute
    SiteType.BALBUMS -> BalbumsHistoryRoute
    SiteType.BESTBONDAGEVIDEOS -> BestBondageVideosHistoryRoute
    SiteType.BLINKGIRL -> BlinkgirlHistoryRoute
    SiteType.BUONDUA -> BuonduaHistoryRoute
    SiteType.CAMCAPS -> CamCapsHistoryRoute
    SiteType.CANDIDSHINY -> CandidShinyHistoryRoute
    SiteType.COOMER -> CoomerHistoryRoute
    SiteType.COSER -> CoserHistoryRoute
    SiteType.COSPLAYBOOBS -> CosplayboobsHistoryRoute
    SiteType.COSPLAYPORNTUBE -> CosplayPornTubeHistoryRoute
    SiteType.COSPLAYTELE -> CosplayteleHistoryRoute
    SiteType.FAPFOLDER -> FapFolderHistoryRoute
    SiteType.FUCKINGSESSION -> FuckingSessionHistoryRoute
    SiteType.FULLVIDEOS -> FullVideosHistoryRoute
    SiteType.HENTAIMAMA -> HentaiMamaHistoryRoute
    SiteType.HORNYSIMP -> HornySimpHistoryRoute
    SiteType.JAVDOCK -> JavDockHistoryRoute
    SiteType.JAVGURU -> JavGuruHistoryRoute
    SiteType.JAVMOST -> JavMostHistoryRoute
    SiteType.LEAKGALLERY -> LeakGalleryHistoryRoute
    SiteType.MISSAV -> MissAvHistoryRoute
    SiteType.ONAIR -> OnAirHistoryRoute
    SiteType.PERVERZIJA -> PerverZijaHistoryRoute
    SiteType.PORNHUB -> PornHubHistoryRoute
    SiteType.PORNONE -> PornOneHistoryRoute
    SiteType.ROUVIDEO -> RouVideoHistoryRoute
    SiteType.STRAWBERRY -> StrawberryHistoryRoute
    SiteType.STRAWBERRYFIELDS -> StrawberryFieldsHistoryRoute
    SiteType.SUPJAV -> SupJavHistoryRoute
    SiteType.THOTVID -> ThotvidHistoryRoute
    SiteType.WUMAOBI -> WumaobiHistoryRoute
    SiteType.XFETISH -> XFetishHistoryRoute
    SiteType.XXXTUBE -> XXXTubeHistoryRoute
    SiteType.PIMPBUNNY -> PimpBunnyHistoryRoute
    SiteType.SXYPRN -> SxyprnHistoryRoute
    SiteType.LATESTLEAKS -> LatestLeaksHistoryRoute
    SiteType.XXXPARODYHD -> XXXParodyHDHistoryRoute
    SiteType.PORNHOARDER -> PornHoarderHistoryRoute
    else -> null
}

/** Library tab: "On device", then the site's section starting with its History card. */
@Composable
fun defaultLibrarySections(
    site: SiteType,
    navigator: Navigator,
    common: CommonProfileEntries,
    siteEntries: List<SiteHubEntry> = emptyList(),
    includeDownloads: Boolean = true,
    includeImageDownloads: Boolean = true,
    includeGifDownloads: Boolean = true,
): List<SiteHubSection> {
    val history = localHistoryRoute(site)?.let { route ->
        SiteHubEntry(
            key = "history",
            title = stringResource(R.string.watch_history),
            subtitle = stringResource(R.string.content_library_history_desc),
            icon = Icons.Filled.History,
            onClick = { navigator.navigateSafely(route) },
        )
    }
    val onDevice = buildList {
        add(common.offlinePlaylist)
        if (includeDownloads) add(common.downloads)
        if (includeImageDownloads) add(common.imageDownloads)
        if (includeGifDownloads) add(common.gifDownloads)
    }
    val own = listOfNotNull(history) + siteEntries
    return buildList {
        add(SiteHubSection(stringResource(R.string.hub_section_on_device), onDevice))
        if (own.isNotEmpty()) add(SiteHubSection(CrossSiteNavigator.instance().siteLabel(site), own))
    }
}

/** My Account tab: the quick actions every site has, with the site's own ones in the middle. */
fun defaultProfileActions(
    common: CommonProfileEntries,
    siteActions: List<SiteHubEntry> = emptyList(),
): List<SiteHubEntry> =
    listOf(common.settings, common.checkIn, common.switchSite) + siteActions +
        listOf(common.allHistory, common.update)
