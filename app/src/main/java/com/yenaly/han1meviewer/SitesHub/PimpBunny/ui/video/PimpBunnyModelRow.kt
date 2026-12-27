package com.yenaly.han1meviewer.SitesHub.PimpBunny.ui.video

import com.yenaly.han1meviewer.SitesHub.PimpBunny.data.model.PimpBunnySubscription
import com.yenaly.han1meviewer.ui.component.SiteSubscribeButton
import com.yenaly.han1meviewer.ui.component.SiteAvatar
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.yenaly.han1meviewer.SitesHub.PimpBunny.common.PimpBunnyImageLoader
import com.yenaly.han1meviewer.SitesHub.PimpBunny.data.model.PimpBunnyLink

/** The video's models as channel rows: picture and name open the model page, with Subscribe beside. */
@Composable
fun PimpBunnyModelRow(
    models: List<PimpBunnyLink>,
    subscriptions: List<PimpBunnySubscription>,
    account: PimpBunnyAccountState,
    onOpen: (String, String) -> Unit,
) {
    val imageLoader = PimpBunnyImageLoader.get(LocalContext.current)

    @Composable
    fun Subscribe(id: Long) {
        SiteSubscribeButton(
            subscribed = id in account.subscribed,
            busy = account.busy,
            onClick = { account.toggleSubscribed(id) },
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        models.forEach { model ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.weight(1f).clickable { onOpen(model.title, model.listingPath) },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    SiteAvatar(model.avatarUrl, model.title, size = 48.dp, imageLoader = imageLoader)
                    Text(
                        text = model.title,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                val offered = subscriptions.firstOrNull { it.name.equals(model.title, ignoreCase = true) }
                if (offered != null) {
                    Subscribe(offered.id)
                } else if (!account.signedIn) {
                    // Guests may get no button from the page; this one leads to sign-in.
                    SiteSubscribeButton(subscribed = false, busy = false, onClick = account.onSignIn)
                }
            }
        }
        // Subscribe buttons the page offers under a name that matches no model above.
        subscriptions.filter { sub -> models.none { it.title.equals(sub.name, ignoreCase = true) } }
            .forEach { sub ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(sub.name, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                    Subscribe(sub.id)
                }
            }
    }
}
