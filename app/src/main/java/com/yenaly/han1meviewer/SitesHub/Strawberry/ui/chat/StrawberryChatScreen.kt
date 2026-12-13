package com.yenaly.han1meviewer.SitesHub.Strawberry.ui.chat

import com.yenaly.han1meviewer.ui.component.SiteCommentCard
import com.yenaly.han1meviewer.ui.component.SiteCommentComposer
import androidx.compose.ui.res.stringResource
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.ui.component.SiteBackButton
import com.yenaly.han1meviewer.ui.component.SiteTopAppBar
import com.yenaly.han1meviewer.ui.component.SiteEmptyContent
import com.yenaly.han1meviewer.ui.component.SiteLoadingContent
import com.yenaly.han1meviewer.ui.component.SiteErrorContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StrawberryChatScreen(
    onBack: () -> Unit,
    onOpenUser: (String) -> Unit,
    viewModel: StrawberryChatViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    var draft by remember { mutableStateOf("") }

    LaunchedEffect(uiState.messages.size, uiState.lastUpdatedAt) {
        if (uiState.messages.isNotEmpty()) {
            listState.animateScrollToItem(uiState.messages.lastIndex)
        }
    }

    Scaffold(
        topBar = {
            SiteTopAppBar(
                title = { Text(stringResource(R.string.drawer_chat)) },
                navigationIcon = { SiteBackButton(onClick = onBack) },
                actions = {
                    if (uiState.isRefreshing) {
                        CircularProgressIndicator(
                            modifier = Modifier
                                .padding(end = 12.dp)
                                .size(20.dp),
                            strokeWidth = 2.dp,
                        )
                    } else {
                        IconButton(onClick = { viewModel.refresh() }) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = stringResource(R.string.strawberry_refresh_chat),
                            )
                        }
                    }
                },
            )
        },
        bottomBar = {
            Column(modifier = Modifier.navigationBarsPadding().imePadding()) {
                uiState.sendError?.let {
                    Text(
                        text = it,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                    )
                }
                SiteCommentComposer(
                    replyingTo = null,
                    sending = uiState.isSending,
                    enabled = true,
                    onCancelReply = {},
                    placeholder = stringResource(R.string.strawberry_say_something),
                    draft = draft,
                    onDraftChange = {
                        draft = it
                        if (uiState.sendError != null) viewModel.clearSendError()
                    },
                    onSend = { text ->
                        viewModel.sendMessage(text)
                        draft = ""
                    },
                )
            }
        },
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
        ) {
            when {
                uiState.isLoading && uiState.messages.isEmpty() -> SiteLoadingContent()
                uiState.loadError != null && uiState.messages.isEmpty() -> SiteErrorContent(
                    message = uiState.loadError ?: stringResource(R.string.site_failed),
                    onRetry = { viewModel.refresh(initial = true) },
                )
                uiState.messages.isEmpty() -> SiteEmptyContent(hint = stringResource(R.string.strawberry_no_chat_messages_yet))
                else -> {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(uiState.messages.asReversed(), key = { it.id }) { message ->
                            val user = message.authorUrl?.let(com.yenaly.han1meviewer.SitesHub.Strawberry.common.StrawberryUrlUtils::extractUsername)
                                        ?: message.author
                            SiteCommentCard(
                                author = message.author ?: "?",
                                avatarUrl = null,
                                text = message.body,
                                dateText = message.timestampLabel,
                                onAuthorClick = user?.let { { onOpenUser(it) } },
                            )
                        }
                    }
                }
            }
        }
    }
}
