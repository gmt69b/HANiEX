package com.yenaly.han1meviewer.SitesHub.PimpBunny.ui.video

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.AssistChip
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SitesHub.PimpBunny.data.model.PimpBunnyDetail
import com.yenaly.han1meviewer.SitesHub.PimpBunny.data.model.PimpBunnySaveState
import com.yenaly.han1meviewer.SitesHub.PimpBunny.data.remote.PimpBunnyAccount
import kotlinx.coroutines.launch

/** Like, dislike, favorite, watch later, playlists and subscribe for the open video. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PimpBunnyAccountActions(info: PimpBunnyDetail, onSignIn: () -> Unit) {
    val user by PimpBunnyAccount.user.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var saved by remember(info.videoId) { mutableStateOf(PimpBunnySaveState()) }
    var rated by remember(info.videoId) { mutableStateOf<Boolean?>(null) }
    var subscribed by remember(info.videoId) {
        mutableStateOf(info.subscriptions.filter { it.subscribed }.map { it.id }.toSet())
    }
    var busy by remember(info.videoId) { mutableStateOf(false) }
    var error by remember(info.videoId) { mutableStateOf<String?>(null) }

    LaunchedEffect(info.videoId, user?.id) {
        if (user != null && info.videoId > 0L) {
            PimpBunnyAccount.saveState(info.videoId)
                .onSuccess { saved = it }
                .onFailure { error = it.message }
        }
    }

    /** Guests go to sign-in; otherwise one request at a time, applied only on success. */
    fun act(request: suspend () -> Result<Unit>, apply: () -> Unit) {
        if (user == null) {
            onSignIn()
            return
        }
        if (busy) return
        busy = true
        error = null
        scope.launch {
            request().onSuccess { apply() }.onFailure { error = it.message }
            busy = false
        }
    }

    val id = info.videoId
    if (id <= 0L) return
    Column {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = rated == true,
                enabled = rated == null,
                onClick = { act({ PimpBunnyAccount.rate(id, true) }) { rated = true } },
                label = { Text(stringResource(R.string.pimpbunny_like)) },
            )
            FilterChip(
                selected = rated == false,
                enabled = rated == null,
                onClick = { act({ PimpBunnyAccount.rate(id, false) }) { rated = false } },
                label = { Text(stringResource(R.string.pimpbunny_dislike)) },
            )
            FilterChip(
                selected = saved.favorite,
                onClick = {
                    val on = !saved.favorite
                    act({ PimpBunnyAccount.setFavorite(id, on) }) { saved = saved.copy(favorite = on) }
                },
                label = { Text(stringResource(R.string.pimpbunny_favorite)) },
            )
            FilterChip(
                selected = saved.watchLater,
                onClick = {
                    val on = !saved.watchLater
                    act({ PimpBunnyAccount.setWatchLater(id, on) }) { saved = saved.copy(watchLater = on) }
                },
                label = { Text(stringResource(R.string.pimpbunny_watch_later)) },
            )
            saved.playlists.forEach { list ->
                FilterChip(
                    selected = list.added,
                    onClick = {
                        val on = !list.added
                        act({ PimpBunnyAccount.setInPlaylist(id, list.id, on) }) {
                            saved = saved.copy(
                                playlists = saved.playlists.map { if (it.id == list.id) it.copy(added = on) else it },
                            )
                        }
                    },
                    label = { Text(list.name) },
                )
            }
            info.subscriptions.forEach { model ->
                val on = model.id in subscribed
                AssistChip(
                    onClick = {
                        act({ PimpBunnyAccount.setSubscribed(model.id, !on) }) {
                            subscribed = if (on) subscribed - model.id else subscribed + model.id
                        }
                    },
                    label = {
                        Text(
                            stringResource(
                                if (on) R.string.pimpbunny_subscribed else R.string.pimpbunny_subscribe,
                                model.name,
                            ),
                        )
                    },
                )
            }
        }
        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
    }
}
