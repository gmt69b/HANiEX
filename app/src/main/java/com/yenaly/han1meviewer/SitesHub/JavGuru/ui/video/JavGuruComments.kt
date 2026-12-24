package com.yenaly.han1meviewer.SitesHub.JavGuru.ui.video

import com.yenaly.han1meviewer.ui.component.SiteCommentsPage
import com.yenaly.han1meviewer.ui.component.text.truncateTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import com.yenaly.han1meviewer.ui.component.text.rememberSyncedTextFieldState
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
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
import com.yenaly.han1meviewer.SitesHub.JavGuru.common.JavGuruSettings
import com.yenaly.han1meviewer.SitesHub.JavGuru.data.model.JavGuruComment
import com.yenaly.han1meviewer.SitesHub.JavGuru.data.remote.JavGuruRepo
import com.yenaly.han1meviewer.ui.component.SiteCommentCard
import com.yenaly.han1meviewer.ui.component.SiteCommentComposer
import com.yenaly.han1meviewer.ui.component.SiteEmptyContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.ui.Alignment
import androidx.compose.ui.res.painterResource

@Composable
internal fun JavGuruCommentsPage(viewModel: JavGuruVideoViewModel) {
    val state by viewModel.comments.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var replyTo by remember { mutableStateOf<JavGuruComment?>(null) }
    var pendingText by remember { mutableStateOf<String?>(null) }
    var showComposer by remember { mutableStateOf(false) }

    LaunchedEffect(state.message) {
        val message = state.message ?: return@LaunchedEffect
        Toast.makeText(context, message, Toast.LENGTH_LONG).show()
        viewModel.consumeCommentMessage()
    }

    fun send(name: String, email: String, text: String) {
        viewModel.postComment(name, email, text, replyTo)
        replyTo = null
        showComposer = false
    }

    pendingText?.let { text ->
        JavGuruCommentNameDialog(
            initialName = JavGuruSettings.commentName,
            initialEmail = JavGuruSettings.commentEmail,
            onDismiss = { pendingText = null },
            onConfirm = { name, email ->
                pendingText = null
                send(name, email, text)
            },
        )
    }

    val composerVisible = showComposer || replyTo != null

    SiteCommentsPage(
        comments = state.comments.items,
        key = { it.id },
        composerVisible = composerVisible,
        onOpenComposer = { showComposer = true },
        composer = {
            SiteCommentComposer(
                replyingTo = replyTo?.author,
                sending = state.posting,
                enabled = true,
                onCancelReply = {
                    replyTo = null
                    showComposer = false
                },
                onSend = { text ->
                    val name = JavGuruSettings.commentName.trim()
                    if (name.isBlank()) pendingText = text
                    else send(name, JavGuruSettings.commentEmail.trim(), text)
                },
                modifier = Modifier.imePadding(),
            )
        },
    ) { comment ->
        SiteCommentCard(
            author = comment.author,
            avatarUrl = null,
            text = comment.text,
            dateText = comment.date.takeIf { it.isNotBlank() },
            isReply = comment.depth > 1,
            replyToName = comment.replyTo.takeIf { it.isNotBlank() },
            onReply = if (JavGuruRepo.instance().canReplyTo(comment)) {
                { replyTo = comment }
            } else null,
        )
    }
}

@Composable
private fun JavGuruCommentNameDialog(
    initialName: String,
    initialEmail: String,
    onDismiss: () -> Unit,
    onConfirm: (name: String, email: String) -> Unit,
) {
    var name by remember { mutableStateOf(initialName) }
    var email by remember { mutableStateOf(initialEmail) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.javguru_comment_name_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    state = rememberSyncedTextFieldState(name, { name = it }),
                    inputTransformation = truncateTransformation(50),
                    lineLimits = TextFieldLineLimits.SingleLine,
                    label = { Text(stringResource(R.string.javguru_comment_name)) },
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    state = rememberSyncedTextFieldState(email, { email = it }),
                    lineLimits = TextFieldLineLimits.SingleLine,
                    label = { Text(stringResource(R.string.javguru_comment_email)) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(name.trim(), email.trim()) },
                enabled = name.isNotBlank(),
            ) { Text(stringResource(android.R.string.ok)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(android.R.string.cancel)) }
        },
    )
}
