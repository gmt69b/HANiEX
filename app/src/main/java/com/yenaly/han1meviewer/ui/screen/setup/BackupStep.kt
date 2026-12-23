package com.yenaly.han1meviewer.ui.screen.setup

import android.content.ActivityNotFoundException
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Done
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.logic.BackupInfo
import com.yenaly.han1meviewer.logic.BackupInvalidException
import com.yenaly.han1meviewer.logic.BackupManager
import java.text.DateFormat
import java.util.Date

@Composable
fun BackupStep(vm: SetupViewModel, showMessage: (String) -> Unit) {
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.inspectBackup(uri)
    }
    val noPicker = stringResource(R.string.no_file_picker_app)
    val openPicker: () -> Unit = {
        try {
            picker.launch(arrayOf("application/json", "*/*"))
        } catch (e: ActivityNotFoundException) {
            showMessage(noPicker)
        }
    }
    var confirmRestore by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        SetupHeading(
            title = stringResource(R.string.setup_backup_title),
            subtitle = stringResource(R.string.setup_backup_subtitle),
        )

        when (val state = vm.backupState) {
            BackupUiState.Idle -> {
                Button(
                    onClick = openPicker,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(26.dp),
                ) {
                    Icon(Icons.Rounded.FolderOpen, contentDescription = null)
                    Text(
                        stringResource(R.string.setup_backup_choose),
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }
                SetupNote(stringResource(R.string.setup_backup_note))
            }

            BackupUiState.Reading, BackupUiState.Restoring -> BusyRow(
                stringResource(
                    if (state == BackupUiState.Reading) R.string.setup_backup_reading
                    else R.string.setup_backup_restoring
                )
            )

            is BackupUiState.Error -> {
                ErrorBlock(state.reason)
                OutlinedButton(
                    onClick = openPicker,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(26.dp),
                ) { Text(stringResource(R.string.setup_backup_choose_another)) }
            }

            is BackupUiState.Ready -> {
                BackupInfoRow(state.info)
                RestoreSelection(vm)
                Button(
                    onClick = { confirmRestore = true },
                    enabled = vm.canRestore,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(26.dp),
                ) {
                    Icon(Icons.Rounded.Restore, contentDescription = null)
                    Text(
                        stringResource(R.string.setup_backup_restore),
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }
                TextButton(onClick = openPicker, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.setup_backup_choose_another))
                }
            }

            is BackupUiState.Restored -> {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                stringResource(R.string.setup_backup_restored, state.categoryCount),
                                style = MaterialTheme.typography.titleSmall,
                            )
                            Text(
                                stringResource(R.string.setup_backup_restored_hint),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                if (state.storageReset) SetupNote(stringResource(R.string.setup_backup_storage_reset))
                TextButton(onClick = openPicker, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.setup_backup_choose_another))
                }
            }
        }
    }

    if (confirmRestore) {
        AlertDialog(
            onDismissRequest = { confirmRestore = false },
            title = { Text(stringResource(R.string.setup_backup_confirm_title)) },
            text = { Text(stringResource(R.string.setup_backup_confirm_message)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmRestore = false
                    vm.restore()
                }) { Text(stringResource(R.string.setup_backup_restore)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmRestore = false }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }
}

@Composable
private fun BusyRow(text: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 24.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        CircularProgressIndicator(modifier = Modifier.size(28.dp), strokeWidth = 3.dp)
        Text(text, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun ErrorBlock(reason: BackupInvalidException.Reason?) {
    val message = when (reason) {
        BackupInvalidException.Reason.UNREADABLE -> R.string.setup_backup_err_unreadable
        BackupInvalidException.Reason.NOT_A_BACKUP -> R.string.setup_backup_err_not_backup
        BackupInvalidException.Reason.EMPTY -> R.string.setup_backup_err_empty
        BackupInvalidException.Reason.NEWER_VERSION -> R.string.setup_backup_err_newer
        null -> R.string.setup_backup_err_restore
    }
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Icon(
                Icons.Rounded.ErrorOutline,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
            )
            Text(
                text = stringResource(message),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onErrorContainer,
            )
        }
    }
}

@Composable
private fun BackupInfoRow(info: BackupInfo) {
    val date = remember(info.exportedAt) {
        DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
            .format(Date(info.exportedAt))
    }
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.7f),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Rounded.Done,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = stringResource(R.string.setup_backup_valid),
                    modifier = Modifier.padding(start = 8.dp),
                    style = MaterialTheme.typography.titleSmall,
                )
            }
            Text(
                text = stringResource(R.string.setup_backup_info, info.appVersionName, date),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RestoreSelection(vm: SetupViewModel) {
    val info = (vm.backupState as? BackupUiState.Ready)?.info ?: return
    val groups = vm.settingsGroupsInBackup()
    val data = info.sections.filter {
        it != BackupManager.Section.SETTINGS && it.group == BackupManager.Section.Group.DATA
    }
    val cookies = info.sections.filter { it.group == BackupManager.Section.Group.COOKIES }
    val allSelected = vm.restoreSections.size == info.sections.size -
            (if (BackupManager.Section.SETTINGS in info.sections) 1 else 0) &&
            vm.restoreSettingsGroups == groups

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SetupLabel(stringResource(R.string.setup_backup_select), Modifier.weight(1f))
            TextButton(onClick = { vm.setAllRestoreSelected(!allSelected) }) {
                Text(
                    stringResource(
                        if (allSelected) R.string.setup_select_none else R.string.setup_select_all
                    )
                )
            }
        }

        if (groups.isNotEmpty()) {
            Text(
                stringResource(R.string.setup_backup_group_settings),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                groups.forEach { group ->
                    RestoreChip(
                        label = stringResource(group.labelRes),
                        selected = group in vm.restoreSettingsGroups,
                        onClick = { vm.toggleRestoreGroup(group) },
                    )
                }
            }
        }
        if (data.isNotEmpty()) {
            Text(
                stringResource(R.string.setup_backup_group_data),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                data.forEach { section ->
                    RestoreChip(
                        label = stringResource(section.labelRes),
                        selected = section in vm.restoreSections,
                        onClick = { vm.toggleRestoreSection(section) },
                    )
                }
            }
        }
        if (cookies.isNotEmpty()) {
            Text(
                stringResource(R.string.setup_backup_group_cookies),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                cookies.forEach { section ->
                    RestoreChip(
                        label = stringResource(section.labelRes),
                        selected = section in vm.restoreSections,
                        onClick = { vm.toggleRestoreSection(section) },
                    )
                }
            }
        }
    }
}

@Composable
private fun RestoreChip(label: String, selected: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        leadingIcon = if (selected) {
            { Icon(Icons.Rounded.Done, contentDescription = null, modifier = Modifier.size(16.dp)) }
        } else null,
        shape = RoundedCornerShape(50),
    )
}
