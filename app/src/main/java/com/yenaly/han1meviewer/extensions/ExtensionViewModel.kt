package com.yenaly.han1meviewer.extensions

import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import coil3.ImageLoader
import coil3.disk.DiskCache
import coil3.disk.directory
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import com.yenaly.han1meviewer.R
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import java.util.Locale

fun jsonOf(vararg pairs: Pair<String, JsonElement?>) =
    JsonObject(pairs.mapNotNull { (k, v) -> v?.let { k to it } }.toMap())

fun str(value: String) = JsonPrimitive(value)

/** One loaded page of work. Each screen keeps its own request so stale results are dropped. */
class Load<T>(initial: T) {
    var value by mutableStateOf(initial)
    var loading by mutableStateOf(false)
    var error by mutableStateOf<Throwable?>(null)
    var job: Job? = null
}

class ListState {
    val items = mutableStateListOf<JsonObject>()
    var page = 0
    var cursor = ""
    var hasNext by mutableStateOf(false)
    val load = Load(Unit)
}

data class ReaderData(
    val title: String,
    val chapterIndex: Int,
    val pages: List<JsonObject> = emptyList(),
    val paragraphs: List<String> = emptyList(),
)

sealed interface Screen {
    data object Home : Screen
    data object Settings : Screen
    data object History : Screen
    class Detail(val item: JsonObject) : Screen {
        val data = Load<JsonObject?>(null)
    }

    class Reader(val detail: JsonObject, val text: Boolean, index: Int) : Screen {
        var index by mutableStateOf(index)
        val data = Load<ReaderData?>(null)
    }

    data object Account : Screen
    class Favorites : Screen {
        val list = ListState()
        val folders = Load<List<JsonObject>>(emptyList())
        var folder by mutableStateOf("")
    }

    class Rankings : Screen {
        val list = ListState()
        val options = Load<List<JsonObject>>(emptyList())
        var board by mutableStateOf("")
        val chosen = mutableStateMapOf<String, JsonElement>()
    }

    class Comments(val workId: String, val url: String, val parentId: String = "") : Screen {
        val list = ListState()
    }

    class Info(val item: JsonObject) : Screen {
        val data = Load<JsonObject?>(null)
        val magnets = Load<List<JsonObject>>(emptyList())
    }

    data object Subscriptions : Screen
    class Chat(val workId: String) : Screen {
        val messages = mutableStateListOf<JsonObject>()
        var error by mutableStateOf<Throwable?>(null)
        var attempt by mutableStateOf(0)
    }

    class Reverse : Screen {
        val results = Load<List<JsonObject>?>(null)
        var continuation by mutableStateOf<JsonElement?>(null)
    }

    class Game(val url: String, val domains: List<String>, val flashPlayer: String? = null) : Screen

    class Posts(val target: String, val album: Boolean = false) : Screen {
        val list = ListState()
    }

    class Web(val url: String, val domains: List<String>, val frameDomains: List<String>) : Screen
}

data class PlayRequest(
    val title: String,
    val streams: List<JsonObject>,
    val net: ExtensionNet,
    val key: String,
)

class ExtensionViewModel(app: Application) : AndroidViewModel(app) {
    lateinit var source: ExtensionSource
        private set
    private lateinit var engine: ParkEngine
    lateinit var imageLoader: ImageLoader
        private set

    val manifest = Load<JsonObject?>(null)
    val stack = mutableStateListOf<Screen>(Screen.Home)
    val feed = ListState()
    val search = ListState()
    var feedKey by mutableStateOf("")
    var keyword by mutableStateOf("")
    var searching by mutableStateOf(false)
    val feedOptions = mutableStateMapOf<String, JsonElement>()
    val searchFilters = mutableStateMapOf<String, JsonElement>()
    var history by mutableStateOf<List<ExtensionHistory>>(emptyList())
        private set
    var resolving by mutableStateOf(false)
        private set
    var message by mutableStateOf<Throwable?>(null)
    var playRequest by mutableStateOf<PlayRequest?>(null)
    var openExternally by mutableStateOf<String?>(null)
    private var playJob: Job? = null

