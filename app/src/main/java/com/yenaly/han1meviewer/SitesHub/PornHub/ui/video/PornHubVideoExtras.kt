package com.yenaly.han1meviewer.SitesHub.PornHub.ui.video

import com.yenaly.han1meviewer.ui.component.SiteCommentCard
import com.yenaly.han1meviewer.ui.component.SiteCommentSortButton
import com.yenaly.han1meviewer.ui.component.SiteCommentsPage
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
@Composable
fun PornHubCommentsPage(
    state: PornHubCommentsUiState,
    onSort: (Boolean) -> Unit,
    onLoadMore: () -> Unit,
    onRate: (PornHubComment, Boolean) -> Unit = { _, _ -> },
    onReport: (PornHubComment) -> Unit = {},
) {
    val imageLoader = PornHubImageLoader.get(LocalContext.current)
    val popular = stringResource(R.string.pornhub_comments_popular)
    val newest = stringResource(R.string.pornhub_comments_newest)
    SiteCommentsPage(
        comments = state.items,
        key = { "comment_${it.id}" },
        header = {
            SiteCommentSortButton(
                options = listOf(true, false),
                selected = state.popular,
                label = { if (it) popular else newest },
                onSelect = onSort,
            )
        },
        loading = state.isLoading,
        error = if (state.failed) stringResource(R.string.pornhub_comments_failed) else null,
        onRetry = onLoadMore,
        hasMore = state.hasMore,
        onLoadMore = onLoadMore,
        loadMoreText = stringResource(R.string.pornhub_comments_more),
        emptyHint = stringResource(R.string.pornhub_comments_none),
    ) { comment ->
        SiteCommentCard(
            author = comment.username,
            avatarUrl = comment.avatarUrl,
            text = comment.text,
            dateText = comment.date.takeIf { it.isNotBlank() },
            likes = comment.upvotes.toLong(),
            isReply = comment.isReply,
            imageLoader = imageLoader,
            onLike = { onRate(comment, true) },
            onDislike = { onRate(comment, false) },
            onReport = { onReport(comment) },
        )
    }
}
