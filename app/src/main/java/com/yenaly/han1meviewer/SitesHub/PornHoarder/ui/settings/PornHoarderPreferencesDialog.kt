package com.yenaly.han1meviewer.SitesHub.PornHoarder.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SitesHub.PornHoarder.common.PornHoarderSettings
import com.yenaly.han1meviewer.di.SiteObjectsEntryPoint
import com.yenaly.han1meviewer.ui.component.SiteBarIconButton
import com.yenaly.han1meviewer.util.applicationContext
import kotlinx.coroutines.launch

private fun orientationBadge(orientation: Int): String = when (orientation) {
    1 -> "G"
    0 -> "S"
    else -> "B"
}

@Composable
fun PornHoarderOrientationButton() {
    var show by remember { mutableStateOf(false) }
    val epoch by PornHoarderSettings.orientationEpoch.collectAsStateWithLifecycle()
    val orientation = remember(epoch) { PornHoarderSettings.orientation }
    BadgedBox(badge = { Badge { Text(orientationBadge(orientation)) } }) {
        SiteBarIconButton(
            imageVector = Icons.Default.Tune,
            contentDescription = stringResource(R.string.pornhoarder_preferences_title),
            onClick = { show = true },
        )
    }
    if (show) PornHoarderOrientationDialog(onDismiss = { show = false })
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PornHoarderOrientationDialog(onDismiss: () -> Unit) {
    val scope = rememberCoroutineScope()
    val repo = remember {
        SiteObjectsEntryPoint.get(applicationContext).pornHoarderRepo()
    }
    val failedText = stringResource(R.string.pornhoarder_action_failed)
    var loading by remember { mutableStateOf(true) }
    var applying by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var orientation by remember { mutableStateOf(PornHoarderSettings.orientation) }
    var initialOrientation by remember { mutableStateOf(PornHoarderSettings.orientation) }

    LaunchedEffect(Unit) {
        repo.sitePreferences()
            .onSuccess { prefs ->
                orientation = prefs.orientation
                initialOrientation = prefs.orientation
                PornHoarderSettings.orientation = prefs.orientation
            }
            .onFailure { err ->
                error = err.message?.takeIf { it.isNotBlank() } ?: failedText
            }
        loading = false
    }

    AlertDialog(
        onDismissRequest = { if (!applying) onDismiss() },
        title = { Text(stringResource(R.string.pornhoarder_preferences_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (loading) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                        )
                        Text(
                            text = "  " + stringResource(R.string.pornhoarder_settings_loading),
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.pornhoarder_settings_orientation),
                    style = MaterialTheme.typography.titleSmall,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    listOf(
                        2 to R.string.pornhoarder_settings_orientation_bi,
                        1 to R.string.pornhoarder_settings_orientation_gay,
                        0 to R.string.pornhoarder_settings_orientation_straight,
                    ).forEach { (value, labelRes) ->
                        FilterChip(
                            selected = orientation == value,
                            onClick = { orientation = value },
                            enabled = !loading && !applying,
                            label = { Text(stringResource(labelRes)) },
                        )
                    }
                }
                error?.let {
                    Text(
                        text = it,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = !loading && !applying,
                onClick = {
                    if (orientation == initialOrientation) {
                        onDismiss()
                        return@TextButton
                    }
                    applying = true
                    error = null
                    scope.launch {
                        val selected = orientation
                        repo.saveOrientation(selected)
                            .onSuccess { result ->
                                applying = false
                                if (result.ok) {
                                    PornHoarderSettings.orientation = selected
                                    onDismiss()
                                } else {
                                    error = result.message.ifBlank { failedText }
                                }
                            }
                            .onFailure { err ->
                                applying = false
                                error = err.message?.takeIf { it.isNotBlank() } ?: failedText
                            }
                    }
                },
            ) {
                Text(
                    stringResource(
                        if (applying) R.string.pornhoarder_preferences_applying
                        else R.string.pornhoarder_preferences_apply
                    )
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !applying) {
                Text(stringResource(R.string.cancel))
            }
        },
    )
}
