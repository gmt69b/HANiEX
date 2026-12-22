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
    data class Entry(val source: String, val text: String, val time: Long)

    private const val MAX = 2000
    private val FOREIGN = Regex("[\\p{IsHan}\\p{IsHiragana}\\p{IsKatakana}\\p{IsHangul}\\p{IsCyrillic}\\p{IsThai}]")
    private val map = mutableStateMapOf<String, Entry>()
    private val requested = HashSet<String>()
    private val queue = Channel<String>(Channel.UNLIMITED)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var file: File? = null
    private var app: Context? = null
    var enabled by mutableStateOf(false)
        private set

    val history: List<Entry> get() = map.values.sortedByDescending { it.time }

    private val client by lazy { OkHttpClient.Builder().dns(HDns()).proxySelector(HProxySelector()).build() }

    fun init(context: Context) {
        if (app != null) return
        val c = context.applicationContext
        app = c
        enabled = c.getSharedPreferences("extension_translation", 0).getBoolean("enabled", false)
        file = File(c.filesDir, "extension_translations.json")
        runCatching {
            val array = JSONArray(file!!.readText())
            for (i in 0 until array.length()) array.getJSONObject(i).let {
                map[it.getString("s")] = Entry(it.getString("s"), it.getString("t"), it.getLong("d"))
            }
        }
        scope.launch {
            for (source in queue) {
                if (!enabled) { requested.remove(source); continue }
                val result = runCatching { withContext(Dispatchers.IO) { request(source) } }.getOrNull()
                if (result.isNullOrBlank()) {
                    // Retried the next time the text is shown after this pause.
                    delay(5_000)
                    requested.remove(source)
                    continue
                }
                map[source] = Entry(source, result, System.currentTimeMillis())
                if (map.size > MAX) history.drop(MAX).forEach { map.remove(it.source) }
                save()
                delay(150)
            }
        }
    }

    fun toggle() {
        enabled = !enabled
        app?.getSharedPreferences("extension_translation", 0)?.edit()?.putBoolean("enabled", enabled)?.apply()
    }

    fun shown(source: String): String {
        if (!enabled || !FOREIGN.containsMatchIn(source)) return source
        map[source]?.let { return it.text }
        if (requested.add(source)) queue.trySend(source)
        return source
    }

    fun delete(source: String?) {
        if (source == null) { map.clear(); requested.clear() } else { map.remove(source); requested.remove(source) }
        save()
    }

    private fun save() {
        val snapshot = map.values.toList()
        val target = file ?: return
        scope.launch(Dispatchers.IO) {
            synchronized(this@ExtensionTranslation) {
                val array = JSONArray()
                snapshot.forEach { array.put(JSONObject().put("s", it.source).put("t", it.text).put("d", it.time)) }
                runCatching { target.writeText(array.toString()) }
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
internal fun translated(text: String): String {
    ExtensionTranslation.init(LocalContext.current)
    return ExtensionTranslation.shown(text)
}

@Composable
internal fun ExtensionTranslateButton() {
    ExtensionTranslation.init(LocalContext.current)
    var menu by remember { mutableStateOf(false) }
    var history by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { menu = true }) {
            Icon(
                Icons.Default.Translate, stringResource(R.string.ext_translate),
                tint = if (ExtensionTranslation.enabled) MaterialTheme.colorScheme.primary else LocalContentColor.current,
            )
        }
        DropdownMenu(menu, { menu = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.ext_translate)) },
                trailingIcon = { Switch(ExtensionTranslation.enabled, null) },
                onClick = { ExtensionTranslation.toggle() },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.ext_translate_history)) },
                leadingIcon = { Icon(Icons.Default.History, null) },
                onClick = { menu = false; history = true },
            )
        }
    }
    if (history) TranslationHistory { history = false }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TranslationHistory(onClose: () -> Unit) {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf(false) }
    Dialog(onClose, DialogProperties(usePlatformDefaultWidth = false)) {
        Scaffold(topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.ext_translate_history)) },
                navigationIcon = { IconButton(onClose) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.ext_back)) } },
                actions = { IconButton({ confirm = true }) { Icon(Icons.Default.Delete, stringResource(R.string.ext_clear_history)) } },
            )
        }) { padding ->
            val rows = ExtensionTranslation.history.filter { it.source.contains(query, true) || it.text.contains(query, true) }
            Column(Modifier.fillMaxSize().padding(padding)) {
                OutlinedTextField(
                    query, { query = it }, Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    label = { Text(stringResource(R.string.ext_search)) }, singleLine = true,
                )
                if (rows.isEmpty()) Text(stringResource(R.string.ext_empty), Modifier.padding(24.dp))
                LazyColumn {
                    items(rows, key = { it.source }) { entry ->
                        Card(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp)) {
                            Column(Modifier.padding(12.dp)) {
                                Text(entry.source, style = MaterialTheme.typography.bodySmall)
                                Text(entry.text, style = MaterialTheme.typography.bodyLarge)
                                Row {
                                    TextButton({
                                        runCatching {
                                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(
                                                "https://translate.google.com/?sl=auto&tl=en&text=" + Uri.encode(entry.source))))
                                        }
                                    }) { Text(stringResource(R.string.ext_translate_open)) }
                                    Spacer(Modifier.weight(1f))
                                    IconButton({ ExtensionTranslation.delete(entry.source) }) {
                                        Icon(Icons.Default.Delete, stringResource(R.string.ext_clear_history))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    if (confirm) ConfirmDialog(
        stringResource(R.string.ext_translate_history), stringResource(R.string.ext_translate_clear),
        { ExtensionTranslation.delete(null) }, { confirm = false },
    )
}
