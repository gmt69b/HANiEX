package com.yenaly.han1meviewer.di

import android.content.Context
import com.yenaly.han1meviewer.SitesHub.Blinkgirl.common.BlinkgirlImageLoader
import com.yenaly.han1meviewer.SitesHub.Buondua.common.BuonduaImageLoader
import com.yenaly.han1meviewer.SitesHub.Coomer.common.CoomerImageLoader
import com.yenaly.han1meviewer.SitesHub.Coser.common.CoserImageLoader
import com.yenaly.han1meviewer.SitesHub.Cosplayboobs.common.CosplayboobsImageLoader
import com.yenaly.han1meviewer.SitesHub.Cosplaytele.common.CosplayteleImageLoader
import com.yenaly.han1meviewer.SitesHub.FuckingSession.common.FuckingSessionImageLoader
import com.yenaly.han1meviewer.SitesHub.BestBondageVideos.common.BestBondageVideosImageLoader
import com.yenaly.han1meviewer.SitesHub.FullVideos.common.FullVideosImageLoader
import com.yenaly.han1meviewer.SitesHub.HentaiMama.common.HentaiMamaImageLoader
import com.yenaly.han1meviewer.SitesHub.HornySimp.common.HornySimpImageLoader
import com.yenaly.han1meviewer.SitesHub.JavDock.common.JavDockImageLoader
import com.yenaly.han1meviewer.SitesHub.JavGuru.common.JavGuruImageLoader
import com.yenaly.han1meviewer.SitesHub.JavMost.common.JavMostImageLoader
import com.yenaly.han1meviewer.SitesHub.LeakGallery.common.LeakGalleryImageLoader
import com.yenaly.han1meviewer.SitesHub.PerverZija.common.PerverZijaImageLoader
import com.yenaly.han1meviewer.SitesHub.RedGifs.common.RedGifsImageLoader
import com.yenaly.han1meviewer.SitesHub.RouVideo.common.RouVideoImageLoader
import com.yenaly.han1meviewer.SitesHub.StrawberryFields.common.StrawberryFieldsImageLoader
import com.yenaly.han1meviewer.SitesHub.SupJav.common.SupJavImageLoader
import com.yenaly.han1meviewer.SitesHub.Thotvid.common.ThotvidImageLoader
import com.yenaly.han1meviewer.SitesHub.Wumaobi.common.WumaobiImageLoader
import com.yenaly.han1meviewer.SitesHub.XHamster.common.XHamsterImageLoader
import com.yenaly.han1meviewer.SitesHub.XXXTube.common.XXXTubeImageLoader
import com.yenaly.han1meviewer.SitesHub.PornOne.common.PornOneImageLoader
import com.yenaly.han1meviewer.SitesHub.Balbums.common.BalbumsImageLoader
import com.yenaly.han1meviewer.SitesHub.XFetish.common.XFetishImageLoader
import com.yenaly.han1meviewer.SitesHub.CandidShiny.common.CandidShinyImageLoader
import com.yenaly.han1meviewer.SitesHub.CamCaps.common.CamCapsImageLoader
import com.yenaly.han1meviewer.SitesHub.AzNude.common.AzNudeImageLoader
import com.yenaly.han1meviewer.SitesHub.CosplayPornTube.common.CosplayPornTubeImageLoader
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent

@EntryPoint
@InstallIn(SingletonComponent::class)
interface SiteImageLoaderEntryPoint {
    fun blinkgirlImageLoader(): BlinkgirlImageLoader
    fun buonduaImageLoader(): BuonduaImageLoader
    fun coomerImageLoader(): CoomerImageLoader
    fun coserImageLoader(): CoserImageLoader
    fun cosplayboobsImageLoader(): CosplayboobsImageLoader
    fun cosplayteleImageLoader(): CosplayteleImageLoader
    fun fuckingSessionImageLoader(): FuckingSessionImageLoader
    fun bestBondageVideosImageLoader(): BestBondageVideosImageLoader
    fun fullVideosImageLoader(): FullVideosImageLoader
    fun hentaiMamaImageLoader(): HentaiMamaImageLoader
    fun hornySimpImageLoader(): HornySimpImageLoader
    fun javDockImageLoader(): JavDockImageLoader
    fun javGuruImageLoader(): JavGuruImageLoader
    fun javMostImageLoader(): JavMostImageLoader
    fun leakGalleryImageLoader(): LeakGalleryImageLoader
    fun perverZijaImageLoader(): PerverZijaImageLoader
    fun redGifsImageLoader(): RedGifsImageLoader
    fun rouVideoImageLoader(): RouVideoImageLoader
    fun strawberryFieldsImageLoader(): StrawberryFieldsImageLoader
    fun supJavImageLoader(): SupJavImageLoader
    fun thotvidImageLoader(): ThotvidImageLoader
    fun wumaobiImageLoader(): WumaobiImageLoader
    fun xHamsterImageLoader(): XHamsterImageLoader
    fun xXXTubeImageLoader(): XXXTubeImageLoader
    fun pimpBunnyImageLoader(): com.yenaly.han1meviewer.SitesHub.PimpBunny.common.PimpBunnyImageLoader
    fun sxyprnImageLoader(): com.yenaly.han1meviewer.SitesHub.Sxyprn.common.SxyprnImageLoader
    fun latestLeaksImageLoader(): com.yenaly.han1meviewer.SitesHub.LatestLeaks.common.LatestLeaksImageLoader
    fun xxxParodyHdImageLoader(): com.yenaly.han1meviewer.SitesHub.XXXParodyHD.common.XXXParodyHDImageLoader
    fun pornHoarderImageLoader(): com.yenaly.han1meviewer.SitesHub.PornHoarder.common.PornHoarderImageLoader
    fun pornOneImageLoader(): PornOneImageLoader
    fun cosplayPornTubeImageLoader(): CosplayPornTubeImageLoader
    fun balbumsImageLoader(): BalbumsImageLoader
    fun xfetishImageLoader(): XFetishImageLoader
    fun candidShinyImageLoader(): CandidShinyImageLoader
    fun camCapsImageLoader(): CamCapsImageLoader
    fun azNudeImageLoader(): AzNudeImageLoader
    fun pornHubImageLoader(): com.yenaly.han1meviewer.SitesHub.PornHub.common.PornHubImageLoader

    companion object {
        fun get(context: Context): SiteImageLoaderEntryPoint =
            EntryPointAccessors.fromApplication(
                context.applicationContext,
                SiteImageLoaderEntryPoint::class.java,
            )
    }
}
