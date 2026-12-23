package com.yenaly.han1meviewer.extensions

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.yenaly.han1meviewer.R
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.URLEncoder
import com.yenaly.han1meviewer.logic.network.HDns
import com.yenaly.han1meviewer.logic.network.HProxySelector

/** Google translation for extension content, kept apart from the site translation settings. */
internal object ExtensionTranslation {
    data class Entry(
        val source: String, val text: String, val time: Long, val kind: String = "title",
        /** Extensions that showed this text. */
        val sites: Set<String> = emptySet(),
    )

    private const val MAX = 2000
    private val FOREIGN = Regex("[\\p{script=Han}\\p{script=Hiragana}\\p{script=Katakana}\\p{script=Hangul}\\p{script=Cyrillic}\\p{script=Thai}]")
    private val map = mutableStateMapOf<String, Entry>()
    private val requested = HashSet<String>()
    private val kinds = java.util.concurrent.ConcurrentHashMap<String, String>()
    private val queue = Channel<String>(Channel.UNLIMITED)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var file: File? = null
    private var app: Context? = null
    /** The extension on screen, or null outside one. */
    var current by mutableStateOf<String?>(null)

    /** Translation is chosen per extension; all start off. */
    var onSites by mutableStateOf<Set<String>>(emptySet())
        private set
    private val seen = java.util.concurrent.ConcurrentHashMap<String, Set<String>>()

    val enabled: Boolean get() = current?.let { it in onSites } ?: onSites.isNotEmpty()

    val history: List<Entry> get() = map.values.sortedByDescending { it.time }

    private val client by lazy { OkHttpClient.Builder().dns(HDns()).proxySelector(HProxySelector()).build() }

    fun init(context: Context) {
        if (app != null) return
        val c = context.applicationContext
        app = c
        onSites = c.getSharedPreferences("extension_translation", 0).getStringSet("sites", null).orEmpty().toSet()
        file = File(c.filesDir, "extension_translations.json")
        try {
            val array = JSONArray(file!!.readText())
            for (i in 0 until array.length()) array.getJSONObject(i).let {
                val from = it.optJSONArray("from")
                map[it.getString("s")] = Entry(
                    it.getString("s"), it.getString("t"), it.getLong("d"), it.optString("k", "title"),
                    (0 until (from?.length() ?: 0)).map { n -> from!!.getString(n) }.toSet(),
                )
            }
        } catch (_: Exception) {
            // No saved translations yet, or an unreadable file.
        }
        scope.launch {
            for (source in queue) {
                if (onSites.isEmpty()) { requested.remove(source); continue }
                val result = runCatching { withContext(Dispatchers.IO) { request(source) } }.getOrNull()
                if (result.isNullOrBlank()) {
                    // Retried the next time the text is shown after this pause.
                    delay(5_000)
                    requested.remove(source)
                    continue
                }
                // An edit made while the request was running wins.
                if (source in map) continue
                map[source] = Entry(
                    source, result, System.currentTimeMillis(), kinds[source] ?: "title", seen[source].orEmpty(),
                )
                if (map.size > MAX) history.drop(MAX).forEach { map.remove(it.source) }
                save()
                delay(150)
            }
        }
    }

    fun set(site: String, on: Boolean) = store(if (on) onSites + site else onSites - site)

    /** The switch outside: off remembers which sites were on, on brings them back. */
    fun setAll(on: Boolean, installed: List<String>) {
        val prefs = app?.getSharedPreferences("extension_translation", 0) ?: return
        if (!on) {
            prefs.edit().putStringSet("before_off", onSites).apply()
            store(emptySet())
        } else {
            val before = prefs.getStringSet("before_off", null).orEmpty()
            store(onSites + before.ifEmpty { installed.toSet() })
        }
    }

    private fun store(sites: Set<String>) {
        onSites = sites
        app?.getSharedPreferences("extension_translation", 0)?.edit()?.putStringSet("sites", sites)?.apply()
    }

    fun edit(source: String, text: String) {
        val entry = map[source] ?: return
        if (text.isBlank()) return
        map[source] = entry.copy(text = text.trim(), time = System.currentTimeMillis())
        save()
    }

