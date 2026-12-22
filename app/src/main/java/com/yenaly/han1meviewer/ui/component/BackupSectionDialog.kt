package com.yenaly.han1meviewer.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.selection.triStateToggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TriStateCheckbox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.logic.BackupManager
import com.yenaly.han1meviewer.logic.BackupManager.Section

@Composable
fun BackupSectionDialog(
    visible: Boolean,
    title: String,
    confirmText: String,
    dismissText: String,
    onConfirm: (Set<BackupManager.Section>) -> Unit,
    onDismiss: () -> Unit,
) {
    if (!visible) return
    var selected by remember { mutableStateOf(Section.entries.toSet()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                painter = painterResource(R.drawable.baseline_backup_24),
                contentDescription = null,
            )
        },
        title = { Text(text = title, textAlign = TextAlign.Center) },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                ) {
                    GroupToggleRow(
                        label = stringResource(R.string.select_all),
                        sections = Section.entries,
                        selected = selected,
                        onSelectedChange = { selected = it },
                    )
                }
                listOf(
                    Section.Group.DATA to stringResource(R.string.backup_group_data),
                    Section.Group.COOKIES to stringResource(R.string.backup_group_cookies),
                ).forEach { (group, header) ->
                    val sections = Section.entries.filter { it.group == group }
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    ) {
                        Column(modifier = Modifier.padding(bottom = 4.dp)) {
                            GroupToggleRow(
                                label = header,
                                sections = sections,
                                selected = selected,
                                onSelectedChange = { selected = it },
                            )
                            sections.forEach { section ->
                                SectionRow(
                                    label = stringResource(section.labelRes),
                                    checked = section in selected,
                                    onCheckedChange = { checked ->
                                        selected = if (checked) selected + section
                                        else selected - section
                                    },
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(enabled = selected.isNotEmpty(), onClick = { onConfirm(selected) }) {
                Text(confirmText)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(dismissText) } },
    )
}

/** Header with a tri-state checkbox and a "selected / total" counter. */
@Composable
private fun GroupToggleRow(
    label: String,
    sections: List<Section>,
    selected: Set<Section>,
    onSelectedChange: (Set<Section>) -> Unit,
) {
    val count = sections.count { it in selected }
    val state = when (count) {
        0 -> ToggleableState.Off
        sections.size -> ToggleableState.On
        else -> ToggleableState.Indeterminate
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .triStateToggleable(
                state = state,
                role = Role.Checkbox,
                onClick = {
                    onSelectedChange(
                        if (state == ToggleableState.On) selected - sections.toSet()
                        else selected + sections
                    )
                },
            )
            .heightIn(min = 52.dp)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TriStateCheckbox(state = state, onClick = null)
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 12.dp),
        )
        Text(
            text = "$count / ${sections.size}",
            style = MaterialTheme.typography.labelMedium,
        )
    }
}

@Composable
private fun SectionRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(value = checked, role = Role.Checkbox, onValueChange = onCheckedChange)
            .heightIn(min = 48.dp)
            .padding(horizontal = 12.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = checked, onCheckedChange = null)
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(start = 12.dp),
        )
    }
}
