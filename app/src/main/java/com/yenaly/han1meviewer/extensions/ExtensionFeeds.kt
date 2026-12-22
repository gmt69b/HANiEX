package com.yenaly.han1meviewer.extensions

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.size.Size
import coil3.toBitmap
import com.yenaly.han1meviewer.R
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/** Preview strip. Entries are a URL, or an object that may crop a sprite sheet. */
@Composable
internal fun Thumbnails(model: ExtensionViewModel, detail: JsonObject) {
    val id = detail.str("id")
    var items by remember(id) { mutableStateOf<List<JsonElement>>(detail.arr("thumbnails")) }
    var page by remember(id) { mutableStateOf(0) }
    var more by remember(id) { mutableStateOf(model.can("thumbnails")) }
    var wanted by remember(id) { mutableStateOf(if (detail.arr("thumbnails").isEmpty()) 1 else 0) }

    LaunchedEffect(id, wanted) {
        if (wanted <= page || !more) return@LaunchedEffect
        val result = model.thumbnails(id, wanted)
        items = items + result.arr("thumbnails")
        more = result.flag("hasNext")
        page = wanted
    }
    if (items.isEmpty()) return
    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        items(items) { Thumbnail(model, it) }
        if (more) item { TextButton(onClick = { wanted = page + 1 }) { Text(stringResource(R.string.ext_more)) } }
    }
}

@Composable
private fun Thumbnail(model: ExtensionViewModel, entry: JsonElement) {
    val o = entry.obj()
    val url = o?.str("url") ?: entry.text()
    val width = o.str("width").toIntOrNull() ?: 0
    val height = o.str("height").toIntOrNull() ?: 0
    val size = Modifier.width(90.dp).height(128.dp)
    if (width <= 0 || height <= 0) {
        AsyncImage(
            model = url, contentDescription = null, imageLoader = model.imageLoader,
            contentScale = ContentScale.Fit, modifier = size,
        )
        return
    }
    val x = o.str("offsetX").toIntOrNull() ?: 0
    val y = o.str("offsetY").toIntOrNull() ?: 0
    val context = LocalContext.current
    val bitmap by produceState<Bitmap?>(null, url, x, y) {
        val request = ImageRequest.Builder(context).data(url).size(Size.ORIGINAL).allowHardware(false).build()
        val full = (model.imageLoader.execute(request) as? SuccessResult)?.image?.toBitmap() ?: return@produceState
        value = runCatching {
            Bitmap.createBitmap(full, x, y, minOf(width, full.width - x), minOf(height, full.height - y))
        }.getOrNull()
    }
    bitmap?.let { Image(it.asImageBitmap(), null, size) }
}

@Composable
internal fun SubscriptionsScreen(model: ExtensionViewModel) {
    val spec = model.manifest.value.obj("subscription")
    var input by rememberSaveable { mutableStateOf("") }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp)) {
        item {
            Text(model.tr(spec.str("hint")), style = MaterialTheme.typography.bodySmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = input, onValueChange = { input = it }, singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                Button(enabled = input.isNotBlank(), onClick = { model.addTarget(input.trim()); input = "" }) {
                    Text(stringResource(R.string.ext_follow))
                }
            }
            if (spec.flag("joinedTargets")) TextButton(onClick = { model.loadJoined() }) {
                Text(stringResource(R.string.ext_followed_on_site))
            }
        }
        items(model.targets + model.joined) { target ->
            ListItem(
                content = { Text(translated(target.str("label").ifBlank { target.str("id") }, "title")) },
                trailingContent = {
                    if (target in model.targets) IconButton(onClick = { model.removeTarget(target) }) {
                        Icon(Icons.Default.Delete, stringResource(R.string.ext_delete))
                    }
                },
                modifier = Modifier.clickable { model.push(Screen.Posts(target.str("id"))) },
                supportingContent = {
                    if (model.can("album")) TextButton(onClick = {
                        model.push(Screen.Posts(target.str("id"), album = true))
                    }) { Text(stringResource(R.string.ext_album)) }
                },
            )
        }
    }
}

@Composable
internal fun PostsScreen(model: ExtensionViewModel, screen: Screen.Posts) {
    val list = screen.list
    val context = LocalContext.current
    val permission = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission(),
    ) {}
    LaunchedEffect(Unit) {
        if (android.os.Build.VERSION.SDK_INT >= 33) permission.launch(android.Manifest.permission.POST_NOTIFICATIONS)
    }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp)) {
        items(list.items, key = { it.str("id") }) { post ->
            Column(Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
                Text(translated(post.str("title"), "title"), style = MaterialTheme.typography.titleMedium)
                Text(post.str("date"), style = MaterialTheme.typography.bodySmall)
                Text(translated(post.str("text"), "desc"))
                if (post.flag("locked")) Text(stringResource(R.string.ext_locked))
                post.objects("media").forEach { media ->
                    val video = media.str("type") == "video"
                    val preview = media.str("preview").ifBlank { if (video) "" else media.str("url") }
                    if (preview.isNotBlank()) AsyncImage(
                        model = preview, contentDescription = null, imageLoader = model.imageLoader,
                        modifier = Modifier.fillMaxWidth().height(240.dp),
                    )
                    if (media.obj("resource") != null) {
                        TextButton(onClick = { model.saveAttachment(context.applicationContext, media) {} }) {
                            Text(stringResource(R.string.ext_download))
                        }
                    } else if (video && UrlPolicy.isPublicHttps(media.str("url"))) {
                        Button(onClick = { model.playMedia(post.str("title"), media) }) {
                            Text(stringResource(R.string.ext_open))
                        }
                    }
                }
                if (post["commentsAvailable"] != JsonPrimitive(false) && model.can("comments")) {
                    TextButton(onClick = { model.push(Screen.Comments(post.str("id"), post.str("url"))) }) {
                        Text(stringResource(R.string.ext_comments))
                    }
                }
            }
        }
        item {
            StateMessage(
                list.load.loading, list.load.error, list.items.isEmpty() && list.page > 0,
                { model.loadPosts(screen, list.page == 0) },
            )
            if (list.hasNext && !list.load.loading && list.load.error == null) {
                LaunchedEffect(list.page) { model.loadPosts(screen, false) }
            }
        }
    }
}
