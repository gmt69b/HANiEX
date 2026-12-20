package com.yenaly.han1meviewer.SitesHub.PornHub.ui.video

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SitesHub.PornHub.common.PornHubImageLoader
import com.yenaly.han1meviewer.ui.component.SiteAvatar
import com.yenaly.han1meviewer.ui.component.SiteSubscribeButton

/**
 * The uploader / channel of the open video, laid out like the Hanime1 artist card (surface card,
 * 52dp avatar, bold name, counts, subscribe button). The whole row opens the channel page; the
 * button subscribes / unsubscribes (needs a signed-in account).
 */
@Composable
fun PornHubChannelCard(
    viewModel: PornHubVideoViewModel,
    onOpenChannel: (name: String, path: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.channel.collectAsStateWithLifecycle()
    val channel = state.channel ?: return
    val canOpen = channel.profilePath.isNotBlank()
    val stats = listOfNotNull(
        channel.subscribers.takeIf { it.isNotBlank() }
            ?.let { stringResource(R.string.pornhub_channel_subscribers, it) },
        channel.videoCount.takeIf { it.isNotBlank() }
            ?.let { stringResource(R.string.pornhub_channel_videos, it) },
    ).joinToString("  ·  ")
    val openLabel = stringResource(R.string.pornhub_channel_open)

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (canOpen) {
                        Modifier.clickable(onClickLabel = openLabel) {
                            onOpenChannel(channel.name, channel.profilePath)
                        }
                    } else Modifier
                )
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SiteAvatar(
                url = channel.avatarUrl,
                name = channel.name,
                size = 52.dp,
                imageLoader = PornHubImageLoader.get(LocalContext.current),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = channel.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (stats.isNotBlank()) {
                    Text(
                        text = stats,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            // No id = the page offers no subscribe button for this uploader.
            if (channel.subscribeId.isNotBlank()) {
                SiteSubscribeButton(
                    subscribed = channel.isSubscribed,
                    busy = state.busy,
                    onClick = { viewModel.toggleSubscribe() },
                )
            }
        }
    }
}
