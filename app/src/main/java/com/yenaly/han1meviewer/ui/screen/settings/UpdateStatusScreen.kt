package com.yenaly.han1meviewer.ui.screen.settings

import androidx.compose.ui.res.pluralStringResource
import com.yenaly.han1meviewer.ui.viewmodel.AppStateViewModel

import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.text.format.Formatter
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.semantics.Role
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yenaly.han1meviewer.BuildConfig
import com.yenaly.han1meviewer.Preferences
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.logic.model.github.Latest
import com.yenaly.han1meviewer.logic.state.WebsiteState
import com.yenaly.han1meviewer.logic.update.LocalPatchState
import com.yenaly.han1meviewer.logic.update.UpdateManager
import com.yenaly.han1meviewer.logic.update.UpdateMethod
import com.yenaly.han1meviewer.logic.update.UpdatePhase
import com.yenaly.han1meviewer.logic.update.UpdatePlan
import com.yenaly.han1meviewer.logic.update.UpdateStage
import com.yenaly.han1meviewer.logic.update.UpdateUiState
import com.yenaly.han1meviewer.shizuku.UpdateInstaller
import com.yenaly.han1meviewer.ui.activity.MainActivity
import com.yenaly.han1meviewer.ui.component.GlobalToasts
import com.yenaly.han1meviewer.ui.viewmodel.AppViewModel
import com.yenaly.han1meviewer.util.requestPostNotificationPermission
import kotlinx.coroutines.launch
import com.yenaly.han1meviewer.util.ignoreErrors
import androidx.compose.material3.Switch
import com.yenaly.han1meviewer.shizuku.ShizukuInstallResult
import com.yenaly.han1meviewer.shizuku.ShizukuUpdateInstaller
import com.yenaly.han1meviewer.ui.navigation.settings.SettingsPreferenceKeys
import com.yenaly.han1meviewer.ui.navigation.settings.saveBoolean
import com.yenaly.han1meviewer.ui.navigation.settings.saveInt
import com.yenaly.han1meviewer.ui.navigation.settings.saveString