    fun shown(source: String, kind: String = "title"): String {
        if (!enabled || !com.yenaly.han1meviewer.util.translation.AppTranslation.instance().allEnabled || !FOREIGN.containsMatchIn(source)) return source
        val site = current
        if (site != null && site !in seen[source].orEmpty()) seen[source] = seen[source].orEmpty() + site
        map[source]?.let { entry ->
            if (site != null && site !in entry.sites) scope.launch {
                val latest = map[source] ?: return@launch
                map[source] = latest.copy(sites = latest.sites + site)
                saveSoon()
            }
            return entry.text
        }
        kinds[source] = kind
        if (requested.add(source)) queue.trySend(source)
        return source
    }

    fun delete(source: String?) {
        if (source == null) { map.clear(); requested.clear() } else { map.remove(source); requested.remove(source) }
        save()
    }

    private var pendingSave: Job? = null

    private fun saveSoon() {
        pendingSave?.cancel()
        pendingSave = scope.launch {
            delay(1_000)
            save()
        }
    }

    private fun save() {
        val snapshot = map.values.toList()
        val target = file ?: return
        scope.launch(Dispatchers.IO) {
            synchronized(this@ExtensionTranslation) {
                val array = JSONArray()
                snapshot.forEach { array.put(JSONObject().put("s", it.source).put("t", it.text).put("d", it.time).put("k", it.kind).put("from", JSONArray(it.sites.toList()))) }
                try {
                    target.writeText(array.toString())
                } catch (_: java.io.IOException) {
                    // The next save writes the whole list again.
                }
            }
        }
    }

    private fun request(text: String): String {
        val url = "https://translate.googleapis.com/translate_a/single?client=gtx&sl=auto&tl=en&dt=t&q=" +
            URLEncoder.encode(text.take(1500), "UTF-8")
        return client.newCall(Request.Builder().url(url).build()).execute().use { r ->
            check(r.isSuccessful) { "HTTP ${r.code}" }
            val parts = JSONArray(r.body.string()).getJSONArray(0)
            (0 until parts.length()).joinToString("") { parts.getJSONArray(it).optString(0) }.trim()
        }
    }
}

@Composable
internal fun translated(text: String, kind: String = "title"): String {
    ExtensionTranslation.init(LocalContext.current)
    return ExtensionTranslation.shown(text, kind)
}

@Composable
internal fun ExtensionTranslateButton() {
    val context = LocalContext.current
    ExtensionTranslation.init(context)
    var menu by remember { mutableStateOf(false) }
    var history by remember { mutableStateOf(false) }
    val site = ExtensionTranslation.current
    Box {
        IconButton(onClick = { menu = true }) {
            Icon(
                Icons.Default.Translate, stringResource(R.string.ext_translate),
                tint = if (ExtensionTranslation.enabled) MaterialTheme.colorScheme.primary else LocalContentColor.current,
            )
        }
        DropdownMenu(menu, { menu = false }) {
            // Inside an extension: only its own switch. Outside: everything, then each extension.
            val installed = remember(menu) { if (site == null) ExtensionStore.installed(context) else emptyList() }
            DropdownMenuItem(
                text = { Text(stringResource(R.string.ext_translate)) },
                trailingIcon = { Switch(ExtensionTranslation.enabled, null) },
                onClick = {
                    if (site != null) ExtensionTranslation.set(site, site !in ExtensionTranslation.onSites)
                    else ExtensionTranslation.setAll(!ExtensionTranslation.enabled, installed.map { it.key })
                },
            )
            installed.forEach { source ->
                val on = source.key in ExtensionTranslation.onSites
                DropdownMenuItem(
                    text = { Text(source.displayName()) },
                    trailingIcon = { Switch(on, null) },
                    onClick = { ExtensionTranslation.set(source.key, !on) },
                )
            }
            DropdownMenuItem(
                text = { Text(stringResource(R.string.ext_translate_history)) },
                leadingIcon = { Icon(Icons.Default.History, null) },
                onClick = { menu = false; history = true },
            )
        }
    }
    if (history) TranslationHistoryDialog(site) { history = false }
}