    val net get() = engine.net

    /** Opens a saved chapter in the normal reader. */
    fun openOffline(path: String) {
        val info = runCatching {
            ParkJson.parseToJsonElement(java.io.File(path, "info.json").readText()).obj()
        }.getOrNull() ?: return
        val screen = Screen.Reader(info, false, 0)
        screen.data.value = ReaderData(info.str("title"), 0, pages = info.objects("pages"))
        stack.add(screen)
    }

    suspend fun call(method: String, vararg args: JsonElement): JsonElement = engine.invoke(method, *args)
    val isReady get() = ::engine.isInitialized

    /** Address to open when the site asks for a browser check; null when none is pending. */
    var verifyUrl by mutableStateOf<String?>(null)
    var loginNeeded by mutableStateOf(false)
    val account = Load<JsonObject?>(null)
    val interactions = Load<List<JsonObject>>(emptyList())

    private fun note(e: Throwable) {
        val error = e as? ParkException ?: return
        when (error.code) {
            "CLOUDFLARE", "CONFIRM_REQUIRED" -> verifyUrl = error.url.ifBlank { manifest.value.str("homepage") }
                .ifBlank { net.manifest.str("homepage") }
            "LOGIN_REQUIRED" -> loginNeeded = true
        }
    }

    fun webDomains(): List<String> = UrlPolicy.declaredDomains(net.manifest)
    val accountSpec get() = manifest.value.obj("account")

    /** After the verification page: retry whatever is on screen. */
    fun retry() {
        verifyUrl = null
        message = null
        if (manifest.value == null) return start()
        when (val screen = stack.last()) {
            Screen.Home -> loadList(if (searching) search else feed, reset = true, isSearch = searching)
            is Screen.Detail -> loadDetail(screen)
            is Screen.Info -> loadInfo(screen)
            is Screen.Posts -> loadPosts(screen, true)
            is Screen.Reader -> loadReader(screen)
            is Screen.Favorites -> loadFavorites(screen, true)
            is Screen.Rankings -> loadRanking(screen, true)
            is Screen.Comments -> loadComments(screen, true)
            else -> Unit
        }
    }

    private fun loadPaged(list: ListState, reset: Boolean, fetch: suspend (Int, JsonElement?) -> JsonObject?) {
        if (!reset && (list.load.loading || !list.hasNext)) return
        if (reset) {
            list.load.job?.cancel()
            list.items.clear()
            list.page = 0
            list.cursor = ""
            list.hasNext = false
        }
        run(list.load) {
            val page = list.page + 1
            val result = fetch(page, list.cursor.takeIf { it.isNotBlank() }?.let(::str))
            val known = list.items.mapTo(HashSet()) { it.str("id") }
            val items = result.objects("items")
            list.items.addAll(items.filter { it.str("id").isNotBlank() && known.add(it.str("id")) })
            list.page = page
            list.cursor = result.str("cursor")
            list.hasNext = result.flag("hasNext") && items.isNotEmpty()
        }
    }

    fun loadFavorites(screen: Screen.Favorites, reset: Boolean) {
        if (reset && can("favoriteFolders") && screen.folders.value.isEmpty()) run(screen.folders) {
            screen.folders.value = engine.invoke("favoriteFolders").arr().mapNotNull { it.obj() }
        }
        loadPaged(screen.list, reset) { page, cursor ->
            engine.invoke(
                "favorites",
                jsonOf(
                    "folder" to screen.folder.takeIf { it.isNotBlank() }?.let(::str),
                    "page" to JsonPrimitive(page), "cursor" to cursor,
                ),
            ).obj()
        }
    }

    fun selectBoard(screen: Screen.Rankings, key: String) {
        screen.board = key
        screen.chosen.clear()
        screen.list.load.job?.cancel()
        screen.list.items.clear()
        screen.list.page = 0
        run(screen.options) {
            screen.options.value = engine.invoke("rankingOptions", str(key)).arr().mapNotNull { it.obj() }
            loadRanking(screen, true)
        }
    }

