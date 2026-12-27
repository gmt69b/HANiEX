package com.yenaly.han1meviewer.SitesHub.PornHoarder.ui.account

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SitesHub.PornHoarder.common.PornHoarderAuth
import com.yenaly.han1meviewer.SitesHub.PornHoarder.common.PornHoarderConstants
import com.yenaly.han1meviewer.SitesHub.PornHoarder.common.PornHoarderLoginMode
import com.yenaly.han1meviewer.SitesHub.PornHoarder.ui.login.rememberPornHoarderLoginLauncher
import com.yenaly.han1meviewer.ui.component.SiteBackButton
import com.yenaly.han1meviewer.ui.component.SiteTopAppBar

@Composable
fun PornHoarderAccountScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val loggedIn by PornHoarderAuth.loggedIn.collectAsStateWithLifecycle()
    val launchLogin = rememberPornHoarderLoginLauncher { signedIn ->
        if (signedIn) PornHoarderAuth.reload()
    }
    var checking by remember { mutableStateOf(true) }
    var message by remember { mutableStateOf<String?>(null) }

    val expiredText = stringResource(R.string.pornhoarder_account_session_expired)
    val checkingText = stringResource(R.string.pornhoarder_account_checking)

    suspend fun refresh() {
        checking = true
        val ok = PornHoarderAuth.checkSession()
        checking = false
        if (ok == false) {
            PornHoarderAuth.reload()
            message = expiredText
        } else {
            message = null
        }
    }

    LaunchedEffect(Unit) {
        if (PornHoarderAuth.hasSavedSession) refresh() else {
            PornHoarderAuth.reload()
            checking = false
        }
    }

    LaunchedEffect(loggedIn) {
        if (loggedIn) refresh()
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            SiteTopAppBar(
                title = { Text(stringResource(R.string.pornhoarder_account_title)) },
                navigationIcon = { SiteBackButton(onClick = onBack) },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when {
                checking -> CheckingCard(text = checkingText)

                !loggedIn -> SignInCard(
                    message = message,
                    onOpen = { launchLogin(it) },
                )

                else -> SignedInCard(
                    onOpenSite = {
                        val uri = Uri.parse(PornHoarderConstants.BASE_URL)
                        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, uri)) }
                    },
                    onOpenWatchlist = {
                        val uri = Uri.parse("${PornHoarderConstants.BASE_URL}/watchlist/")
                        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, uri)) }
                    },
                    onSignOut = {
                        PornHoarderAuth.logout()
                        message = null
                    },
                )
            }

            message?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun CheckingCard(text: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            imageVector = Icons.Default.AccountCircle,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(48.dp),
        )
        Text(text = text, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun SignInCard(
    message: String?,
    onOpen: (PornHoarderLoginMode) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            imageVector = Icons.Default.AccountCircle,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(48.dp),
        )
        Text(
            text = stringResource(R.string.pornhoarder_account_signed_out_title),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
        )
        Text(
            text = message ?: stringResource(R.string.pornhoarder_account_signed_out_desc),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Button(
            onClick = { onOpen(PornHoarderLoginMode.LOGIN) },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(stringResource(R.string.pornhoarder_account_sign_in))
        }
        OutlinedButton(
            onClick = { onOpen(PornHoarderLoginMode.SIGNUP) },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(Icons.Default.PersonAdd, contentDescription = null)
            Text(
                text = stringResource(R.string.pornhoarder_account_sign_up),
                modifier = Modifier.padding(start = 8.dp),
            )
        }
        TextButton(onClick = { onOpen(PornHoarderLoginMode.RESET) }) {
            Text(stringResource(R.string.pornhoarder_account_reset_password))
        }
    }
}

@Composable
private fun SignedInCard(
    onOpenSite: () -> Unit,
    onOpenWatchlist: () -> Unit,
    onSignOut: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.AccountCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(40.dp),
                )
                Column {
                    Text(
                        text = stringResource(R.string.pornhoarder_account_signed_in),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = stringResource(R.string.pornhoarder_account_signed_in_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Text(
                text = stringResource(R.string.pornhoarder_account_signed_in_note),
                style = MaterialTheme.typography.bodySmall,
            )
            OutlinedButton(
                onClick = onOpenSite,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Default.OpenInBrowser, contentDescription = null)
                Text(
                    text = stringResource(R.string.pornhoarder_account_open_site),
                    modifier = Modifier.padding(start = 8.dp),
                )
            }
            OutlinedButton(
                onClick = onOpenWatchlist,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Default.OpenInBrowser, contentDescription = null)
                Text(
                    text = stringResource(R.string.pornhoarder_account_open_watchlist),
                    modifier = Modifier.padding(start = 8.dp),
                )
            }
            OutlinedButton(
                onClick = onSignOut,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                Text(
                    text = stringResource(R.string.pornhoarder_account_sign_out),
                    modifier = Modifier.padding(start = 8.dp),
                )
            }
        }
    }
}