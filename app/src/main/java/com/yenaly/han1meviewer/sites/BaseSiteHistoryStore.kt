package com.yenaly.han1meviewer.sites

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.KSerializer
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

/** Reading, export and import of a site's watch history. A site only says where its rows are. */
abstract class BaseSiteHistoryStore<E : Any>(itemSerializer: KSerializer<E>) : SiteHistoryStore {

    private val json = Json { ignoreUnknownKeys = true }
    private val listSerializer = ListSerializer(itemSerializer)

    protected abstract fun entries(): Flow<List<E>>

    /** Newest rows first. Called on the IO dispatcher, like [all] and [replaceAll]. */
    protected abstract suspend fun page(limit: Int): List<E>

    protected abstract suspend fun all(): List<E>

    protected abstract suspend fun replaceAll(list: List<E>)

    protected abstract fun row(item: E): SiteHistoryRow

    override fun observe(): Flow<List<SiteHistoryRow>> =
        entries().map { list -> list.map { row(it) } }

    override suspend fun recent(limit: Int): List<SiteHistoryRow> =
        withContext(Dispatchers.IO) { page(limit).map { row(it) } }

    override suspend fun exportJson(): String = withContext(Dispatchers.IO) {
        json.encodeToString(listSerializer, all())
    }

    override suspend fun importJson(json: String) {
        val list = this.json.decodeFromString(listSerializer, json)
        withContext(Dispatchers.IO) { replaceAll(list) }
    }
}
