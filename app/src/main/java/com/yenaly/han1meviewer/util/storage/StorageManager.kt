package com.yenaly.han1meviewer.util.storage

import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteObjectsEntryPoint
import com.yenaly.han1meviewer.util.applicationContext
import android.content.Context
import android.os.StatFs
import android.util.Log
import coil3.SingletonImageLoader
import com.yenaly.han1meviewer.HFileManager
import com.yenaly.han1meviewer.Preferences
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.extensions.ExtensionIndex
import com.yenaly.han1meviewer.extensions.ExtensionLibrary
import com.yenaly.han1meviewer.extensions.ExtensionSource
import com.yenaly.han1meviewer.extensions.ExtensionStore
import com.yenaly.han1meviewer.extensions.displayName
import com.yenaly.han1meviewer.extensions.str
import com.yenaly.han1meviewer.logic.DatabaseRepo
import com.yenaly.han1meviewer.logic.SiteCheckIn
import com.yenaly.han1meviewer.logic.entity.download.HanimeDownloadEntity
import com.yenaly.han1meviewer.logic.state.DownloadState
import com.yenaly.han1meviewer.ui.component.SiteImageLoaders
import com.yenaly.han1meviewer.util.DownloadFailureStore
import com.yenaly.han1meviewer.util.DownloadFolderRegistry
import com.yenaly.han1meviewer.util.DownloadLayout
import com.yenaly.han1meviewer.util.DownloadTreeNode
import com.yenaly.han1meviewer.util.SafFileManager
import com.yenaly.han1meviewer.util.offline.LocalWatchStore
import com.yenaly.han1meviewer.util.offline.OfflineFs
import com.yenaly.han1meviewer.util.offline.OfflineKind
import com.yenaly.han1meviewer.util.offline.OfflineRepository
import com.yenaly.han1meviewer.util.translation.AppTranslation
import com.yenaly.han1meviewer.worker.HanimeDownloadManagerV2
import com.yenaly.han1meviewer.worker.HlsResumeStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.coroutines.coroutineContext
import com.yenaly.han1meviewer.logic.dao.download.HanimeDownloadDao
import dagger.Lazy
import com.yenaly.han1meviewer.util.ignoreErrors

sealed interface StorageEntry {
    val downloadBytes: Long
    val cacheBytes: Long
    val downloadCount: Int
    val watched: List<HanimeDownloadEntity>
    val failed: List<HanimeDownloadEntity>
    val paused: List<HanimeDownloadEntity>
    val totalBytes: Long
}

data class SiteStorage(
    val site: SiteType,
    override val downloadBytes: Long,
    override val cacheBytes: Long,
    override val downloadCount: Int,
    override val watched: List<HanimeDownloadEntity>,
    override val failed: List<HanimeDownloadEntity>,
    override val paused: List<HanimeDownloadEntity>,
    val translations: Int,
) : StorageEntry {
    override val totalBytes get() = downloadBytes + cacheBytes
}

/** One extension. [name] is its download folder name; [keys] are the installed or saved ids. */
data class ExtensionStorage(
    val name: String,
    val keys: Set<String>,
    override val downloadBytes: Long,
    override val cacheBytes: Long,
    val dataBytes: Long,
    override val downloadCount: Int,
    override val watched: List<HanimeDownloadEntity>,
    override val failed: List<HanimeDownloadEntity>,
    override val paused: List<HanimeDownloadEntity>,
) : StorageEntry {
    override val totalBytes get() = downloadBytes + cacheBytes + dataBytes
}

data class StorageReport(
    val sites: List<SiteStorage>,
    val downloadBytes: Long,
    val otherDownloadBytes: Long,
    val cacheBytes: Long,
    val appCacheBytes: Long,
    val freeBytes: Long,
    val extensions: List<ExtensionStorage>,
    val extensionTranslationBytes: Long,
) {
    private val entries: List<StorageEntry> get() = sites + extensions
    val watched get() = entries.flatMap { it.watched }
    val failed get() = entries.flatMap { it.failed }
    val paused get() = entries.flatMap { it.paused }
    val extensionDataBytes get() = extensions.sumOf { it.dataBytes } + extensionTranslationBytes
}