@Composable
fun UpdateStatusScreen(activity: MainActivity) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val appViewModel = hiltViewModel<AppStateViewModel>().app
    val ui by UpdateManager.instance().state.collectAsStateWithLifecycle()
    val versionState by appViewModel.versionFlow.collectAsStateWithLifecycle()
    val previewPair by UpdateManager.instance().preview.collectAsStateWithLifecycle()

    val availableFromCheck = (versionState as? WebsiteState.Success)?.info
    val latest: Latest? = ui.latest ?: availableFromCheck

    val checkRequested by appViewModel.checkRequested.collectAsStateWithLifecycle()
    var autoCheck by remember { mutableStateOf(Preferences.autoCheckUpdate) }
    var useCi by remember { mutableStateOf(Preferences.useCIUpdateChannel) }
    var installer by remember { mutableStateOf(Preferences.updateInstaller) }
    var intervalDays by remember { mutableStateOf(Preferences.updatePopupIntervalDays) }
    var showDiscardConfirm by rememberSaveable { mutableStateOf(false) }
    val localPatch by UpdateManager.instance().localPatch.collectAsStateWithLifecycle()

    val pickPatch = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            UpdateManager.instance().applyLocalPatch(
                activity.applicationContext, uri, displayNameOf(context, uri), latest,
            )
        }
    }
    val savePatch = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        val matched = (UpdateManager.instance().localPatch.value as? LocalPatchState.Mismatch)?.matched
        if (uri != null && matched != null) UpdateManager.instance().saveMatchedPatch(matched, uri)
    }

    LaunchedEffect(latest?.nodeId) {
        UpdateManager.instance().syncWithDisk(context, latest)
        if (latest != null) ignoreErrors { UpdateManager.instance().preview(latest) }
    }

    val startDownload: () -> Unit = {
        val target = latest
        if (target != null) {
            scope.launch {

                activity.requestPostNotificationPermission()
                UpdateManager.instance().start(activity.applicationContext, target)
            }
        }
    }

    if (showDiscardConfirm) {
        AlertDialog(
            onDismissRequest = { showDiscardConfirm = false },
            title = { Text(stringResource(R.string.upd_discard_title)) },
            text = { Text(stringResource(R.string.upd_discard_message)) },
            confirmButton = {
                TextButton(onClick = {
                    showDiscardConfirm = false
                    UpdateManager.instance().discard(activity)
                }) { Text(stringResource(R.string.upd_btn_discard)) }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardConfirm = false }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }

    val plan: UpdatePlan? = when (ui.phase) {
        UpdatePhase.IDLE, UpdatePhase.CANCELLED ->
            previewPair?.takeIf { it.first == latest?.nodeId }?.second
        else -> ui.plan.takeIf { it.method != UpdateMethod.UNDECIDED || it.fullName.isNotEmpty() }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            StatusCard(
                ui = ui,
                latest = latest,
                versionState = versionState,
                checkingOff = !autoCheck && !checkRequested,
                onCheck = { appViewModel.getLatestVersion(forceCheck = true, silent = true) },
                onDownload = startDownload,
                onCancelDownload = { UpdateManager.instance().cancel(activity) },
                onInstall = { scope.launch { UpdateManager.instance().install(activity) } },
                onDiscard = { showDiscardConfirm = true },
                onDismiss = { UpdateManager.instance().dismiss() },
                onStopWaiting = { UpdateManager.instance().stopWaiting() },
            )
        }
        item {
            UpdateSettingsCard(
                autoCheck = autoCheck,
                useCi = useCi,
                installer = installer,
                intervalDays = intervalDays,
                channelEnabled = ui.phase == UpdatePhase.IDLE ||
                        ui.phase == UpdatePhase.FAILED || ui.phase == UpdatePhase.CANCELLED,
                onAutoCheckChange = { value ->
                    saveBoolean(SettingsPreferenceKeys.AUTO_CHECK_UPDATE, value)
                    autoCheck = value
                    if (value && !checkRequested) {
                        appViewModel.getLatestVersion(forceCheck = true, silent = true)
                    }
                },
                onChannelChange = { value ->
                    if (value != useCi) {
                        saveBoolean(SettingsPreferenceKeys.USE_CI_UPDATE_CHANNEL, value)
                        useCi = value
                        UpdateManager.instance().reset()
                        appViewModel.getLatestVersion(forceCheck = true, silent = true)
                    }
                },
                onInstallerChange = { value ->
                    scope.launch {
                        val errorRes = if (value != UpdateInstaller.SHIZUKU) null else {
                            when (ShizukuUpdateInstaller.instance().requestPermission(context)) {
                                ShizukuInstallResult.Success -> null
                                ShizukuInstallResult.NotInstalled -> R.string.shizuku_not_installed_short
                                ShizukuInstallResult.NotRunning -> R.string.shizuku_not_running_short
                                else -> R.string.shizuku_permission_denied_short
                            }
                        }
                        if (errorRes == null) {
                            saveString(SettingsPreferenceKeys.UPDATE_INSTALLER, value)
                            installer = value
                        } else {
                            GlobalToasts.show(
                                context.getString(errorRes),
                                level = GlobalToasts.ToastLevel.WARNING,
                            )
                        }
                    }
                },
                onIntervalChange = { value ->
                    intervalDays = value
                    saveInt(SettingsPreferenceKeys.UPDATE_POPUP_INTERVAL_DAYS, value)
                },
            )
        }
        if (ui.phase != UpdatePhase.DOWNLOADING && ui.phase != UpdatePhase.INSTALLING) {
            item {
                LocalPatchCard(
                    state = localPatch,
                    onPick = { pickPatch.launch(arrayOf("*/*")) },
                    onDownloadMatched = { name -> savePatch.launch(name) },
                    onDismiss = { UpdateManager.instance().clearLocalPatch() },
                )
            }
        }
        if (plan != null && latest != null && ui.phase != UpdatePhase.INSTALLING) {
            item { PlanCard(plan = plan, showSmallerHint = ui.phase == UpdatePhase.DOWNLOADING) }
        }
        item { HowDeltaWorksCard() }
        item { VersionInfoCard(latest = latest, useCi = useCi, installer = installer) }
        if (latest != null && latest.changelog.isNotBlank()) {
            item { ChangelogCard(latest = latest) }
        }
    }
}

