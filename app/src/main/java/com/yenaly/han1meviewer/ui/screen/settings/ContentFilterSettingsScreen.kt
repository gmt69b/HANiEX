package com.yenaly.han1meviewer.ui.screen.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.logic.filter.ContentFilterStore
import com.yenaly.han1meviewer.ui.component.SettingNavigationItem
import com.yenaly.han1meviewer.ui.component.SettingSwitchItem
import com.yenaly.han1meviewer.ui.component.SettingsGroupTitle
import com.yenaly.han1meviewer.ui.component.TagChipGroup
import com.yenaly.han1meviewer.ui.component.TextInputDialog
import com.yenaly.han1meviewer.ui.component.TextInputField

@Composable
fun ContentFilterSettingsRouteScreen() {
    val state by ContentFilterStore.settings.collectAsState()
    var addDialogVisible by rememberSaveable { mutableStateOf(false) }

    TextInputDialog(
        visible = addDialogVisible,
        title = stringResource(R.string.keyword_filter_add),
        fields = listOf(
            TextInputField(
                label = stringResource(R.string.keyword_filter_input_label),
                placeholder = stringResource(R.string.keyword_filter_input_hint),
                minLines = 2,
                maxChars = 500,
            )
        ),
        confirmText = stringResource(R.string.keyword_filter_add),
        dismissText = stringResource(R.string.cancel),
        onConfirm = { values ->
            ContentFilterStore.addKeywords(values.firstOrNull().orEmpty())
            addDialogVisible = false
        },
        onDismiss = { addDialogVisible = false },
        confirmEnabled = { values -> values.firstOrNull()?.lines()?.any { it.isNotBlank() } == true },
    )

    val noteModifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)

    LazyColumn(
        contentPadding = PaddingValues(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        item {
            SettingSwitchItem(
                title = stringResource(R.string.keyword_filter_enabled_title),
                summary = stringResource(R.string.keyword_filter_enabled_summary),
                checked = state.enabled,
                iconRes = R.drawable.baseline_prohibit_24,
                onCheckedChange = { value -> ContentFilterStore.update { it.copy(enabled = value) } },
            )
        }
        item {
            SettingSwitchItem(
                title = stringResource(R.string.keyword_filter_hide_title),
                summary = stringResource(R.string.keyword_filter_hide_summary),
                checked = state.hideBlocked,
                enabled = state.enabled,
                iconRes = R.drawable.ic_baseline_mask,
                onCheckedChange = { value -> ContentFilterStore.update { it.copy(hideBlocked = value) } },
            )
        }
        item {
            SettingSwitchItem(
                title = stringResource(R.string.keyword_filter_titles_title),
                summary = stringResource(R.string.keyword_filter_titles_summary),
                checked = state.blockTitles,
                enabled = state.enabled,
                onCheckedChange = { value -> ContentFilterStore.update { it.copy(blockTitles = value) } },
            )
        }
        item {
            SettingSwitchItem(
                title = stringResource(R.string.keyword_filter_tags_title),
                summary = stringResource(R.string.keyword_filter_tags_summary),
                checked = state.blockTags,
                enabled = state.enabled,
                onCheckedChange = { value -> ContentFilterStore.update { it.copy(blockTags = value) } },
            )
        }
        item {
            SettingSwitchItem(
                title = stringResource(R.string.keyword_filter_comments_title),
                summary = stringResource(R.string.keyword_filter_comments_summary),
                checked = state.blockComments,
                enabled = state.enabled,
                onCheckedChange = { value -> ContentFilterStore.update { it.copy(blockComments = value) } },
            )
        }
        item {
            SettingsGroupTitle(stringResource(R.string.keyword_filter_section_title, state.keywords.size))
        }
        item {
            if (state.keywords.isEmpty()) {
                Text(
                    text = stringResource(R.string.keyword_filter_empty),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = noteModifier,
                )
            } else {
                TagChipGroup(
                    tags = state.keywords,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    onTagRemove = { keyword ->
                        ContentFilterStore.update { it.copy(keywords = it.keywords - keyword) }
                    },
                )
            }
        }
        item {
            SettingNavigationItem(
                title = stringResource(R.string.keyword_filter_add),
                summary = stringResource(R.string.keyword_filter_add_summary),
                iconRes = R.drawable.baseline_add_24,
                onClick = { addDialogVisible = true },
            )
        }
        item {
            Text(
                text = stringResource(R.string.keyword_filter_scope_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = noteModifier,
            )
        }
    }
}