    fun loadRanking(screen: Screen.Rankings, reset: Boolean) {
        if (screen.board.isBlank()) return
        loadPaged(screen.list, reset) { page, cursor ->
            engine.invoke(
                "ranking", str(screen.board),
                jsonOf(
                    "page" to JsonPrimitive(page), "cursor" to cursor,
                    "offset" to JsonPrimitive(screen.list.items.size),
                    "options" to selected(screen.options.value, screen.chosen),
                ),
            ).obj()
        }
    }

    fun loadComments(screen: Screen.Comments, reset: Boolean) = loadPaged(screen.list, reset) { page, cursor ->
        engine.invoke(
            "comments", str(screen.workId),
            jsonOf(
                "page" to JsonPrimitive(page), "cursor" to cursor,
                "parentId" to screen.parentId.takeIf { it.isNotBlank() }?.let(::str),
                "sort" to str("default"), "context" to jsonOf("url" to str(screen.url)),
            ),
        ).obj()
    }

    /** Reads the account's like / favorite state, or writes one value and keeps the server's answer. */
    fun interaction(workId: String, change: JsonObject = JsonObject(emptyMap())) = run(interactions) {
        try {
            interactions.value = engine.invoke("interaction", str(workId), change).arr().mapNotNull { it.obj() }
        } catch (e: ParkException) {
            if (change.isNotEmpty()) message = e
            throw e
        }
    }

    suspend fun favoriteFolders(): List<JsonObject> = try {
        engine.invoke("favoriteFolders").arr().mapNotNull { it.obj() }
    } catch (e: ParkException) {
        note(e)
        message = e
        emptyList()
    }

    fun loadAccount() = run(account) {
        account.value = engine.invoke("account.status").obj()
    }

    fun login(values: Map<String, String>) = run(account) {
        val result = engine.invoke("account.login", JsonObject(values.mapValues { str(it.value) })).obj()
        // Only report success once the source confirms it.
        account.value = try {
            engine.invoke("account.status").obj()
        } catch (e: ParkException) {
            if (e.code != "UNSUPPORTED") throw e
            jsonOf("loggedIn" to JsonPrimitive(true), "name" to str(result.str("name")))
        }
        loginNeeded = account.value.flag("loggedIn").not()
    }

    fun logout() = run(account) {
        engine.invoke("account.logout")
        engine.browser.clearSession(accountSpec.str("cookieUrl"), accountSpec.strings("localStorageKeys"))
        account.value = jsonOf("loggedIn" to JsonPrimitive(false))
    }

    fun open(key: String): Boolean {
        if (isReady) return true
        val app = getApplication<Application>()
        source = ExtensionStore.installed(app).firstOrNull { it.key == key } ?: return false
        engine = ParkEngine.create(app, key)
        val client = engine.net.imageClient().newBuilder().addInterceptor(PageProgress.interceptor).build()
        imageLoader = ImageLoader.Builder(app)
            .components { add(OkHttpNetworkFetcherFactory(callFactory = { client })) }
            .diskCache {
                DiskCache.Builder().directory(ExtensionStore.imageCacheDir(app, key)).maxSizeBytes(128L * 1024 * 1024)
                    .build()
            }
            .build()
        history = ExtensionStore.history(app, key)
        targets = ExtensionStore.read(targetsFile)
            ?.let { text -> runCatching { ParkJson.parseToJsonElement(text).arr().mapNotNull { it.obj() } }.getOrNull() }
            .orEmpty()
        start()
        return true
    }

    fun start() = run(manifest) {
        val meta = engine.start()
        val keys = meta.objects("feeds").map { it.str("key") }
        feedKey = meta.str("defaultFeed").takeIf { it in keys } ?: keys.firstOrNull().orEmpty()
        manifest.value = meta
        loadList(feed, reset = true, isSearch = false)
    }