private fun displayNameOf(context: Context, uri: Uri): String {
    val fromProvider = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { c -> if (c.moveToFirst()) c.getString(0) else null }
    }.getOrNull()
    return fromProvider ?: uri.lastPathSegment?.substringAfterLast('/').orEmpty()
}

@Composable
private fun LocalPatchCard(
    state: LocalPatchState,
    onPick: () -> Unit,
    onDownloadMatched: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val busy = state is LocalPatchState.Working || state is LocalPatchState.Downloading
    SectionCard(
        title = stringResource(R.string.upd_local_title),
        iconRes = R.drawable.ic_update_delta,
    ) {
        Text(
            text = stringResource(R.string.upd_local_body),
            style = MaterialTheme.typography.bodyMedium,
        )
        when (state) {
            LocalPatchState.Working -> {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                Text(
                    text = stringResource(R.string.upd_local_working),
                    style = MaterialTheme.typography.bodySmall,
                )
            }

            is LocalPatchState.Downloading -> {
                LinearProgressIndicator(
                    progress = { state.progress / 100f },
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    text = stringResource(R.string.upd_local_downloading, state.progress),
                    style = MaterialTheme.typography.bodySmall,
                )
            }

            is LocalPatchState.Saved -> Text(
                text = stringResource(R.string.upd_local_saved, state.name),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
            )

            is LocalPatchState.Mismatch -> {
                Text(
                    text = stringResource(R.string.upd_local_mismatch_title),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.error,
                )
                InfoRow(
                    label = stringResource(R.string.upd_local_patch_base),
                    value = state.patchBasePrefix,
                    mono = true,
                )
                InfoRow(
                    label = stringResource(R.string.upd_plan_installed_build),
                    value = state.installedPrefix,
                    mono = true,
                )
                if (state.matched != null) {
                    Text(
                        text = stringResource(R.string.upd_local_mismatch_download, state.matched.name),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Button(
                        onClick = {
                            onDownloadMatched(
                                state.matched.name.ifBlank { "patch-base-${state.installedPrefix}" }
                                    .let { if (it.endsWith(".zip", ignoreCase = true)) it else "$it.zip" }
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text(stringResource(R.string.upd_local_download_matched)) }
                } else {
                    Text(
                        text = stringResource(R.string.upd_local_mismatch_none),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            is LocalPatchState.Failed -> {
                Text(
                    text = stringResource(R.string.upd_local_failed),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.error,
                )
                SelectionContainer {
                    Text(
                        text = state.detail,
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                        maxLines = 6,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            LocalPatchState.NoInstalledApk -> Text(
                text = stringResource(R.string.upd_local_no_installed),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
            )

            LocalPatchState.Idle -> Unit
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onPick, enabled = !busy) {
                Text(stringResource(R.string.upd_local_select))
            }
            if (state !is LocalPatchState.Idle && !busy) {
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.upd_btn_dismiss)) }
            }
        }
    }
}

@Composable
private fun StatusCard(
    ui: UpdateUiState,
    latest: Latest?,
    versionState: WebsiteState<Latest?>,
    checkingOff: Boolean,
    onCheck: () -> Unit,
    onDownload: () -> Unit,
    onCancelDownload: () -> Unit,
    onInstall: () -> Unit,
    onDiscard: () -> Unit,
    onDismiss: () -> Unit,
    onStopWaiting: () -> Unit,
) {
    val context = LocalContext.current
    val checkFailed = (versionState as? WebsiteState.Error)?.throwable?.message
        ?: stringResource(R.string.check_update_failed)
    val channelName = stringResource(
        if (Preferences.useCIUpdateChannel) R.string.upd_channel_ci else R.string.upd_channel_release
    )

    val title: String
    val subtitle: String?
    val icon: Int
    val isError: Boolean

    when (ui.phase) {
        UpdatePhase.DOWNLOADING -> {
            title = stringResource(R.string.upd_status_downloading)
            subtitle = stageLabel(ui.stage)
            icon = R.drawable.ic_update_download
            isError = false
        }

        UpdatePhase.DOWNLOADED -> {
            title = stringResource(R.string.upd_status_downloaded)
            subtitle = stringResource(R.string.upd_status_downloaded_sub, latest?.version.orEmpty())
            icon = R.drawable.ic_update_installer
            isError = false
        }

        UpdatePhase.INSTALLING -> {
            title = stringResource(R.string.upd_status_installing)
            subtitle = stringResource(R.string.upd_installing_hint)
            icon = R.drawable.ic_update_installer
            isError = false
        }

        UpdatePhase.FAILED -> {
            title = stringResource(R.string.upd_status_failed)
            subtitle = ui.error
            icon = R.drawable.baseline_error_outline_24
            isError = true
        }

        UpdatePhase.CANCELLED -> {
            title = stringResource(R.string.upd_status_cancelled)
            subtitle = stringResource(R.string.upd_status_cancelled_sub)
            icon = R.drawable.ic_baseline_cancel_24
            isError = false
        }

        UpdatePhase.IDLE -> when (versionState) {
            is WebsiteState.Loading -> if (checkingOff) {
                title = stringResource(R.string.upd_auto_off_title)
                subtitle = stringResource(R.string.upd_auto_off_sub)
                icon = R.drawable.ic_baseline_update_24
                isError = false
            } else {
                title = stringResource(R.string.upd_status_checking)
                subtitle = null
                icon = R.drawable.ic_baseline_update_24
                isError = false
            }

            is WebsiteState.Error -> {
                title = stringResource(R.string.upd_status_check_failed)
                subtitle = checkFailed
                icon = R.drawable.baseline_error_outline_24
                isError = true
            }

            is WebsiteState.Success -> if (versionState.info == null) {
                title = stringResource(R.string.upd_status_up_to_date)
                subtitle = stringResource(
                    R.string.upd_status_up_to_date_sub,
                    BuildConfig.VERSION_NAME,
                    channelName,
                )
                icon = R.drawable.ic_baseline_check_circle_24
                isError = false
            } else {
                title = stringResource(R.string.upd_status_available)
                subtitle = stringResource(R.string.upd_status_available_sub, versionState.info.version)
                icon = R.drawable.ic_update_available
                isError = false
            }
        }
    }

    val container = if (isError) MaterialTheme.colorScheme.errorContainer
    else MaterialTheme.colorScheme.secondaryContainer
    val onContainer = if (isError) MaterialTheme.colorScheme.onErrorContainer
    else MaterialTheme.colorScheme.onSecondaryContainer

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = container, contentColor = onContainer),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    painter = painterResource(icon),
                    contentDescription = null,
                    modifier = Modifier.size(32.dp),
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    if (!subtitle.isNullOrBlank()) {
                        Text(subtitle, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            when (ui.phase) {
                UpdatePhase.DOWNLOADING -> DownloadProgress(ui)
                UpdatePhase.INSTALLING -> LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                UpdatePhase.IDLE ->
                    if (versionState is WebsiteState.Loading && !checkingOff) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }

                else -> Unit
            }

            if (ui.phase == UpdatePhase.DOWNLOADED && !ui.error.isNullOrBlank()) {
                Text(
                    text = ui.error,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            if (ui.phase == UpdatePhase.FAILED && !ui.errorDetail.isNullOrBlank()) {
                SelectionContainer {
                    Text(
                        text = ui.errorDetail,
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                        maxLines = 6,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            ActionRow(
                ui = ui,
                versionState = versionState,
                checkingOff = checkingOff,
                onCheck = onCheck,
                onDownload = onDownload,
                onCancelDownload = onCancelDownload,
                onInstall = onInstall,
                onDiscard = onDiscard,
                onDismiss = onDismiss,
                onStopWaiting = onStopWaiting,
                onCopyDetails = {
                    val text = listOfNotNull(ui.error, ui.errorDetail).joinToString("\n")
                    (context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager)
                        ?.setPrimaryClip(ClipData.newPlainText("update", text))
                    GlobalToasts.show(
                        context.getString(R.string.upd_details_copied),
                        level = GlobalToasts.ToastLevel.INFO,
                    )
                },
            )
        }
    }
}

@Composable
private fun DownloadProgress(ui: UpdateUiState) {
    val context = LocalContext.current
    val indeterminate = ui.stage == UpdateStage.PREPARING ||
            ui.stage == UpdateStage.CHECKING_DELTA ||
            ui.stage == UpdateStage.APPLYING_PATCH ||
            ui.stage == UpdateStage.VERIFYING ||
            ui.totalBytes <= 0L
    if (indeterminate) {
        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
    } else {
        LinearProgressIndicator(
            progress = { ui.progress / 100f },
            modifier = Modifier.fillMaxWidth(),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "${ui.progress}%  ·  " + stringResource(
                    R.string.upd_progress_bytes,
                    Formatter.formatShortFileSize(context, ui.downloadedBytes),
                    Formatter.formatShortFileSize(context, ui.totalBytes),
                ),
                style = MaterialTheme.typography.bodySmall,
            )
            if (ui.speedBytesPerSec > 0) {
                Text(
                    text = stringResource(
                        R.string.upd_speed,
                        Formatter.formatShortFileSize(context, ui.speedBytesPerSec),
                    ),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ActionRow(
    ui: UpdateUiState,
    versionState: WebsiteState<Latest?>,
    checkingOff: Boolean,
    onCheck: () -> Unit,
    onDownload: () -> Unit,
    onCancelDownload: () -> Unit,
    onInstall: () -> Unit,
    onDiscard: () -> Unit,
    onDismiss: () -> Unit,
    onStopWaiting: () -> Unit,
    onCopyDetails: () -> Unit,
) {

    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        when (ui.phase) {
            UpdatePhase.DOWNLOADING -> {
                Button(onClick = onCancelDownload, modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.upd_btn_cancel_download))
                }
            }

            UpdatePhase.DOWNLOADED -> {
                Button(onClick = onInstall, modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.upd_btn_install))
                }
                OutlinedButton(onClick = onDiscard) {
                    Text(stringResource(R.string.upd_btn_discard))
                }
            }

            UpdatePhase.INSTALLING -> {
                OutlinedButton(onClick = onStopWaiting, modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.upd_btn_stop_waiting))
                }
            }

            UpdatePhase.FAILED -> {
                Button(onClick = onDownload, modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.upd_btn_retry))
                }
                OutlinedButton(onClick = onCopyDetails) {
                    Text(stringResource(R.string.upd_btn_copy_details))
                }
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.upd_btn_dismiss))
                }
            }

            UpdatePhase.CANCELLED -> {
                Button(onClick = onDownload, modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.upd_btn_download))
                }
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.upd_btn_dismiss))
                }
            }

            UpdatePhase.IDLE -> {
                if (versionState is WebsiteState.Success && versionState.info != null) {
                    Button(onClick = onDownload, modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.upd_btn_download))
                    }
                    OutlinedButton(onClick = onCheck) {
                        Text(stringResource(R.string.upd_btn_check))
                    }
                } else if (versionState !is WebsiteState.Loading || checkingOff) {
                    Button(onClick = onCheck, modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.upd_btn_check))
                    }
                }
            }
        }
    }
}

