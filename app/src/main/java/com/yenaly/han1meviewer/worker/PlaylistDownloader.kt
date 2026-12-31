package com.yenaly.han1meviewer.worker

import com.yenaly.han1meviewer.HanimeResolution
import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteObjectsEntryPoint
import com.yenaly.han1meviewer.util.applicationContext
import android.content.Context
import android.util.Log
import com.yenaly.han1meviewer.HCacheManager
import com.yenaly.han1meviewer.Preferences
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.SitesHub.Hanime1.logic.model.HanimeVideo
import com.yenaly.han1meviewer.logic.DatabaseRepo
import com.yenaly.han1meviewer.logic.SiteCheckIn
import com.yenaly.han1meviewer.logic.entity.download.HanimeDownloadEntity
import com.yenaly.han1meviewer.logic.local.LocalPlaylistItem
import com.yenaly.han1meviewer.logic.state.DownloadState
import com.yenaly.han1meviewer.logic.state.VideoLoadingState
import com.yenaly.han1meviewer.logic.state.WebsiteState
import com.yenaly.han1meviewer.ui.component.GlobalDialogs
import com.yenaly.han1meviewer.ui.component.GlobalToasts
import com.yenaly.han1meviewer.util.DownloadLayout
import com.yenaly.han1meviewer.util.FapOwnerKind
import com.yenaly.han1meviewer.util.logId
import com.yenaly.han1meviewer.util.offline.OfflineFs
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap
import dagger.Lazy

private fun suffixOf(url: String): String {
    val path = (runCatching { java.net.URI(url).path }.getOrNull()
        ?: url.substringBefore('?')).lowercase()
    return if (path.contains(".m3u8")) "ts"
    else path.substringAfterLast('.', "").takeIf { it.length in 2..4 } ?: "mp4"
}