    private fun <T> run(load: Load<T>, block: suspend () -> Unit) {
        load.job?.cancel()
        load.loading = true
        load.error = null
        load.job = viewModelScope.launch {
            try {
                block()
                load.loading = false
            } catch (e: CancellationException) {
                // A newer request owns the state; a timeout is still reported.
                if (e is kotlinx.coroutines.TimeoutCancellationException) {
                    load.error = e
                    load.loading = false
                }
                throw e
            } catch (e: Exception) {
                note(e)
                load.error = e
                load.loading = false
            }
        }
    }

    val capabilities get() = manifest.value.obj("capabilities")
    fun can(name: String) = capabilities.flag(name)

    /** English whenever the extension ships it, whatever the device language. */
    fun tr(value: String): String = ExtensionTranslation.shown(
        manifest.value.obj("i18n").obj("en").str(value).ifBlank { value }, "tag",
    )

    private val layoutState by lazy { mutableStateOf(CardLayout.load(getApplication<Application>(), source.key)) }
    var layout: CardLayout
        get() = layoutState.value
        set(value) {
            layoutState.value = value
            value.save(getApplication<Application>(), source.key)
        }

    /** Declared defaults overridden by what the user picked. */
    private fun selected(definitions: List<JsonObject>, chosen: Map<String, JsonElement>) = JsonObject(
        definitions.mapNotNull { d ->
            val key = d.str("key")
            (chosen[key] ?: d["default"])?.let { key to it }
        }.toMap(),
    )

    fun feedDefinitions() =
        manifest.value.objects("feeds").firstOrNull { it.str("key") == feedKey }.objects("options")

    fun loadList(list: ListState, reset: Boolean, isSearch: Boolean) {
        if (!reset && (list.load.loading || !list.hasNext)) return
        if (reset) {
            list.load.job?.cancel()
            list.items.clear()
            list.page = 0
            list.cursor = ""
            list.hasNext = false
        }
        if (if (isSearch) keyword.isBlank() && searchFilters.isEmpty() else feedKey.isBlank()) {
            list.load.loading = false
            return
        }
        run(list.load) {
            val page = list.page + 1
            val cursor = list.cursor.takeIf { it.isNotBlank() }?.let(::str)
            val result = (if (isSearch && !can("search")) {
                jsonOf("items" to engine.invoke("metadataSearch", str(keyword.trim())))
            } else if (isSearch) {
                engine.invoke(
                    "search",
                    jsonOf(
                        "keyword" to str(keyword.trim()), "page" to JsonPrimitive(page), "cursor" to cursor,
                        "filters" to selected(manifest.value.objects("searchFilters"), searchFilters),
                    ),
                )
            } else {
                engine.invoke(
                    "feed", str(feedKey),
                    jsonOf(
                        "page" to JsonPrimitive(page), "cursor" to cursor,
                        "options" to selected(feedDefinitions(), feedOptions),
                    ),
                )
            }).obj()
            val items = result.objects("items") + result.objects("sections").flatMap { it.objects("items") }
            val known = list.items.mapTo(HashSet()) { it.str("id") }
            list.items.addAll(items.filter { it.str("id").isNotBlank() && known.add(it.str("id")) })
            list.page = page
            list.cursor = result.str("cursor")
            list.hasNext = result.flag("hasNext") && items.isNotEmpty()
        }
    }

    fun push(screen: Screen) {
        stack.add(screen)
        when (screen) {
            is Screen.Detail -> loadDetail(screen)
            is Screen.Reader -> loadReader(screen)
            is Screen.Info -> {
                loadInfo(screen)
                loadMagnets(screen)
            }

            is Screen.Posts -> loadPosts(screen, true)
            is Screen.Account -> if (accountSpec != null) loadAccount()
            is Screen.Favorites -> loadFavorites(screen, true)
            is Screen.Rankings -> manifest.value.objects("rankings").firstOrNull()
                ?.let { selectBoard(screen, it.str("key")) }
            is Screen.Comments -> loadComments(screen, true)
            else -> Unit
        }
    }

    /** Returns false when the activity should close. */
    fun back(): Boolean {
        playJob?.cancel()
        resolving = false
        if (stack.size <= 1) {
            if (!searching) return false
            searching = false
            return true
        }
        stack.removeAt(stack.lastIndex)
        return true
    }

