package com.yenaly.han1meviewer.SitesHub.PornHoarder.ui.account

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SitesHub.PornHoarder.common.PornHoarderAuth
import com.yenaly.han1meviewer.ui.component.GlobalToasts
import com.yenaly.han1meviewer.ui.component.SiteBackButton
import com.yenaly.han1meviewer.ui.component.SiteErrorContent
import com.yenaly.han1meviewer.ui.component.SiteLoadingContent
import com.yenaly.han1meviewer.ui.component.SiteTopAppBar
import com.yenaly.han1meviewer.ui.component.content.LoginLockedScreen

@Composable
fun PornHoarderAccountSettingsScreen(
    onBack: () -> Unit,
    onSignIn: () -> Unit = {},
    viewModel: PornHoarderAccountSettingsViewModel = hiltViewModel(),
) {
    val loggedIn by PornHoarderAuth.loggedIn.collectAsStateWithLifecycle()
    val state by viewModel.state.collectAsStateWithLifecycle()

    if (!loggedIn) {
        LoginLockedScreen(
            title = stringResource(R.string.pornhoarder_account_settings_title),
            onBack = onBack,
            onSignIn = onSignIn,
        )
        return
    }

    var email by remember { mutableStateOf("") }
    var feedKeywords by remember { mutableStateOf("") }
    var currentPassword by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }

    val avatarPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) viewModel.uploadImage("avatar", uri)
    }
    val backgroundPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) viewModel.uploadImage("background", uri)
    }

    LaunchedEffect(Unit) {
        viewModel.load()
    }
    LaunchedEffect(Unit) {
        viewModel.messages.collect { GlobalToasts.show(it) }
    }
    LaunchedEffect(state.loading, state.error) {
        if (!state.loading && state.error == null) {
            email = state.settings.email
            feedKeywords = state.settings.feedKeywords
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            SiteTopAppBar(
                title = { Text(stringResource(R.string.pornhoarder_account_settings_title)) },
                navigationIcon = { SiteBackButton(onClick = onBack) },
            )
        },
    ) { padding ->
        when {
            state.loading -> SiteLoadingContent(
                modifier = Modifier.fillMaxSize().padding(padding),
                message = stringResource(R.string.pornhoarder_settings_loading),
            )

            state.error != null -> SiteErrorContent(
                modifier = Modifier.fillMaxSize().padding(padding),
                message = state.error.orEmpty(),
                onRetry = { viewModel.load() },
            )

            else -> Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                val busy = state.busy != null
                val settings = state.settings

                SettingsSection(title = stringResource(R.string.pornhoarder_settings_general)) {
                    Text(
                        text = stringResource(R.string.pornhoarder_settings_orientation),
                        style = MaterialTheme.typography.titleSmall,
                    )
                    ChoiceChips(
                        options = listOf(
                            2 to R.string.pornhoarder_settings_orientation_bi,
                            1 to R.string.pornhoarder_settings_orientation_gay,
                            0 to R.string.pornhoarder_settings_orientation_straight,
                        ),
                        selected = settings.orientation,
                        enabled = !busy,
                        onSelect = { value ->
                            viewModel.updateSettings { it.copy(orientation = value) }
                        },
                    )
                    Text(
                        text = stringResource(R.string.pornhoarder_settings_theme),
                        style = MaterialTheme.typography.titleSmall,
                    )
                    ChoiceChips(
                        options = listOf(
                            0 to R.string.pornhoarder_settings_theme_light,
                            1 to R.string.pornhoarder_settings_theme_dark,
                        ),
                        selected = settings.theme,
                        enabled = !busy,
                        onSelect = { value ->
                            viewModel.updateSettings { it.copy(theme = value) }
                        },
                    )
                    Text(
                        text = stringResource(R.string.pornhoarder_settings_image_size),
                        style = MaterialTheme.typography.titleSmall,
                    )
                    ChoiceChips(
                        options = listOf(
                            0 to R.string.pornhoarder_settings_image_normal,
                            1 to R.string.pornhoarder_settings_image_large,
                        ),
                        selected = settings.imageSize,
                        enabled = !busy,
                        onSelect = { value ->
                            viewModel.updateSettings { it.copy(imageSize = value) }
                        },
                    )
                    Text(
                        text = stringResource(R.string.pornhoarder_settings_interface_size),
                        style = MaterialTheme.typography.titleSmall,
                    )
                    ChoiceChips(
                        options = listOf(
                            0 to R.string.pornhoarder_settings_interface_small,
                            1 to R.string.pornhoarder_settings_interface_normal,
                            2 to R.string.pornhoarder_settings_interface_large,
                        ),
                        selected = settings.interfaceSize,
                        enabled = !busy,
                        onSelect = { value ->
                            viewModel.updateSettings { it.copy(interfaceSize = value) }
                        },
                    )
                    ActionButton(
                        text = stringResource(R.string.pornhoarder_settings_save_preferences),
                        busy = state.busy == "preferences",
                        enabled = !busy,
                        onClick = { viewModel.savePreferences() },
                    )
                }

                SettingsSection(title = stringResource(R.string.pornhoarder_settings_email)) {
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text(stringResource(R.string.pornhoarder_settings_email_hint)) },
                        singleLine = true,
                        enabled = !busy,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    ActionButton(
                        text = stringResource(R.string.pornhoarder_settings_save_email),
                        busy = state.busy == "email",
                        enabled = !busy,
                        onClick = { viewModel.saveEmail(email) },
                    )
                }

                SettingsSection(title = stringResource(R.string.pornhoarder_settings_password)) {
                    PasswordField(
                        value = currentPassword,
                        onValueChange = { currentPassword = it },
                        label = stringResource(R.string.pornhoarder_settings_password_current),
                        enabled = !busy,
                    )
                    PasswordField(
                        value = newPassword,
                        onValueChange = { newPassword = it },
                        label = stringResource(R.string.pornhoarder_settings_password_new),
                        enabled = !busy,
                    )
                    PasswordField(
                        value = confirmPassword,
                        onValueChange = { confirmPassword = it },
                        label = stringResource(R.string.pornhoarder_settings_password_confirm),
                        enabled = !busy,
                    )
                    ActionButton(
                        text = stringResource(R.string.pornhoarder_settings_change_password),
                        busy = state.busy == "password",
                        enabled = !busy && newPassword.isNotBlank(),
                        onClick = {
                            viewModel.changePassword(currentPassword, newPassword, confirmPassword)
                        },
                    )
                }

                SettingsSection(title = stringResource(R.string.pornhoarder_settings_feed)) {
                    OutlinedTextField(
                        value = feedKeywords,
                        onValueChange = { feedKeywords = it },
                        label = { Text(stringResource(R.string.pornhoarder_settings_feed_hint)) },
                        enabled = !busy,
                        maxLines = 6,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    ActionButton(
                        text = stringResource(R.string.pornhoarder_settings_save_feed),
                        busy = state.busy == "feed",
                        enabled = !busy,
                        onClick = { viewModel.saveFeedKeywords(feedKeywords) },
                    )
                }

                SettingsSection(title = stringResource(R.string.pornhoarder_settings_channel_images)) {
                    OutlinedButton(
                        onClick = { avatarPicker.launch("image/*") },
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        if (state.busy == "avatar") {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        Text(stringResource(R.string.pornhoarder_settings_upload_avatar))
                    }
                    OutlinedButton(
                        onClick = { backgroundPicker.launch("image/*") },
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        if (state.busy == "background") {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        Text(stringResource(R.string.pornhoarder_settings_upload_background))
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsSection(
    title: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
            )
            content()
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChoiceChips(
    options: List<Pair<Int, Int>>,
    selected: Int,
    enabled: Boolean,
    onSelect: (Int) -> Unit,
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        options.forEach { (value, labelRes) ->
            FilterChip(
                selected = selected == value,
                onClick = { onSelect(value) },
                enabled = enabled,
                label = { Text(stringResource(labelRes)) },
            )
        }
    }
}

@Composable
private fun PasswordField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    enabled: Boolean,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        enabled = enabled,
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun ActionButton(
    text: String,
    busy: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Button(
        onClick = onClick,
        enabled = enabled && !busy,
        modifier = Modifier.fillMaxWidth(),
    ) {
        if (busy) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.onPrimary,
            )
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(text)
    }
}
