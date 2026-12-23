package com.yenaly.han1meviewer.ui.screen.setup

import android.app.Activity
import android.content.ActivityNotFoundException
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.util.SafFileManager

@Composable
fun StorageStep(vm: SetupViewModel, showMessage: (String) -> Unit) {
    val context = LocalContext.current
    val notWritable = stringResource(R.string.setup_storage_not_writable)
    val cancelled = stringResource(R.string.no_directory_selected)
    val noPicker = stringResource(R.string.no_file_picker_app)
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            if (!vm.chooseCustomFolder(result.data)) showMessage(notWritable)
        } else {
            showMessage(cancelled)
        }
    }
    val launchPicker: () -> Unit = {
        try {
            picker.launch(SafFileManager.instance().buildOpenDirectoryIntent())
        } catch (e: ActivityNotFoundException) {
            showMessage(noPicker)
        }
    }
    val draft = vm.storage
    val defaultPath = remember(context) { context.getExternalFilesDir(null)?.absolutePath.orEmpty() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SetupHeading(
            title = stringResource(R.string.setup_storage_title),
            subtitle = stringResource(R.string.setup_storage_subtitle),
        )

        StorageOption(
            selected = !draft.useCustom,
            title = stringResource(R.string.setup_storage_default),
            summary = defaultPath,
            onClick = vm::useDefaultStorage,
        )
        StorageOption(
            selected = draft.useCustom,
            title = stringResource(R.string.setup_storage_custom),
            summary = draft.treeUri?.let { vm.folderDisplayName(context, it) }
                ?: stringResource(R.string.setup_storage_custom_none),
            onClick = { if (draft.treeUri != null) vm.useChosenCustomStorage() else launchPicker() },
        )

        OutlinedButton(onClick = launchPicker, modifier = Modifier.fillMaxWidth()) {
            Text(
                stringResource(
                    if (draft.treeUri == null) R.string.setup_storage_choose
                    else R.string.setup_storage_change
                )
            )
        }
        if (draft.useCustom) {
            TextButton(onClick = vm::useDefaultStorage, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.setup_storage_restore_default))
            }
        }

        SetupNote(stringResource(R.string.setup_storage_permissions))
        SetupNote(stringResource(R.string.setup_storage_keep_files))
    }
}

@Composable
private fun StorageOption(selected: Boolean, title: String, summary: String, onClick: () -> Unit) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            if (selected) 1.5.dp else 1.dp,
            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
        ),
        modifier = Modifier.clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 8.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RadioButton(selected = selected, onClick = onClick)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(
                    summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
