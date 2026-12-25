package com.yenaly.han1meviewer.SitesHub.PimpBunny.ui.account

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SitesHub.PimpBunny.common.PimpBunnyImageLoader
import com.yenaly.han1meviewer.SitesHub.PimpBunny.data.model.PimpBunnyLink
import com.yenaly.han1meviewer.SitesHub.PimpBunny.data.remote.PimpBunnyAccount
import com.yenaly.han1meviewer.ui.component.SiteBackWithHomeButton
import com.yenaly.han1meviewer.ui.component.SiteTopAppBar
import kotlinx.coroutines.launch

/** Sign-in form for guests; profile and subscriptions once signed in. */
@Composable
fun PimpBunnyAccountScreen(onBack: () -> Unit, onOpenModel: (String, String) -> Unit) {
    val user by PimpBunnyAccount.user.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val imageLoader = PimpBunnyImageLoader.get(LocalContext.current)
    var name by rememberSaveable { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var subscriptions by remember { mutableStateOf(emptyList<PimpBunnyLink>()) }

    LaunchedEffect(user?.id) {
        subscriptions = emptyList()
        if (user != null) {
            PimpBunnyAccount.refresh().onFailure { error = it.message }
            if (PimpBunnyAccount.isLoggedIn) {
                PimpBunnyAccount.subscriptions()
                    .onSuccess { subscriptions = it }
                    .onFailure { error = it.message }
            }
        }
    }

    Scaffold(
        topBar = {
            SiteTopAppBar(
                title = { Text(stringResource(R.string.pimpbunny_account)) },
                navigationIcon = { SiteBackWithHomeButton(onBack = onBack) },
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            val current = user
            if (current == null) {
                item {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text(stringResource(R.string.pimpbunny_username)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                item {
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text(stringResource(R.string.pimpbunny_password)) },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                item {
                    Button(
                        enabled = !busy && name.isNotBlank() && password.isNotEmpty(),
                        onClick = {
                            busy = true
                            error = null
                            scope.launch {
                                PimpBunnyAccount.login(name.trim(), password)
                                    .onSuccess { password = "" }
                                    .onFailure { error = it.message }
                                busy = false
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text(stringResource(if (busy) R.string.pimpbunny_signing_in else R.string.pimpbunny_sign_in)) }
                }
            } else {
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        AsyncImage(
                            model = current.avatarUrl,
                            contentDescription = current.name,
                            imageLoader = imageLoader,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(72.dp).clip(CircleShape),
                        )
                        Text(current.name, style = MaterialTheme.typography.titleLarge)
                    }
                }
                item {
                    OutlinedButton(onClick = { scope.launch { PimpBunnyAccount.logout() } }) {
                        Text(stringResource(R.string.pimpbunny_sign_out))
                    }
                }
                item { Text(stringResource(R.string.pimpbunny_subscriptions), style = MaterialTheme.typography.titleMedium) }
                if (subscriptions.isEmpty()) {
                    item { Text(stringResource(R.string.pimpbunny_nothing_here)) }
                }
                items(subscriptions, key = { it.url }) { model ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth().clickable { onOpenModel(model.title, model.listingPath) },
                    ) {
                        AsyncImage(
                            model = model.avatarUrl,
                            contentDescription = model.title,
                            imageLoader = imageLoader,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(48.dp).clip(CircleShape),
                        )
                        Text(model.title)
                    }
                }
            }
            error?.let { item { Text(it, color = MaterialTheme.colorScheme.error) } }
        }
    }
}
