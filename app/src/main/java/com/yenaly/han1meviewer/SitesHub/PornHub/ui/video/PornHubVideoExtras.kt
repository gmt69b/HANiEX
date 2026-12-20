package com.yenaly.han1meviewer.SitesHub.PornHub.ui.video

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.ElevatedCard
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import com.yenaly.han1meviewer.SitesHub.PornHub.data.model.PornHubComment
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SitesHub.PornHub.common.PornHubConstants
import com.yenaly.han1meviewer.SitesHub.PornHub.common.PornHubImageLoader
import com.yenaly.han1meviewer.SitesHub.PornHub.data.model.PornHubDetail
import com.yenaly.han1meviewer.ui.component.SiteVideoSectionHeader

/** "Most replayed" curve (tap to seek) plus chapter / peak chips. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PornHubReplayCard(
    info: PornHubDetail,
    onSeekMs: (Long) -> Unit,
    showGraph: Boolean = true,
    showChapters: Boolean = true,
) {
    val bars = info.hotspots
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (showGraph && bars.size >= 10 && info.durationSeconds > 0) {
            SiteVideoSectionHeader(title = stringResource(R.string.pornhub_most_replayed))
            val color = MaterialTheme.colorScheme.primary
            val track = MaterialTheme.colorScheme.surfaceVariant
            val max = (bars.maxOrNull() ?: 1).coerceAtLeast(1).toFloat()
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .pointerInput(info.code, bars.size) {
                        detectTapGestures { offset ->
                            val fraction = (offset.x / size.width).coerceIn(0f, 1f)
                            onSeekMs((fraction * info.durationSeconds * 1000f).toLong())
                        }
                    },
            ) {
                val slot = size.width / bars.size
                bars.forEachIndexed { i, v ->
                    val h = (v / max).coerceIn(0.04f, 1f) * size.height
                    drawRoundRect(
                        color = track,
                        topLeft = Offset(i * slot, 0f),
                        size = Size((slot - 1f).coerceAtLeast(1f), size.height),
                        cornerRadius = CornerRadius(2f, 2f),
                    )
                    drawRoundRect(
                        color = color,
                        topLeft = Offset(i * slot, size.height - h),
                        size = Size((slot - 1f).coerceAtLeast(1f), h),
                        cornerRadius = CornerRadius(2f, 2f),
                    )
                }
            }
        }
        if (showChapters && info.chapters.isNotEmpty()) {
            SiteVideoSectionHeader(title = stringResource(R.string.pornhub_chapters))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                info.chapters.forEach { chapter ->
                    AssistChip(
                        onClick = { onSeekMs(chapter.seconds * 1000L) },
                        label = {
                            Text("${PornHubConstants.formatDuration(chapter.seconds.toLong())}  ${chapter.title}")
                        },
                    )
                }
            }
        }
    }
}

/** Comment list with Popular / Newest sorting and a "load more" button. */
fun LazyListScope.pornHubComments(
    state: PornHubCommentsUiState,
    onSort: (Boolean) -> Unit,
    onLoadMore: () -> Unit,
    onRate: (PornHubComment, Boolean) -> Unit = { _, _ -> },
    onReport: (PornHubComment) -> Unit = {},
) {
    item(key = "comments_header") {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SiteVideoSectionHeader(title = stringResource(R.string.pornhub_comments))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = state.popular,
                    onClick = { onSort(true) },
                    label = { Text(stringResource(R.string.pornhub_comments_popular)) },
                )
                FilterChip(
                    selected = !state.popular,
                    onClick = { onSort(false) },
                    label = { Text(stringResource(R.string.pornhub_comments_newest)) },
                )
            }
        }
    }
    items(state.items, key = { "comment_${it.id}" }) { comment ->
        PornHubCommentCard(
            comment = comment,
            onRate = onRate,
            onReport = onReport,
        )
    }
    item(key = "comments_footer") {
        when {
            state.isLoading -> Text(
                stringResource(R.string.pornhub_comments_loading),
                style = MaterialTheme.typography.bodySmall,
            )
            state.failed -> TextButton(onClick = onLoadMore) {
                Text(stringResource(R.string.pornhub_comments_failed))
            }
            state.items.isEmpty() -> Text(
                stringResource(R.string.pornhub_comments_none),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            state.hasMore -> TextButton(onClick = onLoadMore) {
                Text(stringResource(R.string.pornhub_comments_more))
            }
        }
    }
}

/**
 * One comment in the Hanime1 card style: avatar, bold name with the date under it, report button
 * at the top end, selectable text, then a row of like / dislike buttons. Replies are indented.
 */
@Composable
private fun PornHubCommentCard(
    comment: PornHubComment,
    onRate: (PornHubComment, Boolean) -> Unit,
    onReport: (PornHubComment) -> Unit,
) {
    val imageLoader = PornHubImageLoader.get(LocalContext.current)
    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = if (comment.isReply) 24.dp else 0.dp),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (comment.avatarUrl.isNotBlank()) {
                    AsyncImage(
                        model = comment.avatarUrl,
                        imageLoader = imageLoader,
                        contentDescription = comment.username,
                        modifier = Modifier.size(40.dp).clip(CircleShape),
                        contentScale = ContentScale.Crop,
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.secondaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = comment.username.trim().take(1).uppercase(),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = comment.username,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (comment.date.isNotBlank()) {
                        Text(
                            text = comment.date,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                IconButton(onClick = { onReport(comment) }, modifier = Modifier.size(36.dp)) {
                    Icon(
                        painter = painterResource(R.drawable.ic_baseline_report_24),
                        contentDescription = stringResource(R.string.pornhub_act_comment_report),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            SelectionContainer {
                Text(text = comment.text, style = MaterialTheme.typography.bodyMedium)
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = { onRate(comment, true) }) {
                    Icon(
                        painter = painterResource(R.drawable.ic_baseline_thumb_up_off_alt_24),
                        contentDescription = stringResource(R.string.pornhub_act_comment_up),
                    )
                    Text(
                        text = comment.upvotes.toString(),
                        modifier = Modifier.padding(start = 4.dp),
                    )
                }
                TextButton(onClick = { onRate(comment, false) }) {
                    Icon(
                        painter = painterResource(R.drawable.ic_baseline_thumb_down_off_alt_24),
                        contentDescription = stringResource(R.string.pornhub_act_comment_down),
                    )
                }
            }
        }
    }
}
