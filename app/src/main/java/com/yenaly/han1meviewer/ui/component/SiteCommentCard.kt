package com.yenaly.han1meviewer.ui.component

import androidx.compose.foundation.text.input.TextFieldLineLimits
import com.yenaly.han1meviewer.ui.component.text.rememberSyncedTextFieldState
import android.text.format.DateUtils
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import com.yenaly.han1meviewer.ui.component.filter.KeywordBlockedMask
import com.yenaly.han1meviewer.ui.component.filter.rememberContentFilter
import com.yenaly.han1meviewer.util.translatedComment
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.ui.screen.RetryableImage

@Composable
fun SiteCommentCard(
    author: String,
    avatarUrl: String?,
    text: String,
    modifier: Modifier = Modifier,
    createdSeconds: Long? = null,
    dateText: String? = null,
    likes: Long = 0L,
    liked: Boolean = false,
    isReply: Boolean = false,
    replyToName: String? = null,
    badge: String? = null,
    imageLoader: coil3.ImageLoader? = null,
    onAuthorClick: (() -> Unit)? = null,
    onLike: (() -> Unit)? = null,
    onReply: (() -> Unit)? = null,
    onReport: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
    onDislike: (() -> Unit)? = null,
    disliked: Boolean = false,
    likesText: String? = null,
    viewRepliesText: String? = null,
    onViewMoreReplies: (() -> Unit)? = null,
    isHighlighted: Boolean = false,
    isKeywordBlocked: Boolean? = null,
    /** Anything else the comment carries, such as attached images, shown under the text. */
    extra: (@Composable () -> Unit)? = null,
) {
    // Keyword blocking applies here, so every site gets it without doing anything itself.
    val contentFilter = rememberContentFilter()
    val blocked = isKeywordBlocked ?: contentFilter.matchesComment(text)
    if (blocked && isKeywordBlocked == null && contentFilter.hideBlocked) return
    ElevatedCard(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = if (isReply) 24.dp else 0.dp),
        colors = if (isHighlighted) {
            CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
        } else {
            CardDefaults.elevatedCardColors()
        },
    ) {
        KeywordBlockedMask(
            blocked = blocked,
            message = stringResource(R.string.keyword_blocked_comment),
            modifier = Modifier.fillMaxWidth(),
            consumeClicks = true,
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
                SiteAvatar(avatarUrl, author, size = if (isReply) 34.dp else 40.dp, imageLoader = imageLoader)

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = author,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .then(if (onAuthorClick != null) Modifier.clickable(onClick = onAuthorClick) else Modifier),
                        )
                        if (badge != null) {
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = MaterialTheme.colorScheme.tertiaryContainer,
                            ) {
                                Text(
                                    badge,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                                )
                            }
                        }
                    }
                    val time = dateText ?: createdSeconds?.let {
                        DateUtils.getRelativeTimeSpanString(
                            it * 1000, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS,
                        ).toString()
                    }
                    if (time != null) {
                        Text(
                            text = time,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                if (onDelete != null) {
                    IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                        Icon(
                            painter = painterResource(R.drawable.ic_baseline_delete_24),
                            contentDescription = stringResource(R.string.xh_comment_delete),
                            tint = MaterialTheme.colorScheme.error,
                        )
                    }
                } else if (onReport != null) {
                    IconButton(onClick = onReport, modifier = Modifier.size(36.dp)) {
                        Icon(
                            painter = painterResource(R.drawable.ic_baseline_report_24),
                            contentDescription = stringResource(R.string.xh_comment_report),
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }

            if (!replyToName.isNullOrBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_video_reply_24),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = stringResource(R.string.xh_replying_to, replyToName),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            SelectionContainer {
                Text(text = translatedComment(text), style = MaterialTheme.typography.bodyMedium)
            }

            extra?.invoke()

            if (onLike != null || onDislike != null || onReply != null) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (onLike != null) {
                        TextButton(onClick = onLike) {
                            Icon(
                                painter = painterResource(
                                    if (liked) R.drawable.ic_baseline_thumb_up_alt_24
                                    else R.drawable.ic_baseline_thumb_up_off_alt_24,
                                ),
                                contentDescription = stringResource(R.string.xh_comment_like),
                            )
                            val count = likesText ?: likes.takeIf { it > 0 }?.toString()
                            if (count != null) Text(" $count")
                        }
                    }
                    if (onDislike != null) {
                        TextButton(onClick = onDislike) {
                            Icon(
                                painter = painterResource(
                                    if (disliked) R.drawable.ic_baseline_thumb_down_alt_24
                                    else R.drawable.ic_baseline_thumb_down_off_alt_24,
                                ),
                                contentDescription = stringResource(R.string.pornhub_act_comment_down),
                            )
                        }
                    }
                    if (onReply != null) {
                        TextButton(onClick = onReply) {
                            Icon(
                                painter = painterResource(R.drawable.ic_baseline_reply_24),
                                contentDescription = null,
                            )
                            Text(" " + stringResource(R.string.xh_reply))
                        }
                    }
                }
            }

            if (onViewMoreReplies != null && viewRepliesText != null) {
                TextButton(onClick = onViewMoreReplies) { Text(viewRepliesText) }
            }
        }
        }
    }
}

@Composable
fun SiteCommentComposer(
    replyingTo: String?,
    sending: Boolean,
    enabled: Boolean,
    onCancelReply: () -> Unit,
    onSend: (String) -> Unit,
    modifier: Modifier = Modifier,
    onNeedLogin: () -> Unit = {},
    placeholder: String? = null,
    draft: String? = null,
    onDraftChange: (String) -> Unit = {},
) {
    var ownText by rememberSaveable { mutableStateOf("") }
    val text = draft ?: ownText
    val setText: (String) -> Unit = { if (draft == null) ownText = it else onDraftChange(it) }
    Surface(modifier = modifier.fillMaxWidth(), tonalElevation = 3.dp) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            if (replyingTo != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        stringResource(R.string.xh_replying_to, replyingTo),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = onCancelReply, modifier = Modifier.size(28.dp)) {
                        Icon(
                            painter = painterResource(R.drawable.ic_baseline_close_24),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    state = rememberSyncedTextFieldState(text, setText),
                    placeholder = { Text(placeholder ?: stringResource(R.string.xh_comment_hint)) },
                    enabled = enabled && !sending,
                    lineLimits = TextFieldLineLimits.MultiLine(maxHeightInLines = 4),
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .weight(1f)
                        .then(if (!enabled) Modifier.clickable(onClick = onNeedLogin) else Modifier),
                )
                if (sending) {
                    CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
                } else {
                    IconButton(
                        onClick = {
                            val value = text.trim()
                            if (value.isNotEmpty()) {
                                onSend(value)
                                // A hoisted draft is cleared by the caller, once the send succeeds.
                                if (draft == null) ownText = ""
                            }
                        },
                        enabled = enabled && text.isNotBlank(),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_baseline_send_24),
                            contentDescription = stringResource(R.string.xh_comment_send),
                            tint = if (enabled && text.isNotBlank()) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}
