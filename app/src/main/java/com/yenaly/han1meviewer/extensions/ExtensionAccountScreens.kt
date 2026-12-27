package com.yenaly.han1meviewer.extensions

import com.yenaly.han1meviewer.ui.component.SiteCommentsPage
import com.yenaly.han1meviewer.ui.component.SiteCommentThread
import com.yenaly.han1meviewer.ui.component.SiteCommentCard
import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.yenaly.han1meviewer.R
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

@Composable
internal fun AccountActions(model: ExtensionViewModel) {
    if (model.can("rankings")) IconButton(onClick = { model.push(Screen.Rankings()) }) {
        Icon(Icons.Default.Star, stringResource(R.string.ext_rankings))
    }
    if (model.can("favorites")) IconButton(onClick = { model.push(Screen.Favorites()) }) {
        Icon(Icons.Default.Favorite, stringResource(R.string.ext_favorites))
    }
    if (model.accountSpec != null) IconButton(onClick = { model.push(Screen.Account) }) {
        Icon(Icons.Default.AccountCircle, stringResource(R.string.ext_account))
    }
}

/** Banner buttons for a pending site check or login. */
@Composable
internal fun SiteActions(model: ExtensionViewModel) {
    val context = LocalContext.current
    val verify = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        if (it.resultCode == Activity.RESULT_OK) model.retry()
    }
    model.verifyUrl?.takeIf { UrlPolicy.isPublicHttps(it) }?.let { url ->
        Button(
            onClick = {
                verify.launch(
                    ExtensionWebActivity.intent(context, model.source.key, url, model.webDomains(), emptyList()),
                )
            },
            modifier = Modifier.padding(horizontal = 16.dp),
        ) { Text(stringResource(R.string.ext_verify)) }
    }
    if (model.loginNeeded && model.accountSpec != null && model.stack.last() != Screen.Account) {
        TextButton(onClick = { model.push(Screen.Account) }) { Text(stringResource(R.string.ext_login)) }
    }
}