    /** The item the shorts player was opened on, or null while it is closed. */
    var shortsStart by mutableStateOf<JsonObject?>(null)

    fun openItem(item: JsonObject) {
        when {
            // Short video sources play in the shorts player, like the built-in short video sites.
            source.category == "shortvideo" && can("videos") -> {
                record(item, "", "")
                shortsStart = item
            }
            can("detail") -> push(Screen.Detail(item))
            can("metadataDetail") -> push(Screen.Info(item))
            else -> play(item, "_", "")
        }
    }

    fun loadDetail(screen: Screen.Detail) = run(screen.data) {
        val detail = engine.invoke("detail", str(screen.item.str("id")), screen.item).obj()
            ?: throw ParkException("PARSE", "")
        screen.data.value = detail
        record(detail, "", "")
        interactions.job?.cancel()
        interactions.value = emptyList()
        if (can("interaction")) interaction(detail.str("id"))
    }

    private fun record(detail: JsonObject, chapterId: String, chapterTitle: String) {
        val app = getApplication<Application>()
        val id = detail.str("id")
        if (id.isBlank()) return
        val old = history.firstOrNull { it.id == id }
        ExtensionStore.addHistory(
            app, source.key,
            ExtensionHistory(
                id, detail.str("title").ifBlank { id }, detail.str("cover"), System.currentTimeMillis(),
                chapterId.ifBlank { old?.chapterId.orEmpty() }, chapterTitle.ifBlank { old?.chapterTitle.orEmpty() },
            ),
        )
        history = ExtensionStore.history(app, source.key)
    }

    fun removeHistory(id: String?) {
        ExtensionStore.removeHistory(getApplication(), source.key, id)
        history = ExtensionStore.history(getApplication(), source.key)
    }

    private fun chapterId(detail: JsonObject, index: Int) =
        detail.objects("chapters").getOrNull(index)?.str("id")
            ?: detail.str("singleChapterId").ifBlank { "_" }

    fun loadReader(screen: Screen.Reader) {
        screen.data.value = null
        run(screen.data) {
            val detail = screen.detail
            val index = screen.index
            val chapter = chapterId(detail, index)
            val title = detail.objects("chapters").getOrNull(index)?.str("title")
                ?.ifBlank { null } ?: detail.str("title")
            val result = engine.invoke(
                if (screen.text) "textChapter" else "chapter", str(detail.str("id")), str(chapter),
            )
            screen.data.value = if (screen.text) {
                ReaderData(result.obj().str("title").ifBlank { title }, index, paragraphs = result.obj().strings("paragraphs"))
            } else {
                ReaderData(title, index, pages = result.obj().objects("pages"))
            }
            record(detail, chapter, title)
        }
    }

    /** Lazy pages (`token`) are resolved when they scroll into view. */
    suspend fun resolvePage(screen: Screen.Reader, pageIndex: Int, token: String, retry: Int): JsonObject =
        engine.invoke(
            "resolveImage",
            jsonOf(
                "id" to str(screen.detail.str("id")),
                "chapterId" to str(chapterId(screen.detail, screen.index)),
                "index" to JsonPrimitive(pageIndex), "token" to str(token), "retry" to JsonPrimitive(retry),
            ),
        ).obj() ?: throw ParkException("PARSE", "")

