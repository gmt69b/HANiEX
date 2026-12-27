package com.yenaly.han1meviewer.ui.component

import androidx.compose.ui.res.pluralStringResource
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SitesHub.Hanime1.logic.model.VideoComments
import com.yenaly.han1meviewer.ui.preview.ComponentPreview
import com.yenaly.han1meviewer.util.DisplayTextLocalizer

/** Hanime1 comment model mapped onto the shared [SiteCommentCard]. */
@Composable
fun VideoCommentCard(
    modifier: Modifier = Modifier,
    comment: VideoComments.VideoComment,
    onReply: () -> Unit,
    onThumbUp: () -> Unit,
    onThumbDown: () -> Unit,
    onReport: () -> Unit,
    onViewMoreReplies: (() -> Unit)? = null,
    isKeywordBlocked: Boolean = false,
    isHighlighted: Boolean = false,
) = SiteCommentCard(
    author = comment.username,
    avatarUrl = comment.avatar,
    text = comment.content,
    modifier = modifier,
    dateText = DisplayTextLocalizer.localizeRelativeTime(comment.date),
    liked = comment.post.likeCommentStatus,
    likesText = comment.realLikesCount?.toString().orEmpty(),
    disliked = comment.post.unlikeCommentStatus,
    onLike = onThumbUp,
    onDislike = onThumbDown,
    onReply = onReply,
    onReport = onReport,
    viewRepliesText = if (comment.hasMoreReplies) {
        val count = comment.replyCount ?: 0
        pluralStringResource(R.plurals.view_more_replies, count, count)
    } else {
        null
    },
    onViewMoreReplies = onViewMoreReplies,
    isHighlighted = isHighlighted,
    isKeywordBlocked = isKeywordBlocked,
)

@Preview(showBackground = true)
@Composable
private fun VideoCommentCardPreview() {
    val fakeComment = VideoComments.VideoComment(
        avatar = "https://picsum.photos/64/64",
        username = "preview_user",
        date = "2小時前",
        content = "這是一條用於預覽的評論內容，用來確認 Compose 卡片樣式是否接近原版 item_video_comment.xml。",
        thumbUp = 12,
        isChildComment = false,
        hasMoreReplies = true,
        replyCount = 3,
        id = "1",
        post = VideoComments.VideoComment.POST(
            foreignId = "1",
            likeCommentStatus = false,
            unlikeCommentStatus = false,
        ),
        reportableId = "1",
        reportableType = "comment",
    )
    ComponentPreview {
        VideoCommentCard(
            comment = fakeComment,
            onReply = {},
            onThumbUp = {},
            onThumbDown = {},
            onReport = {},
            onViewMoreReplies = {},
        )
    }
}
