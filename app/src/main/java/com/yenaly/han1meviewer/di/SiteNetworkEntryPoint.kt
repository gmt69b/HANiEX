package com.yenaly.han1meviewer.di

import android.content.Context
import com.yenaly.han1meviewer.SitesHub.Blinkgirl.data.remote.BlinkgirlNetwork
import com.yenaly.han1meviewer.SitesHub.Buondua.data.remote.BuonduaNetwork
import com.yenaly.han1meviewer.SitesHub.Coomer.data.remote.CoomerNetwork
import com.yenaly.han1meviewer.SitesHub.Coser.data.remote.CoserNetwork
import com.yenaly.han1meviewer.SitesHub.Cosplayboobs.data.remote.CosplayboobsNetwork
import com.yenaly.han1meviewer.SitesHub.Cosplaytele.data.remote.CosplayteleNetwork
import com.yenaly.han1meviewer.SitesHub.FuckingSession.data.remote.FuckingSessionNetwork
import com.yenaly.han1meviewer.SitesHub.BestBondageVideos.data.remote.BestBondageVideosNetwork
import com.yenaly.han1meviewer.SitesHub.FullVideos.data.remote.FullVideosNetwork
import com.yenaly.han1meviewer.SitesHub.HornySimp.data.remote.HornySimpNetwork
import com.yenaly.han1meviewer.SitesHub.JavDock.data.remote.JavDockNetwork
import com.yenaly.han1meviewer.SitesHub.JavGuru.data.remote.JavGuruNetwork
import com.yenaly.han1meviewer.SitesHub.JavMost.data.remote.JavMostNetwork
import com.yenaly.han1meviewer.SitesHub.PerverZija.data.remote.PerverZijaNetwork
import com.yenaly.han1meviewer.SitesHub.SupJav.data.remote.SupJavNetwork
import com.yenaly.han1meviewer.SitesHub.Thotvid.data.remote.ThotvidNetwork
import com.yenaly.han1meviewer.SitesHub.Balbums.data.remote.BalbumsNetwork
import com.yenaly.han1meviewer.SitesHub.XFetish.data.remote.XFetishNetwork
import com.yenaly.han1meviewer.SitesHub.CandidShiny.data.remote.CandidShinyNetwork
import com.yenaly.han1meviewer.SitesHub.CamCaps.data.remote.CamCapsNetwork
import com.yenaly.han1meviewer.SitesHub.AzNude.data.remote.AzNudeNetwork
import com.yenaly.han1meviewer.SitesHub.XXXTube.data.remote.XXXTubeNetwork
import com.yenaly.han1meviewer.SitesHub.PornOne.data.remote.PornOneNetwork
import com.yenaly.han1meviewer.SitesHub.CosplayPornTube.data.remote.CosplayPornTubeNetwork
import com.yenaly.han1meviewer.SitesHub.OnAir.data.remote.OnAirNetwork
import com.yenaly.han1meviewer.SitesHub.Strawberry.data.remote.StrawberryNetwork
import com.yenaly.han1meviewer.SitesHub.FapFolder.data.remote.FapFolderNetwork
import com.yenaly.han1meviewer.SitesHub.HentaiMama.data.remote.HentaiMamaNetwork
import com.yenaly.han1meviewer.SitesHub.XHamster.data.remote.XHamsterNetwork
import com.yenaly.han1meviewer.SitesHub.RouVideo.data.remote.RouVideoNetwork
import com.yenaly.han1meviewer.SitesHub.Wumaobi.data.remote.WumaobiNetwork
import com.yenaly.han1meviewer.SitesHub.MissAV.data.remote.MissAvNetwork
import com.yenaly.han1meviewer.SitesHub.RedGifs.data.remote.RedGifsNetwork
import com.yenaly.han1meviewer.SitesHub.LeakGallery.data.remote.LeakGalleryNetwork
import com.yenaly.han1meviewer.SitesHub.StrawberryFields.data.remote.StrawberryFieldsNetwork
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent

@EntryPoint
@InstallIn(SingletonComponent::class)
interface SiteNetworkEntryPoint {
    fun blinkgirlNetwork(): BlinkgirlNetwork
    fun buonduaNetwork(): BuonduaNetwork
    fun coomerNetwork(): CoomerNetwork
    fun coserNetwork(): CoserNetwork
    fun cosplayboobsNetwork(): CosplayboobsNetwork
    fun cosplayteleNetwork(): CosplayteleNetwork
    fun fuckingSessionNetwork(): FuckingSessionNetwork
    fun bestBondageVideosNetwork(): BestBondageVideosNetwork
    fun fullVideosNetwork(): FullVideosNetwork
    fun hornySimpNetwork(): HornySimpNetwork
    fun javDockNetwork(): JavDockNetwork
    fun javGuruNetwork(): JavGuruNetwork
    fun javMostNetwork(): JavMostNetwork
    fun perverZijaNetwork(): PerverZijaNetwork
    fun supJavNetwork(): SupJavNetwork
    fun thotvidNetwork(): ThotvidNetwork
    fun xXXTubeNetwork(): XXXTubeNetwork
    fun pimpBunnyNetwork(): com.yenaly.han1meviewer.SitesHub.PimpBunny.data.remote.PimpBunnyNetwork
    fun sxyprnNetwork(): com.yenaly.han1meviewer.SitesHub.Sxyprn.data.remote.SxyprnNetwork
    fun latestLeaksNetwork(): com.yenaly.han1meviewer.SitesHub.LatestLeaks.data.remote.LatestLeaksNetwork
    fun xxxParodyHdNetwork(): com.yenaly.han1meviewer.SitesHub.XXXParodyHD.data.remote.XXXParodyHDNetwork
    fun pornHoarderNetwork(): com.yenaly.han1meviewer.SitesHub.PornHoarder.data.remote.PornHoarderNetwork
    fun pornOneNetwork(): PornOneNetwork
    fun cosplayPornTubeNetwork(): CosplayPornTubeNetwork
    fun balbumsNetwork(): BalbumsNetwork
    fun xfetishNetwork(): XFetishNetwork
    fun candidShinyNetwork(): CandidShinyNetwork
    fun camCapsNetwork(): CamCapsNetwork
    fun azNudeNetwork(): AzNudeNetwork
    fun pornHubNetwork(): com.yenaly.han1meviewer.SitesHub.PornHub.data.remote.PornHubNetwork
    fun onAirNetwork(): OnAirNetwork
    fun strawberryNetwork(): StrawberryNetwork
    fun fapFolderNetwork(): FapFolderNetwork
    fun hentaiMamaNetwork(): HentaiMamaNetwork
    fun xHamsterNetwork(): XHamsterNetwork
    fun rouVideoNetwork(): RouVideoNetwork
    fun wumaobiNetwork(): WumaobiNetwork
    fun missAvNetwork(): MissAvNetwork
    fun redGifsNetwork(): RedGifsNetwork
    fun leakGalleryNetwork(): LeakGalleryNetwork
    fun strawberryFieldsNetwork(): StrawberryFieldsNetwork

    companion object {
        fun get(context: Context): SiteNetworkEntryPoint =
            EntryPointAccessors.fromApplication(
                context.applicationContext,
                SiteNetworkEntryPoint::class.java,
            )
    }
}