    /** Fresh links on every play. Falls back to the web player only on UNSUPPORTED. */
    fun play(item: JsonObject, episodeId: String, episodeTitle: String) {
        playJob?.cancel()
        resolving = true
        message = null
        playJob = viewModelScope.launch {
            try {
                val id = item.str("id")
                val title = listOf(item.str("title"), episodeTitle).filter { it.isNotBlank() }.joinToString(" · ")
                var web = !can("videos")
                if (!web) {
                    try {
                        val streams = engine.invoke("videos", str(id), str(episodeId)).arr()
                            .mapNotNull { it.obj() }
                            .filter { UrlPolicy.isPublicHttps(it.str("url")) }
                            .sortedByDescending { it.flag("preferred") }
                        if (streams.isEmpty()) throw ParkException("NOT_FOUND", "")
                        record(item, episodeId, episodeTitle)
                        playRequest = PlayRequest(title, streams, engine.net, source.key)
                    } catch (e: ParkException) {
                        if (e.code != "UNSUPPORTED" || !can("webVideo")) throw e
                        web = true
                    }
                }
                if (web && can("webVideo")) {
                    val result = engine.invoke("webVideo", str(id), str(episodeId)).obj()
                    val url = result.str("url")
                    if (!UrlPolicy.isPublicHttps(url)) throw ParkException("BLOCKED", "")
                    record(item, episodeId, episodeTitle)
                    push(Screen.Web(url, result.strings("navigationDomains"), result.strings("frameDomains")))
                } else if (web) {
                    openExternally = item.str("url").takeIf { UrlPolicy.isPublicHttps(it) }
                        ?: throw ParkException("UNSUPPORTED", "")
                }
            } catch (e: CancellationException) {
                if (e is kotlinx.coroutines.TimeoutCancellationException) message = e
                throw e
            } catch (e: Exception) {
                note(e)
                message = e
            } finally {
                resolving = false
            }
        }
    }

    /** Fresh stream links, used by download. */
    fun streams(id: String, episodeId: String, done: (List<JsonObject>) -> Unit) {
        viewModelScope.launch {
            try {
                done(engine.invoke("videos", str(id), str(episodeId)).arr().mapNotNull { it.obj() })
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                note(e)
                message = e
            }
        }
    }

    fun download(context: android.content.Context, stream: JsonObject, title: String, done: () -> Unit) {
        viewModelScope.launch {
            try {
                ExtensionLibrary.saveVideo(context, engine.net, source, stream, title)
                done()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                message = e
            }
        }
    }

    fun loadInfo(screen: Screen.Info) = run(screen.data) {
        val url = screen.item.str("url")
        screen.data.value = engine.invoke(
            "metadataDetail", str(screen.item.str("id")),
            jsonOf("url" to url.takeIf { it.isNotBlank() }?.let(::str)),
        ).obj() ?: throw ParkException("PARSE", "")
    }

    fun loadMagnets(screen: Screen.Info) {
        if (!can("metadataMagnets")) return
        run(screen.magnets) {
            screen.magnets.value = engine.invoke("metadataMagnets", str(screen.item.str("id")))
                .arr().mapNotNull { it.obj() }
        }
    }

    /** Runs a source call for a button press; failures show in the banner. */
    private suspend fun <T> action(block: suspend () -> T): T? = try {
        block()
    } catch (e: kotlinx.coroutines.TimeoutCancellationException) {
        message = e
        null
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        note(e)
        message = e
        null
    }

    suspend fun filterChoices(filter: String, values: JsonObject, forSearch: Boolean) = action {
        kotlinx.serialization.json.JsonArray(
            engine.invoke(
                "filterOptions",
                jsonOf(
                    "scope" to str(if (forSearch) "search" else "feed"),
                    "feed" to if (forSearch) null else str(feedKey),
                    "keyword" to if (forSearch) str(keyword) else null,
                    "filter" to str(filter), "values" to values,
                ),
            ).arr(),
        )
    }

    /** Suggestion failures never interrupt typing. */
    suspend fun suggestions(word: String): List<JsonObject> = try {
        engine.invoke("searchSuggestions", str(word), jsonOf()).arr().mapNotNull { it.obj() }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        emptyList()
    }

    suspend fun gameResources(id: String): List<JsonObject> =
        action { engine.invoke("gameResources", str(id)).arr().mapNotNull { it.obj() } }.orEmpty()

    suspend fun resolveResource(id: String, resource: String, channel: String): JsonObject? =
        action { engine.invoke("resolveGameResource", str(id), str(resource), str(channel)).obj() }

    fun downloadFile(context: android.content.Context, file: JsonObject) {
        viewModelScope.launch {
            action { ExtensionDownloader.enqueueFile(context, file.str("url"), file.str("filename")) }
        }
    }

