package com.yenaly.han1meviewer.ui.component

import androidx.compose.ui.res.stringResource
import androidx.compose.ui.draw.rotate
import androidx.compose.material3.Icon
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SitesHub.Hanime1.logic.model.SubscriptionItem
import com.yenaly.han1meviewer.ui.preview.ComponentPreview
import com.yenaly.han1meviewer.ui.preview.fakeArtists
import com.yenaly.han1meviewer.ui.screen.RetryableImage

@Composable
fun ArtistItem(
    artist: SubscriptionItem,
    onClickArtist: (String) -> Unit,
    onLongClickArtist: (String) -> Unit,
    modifier: Modifier = Modifier,
    isSpecialFollow: Boolean = false,
) {
    Column(
        modifier = modifier
            .width(72.dp)
            .combinedClickable(
                onClick = { onClickArtist(artist.artistName) },
                onLongClick = { onLongClickArtist(artist.artistName) },
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box {
            RetryableImage(
                model = artist.avatar,
                contentDescription = artist.artistName,
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .border(4.dp, MaterialTheme.colorScheme.primaryContainer, CircleShape),
                placeholder = painterResource(R.drawable.h_chan_loading_small),
                error = painterResource(R.drawable.h_chan_load_failed_small),
            )
            if (isSpecialFollow) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(18.dp)
                        .background(MaterialTheme.colorScheme.primary, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PushPin,
                        contentDescription = stringResource(R.string.special_follow),
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier
                            .size(12.dp)
                            .rotate(45f),
                    )
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = artist.artistName,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun ArtistItemPreview() {
    ComponentPreview {
        ArtistItem(
            artist = fakeArtists.first(),
            onClickArtist = {},
            onLongClickArtist = {},
        )
    }
}