@Singleton
class PlaylistDownloader @Inject constructor(
    private val hCacheManager: Lazy<HCacheManager>,
    private val offlineFs: Lazy<OfflineFs>,
    private val hentaiMamaNetwork: Lazy<com.yenaly.han1meviewer.SitesHub.HentaiMama.data.remote.HentaiMamaNetwork>,
) {

    data class Item(
        val site: SiteType,
        val code: String,
        val title: String = "",
        val coverUrl: String? = null,
        val webUrl: String? = null,
    )

    data class Progress(val done: Int, val total: Int)

    /** Live state of one multi-select enqueue, shown in [GlobalDialogs.BatchEnqueueRequest]. */
    data class Batch(
        val current: Int = 0,
        val total: Int = 0,
        val added: Int = 0,
        val skipped: Int = 0,
        val failed: Int = 0,
        val finished: Boolean = false,
    )

    private class Video(
        val videoCode: String,
        val url: String,
        val quality: String,
        val title: String,
        val coverUrl: String,
        val suffix: String = suffixOf(url),
        val info: HanimeVideo? = null,
    )

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mutex = Mutex()
    private val jobs = ConcurrentHashMap<String, Job>()

    private val _progress = MutableStateFlow<Map<String, Progress>>(emptyMap())
    val progress: StateFlow<Map<String, Progress>> = _progress.asStateFlow()

    fun itemOf(item: LocalPlaylistItem): Item? = item.siteType?.let {
        Item(it, item.videoCode, item.title, item.coverUrl, item.webUrl)
    }

    fun start(context: Context, key: String, name: String, load: suspend () -> List<Item>) =
        startWithQuality(context, key, name, null, load)

    /** [quality]: null keeps the preferred-quality setting; "auto" means highest (Hanime only). */
    fun startWithQuality(
        context: Context,
        key: String,
        name: String,
        quality: String?,
        load: suspend () -> List<Item>,
    ) {
        if (jobs[key]?.isActive == true) return
        val app = context.applicationContext
        if (!offlineFs.get().isReady(app)) {
            toast(app.getString(R.string.pl_dl_no_folder), GlobalToasts.ToastLevel.WARNING)
            return
        }
        toast(
            app.getString(if (mutex.isLocked) R.string.pl_dl_busy else R.string.pl_dl_preparing, name),
            GlobalToasts.ToastLevel.INFO,
        )
        _progress.update { it + (key to Progress(0, 0)) }
        // Only the multi-select paths pass a quality; they get a progress dialog.
        val batch = quality?.let { MutableStateFlow(Batch()) }
        if (batch != null) {
            scope.launch(Dispatchers.Main) {
                GlobalDialogs.show(
                    GlobalDialogs.BatchEnqueueRequest(
                        title = app.getString(R.string.batch_download_enqueuing_title),
                        progress = batch,
                        onCancel = { cancel(app, key) },
                    )
                )
            }
        }
        val job = scope.launch {
            try {
                mutex.withLock { run(app, key, name, quality, batch, load) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "playlist load failed", e)
                toast(
                    app.getString(R.string.pl_dl_load_failed, e.message ?: e.javaClass.simpleName),
                    GlobalToasts.ToastLevel.ERROR,
                )
            }
        }
        jobs[key] = job
        job.invokeOnCompletion {
            jobs.remove(key, job)
            batch?.update { it.copy(finished = true) }
            _progress.update { it - key }
        }
    }

    fun cancel(context: Context, key: String) {
        jobs[key]?.cancel()
        toast(context.getString(R.string.pl_dl_cancelled), GlobalToasts.ToastLevel.INFO)
    }

    private fun toast(text: String, level: GlobalToasts.ToastLevel) {
        scope.launch(Dispatchers.Main) { GlobalToasts.show(text, level = level) }
    }

    private suspend fun run(
        context: Context,
        key: String,
        name: String,
        requestedQuality: String?,
        batch: MutableStateFlow<Batch>?,
        load: suspend () -> List<Item>,
    ) {
        val items = load().distinctBy { "${it.site}|${it.code}" }
        if (items.isEmpty()) {
            toast(context.getString(R.string.pl_dl_empty), GlobalToasts.ToastLevel.INFO)
            return
        }
        val groupId = if (Preferences.downloadAutoGroup && items.size > 1 && name.isNotBlank()) {
            DatabaseRepo.HanimeDownload.findGroupByName(name)?.id
                ?: DatabaseRepo.HanimeDownload.createNewGroup(name).toInt()
        } else null
        var added = 0
        var skipped = 0
        val failed = mutableListOf<String>()
        items.forEachIndexed { index, item ->
            kotlin.coroutines.coroutineContext.ensureActive()
            _progress.update { it + (key to Progress(index, items.size)) }
            batch?.value = Batch(index, items.size, added, skipped, failed.size)
            try {
                if (DatabaseRepo.HanimeDownload.find(dishCodeOf(item.site, item.code)) != null) {
                    skipped++
                } else {
                    val videos = withTimeoutOrNull(RESOLVE_TIMEOUT) { resolve(context, item, requestedQuality) }
                        ?: throw IOException(context.getString(R.string.download_error_timeout))
                    videos.forEach { if (enqueue(context, it, groupId)) added++ else skipped++ }
                    delay(300L)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "resolve failed: ${item.code.logId()}", e)
                failed += item.title.ifBlank { item.code }.take(60) + " — " +
                        (e.message ?: e.javaClass.simpleName)
            }
        }
        if (batch != null) {
            batch.value = Batch(items.size, items.size, added, skipped, failed.size, finished = true)
            return
        }
        var summary = context.getString(R.string.pl_dl_result, name, added, skipped, failed.size)
        if (failed.isNotEmpty()) {
            summary += "\n\n" + failed.take(8).joinToString("\n")
            if (failed.size > 8) summary += "\n…"
        }
        withContext(Dispatchers.Main) {
            GlobalDialogs.show(
                GlobalDialogs.ConfirmRequest(
                    title = context.getString(R.string.pl_dl_result_title),
                    message = summary,
                    confirmText = context.getString(R.string.pl_dl_ok),
                    onConfirm = {},
                )
            )
        }
    }

    private fun dishCodeOf(site: SiteType, code: String): String =
        if (site == SiteType.HANIME || site == SiteType.JAVCHU) code
        else SiteCheckIn.dishCode(site, code)

    private suspend fun enqueue(context: Context, video: Video, groupId: Int?): Boolean {
        if (DatabaseRepo.HanimeDownload.find(video.videoCode) != null) return false
        DatabaseRepo.HanimeDownload.insert(
            HanimeDownloadEntity(
                groupId = groupId
                    ?: DatabaseRepo.HanimeDownload.groupIdForVideoCode(video.videoCode),
                coverUrl = video.coverUrl,
                coverUri = null,
                title = video.title,
                addDate = System.currentTimeMillis(),
                videoCode = video.videoCode,
                videoUri = "pending.${video.suffix}",
                quality = video.quality,
                videoUrl = video.url,
                length = 0,
                downloadedLength = 0,
                state = DownloadState.Queued,
            )
        )
        HanimeDownloadManagerV2.addTask(
            HanimeDownloadWorker.Args(
                quality = video.quality,
                downloadUrl = video.url,
                videoType = video.suffix,
                hanimeName = video.title,
                videoCode = video.videoCode,
                coverUrl = video.coverUrl,
                groupId = groupId,
            )
        )
        video.info?.let {
            hCacheManager.get().saveHanimeVideoInfoDetached(context, video.videoCode, it)
        }
        return true
    }

    private fun <T> VideoLoadingState<T>.require(context: Context): T = when (this) {
        is VideoLoadingState.Success -> info
        is VideoLoadingState.Error -> throw throwable
        else -> throw IOException(context.getString(R.string.pl_dl_no_video))
    }

    private suspend fun resolve(context: Context, item: Item, requestedQuality: String?): List<Video> {
        val code = item.code
        fun noVideo(): Nothing = throw IOException(context.getString(R.string.pl_dl_no_video))

        fun video(
            url: String?,
            quality: String,
            title: String,
            cover: String?,
            dishCode: String = dishCodeOf(item.site, code),
        ): List<Video> {
            if (url.isNullOrBlank()) noVideo()
            return listOf(
                Video(
                    videoCode = dishCode,
                    url = url,
                    quality = quality.ifBlank { "default" },
                    title = title.ifBlank { item.title.ifBlank { code } },
                    coverUrl = cover?.takeIf { it.isNotBlank() } ?: item.coverUrl.orEmpty(),
                )
            )
        }

        return when (item.site) {
            SiteType.HANIME, SiteType.JAVCHU -> {
                val info = com.yenaly.han1meviewer.SitesHub.Hanime1.logic.NetworkRepo
                    .getHanimeVideo(code)
                    .first { it !is VideoLoadingState.Loading }
                    .require(context)
                val keys = info.videoUrls.keys
                val quality = if (requestedQuality == null) {
                    keys.firstOrNull { it.equals(Preferences.videoQuality, ignoreCase = true) }
                        ?: keys.firstOrNull()
                } else {
                    pickQuality(keys, requestedQuality)
                } ?: noVideo()
                val link = info.videoUrls[quality] ?: noVideo()
                listOf(
                    Video(
                        videoCode = code, url = link.link, quality = quality,
                        title = info.title, coverUrl = info.coverUrl,
                        suffix = link.suffix, info = info,
                    )
                )
            }

            SiteType.HENTAIMAMA -> resolveHentaiMama(context, item).let { (url, quality) ->
                video(url, quality, item.title, item.coverUrl)
            }

            SiteType.MISSAV -> {
                val path = item.webUrl
                    ?.let { runCatching { java.net.URI(it).path }.getOrNull() }
                    ?.takeIf { it.length > 1 } ?: "/en/$code"
                val info = com.yenaly.han1meviewer.SitesHub.MissAV.data.remote.MissAvNetworkRepo.instance()
                    .getVideoDetail(path)
                    .first { it !is VideoLoadingState.Loading }
                    .require(context)
                val direct = info.videoUrl?.takeIf { it.isNotBlank() } ?: noVideo()
                val resolver = com.yenaly.han1meviewer.SitesHub.MissAV.data.remote.MissAvStreamResolver.instance()
                val streams = resolver.resolve(resolver.toMasterUrl(direct))
                val label = resolver.pickLabel(Preferences.missAvPreferredQuality, streams)
                video(
                    streams.downloadUrlFor(label), streams.downloadLabelFor(label),
                    info.title, info.coverUrl,
                )
            }

            SiteType.ONAIR -> {
                val fetcher = com.yenaly.han1meviewer.SitesHub.OnAir.data.remote.OnAirStreamFetcher.instance()
                val quality = com.yenaly.han1meviewer.SitesHub.OnAir.common.OnAirSitePreferences
                    .preferredQuality
                val stream = fetcher.fetch(code, quality) ?: fetcher.fetch(code, "original")
                video(stream?.url, quality, item.title, item.coverUrl)
            }

            SiteType.STRAWBERRY -> {
                val fetcher = com.yenaly.han1meviewer.SitesHub.Strawberry.data.remote.StrawberryStreamFetcher.instance()
                val quality = com.yenaly.han1meviewer.SitesHub.Strawberry.common.StrawberrySitePreferences
                    .preferredQuality
                val stream = fetcher.fetch(code, quality) ?: fetcher.fetch(code, "original")
                video(stream?.url, quality, item.title, item.coverUrl)
            }

            SiteType.FAPFOLDER -> {
                val repo = com.yenaly.han1meviewer.SitesHub.FapFolder.data.remote.FapFolderNetworkRepo.instance()
                val post = repo.getPostDetail(code)
                    .first { it !is VideoLoadingState.Loading }
                    .require(context)
                val media = post.primaryVideo?.takeIf { it.playUrl.isNotBlank() } ?: noVideo()
                val url = if (!media.playUrl.contains("/video/play")) {
                    media.playUrl.replace("&amp;", "&")
                } else {
                    val state = repo.resolveVideoPlayUrl(media.playUrl)
                        .first { it !is WebsiteState.Loading }
                    (state as? WebsiteState.Success)?.info
                }
                val folder = DownloadLayout.fapFolderVideoCode(
                    if (post.author.isGroupAuthor) FapOwnerKind.GROUP else FapOwnerKind.PROFILE,
                    post.author.displayName.ifBlank {
                        post.author.groupSlug ?: post.author.username
                    },
                    post.postId,
                ).substringBeforeLast('/')
                video(
                    url, "default", item.title, media.posterUrl,
                    dishCode = SiteCheckIn.dishCode(
                        SiteType.FAPFOLDER, "${folder.trim('/')}/${post.postId}"
                    ),
                )
            }

            SiteType.BUONDUA -> {
                val repo = com.yenaly.han1meviewer.SitesHub.Buondua.data.remote.BuonduaRepo.instance()
                val album = repo.album(code, 1).getOrThrow()
                val videos = repo.allVideos(code, album)
                if (videos.isEmpty()) noVideo()
                videos.flatMap { entry ->
                    video(
                        entry.url, "default", entry.title, item.coverUrl,
                        dishCode = SiteCheckIn.dishCode(
                            SiteType.BUONDUA,
                            com.yenaly.han1meviewer.SitesHub.Buondua.common.BuonduaDownloads
                                .videoCodeFor(code, entry),
                        ),
                    )
                }
            }

            SiteType.REDGIFS -> throw IOException(context.getString(R.string.pl_dl_unsupported))

            else -> {
                val stream = com.yenaly.han1meviewer.sites.SiteRegistry.resolveStream(item.site, code) ?: noVideo()
                video(stream.url, stream.quality, stream.title, stream.coverUrl)
            }
        }
    }

    /** Exact match, else the best one below the requested height; never a higher one. */
    private fun pickQuality(available: Set<String>, requested: String): String? {
        if (requested == QUALITY_HIGHEST) return available.firstOrNull()
        if (requested in available) return requested
        val target = HanimeResolution.parseHeight(requested) ?: return null
        return available.firstOrNull { key ->
            HanimeResolution.parseHeight(key)?.let { it <= target } == true
        }
    }

    private suspend fun resolveHentaiMama(context: Context, item: Item): Pair<String, String> {
        val network = hentaiMamaNetwork.get()
        val repo = com.yenaly.han1meviewer.SitesHub.HentaiMama.data.remote.HentaiMamaNetworkRepo.instance()
        val settings = com.yenaly.han1meviewer.SitesHub.HentaiMama.settings.HentaiMamaVideoSettings
        val url = item.webUrl?.takeIf { it.contains("episode", ignoreCase = true) }
            ?: "${network.baseUrl.trimEnd('/')}/episodes/${item.code}/"
        val page = repo.getVideoDetail(url)
            .first { it !is VideoLoadingState.Loading }
            .require(context)
            .page ?: throw IOException(context.getString(R.string.pl_dl_no_video))
        val preferred = settings.preferredQuality
        val byQuality = page.player.mp4UrlByQuality
        if (byQuality.isNotEmpty()) {
            val key = byQuality.keys.firstOrNull { it.equals(preferred, ignoreCase = true) }
                ?: byQuality.keys.first()
            return byQuality.getValue(key) to key
        }
        page.player.mp4Url?.takeIf { it.isNotBlank() }?.let { return it to "Default" }
        val mirrors = page.player.mirrors
        val server = settings.preferredServer
        val index = if (server == settings.SERVER_AUTO) {
            mirrors.indexOfFirst { it.isActive }.coerceAtLeast(0)
        } else {
            mirrors.indexOfFirst { it.label.contains(server, ignoreCase = true) }.coerceAtLeast(0)
        }
        val option = mirrors.getOrNull(index)?.optionId?.removePrefix("option-")?.toIntOrNull()
            ?: (index + 1)
        val links = withContext(Dispatchers.IO) {
            val body = network.service.getVideoDetail(url).body()?.string().orEmpty()
            repo.extractVideoLinks(body, option)
        }
        val link = links.firstOrNull { it.quality.equals(preferred, ignoreCase = true) }
            ?: links.firstOrNull()
            ?: throw IOException(context.getString(R.string.pl_dl_no_video))
        return link.url to link.quality
    }

    companion object {
        private const val TAG = "PlaylistDownloader"
        private const val RESOLVE_TIMEOUT = 60_000L
        const val QUALITY_HIGHEST = "auto"

        fun instance(): PlaylistDownloader = SiteObjectsEntryPoint.get(applicationContext).playlistDownloader()
    }
}