    fun playGame(id: String) {
        if (resolving) return
        resolving = true
        message = null
        viewModelScope.launch {
            action {
                val game = engine.invoke("onlineGame", str(id)).obj()
                val url = game.str("url")
                if (game.str("kind") == "flash") {
                    val player = game.str("player")
                    val host = url.toHttpUrlOrNull()?.host
                    if (!UrlPolicy.isPublicHttps(url) || !UrlPolicy.isPublicHttps(player) ||
                        host != player.toHttpUrlOrNull()?.host
                    ) throw ParkException("BLOCKED", "")
                    push(Screen.Game(url, emptyList(), player))
                    return@action
                }
                if (game.str("kind") != "html") throw ParkException("UNSUPPORTED", "")
                if (!UrlPolicy.isPublicHttps(url)) throw ParkException("BLOCKED", "")
                push(Screen.Game(url, game.strings("navigationDomains")))
            }
            resolving = false
        }
    }

    suspend fun thumbnails(id: String, page: Int): JsonObject? =
        action { engine.invoke("thumbnails", str(id), JsonPrimitive(page)).obj() }

    // Follows are stored per extension, on this device only. Nothing is followed on the site.
    private val targetsFile
        get() = java.io.File(ExtensionStore.dataDir(getApplication(), source.key), "subscriptions.json")
    var targets by mutableStateOf<List<JsonObject>>(emptyList())
        private set
    var joined by mutableStateOf<List<JsonObject>>(emptyList())
        private set

    private fun saveTargets(list: List<JsonObject>) {
        targets = list
        ExtensionStore.write(targetsFile, kotlinx.serialization.json.JsonArray(list).toString())
    }

    fun addTarget(input: String) {
        viewModelScope.launch {
            action {
                val target = engine.invoke("subscription.normalize", str(input)).obj()
                    ?: throw ParkException("PARSE", "")
                saveTargets(targets.filterNot { it.str("id") == target.str("id") } + target)
                ExtensionFollowWorker.schedule(getApplication())
            }
        }
    }

    fun removeTarget(target: JsonObject) = saveTargets(targets - target)

    fun loadJoined() {
        viewModelScope.launch {
            action {
                val result = engine.invoke("subscription.targets")
                val found = result.obj()?.objects("targets") ?: result.arr().mapNotNull { it.obj() }
                joined = found.filter { f -> targets.none { it.str("id") == f.str("id") } }
            }
        }
    }

    fun loadPosts(screen: Screen.Posts, reset: Boolean) = loadPaged(screen.list, reset) { _, cursor ->
        if (screen.album) {
            engine.invoke(
                "subscription.media", jsonOf("target" to str(screen.target)),
                jsonOf("page" to JsonPrimitive(screen.list.page + 1), "cursor" to cursor),
            ).obj()
        } else engine.invoke("subscription.posts", str(screen.target), jsonOf("cursor" to cursor)).obj()
    }

    suspend fun runChat(screen: Screen.Chat) {
        screen.error = null
        try {
            var state: JsonElement = engine.invoke("liveChat", str(screen.workId))
            val spec = state.obj() ?: throw ParkException("PARSE", "")
            state = spec["state"] ?: jsonOf()
            ExtensionChat.connect(engine.net, spec) { event ->
                val answer = engine.invoke("liveChatEvent", state, event).obj()
                answer?.get("state")?.let { state = it }
                val known = screen.messages.mapTo(HashSet()) { it.str("id") }
                screen.messages.addAll(answer.objects("messages").filter { !it.flag("isHistory") && known.add(it.str("id")) })
                while (screen.messages.size > 300) screen.messages.removeAt(0)
                answer
            }
            screen.error = ParkException("NETWORK", "Chat ended")
        } catch (e: kotlinx.coroutines.TimeoutCancellationException) {
            screen.error = ParkException("NETWORK", "Chat timed out")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            screen.error = e
        }
    }

    private fun showMatches(screen: Screen.Reverse, result: JsonElement) {
        val o = result.obj()
        // Sources that need a scripted browser upload are not supported.
        if (o?.get("browser") != null) throw ParkException("UNSUPPORTED", "")
        screen.results.value = (o?.arr("matches") ?: result.arr()).mapNotNull { it.obj() }
        screen.continuation = o?.get("continuation")
    }

