package com.yenaly.han1meviewer.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.worker.PlaylistDownloader
import com.yenaly.han1meviewer.di.ServicesEntryPoint
import com.yenaly.han1meviewer.util.applicationContext
import javax.inject.Inject
import javax.inject.Singleton
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.yenaly.han1meviewer.ui.component.GlobalDialogs.Companion.dismiss
import com.yenaly.han1meviewer.ui.component.GlobalDialogs.Companion.show
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

@Singleton
class GlobalDialogs @Inject constructor() {
    sealed interface Request {
        val title: String
    }

    data class ConfirmRequest(
        override val title: String,
        val message: String? = null,
        val confirmText: String,
        val dismissText: String? = null,
        val onConfirm: () -> Unit,
        val onCancel: () -> Unit = {},
        val onDismissRequest: () -> Unit = {},
    ) : Request

    data class InputRequest(
        override val title: String,
        val fields: List<TextInputField>,
        val confirmText: String,
        val dismissText: String,
        val onConfirm: (List<String>) -> Unit,
        val onDismiss: () -> Unit = {},
    ) : Request

    data class BatchEnqueueRequest(
        override val title: String,
        val progress: StateFlow<PlaylistDownloader.Batch>,
        val onCancel: () -> Unit,
    ) : Request

    data class QueuedRequest(
        val id: Long,
        val request: Request,
    )

    private var nextId = 0L

    private val _queue = MutableStateFlow<List<QueuedRequest>>(emptyList())

    val queue: StateFlow<List<QueuedRequest>> = _queue.asStateFlow()

    fun show(request: Request): Long {
        val id = ++nextId
        _queue.value += QueuedRequest(id, request)
        return id
    }

    fun dismiss(id: Long) {
        _queue.value = _queue.value.filterNot { it.id == id }
    }

    companion object {
        fun get(): GlobalDialogs = ServicesEntryPoint.get(applicationContext).globalDialogs()

        val queue: StateFlow<List<QueuedRequest>>
            get() = get().queue

        fun show(request: Request): Long = get().show(request)

        fun dismiss(id: Long) = get().dismiss(id)
    }
}

@Composable
fun GlobalDialogHost() {
    val queue by GlobalDialogs.queue.collectAsState()
    val head = queue.firstOrNull() ?: return
    when (val req = head.request) {
        is GlobalDialogs.ConfirmRequest -> {
            AlertDialog(
                onDismissRequest = {
                    dismiss(head.id)
                    req.onDismissRequest()
                },
                title = { Text(req.title) },
                text = req.message?.let { { Text(it) } },
                confirmButton = {
                    TextButton(onClick = {
                        dismiss(head.id)
                        req.onConfirm()
                    }) {
                        Text(req.confirmText)
                    }
                },
                dismissButton = req.dismissText?.let { dismissText ->
                    {
                        TextButton(onClick = {
                            dismiss(head.id)
                            req.onCancel()
                        }) {
                            Text(dismissText)
                        }
                    }
                },
            )
        }

        is GlobalDialogs.BatchEnqueueRequest -> BatchEnqueueDialog(req) { dismiss(head.id) }

        is GlobalDialogs.InputRequest -> {
            TextInputDialog(
                visible = true,
                title = req.title,
                fields = req.fields,
                confirmText = req.confirmText,
                dismissText = req.dismissText,
                onConfirm = { values ->
                    dismiss(head.id)
                    req.onConfirm(values)
                },
                onDismiss = {
                    dismiss(head.id)
                    req.onDismiss()
                },
            )
        }
    }
}

@Composable
private fun BatchEnqueueDialog(req: GlobalDialogs.BatchEnqueueRequest, onClose: () -> Unit) {
    val batch by req.progress.collectAsState()
    AlertDialog(
        // Not dismissible by tapping outside: the run keeps going until done or cancelled.
        onDismissRequest = {},
        title = {
            Text(
                if (batch.finished) stringResource(R.string.batch_download_finished_title) else req.title
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (!batch.finished) {
                    if (batch.total > 0) {
                        LinearProgressIndicator(
                            progress = { batch.current.toFloat() / batch.total },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Text(
                            stringResource(
                                R.string.batch_download_enqueuing, batch.current, batch.total
                            )
                        )
                    } else {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                }
                Text(
                    stringResource(
                        R.string.batch_download_progress_counts,
                        batch.added, batch.skipped, batch.failed,
                    )
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (!batch.finished) req.onCancel()
                onClose()
            }) {
                Text(stringResource(if (batch.finished) R.string.confirm else R.string.cancel))
            }
        },
    )
}