@Composable
internal fun AccountScreen(model: ExtensionViewModel) {
    val spec = model.accountSpec ?: return
    val context = LocalContext.current
    val values = remember { mutableStateMapOf<String, String>() }
    var incomplete by remember { mutableStateOf(false) }
    val status = model.account.value
    val loginUrl = spec.str("loginUrl")
    val web = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        if (it.resultCode == Activity.RESULT_OK) {
            val cookies = ExtensionWebActivity.cookies(it.data)
            incomplete = cookies.isEmpty() || !spec.strings("requiredCookies").all { name -> name in cookies }
            if (!incomplete) model.login(cookies)
        }
    }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(model.tr(spec.str("title")), style = MaterialTheme.typography.titleLarge)
        Text(model.tr(spec.str("hint")), style = MaterialTheme.typography.bodySmall)
        StateMessage(model.account.loading, model.account.error, false, { model.loadAccount() })
        if (status.flag("loggedIn")) {
            Text(stringResource(R.string.ext_signed_in, status.str("name")))
            Button(onClick = { model.logout() }) { Text(stringResource(R.string.ext_logout)) }
            return@Column
        }
        Text(stringResource(R.string.ext_signed_out))
        spec.objects("fields").forEach { field ->
            val key = field.str("key")
            val secret = field.flag("secret")
            val label = model.tr(field.str("label").ifBlank { key })
            if (secret) {
                SecretTextField(
                    value = values[key].orEmpty(),
                    onValueChange = { values[key] = it },
                    label = label,
                    modifier = Modifier.fillMaxWidth(),
                )
            } else {
                OutlinedTextField(
                    value = values[key].orEmpty(),
                    onValueChange = { values[key] = it },
                    label = { Text(label) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        if (spec.objects("fields").isNotEmpty()) Button(
            enabled = !model.account.loading && values.values.any { it.isNotBlank() },
            onClick = { model.login(values.toMap()) },
        ) { Text(stringResource(R.string.ext_login)) }
        if (UrlPolicy.isPublicHttps(loginUrl)) {
            TextButton(onClick = {
                web.launch(
                    ExtensionWebActivity.intent(
                        context, model.source.key, loginUrl, model.webDomains(), spec.strings("loginDomains"),
                        spec.str("cookieUrl"), spec.strings("localStorageKeys"),
                    ),
                )
            }) { Text(stringResource(R.string.ext_web_login)) }
        }
        if (incomplete) Text(stringResource(R.string.ext_login_incomplete), color = MaterialTheme.colorScheme.error)
    }
}

/** Comments, account like / favorite / rating, and download, below a work's chapters header. */
@Composable
internal fun DetailActions(model: ExtensionViewModel, detail: JsonObject) {
    val id = detail.str("id")
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var folders by remember { mutableStateOf<List<JsonObject>>(emptyList()) }
    var downloads by remember { mutableStateOf<List<JsonObject>>(emptyList()) }
    var notice by remember { mutableStateOf<Int?>(null) }
    val commentsClosed = (detail["commentsAvailable"] as? JsonPrimitive)?.content == "false"

    fun write(type: String, value: JsonPrimitive, folder: String? = null) = model.interaction(
        id, jsonOf("type" to str(type), "value" to value, "folder" to folder?.let(::str)),
    )

    Column {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (model.can("comments") && !commentsClosed) TextButton(onClick = {
                model.push(Screen.Comments(id, detail.str("url")))
            }) { Text(stringResource(R.string.ext_comments)) }
            if (model.can("liveChat")) TextButton(onClick = { model.push(Screen.Chat(id)) }) {
                Text(stringResource(R.string.ext_chat))
            }
            if (model.can("tavernAsset")) TextButton(onClick = {
                model.saveCard(context.applicationContext, id, detail.str("title")) { notice = R.string.ext_saved }
            }) { Text(stringResource(R.string.ext_save_card)) }
            model.interactions.value.forEach { state ->
                val type = state.str("type")
                if (type == "rating") return@forEach
                val on = state.flag("value")
                val canUnset = (state["canUnset"] as? JsonPrimitive)?.content != "false"
                FilterChip(
                    selected = on,
                    enabled = !model.interactions.loading && (!on || canUnset),
                    onClick = {
                        if (type == "favorite" && !on && model.can("favoriteTarget")) {
                            scope.launch { folders = model.favoriteFolders() }
                        } else write(type, JsonPrimitive(!on))
                    },
                    label = {
                        Text(stringResource(if (type == "like") R.string.ext_like else R.string.ext_favorite))
                    },
                )
            }
            if (model.can("videos") && detail.objects("chapters").size <= 1) TextButton(onClick = {
                val episode = detail.objects("chapters").firstOrNull()?.str("id")
                    ?: detail.str("singleChapterId").ifBlank { "_" }
                model.streams(id, episode) { found ->
                    downloads = found.filter { ExtensionDownloader.canDownload(it) }
                    notice = if (downloads.isEmpty()) R.string.ext_download_unsupported else null
                }
            }) { Text(stringResource(R.string.ext_download)) }
        }
        model.interactions.value.firstOrNull { it.str("type") == "rating" }?.let { rating ->
            val current = rating.str("value").toDoubleOrNull() ?: 0.0
            Text(stringResource(R.string.ext_rating))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                (1..5).forEach { stars ->
                    FilterChip(
                        selected = current >= stars,
                        enabled = !model.interactions.loading,
                        onClick = { write("rating", JsonPrimitive(stars)) },
                        label = { Text("$stars★") },
                    )
                }
            }
        }
        notice?.let { Text(stringResource(it)) }
    }
    if (folders.isNotEmpty()) Choices(folders.map { it.str("name") }, { folders = emptyList() }) {
        write("favorite", JsonPrimitive(true), folders[it].str("id"))
    }
    if (downloads.isNotEmpty()) Choices(
        downloads.mapIndexed { i, s -> s.str("quality").ifBlank { s.str("label") }.ifBlank { "MP4 ${i + 1}" } },
        { downloads = emptyList() },
    ) { index ->
        val stream = downloads[index]
        model.download(
            context.applicationContext, stream, detail.str("title"), detail.str("cover"), detail.str("url"),
        ) {
            notice = R.string.ext_download_started
        }
    }
}

@Composable
private fun Choices(labels: List<String>, onDismiss: () -> Unit, onPick: (Int) -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(android.R.string.cancel)) } },
        text = {
            Column(Modifier.heightIn(max = 320.dp).verticalScroll(rememberScrollState())) {
                labels.forEachIndexed { index, label ->
                    TextButton(onClick = { onPick(index); onDismiss() }) { Text(label) }
                }
            }
        },
    )
}

@Composable
private fun WorkGrid(
    model: ExtensionViewModel, list: ListState, load: (Boolean) -> Unit, card: @Composable (JsonObject) -> Unit,
) {
    LazyVerticalGrid(
        columns = model.layout.cells,
        contentPadding = PaddingValues(8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        items(list.items, key = { it.str("id") }) { card(it) }
        item(span = { GridItemSpan(maxLineSpan) }) {
            PageFooter(list, load)
        }
    }
}

@Composable
private fun PageFooter(list: ListState, load: (Boolean) -> Unit) {
    StateMessage(
        list.load.loading, list.load.error, list.items.isEmpty() && list.page > 0,
        { load(list.page == 0) },
    )
    if (list.hasNext && !list.load.loading && list.load.error == null) {
        LaunchedEffect(list.page) { load(false) }
    }
}

@Composable
internal fun FavoritesScreen(model: ExtensionViewModel, screen: Screen.Favorites) {
    Column {
        if (screen.folders.value.isNotEmpty()) LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val all = listOf(jsonOf("id" to str(""))) + screen.folders.value
            items(all) { folder ->
                val folderId = folder.str("id")
                FilterChip(
                    selected = screen.folder == folderId,
                    onClick = { screen.folder = folderId; model.loadFavorites(screen, true) },
                    label = { Text(folder.str("name").ifBlank { stringResource(R.string.ext_all) }) },
                )
            }
        }
        WorkGrid(model, screen.list, { model.loadFavorites(screen, it) }) { WorkCard(model, it) }
    }
}

