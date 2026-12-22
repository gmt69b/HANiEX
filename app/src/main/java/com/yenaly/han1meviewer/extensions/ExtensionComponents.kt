package com.yenaly.han1meviewer.extensions

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedSecureTextField
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.yenaly.han1meviewer.R
import kotlinx.coroutines.flow.drop
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive

@Composable
fun StateMessage(
    loading: Boolean,
    error: Throwable?,
    empty: Boolean,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (!loading && error == null && !empty) return
    Column(modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        when {
            loading -> CircularProgressIndicator()
            error != null -> {
                Text(stringResource(ExtensionViewModel.errorText(error)), color = MaterialTheme.colorScheme.error)
                Button(onClick = onRetry, modifier = Modifier.padding(top = 12.dp)) {
                    Text(stringResource(R.string.ext_retry))
                }
            }

            else -> Text(stringResource(R.string.ext_empty))
        }
    }
}

@Composable
fun ConfirmDialog(title: String, text: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(text, Modifier.heightIn(max = 320.dp).verticalScroll(rememberScrollState())) },
        confirmButton = {
            TextButton(onClick = { onDismiss(); onConfirm() }) { Text(stringResource(android.R.string.ok)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(android.R.string.cancel)) } },
    )
}

/** Editor for the shared option format of settings, feed options and search filters. */
@Composable
fun OptionEditor(
    definitions: List<kotlinx.serialization.json.JsonObject>,
    values: MutableMap<String, JsonElement>,
    tr: (String) -> String,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        definitions.forEach { definition ->
            val key = definition.str("key")
            val label = tr(definition.str("label").ifBlank { key })
            val current = values[key] ?: definition["default"]
            val choices = definition.objects("values").ifEmpty { definition.objects("options") }
            when (definition.str("type")) {
                "select", "multi" -> {
                    val multi = definition.str("type") == "multi"
                    Text(label, style = MaterialTheme.typography.titleSmall)
                    androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        choices.forEach { choice ->
                            val value = choice["value"] ?: return@forEach
                            val on = if (multi) value in current.arr() else value == current
                            FilterChip(
                                selected = on,
                                onClick = {
                                    values[key] = if (!multi) value
                                    else JsonArray(if (on) current.arr() - value else current.arr() + value)
                                },
                                label = { Text(tr(choice.str("label").ifBlank { value.text() })) },
                            )
                        }
                    }
                }

                "switch" -> {
                    Text(label, style = MaterialTheme.typography.titleSmall)
                    Switch(checked = current.text() == "true", onCheckedChange = { values[key] = JsonPrimitive(it) })
                }

                "password" -> SecretTextField(
                    value = current.text(),
                    onValueChange = { values[key] = JsonPrimitive(it) },
                    label = label,
                    modifier = Modifier.fillMaxWidth(),
                )

                else -> OutlinedTextField(
                    value = current.text(),
                    onValueChange = { input ->
                        values[key] = if (definition.str("type") == "number") {
                            input.toDoubleOrNull()?.let {
                                if (it % 1.0 == 0.0 && !input.contains('.')) JsonPrimitive(it.toLong()) else JsonPrimitive(it)
                            } ?: JsonPrimitive(input)
                        } else JsonPrimitive(input)
                    },
                    label = { Text(label) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

/** Fully masked single-line field backed by the value-based state of its caller. */
@Composable
internal fun SecretTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
) {
    // Plain remember, not rememberSaveable: the secret must not go into saved instance state.
    val state = remember { TextFieldState(value) }
    val currentOnValueChange by rememberUpdatedState(onValueChange)
    // Follow the caller when it clears the value.
    LaunchedEffect(value.isEmpty()) {
        if (value.isEmpty()) state.clearText()
    }
    LaunchedEffect(state) {
        snapshotFlow { state.text.toString() }
            .drop(1)
            .collect { currentOnValueChange(it) }
    }
    OutlinedSecureTextField(
        state = state,
        label = { Text(label) },
        textObfuscationMode = TextObfuscationMode.Hidden,
        modifier = modifier,
    )
}
