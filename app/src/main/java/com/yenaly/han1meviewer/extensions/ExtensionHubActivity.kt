package com.yenaly.han1meviewer.extensions

import androidx.compose.material3.ListItemDefaults
import androidx.compose.ui.draw.clip
import com.yenaly.han1meviewer.ui.component.SiteTopAppBar
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.ui.theme.HanimeTheme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/** Installed extensions and repository discovery. */
class ExtensionHubActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { HanimeTheme { Hub(onBack = ::finish) } }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Hub(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = remember { context.getSharedPreferences("extension_hub", 0) }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var indexUrl by rememberSaveable {
        mutableStateOf(prefs.getString("index_url", null) ?: ExtensionStore.OFFICIAL_INDEX)
    }
    var installed by remember { mutableStateOf(ExtensionStore.installed(context)) }
    var repository by remember { mutableStateOf<List<ExtensionSource>>(emptyList()) }
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("") }
    var query by rememberSaveable { mutableStateOf("") }
    var toInstall by remember { mutableStateOf<ExtensionSource?>(null) }
    var toRemove by remember { mutableStateOf<ExtensionSource?>(null) }
    val offline = stringResource(R.string.ext_offline)
    val failure = stringResource(R.string.ext_operation_failed)

    fun work(block: suspend () -> Unit) {
        if (busy) return
        busy = true
        status = ""
        scope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                status = "$failure: ${e.message.orEmpty().take(160)}"
            } finally {
                installed = ExtensionStore.installed(context)
                busy = false
            }
        }
    }

    fun refresh() = work {
        val (list, cached) = ExtensionStore.fetchIndex(context, indexUrl.trim())
        repository = list
        if (cached) status = offline
        prefs.edit().putString("index_url", indexUrl.trim()).apply()
    }

    toInstall?.let { source ->
        ConfirmDialog(
            "${source.name} ${source.version}",
            listOf(source.description, source.url, stringResource(R.string.ext_install_warning))
                .filter { it.isNotBlank() }.joinToString("\n\n"),
            { work { ExtensionStore.install(context, source) } },
            { toInstall = null },
        )
    }
    toRemove?.let { source ->
        ConfirmDialog(
            stringResource(R.string.ext_uninstall),
            stringResource(R.string.ext_uninstall_message, source.name),
            { work { ExtensionStore.remove(context, source.key) } },
            { toRemove = null },
        )
    }

    Scaffold(
        topBar = {
            SiteTopAppBar(
                title = { Text(stringResource(R.string.ext_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.ext_back))
                    }
                },
            )
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            PrimaryTabRow(selectedTabIndex = tab) {
                Tab(tab == 0, { tab = 0 }, text = { Text(stringResource(R.string.ext_installed)) })
                Tab(
                    tab == 1,
                    { tab = 1; if (repository.isEmpty()) refresh() },
                    text = { Text(stringResource(R.string.ext_repository)) },
                )
            }
            if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            if (status.isNotBlank()) Text(status, Modifier.padding(16.dp), color = MaterialTheme.colorScheme.error)
            if (tab == 0) {
                if (installed.isEmpty()) Text(stringResource(R.string.ext_none_installed), Modifier.padding(24.dp))
                LazyColumn {
                    items(installed, key = { it.key }) { source ->
                        val latest = repository.firstOrNull { it.key == source.key }
                            ?.takeIf { ExtensionIndex.compareVersions(it.version, source.version) > 0 }
                        ListItem(
                            colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                            content = { Text(source.name) },
                            supportingContent = { Text("v${source.version}\n${source.description}") },
                            trailingContent = {
                                Column {
                                    if (latest != null) TextButton(onClick = { toInstall = latest }, enabled = !busy) {
                                        Text(stringResource(R.string.ext_update))
                                    }
                                    IconButton(onClick = { toRemove = source }, enabled = !busy) {
                                        Icon(Icons.Default.Delete, stringResource(R.string.ext_uninstall))
                                    }
                                }
                            },
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                .clip(MaterialTheme.shapes.large).clickable(enabled = !busy) {
                                context.startActivity(ExtensionBrowserActivity.intent(context, source.key))
                            },
                        )
                    }
                }
            } else {
                OutlinedTextField(
                    indexUrl, { indexUrl = it }, Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    label = { Text(stringResource(R.string.ext_index_url)) }, singleLine = true,
                )
                TextButton(onClick = { refresh() }, enabled = !busy) { Text(stringResource(R.string.ext_refresh)) }
                TextButton(
                    onClick = { indexUrl = ExtensionStore.OFFICIAL_INDEX; refresh() },
                    enabled = !busy,
                ) { Text(stringResource(R.string.ext_official_index)) }
                OutlinedTextField(
                    query, { query = it }, Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    label = { Text(stringResource(R.string.ext_search)) }, singleLine = true,
                )
                LazyColumn {
                    items(
                        repository.filter { it.name.contains(query, true) || it.key.contains(query, true) },
                        key = { it.key },
                    ) { source ->
                        val current = installed.firstOrNull { it.key == source.key }
                        val newer = current != null &&
                            ExtensionIndex.compareVersions(source.version, current.version) > 0
                        ListItem(
                            colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp).clip(MaterialTheme.shapes.large),
                            content = { Text(source.name) },
                            supportingContent = { Text("v${source.version}\n${source.description}") },
                            trailingContent = {
                                TextButton(
                                    onClick = { toInstall = source },
                                    enabled = !busy && (current == null || newer),
                                ) {
                                    Text(
                                        stringResource(
                                            when {
                                                current == null -> R.string.ext_install
                                                newer -> R.string.ext_update
                                                else -> R.string.ext_installed
                                            },
                                        ),
                                    )
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}