@Composable
private fun stageLabel(stage: UpdateStage): String = stringResource(
    when (stage) {
        UpdateStage.PREPARING -> R.string.upd_stage_preparing
        UpdateStage.CHECKING_DELTA -> R.string.upd_stage_checking_delta
        UpdateStage.DOWNLOADING_DELTA -> R.string.upd_stage_downloading_delta
        UpdateStage.APPLYING_PATCH -> R.string.upd_stage_applying_patch
        UpdateStage.VERIFYING -> R.string.upd_stage_verifying
        UpdateStage.DOWNLOADING_FULL -> R.string.upd_stage_downloading_full
    }
)

@Composable
private fun SectionCard(
    title: String,
    iconRes: Int,
    content: @Composable () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    painter = painterResource(iconRes),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp),
                )
                Spacer(Modifier.width(10.dp))
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            }
            content()
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String, mono: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(0.4f),
        )
        SelectionContainer(modifier = Modifier.weight(0.6f)) {
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                fontFamily = if (mono) FontFamily.Monospace else null,
            )
        }
    }
}

@Composable
private fun PlanCard(plan: UpdatePlan, showSmallerHint: Boolean) {
    val context = LocalContext.current
    val unknown = stringResource(R.string.upd_plan_unknown)
    fun size(bytes: Long) = if (bytes > 0) Formatter.formatShortFileSize(context, bytes) else unknown

    SectionCard(
        title = stringResource(R.string.upd_plan_title),
        iconRes = if (plan.method == UpdateMethod.DELTA) R.drawable.ic_update_delta
        else R.drawable.ic_update_download,
    ) {
        InfoRow(
            label = stringResource(R.string.upd_plan_method),
            value = stringResource(
                when (plan.method) {
                    UpdateMethod.DELTA -> R.string.upd_method_delta
                    UpdateMethod.FULL -> R.string.upd_method_full
                    UpdateMethod.UNDECIDED -> R.string.upd_method_undecided
                }
            ),
        )
        if (plan.activeName.isNotEmpty()) {
            InfoRow(label = stringResource(R.string.upd_plan_file), value = plan.activeName, mono = true)
        }
        InfoRow(label = stringResource(R.string.upd_plan_size), value = size(plan.activeSize))
        if (plan.method == UpdateMethod.DELTA) {
            InfoRow(label = stringResource(R.string.upd_plan_full_size), value = size(plan.fullSize))
            if (plan.fullSize > 0 && plan.deltaSize in 1 until plan.fullSize) {
                val saved = plan.fullSize - plan.deltaSize
                Text(
                    text = stringResource(
                        R.string.upd_plan_saving,
                        Formatter.formatShortFileSize(context, saved),
                        (saved * 100 / plan.fullSize).toInt(),
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Medium,
                )
            }
            if (plan.deltaBasePrefix.isNotEmpty()) {
                InfoRow(
                    label = stringResource(R.string.upd_plan_base),
                    value = plan.deltaBasePrefix,
                    mono = true,
                )
            }
        }
        if (plan.installedBuildPrefix.isNotEmpty()) {
            InfoRow(
                label = stringResource(R.string.upd_plan_installed_build),
                value = plan.installedBuildPrefix,
                mono = true,
            )
        }

        val reason = plan.reason
        if (plan.method == UpdateMethod.FULL && reason != null) {
            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
            Text(
                text = stringResource(R.string.upd_plan_why_full),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.tertiary,
            )
            Text(
                text = stringResource(reason.titleRes),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = stringResource(reason.explainRes),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (!plan.reasonDetail.isNullOrBlank()) {
                SelectionContainer {
                    Text(
                        text = plan.reasonDetail,
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        if (showSmallerHint && plan.method == UpdateMethod.DELTA) {
            Text(
                text = stringResource(R.string.upd_plan_smaller_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun UpdateSettingsCard(
    autoCheck: Boolean,
    useCi: Boolean,
    installer: String,
    intervalDays: Int,
    channelEnabled: Boolean,
    onAutoCheckChange: (Boolean) -> Unit,
    onChannelChange: (Boolean) -> Unit,
    onInstallerChange: (String) -> Unit,
    onIntervalChange: (Int) -> Unit,
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val channels = listOf(
        false to stringResource(R.string.upd_channel_release),
        true to stringResource(R.string.upd_channel_ci),
    )
    val installers = listOf(
        UpdateInstaller.SYSTEM to stringResource(R.string.update_installer_system),
        UpdateInstaller.SHIZUKU to stringResource(R.string.update_installer_shizuku),
    )
    // Keeps a value saved elsewhere (the main settings slider) visible in the list.
    val intervals = (listOf(0, 1, 3, 7, 14, 30) + intervalDays).distinct().sorted().map { days ->
        days to if (days == 0) stringResource(R.string.at_any_time)
        else pluralStringResource(R.plurals.which_days, days, days)
    }
    val channelLabel = channels.first { it.first == useCi }.second
    val installerLabel = installers.firstOrNull { it.first == installer }?.second ?: installer

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = !expanded }
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_baseline_update_24),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp),
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.upd_settings_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = "$channelLabel · $installerLabel",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(
                imageVector = Icons.Filled.ArrowDropDown,
                contentDescription = stringResource(
                    if (expanded) R.string.upd_show_less else R.string.upd_show_more
                ),
                modifier = Modifier.rotate(if (expanded) 180f else 0f),
            )
        }

        AnimatedVisibility(visible = expanded) {
            Column {
                HorizontalDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .toggleable(
                            value = autoCheck,
                            role = Role.Switch,
                            onValueChange = onAutoCheckChange,
                        )
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.upd_auto_check), style = MaterialTheme.typography.bodyLarge)
                        Text(
                            text = stringResource(R.string.upd_auto_check_sub),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Switch(checked = autoCheck, onCheckedChange = null)
                }
                DropdownSettingRow(
                    label = stringResource(R.string.update_popup_interval_days),
                    selected = intervalDays,
                    options = intervals,
                    enabled = autoCheck,
                    onSelect = onIntervalChange,
                )
                DropdownSettingRow(
                    label = stringResource(R.string.upd_info_channel),
                    selected = useCi,
                    options = channels,
                    enabled = channelEnabled,
                    note = if (channelEnabled) null else stringResource(R.string.upd_channel_locked),
                    onSelect = onChannelChange,
                )
                DropdownSettingRow(
                    label = stringResource(R.string.update_installer),
                    selected = installer,
                    options = installers,
                    onSelect = onInstallerChange,
                )
            }
        }
    }
}

/** A settings row showing the current value; tapping it opens the choices. */
@Composable
private fun <T> DropdownSettingRow(
    label: String,
    selected: T,
    options: List<Pair<T, String>>,
    onSelect: (T) -> Unit,
    enabled: Boolean = true,
    note: String? = null,
) {
    var open by remember { mutableStateOf(false) }
    Box {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = enabled) { open = true }
                .alpha(if (enabled) 1f else 0.5f)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.bodyLarge)
                Text(
                    text = options.firstOrNull { it.first == selected }?.second.orEmpty(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                if (note != null) {
                    Text(
                        text = note,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Icon(Icons.Filled.ArrowDropDown, contentDescription = null)
        }
        DropdownMenu(expanded = open && enabled, onDismissRequest = { open = false }) {
            options.forEach { (value, text) ->
                DropdownMenuItem(
                    text = { Text(text) },
                    onClick = {
                        open = false
                        onSelect(value)
                    },
                )
            }
        }
    }
}

@Composable
private fun HowDeltaWorksCard() {
    var expanded by rememberSaveable { mutableStateOf(false) }
    SectionCard(
        title = stringResource(R.string.upd_how_title),
        iconRes = R.drawable.ic_baseline_help_24,
    ) {
        if (expanded) {
            Text(
                text = stringResource(R.string.upd_how_body),
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                text = stringResource(R.string.upd_how_safe),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            Text(
                text = stringResource(R.string.upd_how_body),
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
        }
        TextButton(onClick = { expanded = !expanded }) {
            Text(stringResource(if (expanded) R.string.upd_show_less else R.string.upd_show_more))
        }
    }
}

@Composable
private fun VersionInfoCard(latest: Latest?, useCi: Boolean, installer: String) {
    val installerLabel = stringResource(
        if (installer == UpdateInstaller.SHIZUKU) R.string.update_installer_shizuku
        else R.string.update_installer_system
    )
    val isCi = latest?.isCi ?: useCi
    SectionCard(
        title = stringResource(R.string.upd_info_title),
        iconRes = R.drawable.ic_baseline_info_24,
    ) {
        val commit = BuildConfig.COMMIT_SHA.take(7).takeIf { it.isNotBlank() }
        InfoRow(
            label = stringResource(R.string.upd_info_current),
            value = BuildConfig.VERSION_NAME + (commit?.let { " ($it)" } ?: ""),
        )
        if (latest != null) {
            InfoRow(label = stringResource(R.string.upd_info_target), value = latest.version)
        }
        InfoRow(
            label = stringResource(R.string.upd_info_channel),
            value = stringResource(if (isCi) R.string.upd_channel_ci else R.string.upd_channel_release),
        )
        InfoRow(label = stringResource(R.string.upd_info_installer), value = installerLabel)
    }
}

@Composable
private fun ChangelogCard(latest: Latest) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    SectionCard(
        title = stringResource(R.string.upd_changelog_title),
        iconRes = R.drawable.ic_baseline_newspaper_24,
    ) {
        SelectionContainer {
            Text(
                text = latest.changelog,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = if (expanded) Int.MAX_VALUE else 8,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (latest.changelog.lines().size > 8 || latest.changelog.length > 400) {
            TextButton(onClick = { expanded = !expanded }) {
                Text(stringResource(if (expanded) R.string.upd_show_less else R.string.upd_show_more))
            }
        }
    }
}
