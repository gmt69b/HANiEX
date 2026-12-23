package com.yenaly.han1meviewer.extensions

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.FilterChip
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Surface
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.Alignment
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.draw.clip
import com.yenaly.han1meviewer.ui.component.SiteTopAppBar
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
    override fun onResume() {
        super.onResume()
        ExtensionTranslation.current = null
    }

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
    var category by rememberSaveable { mutableStateOf("") }
    var status0 by rememberSaveable { mutableIntStateOf(0) }
    var english by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var showSource by rememberSaveable { mutableStateOf(false) }
    var toInstall by remember { mutableStateOf<ExtensionSource?>(null) }
    var toRemove by remember { mutableStateOf<ExtensionSource?>(null) }
    var details by remember { mutableStateOf<ExtensionSource?>(null) }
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
        english = ExtensionStore.english(context, indexUrl.trim())
        // Extensions installed before categories existed pick theirs up from the index.
        val known = list.associate { it.key to it.category }
        installed = installed.map {
            if (it.category.isBlank()) it.copy(category = known[it.key].orEmpty()) else it
        }
        ExtensionStore.saveInstalled(context, installed)
        if (cached) status = offline
        prefs.edit().putString("index_url", indexUrl.trim()).apply()
    }

    // Fetch once on opening so updates and categories show without visiting the repository.
    LaunchedEffect(Unit) { refresh() }

    toInstall?.let { source ->
        ConfirmDialog(
            "${source.displayName(english)} ${source.version}",
            listOf(english[source.description] ?: source.description, source.url, stringResource(R.string.ext_install_warning))
                .filter { it.isNotBlank() }.joinToString("\n\n"),
            { work { ExtensionStore.install(context, source) } },
            { toInstall = null },
        )
    }
    toRemove?.let { source ->
        ConfirmDialog(
            stringResource(R.string.ext_uninstall),
            stringResource(R.string.ext_uninstall_message, source.displayName(english)),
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
                actions = {
                    ExtensionTranslateButton()
                    IconButton(onClick = { refresh() }, enabled = !busy) {
                        Icon(Icons.Default.Refresh, stringResource(R.string.ext_refresh))
                    }
                    if (tab == 1) IconButton(onClick = { showSource = !showSource }) {
                        Icon(Icons.Default.Settings, stringResource(R.string.ext_index_url))
                    }
                },
            )
        },
    ) { padding ->
        val names = stringArrayResource(R.array.ext_category_names)
        val shown = if (tab == 0) installed else repository
        val present = EXTENSION_CATEGORIES.filter { id -> shown.any { categoryOf(it) == id } }
        val selected = category.takeIf { it in present }.orEmpty()
        fun nameOf(id: String) = names[EXTENSION_CATEGORIES.indexOf(id) + 1]
        fun latestOf(source: ExtensionSource) = repository.firstOrNull { it.key == source.key }
            ?.takeIf { ExtensionIndex.compareVersions(it.version, source.version) > 0 }
        fun matches(source: ExtensionSource) = (selected.isEmpty() || categoryOf(source) == selected) &&
            (source.name.contains(query, true) || source.key.contains(query, true) ||
                source.displayName(english).contains(query, true))
        val updates = installed.mapNotNull { latestOf(it) }
        val rows = if (tab == 0) installed.filter { matches(it) } else repository.filter { source ->
            matches(source) && when (status0) {
                1 -> installed.none { it.key == source.key }
                2 -> updates.any { it.key == source.key }
                else -> true
            }
        }

        details?.let { source ->
            val current = installed.firstOrNull { it.key == source.key }
            val update = current?.let { latestOf(it) }
            val about = english[source.description] ?: source.description
            AlertDialog(
                onDismissRequest = { details = null },
                icon = { badgeOf(categoryOf(source))?.let { Badge(it, 56) } },
                title = { Text(translated(source.displayName(english))) },
                text = {
                    Column(
                        Modifier.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            "${nameOf(categoryOf(source))} · v${source.version}",
                            style = MaterialTheme.typography.labelLarge,
                        )
                        if (about.isNotBlank()) Text(translated(about, "desc"))
                        if (source.url.isNotBlank()) Text(source.url, style = MaterialTheme.typography.bodySmall)
                    }
                },
                confirmButton = {
                    if (current == null || update != null) TextButton(
                        onClick = { details = null; toInstall = update ?: source },
                        enabled = !busy,
                    ) { Text(stringResource(if (current == null) R.string.ext_install else R.string.ext_update)) }
                },
                dismissButton = {
                    TextButton(onClick = { details = null }) { Text(stringResource(R.string.ext_done)) }
                },
            )
        }

        Column(Modifier.fillMaxSize().padding(padding)) {
            PrimaryTabRow(selectedTabIndex = tab, containerColor = MaterialTheme.colorScheme.surface) {
                Tab(tab == 0, { tab = 0 }, text = { Text("${stringResource(R.string.ext_installed)} (${installed.size})") })
                Tab(
                    tab == 1,
                    { tab = 1; if (repository.isEmpty()) refresh() },
                    text = { Text(stringResource(R.string.ext_repository)) },
                )
            }
            if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            // Search and filters scroll away with the list, leaving room for the extensions.
            LazyColumn(
                Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (status.isNotBlank()) item { Text(status, color = MaterialTheme.colorScheme.error) }
                if (tab == 1 && showSource) item {
                    Column {
                        OutlinedTextField(
                            indexUrl, { indexUrl = it }, Modifier.fillMaxWidth(),
                            label = { Text(stringResource(R.string.ext_index_url)) }, singleLine = true,
                        )
                        TextButton(
                            onClick = { indexUrl = ExtensionStore.OFFICIAL_INDEX; refresh() },
                            enabled = !busy,
                        ) { Text(stringResource(R.string.ext_official_index)) }
                    }
                }
                item {
                    TextField(
                        query, { query = it }, Modifier.fillMaxWidth(),
                        placeholder = { Text(stringResource(R.string.ext_search)) }, singleLine = true,
                        leadingIcon = { Icon(Icons.Default.Search, null) }, shape = CircleShape,
                        colors = TextFieldDefaults.colors(
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent,
                        ),
                    )
                }
                if (present.isNotEmpty()) item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(listOf("") + present) { id ->
                            val badge = badgeOf(id)
                            FilterChip(
                                selected = selected == id,
                                onClick = { category = id },
                                label = { Text(if (id.isEmpty()) names[0] else nameOf(id)) },
                                leadingIcon = badge?.let { res -> { Badge(res, 20) } },
                            )
                        }
                    }
                }
                if (tab == 1) item {
                    val filters = listOf(names[0], stringResource(R.string.ext_not_installed), stringResource(R.string.ext_update))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        filters.forEachIndexed { i, label ->
                            FilterChip(selected = status0 == i, onClick = { status0 = i }, label = { Text(label) })
                        }
                    }
                } else if (updates.isNotEmpty()) item {
                    Button(
                        onClick = { work { updates.forEach { ExtensionStore.install(context, it) } } },
                        enabled = !busy, modifier = Modifier.fillMaxWidth(),
                    ) { Text("${stringResource(R.string.ext_update_all)} (${updates.size})") }
                }
                if (tab == 0 && installed.isEmpty()) item {
                    Text(stringResource(R.string.ext_none_installed), Modifier.padding(8.dp))
                }
                items(rows, key = { it.key }) { source ->
                    val current = installed.firstOrNull { it.key == source.key }
                    val latest = current?.let { latestOf(it) }
                    val about = english[source.description] ?: source.description
                    Surface(
                        onClick = { context.startActivity(ExtensionBrowserActivity.intent(context, source.key)) },
                        enabled = !busy && current != null,
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            badgeOf(categoryOf(source))?.let {
                                // Repository: the badge opens details. Installed: the tap falls through to the row.
                                Badge(it, 44, if (tab == 1) Modifier.clickable { details = source } else Modifier)
                                Spacer(Modifier.width(12.dp))
                            }
                            Column(Modifier.weight(1f)) {
                                Text(
                                    translated(source.displayName(english)), maxLines = 1,
                                    overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleMedium,
                                )
                                Text(
                                    "${nameOf(categoryOf(source))} · v${source.version}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                if (about.isNotBlank()) Text(
                                    translated(about, "desc"), maxLines = 2, overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                            if (latest != null) FilledTonalButton(onClick = { toInstall = latest }, enabled = !busy) {
                                Text(stringResource(R.string.ext_update))
                            }
                            if (tab == 0) {
                                IconButton(onClick = { toRemove = source }, enabled = !busy) {
                                    Icon(Icons.Default.Delete, stringResource(R.string.ext_uninstall))
                                }
                            } else if (current == null) {
                                FilledTonalButton(onClick = { toInstall = source }, enabled = !busy) {
                                    Text(stringResource(R.string.ext_install))
                                }
                            } else if (latest == null) {
                                Icon(Icons.Default.Check, stringResource(R.string.ext_installed))
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Every extension category has a badge; only the "All" filter (empty id) has none. */
private fun badgeOf(category: String): Int? = when (category) {
    "feed" -> R.drawable.badge_ext_category_feed
    "gallery" -> R.drawable.badge_ext_category_gallery
    "illustration" -> R.drawable.badge_ext_category_illustration
    "doujin" -> R.drawable.badge_ext_category_doujin
    "anime" -> R.drawable.badge_ext_category_anime
    "jav" -> R.drawable.badge_ext_category_jav
    "adult" -> R.drawable.badge_ext_category_adult
    "shortvideo" -> R.drawable.badge_ext_category_short_video
    "aiDrama" -> R.drawable.badge_ext_category_ai_drama
    "recording" -> R.drawable.badge_ext_category_recording
    "live" -> R.drawable.badge_ext_category_live
    "asmr" -> R.drawable.badge_ext_category_asmr
    "novel" -> R.drawable.badge_ext_category_novel
    "tavern" -> R.drawable.badge_ext_category_tavern
    "onlineGame" -> R.drawable.badge_ext_category_online_game
    "game" -> R.drawable.badge_ext_category_game
    "other" -> R.drawable.badge_ext_category_other
    else -> null
}

@Composable
private fun Badge(res: Int, size: Int, modifier: Modifier = Modifier) {
    Image(painterResource(res), null, Modifier.size(size.dp).clip(RoundedCornerShape((size / 3).dp)).then(modifier))
}