    fun reverseSearch(context: android.content.Context, screen: Screen.Reverse, uri: android.net.Uri) {
        screen.results.value = null
        screen.continuation = null
        run(screen.results) {
            showMatches(screen, engine.invoke("reverseSearch", ExtensionFiles.searchImage(context, uri)))
        }
    }

    fun moreMatches(screen: Screen.Reverse) {
        val next = screen.continuation ?: return
        val first = screen.results.value.orEmpty()
        screen.continuation = null
        run(screen.results) {
            val rest = engine.invoke("reverseSearchMore", next).arr().mapNotNull { it.obj() }
            screen.results.value = first + rest
        }
    }

    /** Attachments without a direct link, read in 128 KiB chunks. */
    fun saveAttachment(context: android.content.Context, media: JsonObject, done: () -> Unit) {
        val resource = media.obj("resource") ?: return
        viewModelScope.launch {
            action {
                val size = resource.str("size").toLongOrNull() ?: 0L
                if (size !in 1..512L * 1024 * 1024) throw ParkException("BLOCKED", "Bad attachment size")
                val video = media.str("type") == "video"
                val name = "attachment_" + System.currentTimeMillis() + if (video) ".mp4" else ".jpg"
                ExtensionFiles.save(context, name, if (video) "video/mp4" else "image/jpeg") { out ->
                    var offset = 0L
                    while (offset < size) {
                        val chunk = engine.invoke("subscription.mediaChunk", resource, JsonPrimitive(offset)).obj()
                        val bytes = java.util.Base64.getDecoder().decode(chunk.str("base64"))
                        val expected = minOf(131072L, size - offset)
                        if (bytes.size.toLong() != expected) throw ParkException("PARSE", "Incomplete chunk")
                        out.write(bytes)
                        offset += expected
                    }
                }
                done()
            }
        }
    }

    fun saveCard(context: android.content.Context, id: String, title: String, done: () -> Unit) {
        viewModelScope.launch {
            action {
                val card = engine.invoke("tavernAsset", str(id)).obj() ?: throw ParkException("PARSE", "")
                val data = card["data"]
                if (card.str("format") == "json" && data != null) {
                    ExtensionFiles.save(context, "$title.json", "application/json") {
                        it.write(data.toString().toByteArray())
                    }
                } else {
                    val url = card.str("url")
                    val host = url.toHttpUrlOrNull()?.host.orEmpty()
                    if (!UrlPolicy.hostIn(host, webDomains())) throw ParkException("BLOCKED", "")
                    ExtensionDownloader.enqueueFile(context, url, "$title.${card.str("format")}")
                }
                done()
            }
        }
    }

    fun playMedia(title: String, media: JsonObject) {
        playRequest = PlayRequest(title, listOf(media), engine.net, source.key)
    }

    fun settingsValues(): JsonObject = engine.settings()

    fun saveSettings(values: Map<String, JsonElement>, done: () -> Unit) {
        viewModelScope.launch {
            try {
                engine.updateSettings(JsonObject(values.filterValues { it != JsonNull }))
                done()
                loadList(feed, reset = true, isSearch = false)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                message = e
            }
        }
    }

    override fun onCleared() {
        if (isReady) {
            engine.close()
            imageLoader.shutdown()
        }
    }

    companion object {
        fun errorText(error: Throwable): Int = when ((error as? ParkException)?.code) {
            "NETWORK" -> R.string.ext_error_network
            "HTTP" -> R.string.ext_error_http
            "NOT_FOUND" -> R.string.ext_error_not_found
            "LOGIN_REQUIRED" -> R.string.ext_error_login
            "CLOUDFLARE", "CONFIRM_REQUIRED" -> R.string.ext_error_verification
            "BLOCKED" -> R.string.ext_error_blocked
            "UNSUPPORTED" -> R.string.ext_error_unsupported
            else -> R.string.ext_error_generic
        }
    }
}