@Singleton
class StorageManager @Inject constructor(
    private val hanimeDownloadDao: Lazy<HanimeDownloadDao>,
    private val appTranslation: Lazy<AppTranslation>,
    private val downloadFailureStore: Lazy<DownloadFailureStore>,
    private val localWatchStore: Lazy<LocalWatchStore>,
    private val offlineFs: Lazy<OfflineFs>,
    private val offlineRepository: Lazy<OfflineRepository>,
    private val safFileManager: Lazy<SafFileManager>,
    private val siteImageLoaders: Lazy<SiteImageLoaders>,
) {

    private val SITE_CACHE_DIRS: Map<SiteType, List<String>> = SiteType.entries.associateWith { site ->
        buildList {
            if (site != SiteType.JAVCHU && site != SiteType.HANIME) {
                add("${site.name.lowercase()}_image_cache")
            }
            if (site == SiteType.MISSAV) add(SUBTITLE_CACHE)
        }
    }

    private fun normalize(site: SiteType) = if (site == SiteType.JAVCHU) SiteType.HANIME else site

    private fun siteOf(videoCode: String) =
        normalize(SiteCheckIn.siteOfDishCode(videoCode) ?: SiteType.HANIME)

    private fun folderNames(site: SiteType): List<String> = buildList {
        add(DownloadLayout.siteLabel(site))
        DownloadLayout.siteFolderName(site)?.let { add(it) }
        add(DatabaseRepo.HanimeDownload.siteGroupName(site))
        if (site == SiteType.HANIME) add(HFileManager.HANIME_DOWNLOAD_FOLDER)
    }.distinct()

    private fun siteOfFolder(name: String): SiteType? = SiteType.entries
        .filter { it != SiteType.JAVCHU }
        .firstOrNull { site -> folderNames(site).any { it.equals(name, ignoreCase = true) } }

    private fun isCategoryFolder(name: String) =
        DownloadLayout.RESERVED_ROOT_FOLDERS.any { it.equals(name, ignoreCase = true) }

    private suspend fun sizeOf(node: DownloadTreeNode): Long {
        coroutineContext.ensureActive()
        if (!node.isDirectory) return node.length
        var total = 0L
        for (child in node.children()) total += sizeOf(child)
        return total
    }

    private fun sizeOf(file: File): Long =
        if (file.isDirectory) file.listFiles()?.sumOf { sizeOf(it) } ?: 0L else file.length()

    private suspend fun isWatched(entity: HanimeDownloadEntity): Boolean {
        val local = localWatchStore.get().get(entity.videoCode)
        if (local != null) {
            if (local.completed) return true
            if (local.durationMs > 0 &&
                local.positionMs * 100 / local.durationMs >= Preferences.watchedProgressThreshold
            ) return true
        }
        if (siteOf(entity.videoCode) != SiteType.HANIME) return false
        return runCatching {
            DatabaseRepo.WatchHistory.findBy(entity.videoCode)?.watched == true
        }.getOrDefault(false)
    }

    suspend fun scan(context: Context): StorageReport = withContext(Dispatchers.IO) {
        val entities = hanimeDownloadDao.get().getAll()
        val downloadSizes = HashMap<SiteType, Long>()
        var otherBytes = 0L

        suspend fun addFolder(node: DownloadTreeNode) {
            val bytes = sizeOf(node)
            val site = siteOfFolder(node.name)
            if (site == null) otherBytes += bytes
            else downloadSizes[site] = (downloadSizes[site] ?: 0L) + bytes
        }

        val extensionSizes = HashMap<String, Long>()
        offlineFs.get().root(context)?.children()?.filter { it.isDirectory }?.forEach { top ->
            if (isCategoryFolder(top.name)) {
                top.children().filter { it.isDirectory }.forEach { dir ->
                    if (dir.name == DownloadLayout.EXTENSIONS_FOLDER) {
                        for (source in dir.children().filter { it.isDirectory }) {
                            extensionSizes[source.name] =
                                (extensionSizes[source.name] ?: 0L) + sizeOf(source)
                        }
                    } else {
                        addFolder(dir)
                    }
                }
            } else if (siteOfFolder(top.name) != null) {
                addFolder(top)
            }
        }

        val finished = entities.filter { it.state == DownloadState.Finished }
        val watched = finished.filter { isWatched(it) }
        val (extensionEntities, siteEntities) =
            entities.partition { DownloadLayout.isExtensionCode(it.videoCode) }
        val bySite = siteEntities.groupBy { siteOf(it.videoCode) }
        val cacheRoot = context.cacheDir
        val extensions = scanExtensions(context, extensionSizes, extensionEntities, watched)

        val sites = SiteType.entries.filter { it != SiteType.JAVCHU }.map { site ->
            val own = bySite[site].orEmpty()
            SiteStorage(
                site = site,
                downloadBytes = downloadSizes[site] ?: 0L,
                cacheBytes = SITE_CACHE_DIRS[site].orEmpty().sumOf { sizeOf(File(cacheRoot, it)) },
                downloadCount = own.size,
                watched = watched.filter {
                    !DownloadLayout.isExtensionCode(it.videoCode) && siteOf(it.videoCode) == site
                },
                failed = own.filter { it.state == DownloadState.Failed },
                paused = own.filter { it.state == DownloadState.Paused },
                translations = if (site in AppTranslation.SUPPORTED_SITES) {
                    runCatching { appTranslation.get().stats(site).total }.getOrDefault(0)
                } else 0,
            )
        }.filter { it.totalBytes > 0 || it.downloadCount > 0 || it.translations > 0 }
            .sortedByDescending { it.totalBytes }

        val cacheBytes = sizeOf(cacheRoot)
        val freeDir = context.getExternalFilesDir(null) ?: context.filesDir
        StorageReport(
            sites = sites,
            downloadBytes = downloadSizes.values.sum() + otherBytes +
                    extensions.sumOf { it.downloadBytes },
            otherDownloadBytes = otherBytes,
            cacheBytes = cacheBytes,
            appCacheBytes = (cacheBytes - sites.sumOf { it.cacheBytes } -
                    extensions.sumOf { it.cacheBytes }).coerceAtLeast(0L),
            freeBytes = runCatching { StatFs(freeDir.path).availableBytes }.getOrDefault(0L),
            extensions = extensions,
            extensionTranslationBytes = File(context.filesDir, "extension_translations.json").length(),
        )
    }

    private fun extensionFolder(source: ExtensionSource) =
        DownloadLayout.sanitize(source.displayName(), source.key)

    private fun scanExtensions(
        context: Context,
        folderSizes: Map<String, Long>,
        entities: List<HanimeDownloadEntity>,
        watched: List<HanimeDownloadEntity>,
    ): List<ExtensionStorage> {
        val installed = ExtensionStore.installed(context).groupBy { extensionFolder(it) }
        // Text chapters and older saves live in the app's own folder, not the download location.
        val saved = ExtensionLibrary.items(context).groupBy { (_, info) ->
            DownloadLayout.sanitize(info.str("site"), info.str("extension"))
        }
        val byName = entities.groupBy {
            DownloadLayout.extensionSiteOf(it.videoCode) ?: DownloadLayout.EXTENSIONS_FOLDER
        }
        val names = installed.keys + saved.keys + folderSizes.keys + byName.keys
        return names.map { name ->
            val own = byName[name].orEmpty()
            val savedItems = saved[name].orEmpty()
            val keys = (installed[name].orEmpty().map { it.key } +
                    savedItems.map { it.second.str("extension") })
                .filter { ExtensionIndex.isValidKey(it) }.toSet()
            val codes = own.map { it.videoCode }.toSet()
            ExtensionStorage(
                name = name,
                keys = keys,
                downloadBytes = (folderSizes[name] ?: 0L) + savedItems.sumOf { sizeOf(it.first) },
                cacheBytes = keys.sumOf { sizeOf(ExtensionStore.imageCacheDir(context, it)) },
                dataBytes = keys.sumOf {
                    sizeOf(ExtensionStore.dataDir(context, it)) +
                            sizeOf(ExtensionStore.scriptFile(context, it))
                },
                downloadCount = own.size + savedItems.size,
                watched = watched.filter { it.videoCode in codes },
                failed = own.filter { it.state == DownloadState.Failed },
                paused = own.filter { it.state == DownloadState.Paused },
            )
        }.filter { it.totalBytes > 0 || it.downloadCount > 0 }
            .sortedByDescending { it.totalBytes }
    }

    suspend fun clearExtensionCache(context: Context, keys: Set<String>) = withContext(Dispatchers.IO) {
        keys.forEach { ExtensionStore.imageCacheDir(context, it).deleteRecursively() }
    }

    /** Removes the downloads only; the extension, its account and history stay. */
    suspend fun deleteAllForExtension(context: Context, name: String) = withContext(Dispatchers.IO) {
        hanimeDownloadDao.get().getAll()
            .map { it.videoCode }.distinct()
            .filter { DownloadLayout.extensionSiteOf(it) == name }
            .forEach { code ->
                forgetTask(context, code)
                safFileManager.get().deleteVideoFolderAndForget(context, code)
                DownloadFolderRegistry.remove(code)
                DatabaseRepo.HanimeDownload.delete(code)
            }
        DownloadLayout.RESERVED_ROOT_FOLDERS.forEach { kind ->
            offlineFs.get().deleteDir(context, listOf(kind, DownloadLayout.EXTENSIONS_FOLDER, name))
        }
        ExtensionLibrary.items(context)
            .filter { (_, info) ->
                DownloadLayout.sanitize(info.str("site"), info.str("extension")) == name
            }
            .forEach { ExtensionLibrary.delete(it.first) }
    }

    suspend fun clearSiteCache(context: Context, site: SiteType) = withContext(Dispatchers.IO) {
        runCatching {
            siteImageLoaders.get().forSite(site, context)?.let { loader ->
                loader.memoryCache?.clear()
                loader.diskCache?.clear()
            }
        }.onFailure { Log.w(TAG, "clear image cache failed: $site", it) }
        SITE_CACHE_DIRS[site].orEmpty().forEach { name ->
            val dir = File(context.cacheDir, name)
            if (name == SUBTITLE_CACHE || siteImageLoaders.get().forSite(site, context) == null) {
                dir.deleteRecursively()
            }
        }
    }

    suspend fun clearAppCache(context: Context) = withContext(Dispatchers.IO) {
        val global = runCatching { SingletonImageLoader.get(context) }.getOrNull()
        global?.memoryCache?.clear()
        ignoreErrors { global?.diskCache?.clear() }
        val keep = SITE_CACHE_DIRS.values.flatten().toSet() + EXTENSION_IMAGE_CACHE +
                listOfNotNull(global?.diskCache?.directory?.name)
        context.cacheDir.listFiles()?.filter { it.name !in keep }?.forEach { it.deleteRecursively() }
        Unit
    }

    suspend fun clearAllCache(context: Context) {
        SITE_CACHE_DIRS.keys.forEach { site ->
            val hasCache = SITE_CACHE_DIRS[site].orEmpty()
                .any { File(context.cacheDir, it).exists() }
            if (hasCache) clearSiteCache(context, site)
        }
        withContext(Dispatchers.IO) {
            File(context.cacheDir, EXTENSION_IMAGE_CACHE).deleteRecursively()
        }
        clearAppCache(context)
    }

    private suspend fun forgetTask(context: Context, videoCode: String) {
        try {
            HanimeDownloadManagerV2.forget(videoCode)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "forget task failed", e)
        }
        downloadFailureStore.get().clear(context, videoCode)
        HlsResumeStore.clearAll(context, videoCode)
    }

    suspend fun deleteWatched(context: Context, entities: List<HanimeDownloadEntity>) =
        withContext(Dispatchers.IO) {
            entities.map { it.videoCode }.distinct().forEach { code ->
                forgetTask(context, code)
                safFileManager.get().deleteVideoFolderAndForget(context, code)
                DatabaseRepo.HanimeDownload.delete(code)
            }
        }

    suspend fun cleanIncomplete(
        context: Context,
        entities: List<HanimeDownloadEntity>,
        site: SiteType? = null,
        extension: String? = null,
    ) = withContext(Dispatchers.IO) {
        val dao = hanimeDownloadDao.get()
        for (entity in entities) {
            val code = entity.videoCode
            val current = dao.find(code, entity.quality) ?: continue
            if (current.state != entity.state) continue
            val hasSibling = dao.getAll().any { it.videoCode == code && it.id != current.id }
            forgetTask(context, code)
            if (hasSibling) {
                offlineFs.get().delete(context, current.videoUri)
                dao.delete(code, current.quality)
            } else {
                safFileManager.get().deleteVideoFolderAndForget(context, code)
                dao.delete(code)
            }
        }
        deleteTemporaryFiles(context, site, extension)
    }

    private suspend fun deleteTemporaryFiles(context: Context, only: SiteType?, extension: String?) {
        val busy = hanimeDownloadDao.get().getAll()
            .filter { it.state != DownloadState.Finished }
            .map { DownloadLayout.segmentsFor(it.videoCode).joinToString("/") }
            .toSet()
        val privateStorage = Preferences.isUsePrivateStorage

        suspend fun walk(node: DownloadTreeNode, path: String) {
            coroutineContext.ensureActive()
            if (path in busy) return
            for (child in node.children()) {
                if (child.isDirectory) {
                    walk(child, "$path/${child.name}")
                    continue
                }
                val name = child.name.lowercase()
                val temporary = name.endsWith(".tmp") || name.endsWith(".part")
                val empty = privateStorage && child.length == 0L &&
                        DownloadLayout.isVideoFileName(child.name)
                if (temporary || empty) offlineFs.get().delete(context, child.uriString)
            }
        }

        if (extension != null) {
            DownloadLayout.RESERVED_ROOT_FOLDERS.forEach { kind ->
                val segments = listOf(kind, DownloadLayout.EXTENSIONS_FOLDER, extension)
                offlineFs.get().find(context, segments)?.let { walk(it, segments.joinToString("/")) }
            }
            return
        }

        offlineFs.get().root(context)?.children()?.filter { it.isDirectory }?.forEach { top ->
            if (isCategoryFolder(top.name)) {
                top.children().filter { it.isDirectory }.forEach { dir ->
                    if (only == null || siteOfFolder(dir.name) == only) {
                        walk(dir, "${top.name}/${dir.name}")
                    }
                }
            } else {
                val owner = siteOfFolder(top.name)
                if (owner != null && (only == null || owner == only)) walk(top, top.name)
            }
        }
    }

    suspend fun deleteAllForSite(context: Context, site: SiteType) = withContext(Dispatchers.IO) {
        val codes = hanimeDownloadDao.get().getAll()
            .map { it.videoCode }.distinct()
            .filter { siteOf(it) == site && !com.yenaly.han1meviewer.util.DownloadLayout.isExtensionCode(it) }
        codes.forEach { code ->
            forgetTask(context, code)
            safFileManager.get().deleteVideoFolderAndForget(context, code)
            DownloadFolderRegistry.remove(code)
            DatabaseRepo.HanimeDownload.delete(code)
        }
        OfflineKind.entries.forEach { kind ->
            val items = offlineRepository.get().scan(context, kind)
                .filter { siteOfFolder(it.site) == site }
            offlineRepository.get().delete(context, items)
        }
        val names = folderNames(site)
        offlineFs.get().root(context)?.children()?.filter { it.isDirectory }?.forEach { top ->
            if (isCategoryFolder(top.name)) {
                top.children()
                    .filter { dir -> names.any { it.equals(dir.name, ignoreCase = true) } }
                    .forEach { offlineFs.get().delete(context, it.uriString) }
            } else if (names.any { it.equals(top.name, ignoreCase = true) }) {
                offlineFs.get().delete(context, top.uriString)
            }
        }
    }

    companion object {
        private const val TAG = "StorageManager"
        private const val SUBTITLE_CACHE = "subtitle_http_cache"
        private const val EXTENSION_IMAGE_CACHE = "extension_images"
        fun instance(): StorageManager = SiteObjectsEntryPoint.get(applicationContext).storageManager()
    }
}
