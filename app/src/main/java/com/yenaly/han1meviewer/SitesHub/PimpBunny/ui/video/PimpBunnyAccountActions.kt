package com.yenaly.han1meviewer.SitesHub.PimpBunny.ui.video

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SitesHub.PimpBunny.data.model.PimpBunnyDetail
import com.yenaly.han1meviewer.SitesHub.PimpBunny.data.model.PimpBunnySaveState
import com.yenaly.han1meviewer.SitesHub.PimpBunny.data.remote.PimpBunnyAccount
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * The signed-in user's state for the open video, shared by the rating buttons, the action bar
 * and the subscribe buttons. Guests go to sign-in; otherwise one request runs at a time and
 * the screen changes only when the site accepts it.
 */
class PimpBunnyAccountState(private val videoId: Long, private val pageSubscribed: Set<Long>) {
    var saved by mutableStateOf(PimpBunnySaveState())
    var rated by mutableStateOf<Boolean?>(null)
        private set
    var subscriptionChanges by mutableStateOf(emptyMap<Long, Boolean>())
    val subscribed: Set<Long>
        get() = pageSubscribed.filter { subscriptionChanges[it] != false }.toSet() +
            subscriptionChanges.filterValues { it }.keys
    var busy by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)

    var signedIn = false
    var onSignIn: () -> Unit = {}
    var scope: CoroutineScope? = null

    private fun act(request: suspend () -> Result<Unit>, apply: () -> Unit) {
        if (!signedIn) {
            onSignIn()
            return
        }
        if (busy) return
        val running = scope ?: return
        busy = true
        error = null
        running.launch {
            try {
                request().onSuccess { apply() }.onFailure { error = it.message }
            } finally {
                busy = false
            }
        }
    }

    /** The site accepts one vote per video. */
    fun rate(like: Boolean) {
        if (rated == null) act({ PimpBunnyAccount.rate(videoId, like) }) { rated = like }
    }

    fun toggleFavorite() {
        val on = !saved.favorite
        act({ PimpBunnyAccount.setFavorite(videoId, on) }) { saved = saved.copy(favorite = on) }
    }

    fun toggleWatchLater() {
        val on = !saved.watchLater
        act({ PimpBunnyAccount.setWatchLater(videoId, on) }) { saved = saved.copy(watchLater = on) }
    }

    fun setInPlaylist(playlistId: Long, on: Boolean) {
        act({ PimpBunnyAccount.setInPlaylist(videoId, playlistId, on) }) {
            saved = saved.copy(
                playlists = saved.playlists.map { if (it.id == playlistId) it.copy(added = on) else it },
            )
        }
    }

    fun toggleSubscribed(modelId: Long) {
        val on = modelId !in subscribed
        // The account records the change, which comes back through subscriptionChanges.
        act({ PimpBunnyAccount.setSubscribed(modelId, on) }) {}
    }
}

@Composable
fun rememberPimpBunnyAccountState(info: PimpBunnyDetail, onSignIn: () -> Unit): PimpBunnyAccountState {
    val user by PimpBunnyAccount.user.collectAsStateWithLifecycle()
    val changes by PimpBunnyAccount.subscriptionChanges.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val state = remember(info.videoId) {
        PimpBunnyAccountState(info.videoId, info.subscriptions.filter { it.subscribed }.map { it.id }.toSet())
    }
    state.signedIn = user != null
    state.subscriptionChanges = changes
    state.onSignIn = onSignIn
    state.scope = scope
    LaunchedEffect(info.videoId, user?.id) {
        if (user != null && info.videoId > 0L) {
            PimpBunnyAccount.saveState(info.videoId)
                .onSuccess { state.saved = it }
                .onFailure { state.error = it.message }
        }
    }
    return state
}

/** The account's own playlists, ticked when they hold this video. */
@Composable
fun PimpBunnyPlaylistDialog(state: PimpBunnyAccountState, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.pimpbunny_playlists)) },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(android.R.string.ok)) } },
        text = {
            Column(Modifier.heightIn(max = 320.dp).verticalScroll(rememberScrollState())) {
                state.saved.playlists.forEach { list ->
                    Row(
                        modifier = Modifier.fillMaxWidth().toggleable(
                            value = list.added,
                            enabled = !state.busy,
                            onValueChange = { state.setInPlaylist(list.id, it) },
                        ),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(checked = list.added, onCheckedChange = null, modifier = Modifier.heightIn(min = 48.dp))
                        Text(list.name, Modifier.weight(1f))
                    }
                }
            }
        },
    )
}
