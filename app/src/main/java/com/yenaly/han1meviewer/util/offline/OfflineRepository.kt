package com.yenaly.han1meviewer.util.offline

import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteObjectsEntryPoint
import com.yenaly.han1meviewer.util.applicationContext
import android.content.Context
import com.yenaly.han1meviewer.util.DownloadLayout
import com.yenaly.han1meviewer.util.DownloadTreeNode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import dagger.Lazy
import com.yenaly.han1meviewer.util.ignoreErrors

@Singleton
class OfflineRepository @Inject constructor(
    private val offlineFs: Lazy<OfflineFs>,
    private val offlineGroups: Lazy<OfflineGroups>,
) {

    val IMAGE_EXTENSIONS = setOf("jpg", "jpeg", "png", "webp", "gif", "bmp")

    private val json = Json { ignoreUnknownKeys = true }

    private fun ext(name: String) = name.substringAfterLast('.', "").lowercase()

    fun isImage(name: String) = ext(name) in IMAGE_EXTENSIONS

    suspend fun scan(context: Context, kind: OfflineKind): List<OfflineItem> = withContext(Dispatchers.IO) {
        val base = offlineFs.get().find(context, listOf(kind.folder)) ?: return@withContext emptyList()
        val out = ArrayList<OfflineItem>()
        fun add(label: String, dir: List<String>, site: DownloadTreeNode) {
            for (folder in site.children()) {
                if (!folder.isDirectory || folder.name.startsWith(".")) continue
                ignoreErrors {
                    val kids = folder.children()
                    val segments = dir + folder.name
                    when (kind) {
                        OfflineKind.PHOTOS -> photoItem(label, segments, kids)?.let(out::add)
                        OfflineKind.SHORTS -> out += shortItems(label, segments, kids)
                    }
                }
            }
        }
        for (site in base.children()) {
            if (!site.isDirectory || site.name.startsWith(".")) continue
            if (site.name == DownloadLayout.EXTENSIONS_FOLDER) {
                // One level deeper: Extensions/<site>/<title>.
                for (source in site.children()) {
                    if (!source.isDirectory || source.name.startsWith(".")) continue
                    add(DownloadLayout.extensionLabel(source.name), listOf(kind.folder, site.name, source.name), source)
                }
            } else {
                add(site.name, listOf(kind.folder, site.name), site)
            }
        }
        out
    }

    private fun parse(node: DownloadTreeNode?) = node
        ?.let { offlineFs.get().readText(it) }
        ?.let { runCatching { json.parseToJsonElement(it).jsonObject }.getOrNull() }

    private fun photoItem(site: String, segments: List<String>, kids: List<DownloadTreeNode>): OfflineItem? {
        val folder = segments.last()
        val images = kids.filter { !it.isDirectory && isImage(it.name) }
            .sortedWith(compareBy({ it.name.length }, { it.name.lowercase() }))
        if (images.isEmpty()) return null
        val info = parse(kids.firstOrNull { it.name.equals(INFO_JSON, true) })
        val newest = images.maxOf { it.lastModified }
        return OfflineItem(
            key = segments.joinToString("/"),
            kind = OfflineKind.PHOTOS,
            site = site,
            folder = folder,
            title = info?.str("title") ?: folder,
            channel = info?.str("channel"),
            dirSegments = segments,
            mediaUris = images.map { it.uriString },
            mediaNames = images.map { it.name },
            coverUri = images.first().uriString,
            sizeBytes = images.sumOf { it.length },
            addedAt = info?.num("addedAt") ?: newest,
            sourceUrl = info?.str("sourceUrl"),
            views = info?.num("views"),
            likes = info?.num("likes"),
            durationSeconds = null,
            tags = info?.strList("tags").orEmpty(),
            description = info?.str("description"),
            ownedUris = emptyList(),
        )
    }

    private fun shortItems(site: String, segments: List<String>, kids: List<DownloadTreeNode>): List<OfflineItem> {
        val folder = segments.last()
        val videos = kids.filter { !it.isDirectory && DownloadLayout.isVideoFileName(it.name) }
        return videos.map { video ->
            val base = video.name.substringBeforeLast('.')
            val thumb = kids.firstOrNull { !it.isDirectory && isImage(it.name) && it.name.substringBeforeLast('.').equals(base, true) }
            val jsonNode = kids.firstOrNull { !it.isDirectory && it.name.equals("$base.json", true) }
            val info = parse(jsonNode)
            OfflineItem(
                key = segments.joinToString("/") + "/" + video.name,
                kind = OfflineKind.SHORTS,
                site = site,
                folder = folder,
                title = info?.str("title") ?: base,
                channel = info?.str("channel") ?: folder,
                dirSegments = segments,
                mediaUris = listOf(video.uriString),
                mediaNames = listOf(video.name),
                coverUri = thumb?.uriString,
                sizeBytes = video.length,
                addedAt = info?.num("addedAt") ?: video.lastModified,
                sourceUrl = info?.str("pageUrl") ?: info?.str("sourceUrl"),
                views = info?.num("views"),
                likes = info?.num("likes"),
                durationSeconds = info?.num("durationSeconds")?.toInt(),
                tags = info?.strList("tags").orEmpty(),
                description = info?.str("description"),
                ownedUris = listOfNotNull(video.uriString, thumb?.uriString, jsonNode?.uriString),
            )
        }
    }

    suspend fun delete(context: Context, items: List<OfflineItem>) = withContext(Dispatchers.IO) {
        if (items.isEmpty()) return@withContext
        val touchedDirs = LinkedHashSet<List<String>>()
        for (item in items) {
            when (item.kind) {
                OfflineKind.PHOTOS -> offlineFs.get().deleteDir(context, item.dirSegments)
                OfflineKind.SHORTS -> {
                    item.ownedUris.forEach { offlineFs.get().delete(context, it) }
                    touchedDirs += item.dirSegments
                }
            }
        }
        touchedDirs.forEach { dir ->
            val node = offlineFs.get().find(context, dir) ?: return@forEach
            val hasClips = node.children().any { !it.isDirectory && DownloadLayout.isVideoFileName(it.name) }
            if (!hasClips) offlineFs.get().delete(context, node.uriString)
        }
        offlineGroups.get().forget(items.first().kind, items.map { it.key })
    }

    companion object {
    const val INFO_JSON = "info.json"
        fun instance(): OfflineRepository = SiteObjectsEntryPoint.get(applicationContext).offlineRepository()
    }
}
