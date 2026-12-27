package com.yenaly.han1meviewer.SitesHub.PimpBunny.ui.home

import com.yenaly.han1meviewer.ui.component.SiteSubscribeButton
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SitesHub.PimpBunny.common.PimpBunnyImageLoader
import com.yenaly.han1meviewer.SitesHub.PimpBunny.data.model.PimpBunnyProfile
import com.yenaly.han1meviewer.ui.component.ExpandableRichText

@Composable
fun PimpBunnyProfileHeader(
    profile: PimpBunnyProfile,
    /** Null hides the button, for pages that cannot be subscribed to. */
    subscribed: Boolean?,
    busy: Boolean,
    error: String?,
    onSubscribe: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            AsyncImage(
                model = profile.avatarUrl,
                contentDescription = profile.name,
                imageLoader = PimpBunnyImageLoader.get(LocalContext.current),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(88.dp)
                    .clip(CircleShape),
            )
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(profile.name, style = MaterialTheme.typography.titleLarge)
                Text(
                    text = stringResource(
                        R.string.pimpbunny_profile_stats,
                        profile.subscribers,
                        profile.videos,
                        profile.views,
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (subscribed != null) {
                    SiteSubscribeButton(subscribed = subscribed, busy = busy, onClick = onSubscribe)
                }
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        }
        if (profile.bio.isNotBlank()) ExpandableRichText(profile.bio)
    }
}
