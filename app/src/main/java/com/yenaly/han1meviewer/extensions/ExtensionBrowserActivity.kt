package com.yenaly.han1meviewer.extensions

import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.key
import com.yenaly.han1meviewer.ui.component.shorts.SiteShortsPlayer
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.material3.Slider
import kotlin.math.roundToInt
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Surface
import androidx.compose.material3.SuggestionChip
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.saveable.rememberSaveable
import com.yenaly.han1meviewer.ui.component.SiteTopAppBar
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.ui.theme.HanimeTheme
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/** Native browsing UI for one installed extension. */
class ExtensionBrowserActivity : ComponentActivity() {
    private val model: ExtensionViewModel by viewModels()

    override fun onResume() {
        super.onResume()
        ExtensionTranslation.current = intent.getStringExtra(EXTRA_KEY)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!model.open(intent.getStringExtra(EXTRA_KEY).orEmpty())) {
            finish()
            return
        }
        val offline = intent.getStringExtra(EXTRA_OFFLINE)
        // Opened from Downloads: show the saved chapter; leaving it closes the screen.
        if (offline != null && model.stack.size == 1) model.openOffline(offline)
        setContent {
            HanimeTheme {
                BackHandler { if (offline != null || !model.back()) finish() }
                Browser(model, onClose = { if (!model.back()) finish() })
                LaunchedEffect(model.playRequest) {
                    model.playRequest?.let {
                        ExtensionMediaPlayerActivity.start(this@ExtensionBrowserActivity, it)
                        model.playRequest = null
                    }
                }
                LaunchedEffect(model.openExternally) {
                    model.openExternally?.let {
                        val _ = runCatching { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(it))) }
                        model.openExternally = null
                    }
                }
            }
        }
    }

    companion object {
        internal const val EXTRA_KEY = "extension_key"

        fun intent(context: Context, key: String) =
            Intent(context, ExtensionBrowserActivity::class.java).putExtra(EXTRA_KEY, key)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Browser(model: ExtensionViewModel, onClose: () -> Unit) {
    val screen = model.stack.last()
    val holder = rememberSaveableStateHolder()
    val shortsList = if (model.searching || model.feedKey.isBlank()) model.search else model.feed
    if (screen is Screen.Game) {
        GamePlayer(screen) { model.back() }
        return
    }
    Scaffold(
        topBar = {
            if (screen !is Screen.Reader) SiteTopAppBar(
                title = { Text(model.source.displayName(), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = {
                    IconButton(onClick = onClose) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.ext_back))
                    }
                },
                actions = {
                    ExtensionTranslateButton()
                    if (screen == Screen.Home && model.manifest.value != null && model.hasShorts() &&
                        shortsList.items.isNotEmpty()
                    ) {
                        val names = stringArrayResource(R.array.ext_category_names)
                        TextButton(onClick = { model.shortsStart = shortsList.items.first() }) {
                            Text(names[EXTENSION_CATEGORIES.indexOf("shortvideo") + 1])
                        }
                    }
                    if (screen == Screen.Home && model.manifest.value != null) {
                        if (model.can("search") || model.can("metadataSearch")) IconButton(onClick = { model.searching = !model.searching }) {
                            Icon(Icons.Default.Search, stringResource(R.string.ext_search))
                        }
                        AccountActions(model)
                        if (model.can("reverseSearch")) TextButton(onClick = { model.push(Screen.Reverse()) }) {
                            Text(stringResource(R.string.ext_image_search))
                        }
                        if (model.can("subscription")) TextButton(onClick = { model.push(Screen.Subscriptions) }) {
                            Text(stringResource(R.string.ext_follows))
                        }
                        IconButton(onClick = { model.push(Screen.History) }) {
                            Icon(Icons.Default.History, stringResource(R.string.ext_history))
                        }
                        IconButton(onClick = { model.push(Screen.Settings) }) {
                            Icon(Icons.Default.Settings, stringResource(R.string.ext_settings))
                        }
                    }
                },
            )
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            if (model.resolving) LinearProgressIndicator(Modifier.fillMaxWidth())
            SiteActions(model)
            model.message?.let {
                Text(
                    stringResource(ExtensionViewModel.errorText(it)),
                    Modifier.fillMaxWidth().clickable { model.message = null }.padding(16.dp),
                    color = MaterialTheme.colorScheme.error,
                )
            }
            val manifest = model.manifest
            if (manifest.value == null) {
                StateMessage(manifest.loading, manifest.error, false, { model.start() })
                return@Column
            }
            holder.SaveableStateProvider(screen.hashCode()) {
                when (screen) {
                    Screen.Home -> Home(model)
                    Screen.History -> HistoryScreen(model)
                    Screen.Settings -> SettingsScreen(model)
                    is Screen.Detail -> Detail(model, screen)
                    is Screen.Reader -> Reader(model, screen)
                    is Screen.Web -> WebPlayer(screen)
                    Screen.Subscriptions -> SubscriptionsScreen(model)
                    is Screen.Posts -> PostsScreen(model, screen)
                    is Screen.Chat -> ChatScreen(model, screen)
                    is Screen.Reverse -> ReverseSearchScreen(model, screen)
                    is Screen.Game -> Unit // drawn full screen above
                    is Screen.Info -> InfoScreen(model, screen)
                    Screen.Account -> AccountScreen(model)
                    is Screen.Favorites -> FavoritesScreen(model, screen)
                    is Screen.Rankings -> RankingsScreen(model, screen)
                    is Screen.Comments -> CommentsScreen(model, screen)
                }
            }
        }
    }
    model.shortsStart?.let { start ->
        val startId = start.str("id")
        // Swipe through the list the card came from; history or favorite cards continue into the feed.
        val list = listOf(shortsList, model.feed, model.search)
            .firstOrNull { list -> list.items.any { it.str("id") == startId } } ?: shortsList
        val known = list.items.indexOfFirst { it.str("id") == startId }
        val queue = if (known >= 0) list.items.toList() else listOf(start) + list.items
        val shortsSource = remember(model) { ExtensionShortsSource(model) }
        fun loadMore() = model.loadList(list, reset = false, isSearch = list === model.search)
        // A first page with only a few videos leaves nothing to swipe to, so fill the queue.
        LaunchedEffect(list.page, list.load.loading) {
            if (list.items.size < 10 && list.page < 10 && list.hasNext &&
                !list.load.loading && list.load.error == null
            ) {
                loadMore()
            }
        }
        key(startId) {
            SiteShortsPlayer(
                source = shortsSource,
                items = queue.map { it.toShort() },
                initialIndex = known.coerceAtLeast(0),
                onDismiss = { model.shortsStart = null },
                hasMore = list.hasNext,
                onLoadMore = { loadMore() },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Home(model: ExtensionViewModel) {
    var filtering by remember { mutableStateOf(false) }
    val searching = model.searching || model.feedKey.isBlank()
    val list = if (searching) model.search else model.feed
    val definitions = if (searching) model.manifest.value.objects("searchFilters") else model.feedDefinitions()
    fun reload() = model.loadList(list, reset = true, isSearch = searching)

    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
        if (searching) {
            OutlinedTextField(
                value = model.keyword,
                onValueChange = { model.keyword = it },
                placeholder = { Text(stringResource(R.string.ext_search)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { reload() }),
                trailingIcon = {
                    IconButton(onClick = { reload() }) {
                        Icon(Icons.Default.Search, stringResource(R.string.ext_search))
                    }
                },
                modifier = Modifier.weight(1f),
            )
        } else {
            LazyRow(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(model.manifest.value.objects("feeds")) { feed ->
                    FilterChip(
                        selected = feed.str("key") == model.feedKey,
                        onClick = {
                            model.feedKey = feed.str("key")
                            model.feedOptions.clear()
                            model.loadList(model.feed, reset = true, isSearch = false)
                        },
                        label = { Text(model.tr(feed.str("label").ifBlank { feed.str("key") })) },
                    )
                }
            }
        }
        if (definitions.isNotEmpty()) IconButton(onClick = { filtering = true }) {
            Icon(Icons.Default.Tune, stringResource(R.string.ext_filters))
        }
    }
    if (searching) Suggestions(model) { reload() }
    if (filtering) AlertDialog(
        onDismissRequest = { filtering = false },
        confirmButton = {
            TextButton(onClick = { filtering = false; reload() }) { Text(stringResource(android.R.string.ok)) }
        },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                FilterEditor(model, definitions, if (searching) model.searchFilters else model.feedOptions, searching)
            }
        },
    )
    PullToRefreshBox(isRefreshing = list.load.loading && list.items.isEmpty(), onRefresh = { reload() }) {
        LazyVerticalGrid(
            columns = model.layout.cells,
            contentPadding = PaddingValues(8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            items(list.items, key = { it.str("id") }) { item -> WorkCard(model, item) }
            item(span = { GridItemSpan(maxLineSpan) }) {
                StateMessage(
                    loading = list.load.loading,
                    error = list.load.error,
                    empty = list.items.isEmpty() && list.page > 0,
                    onRetry = { model.loadList(list, reset = list.page == 0, isSearch = searching) },
                )
                if (list.hasNext && !list.load.loading && list.load.error == null) {
                    LaunchedEffect(list.page) { model.loadList(list, reset = false, isSearch = searching) }
                }
            }
        }
    }
}

@Composable
internal fun WorkCard(model: ExtensionViewModel, item: JsonObject) {
    Surface(
        onClick = { model.openItem(item) },
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column {
            AsyncImage(
                model = item.str("cover").ifBlank { null },
                contentDescription = item.str("title"),
                imageLoader = model.imageLoader,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxWidth()
                    .then(model.layout.height.let { if (it > 0) Modifier.height(it.dp) else Modifier.aspectRatio(0.72f) })
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest),
            )
            Column(Modifier.padding(8.dp)) {
                Text(
                    translated(item.str("title")), minLines = 2, maxLines = 2, overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.labelLarge,
                )
                Text(
                    translated(item.str("subtitle")), minLines = 1, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun Detail(model: ExtensionViewModel, screen: Screen.Detail) {
    val detail = screen.data.value
    if (detail == null) {
        StateMessage(screen.data.loading, screen.data.error, false, { model.loadDetail(screen) })
        return
    }
    val chapters = detail.objects("chapters")
    val video = model.can("videos") || model.can("webVideo") ||
        (!model.can("chapter") && !model.can("textChapter"))
    val saved = model.history.firstOrNull { it.id == detail.str("id") }
    val resume = chapters.indexOfFirst { it.str("id") == saved?.chapterId }
    fun openChapter(index: Int) {
        val chapter = chapters.getOrNull(index)
        val kind = detail.str("mediaKind")
        when {
            model.can("textChapter") && (kind == "novel" || !model.can("chapter")) ->
                model.push(Screen.Reader(detail, text = true, index))

            model.can("chapter") && kind != "video" -> model.push(Screen.Reader(detail, text = false, index))
            video -> model.play(
                detail,
                chapter?.str("id") ?: detail.str("singleChapterId").ifBlank { "_" },
                chapter?.str("title").orEmpty(),
            )
        }
    }
    var expanded by rememberSaveable { mutableStateOf(false) }
    val playable = !model.can("gameResources") && !model.can("onlineGame")
    val kind = detail.str("mediaKind")
    val watch = video && kind != "novel" && (kind == "video" || !model.can("chapter"))
    val cover = detail.str("cover").ifBlank { null }
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    LazyColumn(contentPadding = PaddingValues(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (watch) item {
            Box(
                Modifier.fillMaxWidth().aspectRatio(16f / 9f).background(Color.Black)
                    .clickable(enabled = playable) { openChapter(resume.coerceAtLeast(0)) },
                contentAlignment = Alignment.Center,
            ) {
                AsyncImage(
                    model = cover, contentDescription = detail.str("title"), imageLoader = model.imageLoader,
                    contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize(),
                )
                if (playable) Icon(
                    Icons.Default.PlayArrow, null, tint = Color.White,
                    modifier = Modifier.background(Color.Black.copy(alpha = 0.6f), CircleShape).padding(12.dp).size(32.dp),
                )
            }
        }
        item {
            Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (!watch) AsyncImage(
                        model = cover, contentDescription = detail.str("title"), imageLoader = model.imageLoader,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.width(120.dp).aspectRatio(0.72f).clip(MaterialTheme.shapes.medium),
                    )
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(translated(detail.str("title")), style = MaterialTheme.typography.titleLarge)
                        Text(detail.strings("authors").joinToString(), style = MaterialTheme.typography.bodyMedium, color = muted)
                    }
                }
                if (playable) Button(onClick = { openChapter(resume.coerceAtLeast(0)) }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.PlayArrow, null)
                    Text(stringResource(if (resume >= 0) R.string.ext_continue else R.string.ext_open))
                }
                DetailActions(model, detail)
                GameActions(model, detail)
                if (detail.str("description").isNotBlank()) Surface(
                    onClick = { expanded = !expanded },
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        translated(detail.str("description"), "desc"), Modifier.padding(12.dp).animateContentSize(),
                        maxLines = if (expanded) Int.MAX_VALUE else 4, overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    detail.objects("tags").flatMap { it.objects("tags") }.take(40).forEach { tag ->
                        SuggestionChip(
                            enabled = model.can("search"),
                        onClick = {
                            model.keyword = tag.str("keyword").ifBlank { tag.str("name") }
                            model.searchFilters.clear()
                            tag.obj("filters")?.let { model.searchFilters.putAll(it) }
                            model.searching = true
                            while (model.stack.size > 1) model.stack.removeAt(model.stack.lastIndex)
                            model.loadList(model.search, reset = true, isSearch = true)
                        },
                            label = { Text(translated(tag.str("name"), "tag")) },
                        )
                    }
                }
                Thumbnails(model, detail)
            }
        }
        if (chapters.size > 1) itemsIndexed(chapters) { index, chapter ->
            Surface(
                onClick = { openChapter(index) },
                shape = MaterialTheme.shapes.medium,
                color = if (index == resume) MaterialTheme.colorScheme.secondaryContainer
                else MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            ) {
                Text(translated(chapter.str("title").ifBlank { chapter.str("id") }), Modifier.padding(16.dp))
            }
        }
        val related = detail.objects("related") + detail.objects("series")
        if (related.isNotEmpty()) item {
            Text(stringResource(R.string.ext_related), Modifier.padding(16.dp, 8.dp), style = MaterialTheme.typography.titleMedium)
            LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(related) { item ->
                    Box(Modifier.fillParentMaxWidth(0.4f)) { WorkCard(model, item) }
                }
            }
        }
    }
}

@Composable
private fun HistoryScreen(model: ExtensionViewModel) {
    var confirmClear by remember { mutableStateOf(false) }
    if (confirmClear) ConfirmDialog(
        stringResource(R.string.ext_clear_history), stringResource(R.string.ext_clear_history_message),
        { model.removeHistory(null) }, { confirmClear = false },
    )
    LazyColumn(Modifier.fillMaxSize()) {
        item {
            if (model.history.isEmpty()) Text(stringResource(R.string.ext_empty), Modifier.padding(24.dp))
            else TextButton(onClick = { confirmClear = true }) { Text(stringResource(R.string.ext_clear_history)) }
        }
        items(model.history, key = { it.id }) { entry ->
            ListItem(
                content = { Text(translated(entry.title)) },
                supportingContent = {
                    Text(
                        listOf(
                            entry.chapterTitle,
                            android.text.format.DateUtils.getRelativeTimeSpanString(entry.at).toString(),
                        ).filter { it.isNotBlank() }.joinToString(" · "),
                    )
                },
                trailingContent = {
                    IconButton(onClick = { model.removeHistory(entry.id) }) {
                        Icon(Icons.Default.Delete, stringResource(R.string.ext_delete))
                    }
                },
                modifier = Modifier.clickable {
                    model.openItem(
                        JsonObject(
                            mapOf("id" to entry.id, "title" to entry.title, "cover" to entry.cover)
                                .mapValues { JsonPrimitive(it.value) },
                        ),
                    )
                },
            )
        }
    }
}

@Composable
private fun SettingsScreen(model: ExtensionViewModel) {
    val values = remember {
        mutableStateMapOf<String, JsonElement>().apply { putAll(model.settingsValues()) }
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        LayoutEditor(model)
        val context = LocalContext.current
        ReaderSettings(remember(context) { ReaderPrefs(context) })
        OptionEditor(model.manifest.value.objects("settings"), values, model::tr)
        Button(
            onClick = { model.saveSettings(values.toMap()) { model.back() } },
            modifier = Modifier.padding(top = 16.dp),
        ) { Text(stringResource(R.string.ext_save)) }
    }
}

@Composable
private fun LayoutEditor(model: ExtensionViewModel) {
    val layout = model.layout
    val auto = stringResource(R.string.ext_auto)
    @Composable
    fun Setting(label: Int, shown: String, value: Int, range: IntRange, step: Int, enabled: Boolean, set: (Int) -> Unit) {
        Text("${stringResource(label)}: $shown", style = MaterialTheme.typography.titleSmall)
        Slider(
            value = value.toFloat(), enabled = enabled,
            onValueChange = { set((it / step).roundToInt() * step) },
            valueRange = range.first.toFloat()..range.last.toFloat(),
            steps = (range.last - range.first) / step - 1,
        )
    }
    Setting(R.string.ext_columns, if (layout.columns == 0) auto else "${layout.columns}", layout.columns, 0..6, 1, true) {
        model.layout = layout.copy(columns = it)
    }
    Setting(R.string.ext_card_width, "${layout.width} dp", layout.width, 90..240, 10, layout.columns == 0) {
        model.layout = layout.copy(width = it)
    }
    Setting(R.string.ext_card_height, if (layout.height == 0) auto else "${layout.height} dp", layout.height, 0..360, 20, true) {
        model.layout = layout.copy(height = it)
    }
    TextButton(onClick = { model.layout = CardLayout() }) { Text(stringResource(R.string.ext_reset)) }
}