@Composable
internal fun RankingsScreen(model: ExtensionViewModel, screen: Screen.Rankings) {
    val context = LocalContext.current
    var filtering by remember { mutableStateOf(false) }
    Column {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(model.manifest.value.objects("rankings")) { board ->
                val key = board.str("key")
                FilterChip(
                    selected = screen.board == key,
                    onClick = { model.selectBoard(screen, key) },
                    label = { Text(model.tr(board.str("label").ifBlank { key })) },
                )
            }
        }
        if (screen.options.value.isNotEmpty()) TextButton(onClick = { filtering = true }) {
            Text(stringResource(R.string.ext_filters))
        }
        StateMessage(screen.options.loading, screen.options.error, false, { model.selectBoard(screen, screen.board) })
        WorkGrid(model, screen.list, { model.loadRanking(screen, it) }) { item ->
            Column {
                Text("#${item.str("rank")}", style = MaterialTheme.typography.titleMedium)
                val workId = item.str("workId")
                if (workId.isNotBlank()) {
                    WorkCard(model, JsonObject(item + ("id" to str(workId))))
                } else {
                    // Chart-only entries: open the original page in the browser.
                    Text(translated(item.str("title"), "title"), Modifier.clickable {
                        val url = item.str("url")
                        if (UrlPolicy.isPublicHttps(url)) {
                            val _ = runCatching {
                                context.startActivity(
                                    android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url)),
                                )
                            }
                        }
                    }.padding(vertical = 8.dp))
                }
            }
        }
    }
    if (filtering) AlertDialog(
        onDismissRequest = { filtering = false },
        confirmButton = {
            TextButton(onClick = { filtering = false; model.loadRanking(screen, true) }) {
                Text(stringResource(android.R.string.ok))
            }
        },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                OptionEditor(screen.options.value, screen.chosen, model::tr)
            }
        },
    )
}

/** Read-only: the source contract has no posting or voting. */
@Composable
internal fun CommentsScreen(model: ExtensionViewModel, screen: Screen.Comments) {
    val list = screen.list
    val error = list.load.error
    var expanded by remember(screen) { mutableStateOf(emptySet<String>()) }
    SiteCommentsPage(
        comments = list.items,
        key = { it.str("id") },
        // Page 0 without an error means the first page has not arrived yet.
        loading = list.load.loading || (list.page == 0 && error == null),
        error = error?.let { stringResource(ExtensionViewModel.errorText(it)) },
        onRetry = { model.loadComments(screen, list.page == 0) },
        hasMore = list.hasNext,
        onLoadMore = { model.loadComments(screen, false) },
        loadMoreText = stringResource(R.string.xhamster_comments_load_more),
        autoLoadMore = true,
    ) { comment ->
        val id = comment.str("id")
        val replies = flattenReplies(comment)
        SiteCommentThread(
            replies = replies,
            expanded = id in expanded,
            onToggle = { expanded = if (id in expanded) expanded - id else expanded + id },
            showText = stringResource(R.string.xhamster_comment_replies_show, replies.size),
            hideText = stringResource(R.string.xhamster_comment_replies_hide),
            card = { ExtensionCommentCard(model, screen, comment) },
            reply = { (reply, replyTo) -> ExtensionCommentCard(model, screen, reply, true, replyTo) },
        )
    }
}

/** All nested replies in reading order, each with the author it answers when that is not the top comment. */
private fun flattenReplies(comment: JsonObject, depth: Int = 0): List<Pair<JsonObject, String?>> =
    comment.objects("replies").flatMap { reply ->
        val replyTo = if (depth == 0) null else comment.obj("author").str("name")
        listOf(reply to replyTo) + if (depth < 2) flattenReplies(reply, depth + 1) else emptyList()
    }

@Composable
private fun ExtensionCommentCard(
    model: ExtensionViewModel,
    screen: Screen.Comments,
    comment: JsonObject,
    isReply: Boolean = false,
    replyToName: String? = null,
) {
    val body = comment.objects("body")
    val images = body.filter { it.str("type") == "image" }
    SiteCommentCard(
        author = comment.obj("author").str("name"),
        avatarUrl = comment.obj("author").str("avatar").ifBlank { null },
        imageLoader = model.imageLoader,
        text = body.filter { it.str("type") != "image" }
            .joinToString("\n") { it.str("text").ifBlank { it.str("url") } },
        dateText = comment.str("date").ifBlank { null },
        isReply = isReply,
        replyToName = replyToName,
        viewRepliesText = stringResource(R.string.ext_replies),
        onViewMoreReplies = if (comment.flag("repliesAvailable")) {
            { model.push(Screen.Comments(screen.workId, screen.url, comment.str("id"))) }
        } else null,
        extra = if (images.isEmpty()) null else {
            {
                images.forEach { image ->
                    AsyncImage(
                        model = image.str("url"), contentDescription = null,
                        imageLoader = model.imageLoader, modifier = Modifier.heightIn(max = 200.dp),
                    )
                }
            }
        },
    )
}
