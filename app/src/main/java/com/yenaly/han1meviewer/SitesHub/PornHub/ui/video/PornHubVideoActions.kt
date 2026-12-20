package com.yenaly.han1meviewer.SitesHub.PornHub.ui.video

import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.clickable
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.ThumbDown
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.filled.WatchLater
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SitesHub.PornHub.data.model.PornHubComment
import com.yenaly.han1meviewer.SitesHub.PornHub.data.model.PornHubDetail

private fun compactCount(n: Int): String = when {
    n >= 1_000_000 -> "%.1fM".format(n / 1_000_000f)
    n >= 10_000 -> "%.1fK".format(n / 1_000f)
    else -> n.toString()
}

/** Shows the result of account actions (liked, added to playlist, failed...) as a toast. */
@Composable
fun PornHubActionMessages(viewModel: PornHubVideoViewModel) {
    val context = LocalContext.current
    LaunchedEffect(viewModel) {
        viewModel.messages.collect { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() }
    }
}

/** Like / dislike pill for the meta row, same control the other sites use. */
@Composable
fun PornHubRatingButtons(viewModel: PornHubVideoViewModel, modifier: Modifier = Modifier) {
    val actions by viewModel.actions.collectAsStateWithLifecycle()
    com.yenaly.han1meviewer.ui.component.SiteVideoRatingButtons(
        text = compactCount(actions.likes),
        liked = actions.userVote == 1,
        disliked = actions.userVote == 0,
        onLike = { viewModel.like() },
        onDislike = { viewModel.dislike() },
        modifier = modifier,
    )
}

/** Icon-over-label button, like the Hanime1 action row. */
@Composable
private fun PornHubActionButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    selected: Boolean = false,
) {
    val tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(24.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, color = tint, maxLines = 1)
    }
}

/**
 * Favourite, watch later, add to playlist and report for the open video. Like / dislike moved to
 * [PornHubRatingButtons] in the meta row.
 */
@Composable
fun PornHubActionsRow(info: PornHubDetail, viewModel: PornHubVideoViewModel) {
    val actions by viewModel.actions.collectAsStateWithLifecycle()
    var showPlaylists by remember(info.code) { mutableStateOf(false) }
    var showReport by remember(info.code) { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        PornHubActionButton(
            icon = if (actions.isFavourite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
            label = stringResource(R.string.pornhub_act_favourite),
            selected = actions.isFavourite,
            onClick = { viewModel.toggleFavourite() },
        )
        PornHubActionButton(
            icon = Icons.Default.WatchLater,
            label = stringResource(R.string.pornhub_act_watch_later),
            onClick = { viewModel.addToWatchLater() },
        )
        PornHubActionButton(
            icon = Icons.AutoMirrored.Filled.PlaylistAdd,
            label = stringResource(R.string.pornhub_act_playlist),
            onClick = { showPlaylists = true },
        )
        PornHubActionButton(
            icon = Icons.Default.Flag,
            label = stringResource(R.string.pornhub_act_report),
            onClick = { showReport = true },
        )
    }

    if (showPlaylists) {
        PornHubPlaylistDialog(viewModel = viewModel, onDismiss = { showPlaylists = false })
    }
    if (showReport) {
        PornHubReportDialog(
            onDismiss = { showReport = false },
            onSend = {
                showReport = false
                viewModel.reportVideo(it)
            },
        )
    }
}

@Composable
private fun PornHubPlaylistDialog(viewModel: PornHubVideoViewModel, onDismiss: () -> Unit) {
    val state by viewModel.playlists.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.loadPlaylists() }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.pornhub_act_playlist)) },
        text = {
            when (val s = state) {
                PornHubPlaylistsState.Idle, PornHubPlaylistsState.Loading ->
                    Text(stringResource(R.string.pornhub_act_playlists_loading))

                is PornHubPlaylistsState.Error ->
                    Text(stringResource(R.string.pornhub_act_playlists_failed, s.message))

                is PornHubPlaylistsState.Loaded -> if (s.items.isEmpty()) {
                    Text(stringResource(R.string.pornhub_act_playlists_none))
                } else {
                    LazyColumn(modifier = Modifier.heightIn(max = 320.dp)) {
                        items(s.items, key = { it.id }) { playlist ->
                            TextButton(
                                modifier = Modifier.fillMaxWidth(),
                                onClick = {
                                    viewModel.addToPlaylist(playlist)
                                    onDismiss()
                                },
                            ) {
                                Text(
                                    playlist.title,
                                    maxLines = 2,
                                    style = MaterialTheme.typography.bodyLarge,
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

@Composable
private fun PornHubReportDialog(onDismiss: () -> Unit, onSend: (String) -> Unit) {
    var reason by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.pornhub_act_report_title)) },
        text = {
            Column {
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text(stringResource(R.string.pornhub_act_report_hint)) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSend(reason.trim()) }, enabled = reason.isNotBlank()) {
                Text(stringResource(R.string.pornhub_act_report_send))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

@Composable
fun PornHubCommentReportDialog(
    comment: PornHubComment,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.pornhub_act_comment_report_title)) },
        text = { Text(comment.text.take(160)) },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text(stringResource(R.string.pornhub_act_report_send)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}
