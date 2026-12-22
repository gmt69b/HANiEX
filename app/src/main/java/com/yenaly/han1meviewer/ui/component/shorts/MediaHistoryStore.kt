package com.yenaly.han1meviewer.ui.component.shorts

import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.util.applicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import java.io.File

@Serializable
data class MediaHistoryEntry(
    val site: String,
    val id: String,
    val title: String,
    val coverUrl: String,
    val pageUrl: String,
    val isGif: Boolean,
    val viewedAt: Long,
) {
    val siteType: SiteType? get() = SiteType.entries.firstOrNull { it.name == site }
    val key: String get() = "$site:$id"
}

/**
 * History of shorts and GIFs. Kept apart from the video watch history on purpose.
 * Stored in a small json file so no database migration is needed.
 */
object MediaHistoryStore {

    private const val FILE_NAME = "media_history.json"
    private const val MAX_ENTRIES = 500

    private val json = Json { ignoreUnknownKeys = true }
    private val serializer = ListSerializer(MediaHistoryEntry.serializer())
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val lock = Any()

    private val _entries = MutableStateFlow<List<MediaHistoryEntry>>(emptyList())

    @Volatile
    private var loaded = false

    val entries: StateFlow<List<MediaHistoryEntry>>
        get() {
            ensureLoaded()
            return _entries.asStateFlow()
        }

    private fun file() = File(applicationContext.filesDir, FILE_NAME)

    private fun ensureLoaded() {
        if (loaded) return
        synchronized(lock) {
            if (loaded) return
            _entries.value = runCatching {
                val f = file()
                if (f.exists()) json.decodeFromString(serializer, f.readText()) else emptyList()
            }.getOrDefault(emptyList())
            loaded = true
        }
    }

    fun record(site: SiteType, short: SiteShort) {
        if (short.id.isBlank() || !short.pageUrl.startsWith("http")) return
        ensureLoaded()
        val entry = MediaHistoryEntry(
            site = site.name,
            id = short.id,
            title = short.title,
            coverUrl = short.coverUrl,
            pageUrl = short.pageUrl,
            isGif = short.isGif,
            viewedAt = System.currentTimeMillis(),
        )
        update { list ->
            (listOf(entry) + list.filterNot { it.key == entry.key }).take(MAX_ENTRIES)
        }
    }

    fun delete(entry: MediaHistoryEntry) {
        ensureLoaded()
        update { list -> list.filterNot { it.key == entry.key } }
    }

    fun clear() {
        ensureLoaded()
        update { emptyList() }
    }

    private fun update(transform: (List<MediaHistoryEntry>) -> List<MediaHistoryEntry>) {
        val snapshot = synchronized(lock) {
            val next = transform(_entries.value)
            _entries.value = next
            next
        }
        scope.launch {
            val _ = runCatching { file().writeText(json.encodeToString(serializer, snapshot)) }
        }
    }
}
