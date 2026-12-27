package com.yenaly.han1meviewer.SitesHub.PornHoarder.ui.account

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SitesHub.PornHoarder.common.PornHoarderAuth
import com.yenaly.han1meviewer.SitesHub.PornHoarder.common.PornHoarderConstants
import com.yenaly.han1meviewer.SitesHub.PornHoarder.common.PornHoarderLoginMode
import com.yenaly.han1meviewer.SitesHub.PornHoarder.data.remote.PornHoarderLoginException
import com.yenaly.han1meviewer.SitesHub.PornHoarder.data.remote.PornHoarderRepo
import com.yenaly.han1meviewer.SitesHub.PornHoarder.ui.login.rememberPornHoarderLoginLauncher
import com.yenaly.han1meviewer.ui.component.SiteBackButton
import com.yenaly.han1meviewer.ui.component.SiteTopAppBar
import kotlinx.coroutines.launch

@Composable
fun PornHoarderAccountScreen(
    onBack: () -> Unit,
    onOpenWatchlist: () -> Unit = {},
    onOpenFavourites: () -> Unit = {},
    onOpenSubscriptions: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onOpenProfile: () -> Unit = {},
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val loggedIn by PornHoarderAuth.loggedIn.collectAsStateWithLifecycle()
    val signedInUsername by PornHoarderAuth.username.collectAsStateWithLifecycle()
    val launchLogin = rememberPornHoarderLoginLauncher { signedIn ->
        if (signedIn) PornHoarderAuth.reload()
    }
    var checking by remember { mutableStateOf(true) }
    var message by remember { mutableStateOf<String?>(null) }
    var signingOut by remember { mutableStateOf(false) }

    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var captchaToken by remember { mutableStateOf("") }
    var captchaKey by remember { mutableIntStateOf(0) }
    var loggingIn by remember { mutableStateOf(false) }
    var loginError by remember { mutableStateOf<String?>(null) }

    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val expiredText = stringResource(R.string.pornhoarder_account_session_expired)
    val checkingText = stringResource(R.string.pornhoarder_account_checking)
    val loginFailedText = stringResource(R.string.pornhoarder_account_login_error)
    val captchaFailedText = stringResource(R.string.pornhoarder_account_captcha_error)
    val networkText = stringResource(R.string.pornhoarder_account_login_network)
    val credentialsText = stringResource(R.string.pornhoarder_account_credentials_required)
    val captchaRequiredText = stringResource(R.string.pornhoarder_account_captcha_required)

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
        if (loggedIn) {
            loginError = null
            password = ""
            captchaToken = ""
            refresh()
        }
    }

    fun submitLogin() {
        if (loggingIn) return
        val name = username.trim()
        val pass = password
        val token = captchaToken.trim()
        when {
            name.isBlank() || pass.isBlank() -> {
                loginError = credentialsText
                return
            }

            token.isBlank() -> {
                loginError = captchaRequiredText
                return
            }
        }
        loggingIn = true
        loginError = null
        message = null
        scope.launch {
            val result = PornHoarderRepo.instance().login(name, pass, token)
            loggingIn = false
            result.onSuccess {
                password = ""
                captchaToken = ""
                captchaKey++
                PornHoarderAuth.reload()
            }.onFailure { error ->
                val raw = error.message.orEmpty()
                loginError = when {
                    raw.contains("captcha", ignoreCase = true) -> captchaFailedText
                    raw.contains("password", ignoreCase = true) ||
                        raw.contains("username", ignoreCase = true) ||
                        raw.contains("invalid", ignoreCase = true) ||
                        raw.contains("sign in failed", ignoreCase = true) -> loginFailedText

                    error is PornHoarderLoginException -> raw.ifBlank { loginFailedText }
                    else -> networkText
                }
                captchaToken = ""
                captchaKey++
            }
        }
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
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when {
                checking -> CheckingCard(text = checkingText)

                !loggedIn -> SignInForm(
                    username = username,
                    onUsernameChange = { username = it },
                    password = password,
                    onPasswordChange = { password = it },
                    captchaToken = captchaToken,
                    onCaptchaToken = { token ->
                        captchaToken = token
                        if (token.isNotBlank()) loginError = null
                    },
                    onCaptchaError = { loginError = captchaFailedText },
                    captchaKey = captchaKey,
                    onReloadCaptcha = {
                        captchaToken = ""
                        captchaKey++
                        loginError = null
                    },
                    dark = dark,
                    loggingIn = loggingIn,
                    loginError = loginError,
                    message = message,
                    onSubmit = { submitLogin() },
                    onSignUp = { launchLogin(PornHoarderLoginMode.SIGNUP) },
                    onReset = { launchLogin(PornHoarderLoginMode.RESET) },
                    onWebsiteLogin = { launchLogin(PornHoarderLoginMode.LOGIN) },
                )

                else -> SignedInCard(
                    username = signedInUsername,
                    signingOut = signingOut,
                    onOpenSite = {
                        val uri = Uri.parse(PornHoarderConstants.BASE_URL)
                        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, uri)) }
                    },
                    onOpenWatchlist = onOpenWatchlist,
                    onOpenFavourites = onOpenFavourites,
                    onOpenSubscriptions = onOpenSubscriptions,
                    onOpenSettings = onOpenSettings,
                    onOpenProfile = onOpenProfile,
                    onSignOut = {
                        if (!signingOut) {
                            signingOut = true
                            scope.launch {
                                PornHoarderRepo.instance().logout()
                                signingOut = false
                                message = null
                                loginError = null
                                captchaToken = ""
                                captchaKey++
                            }
                        }
                    },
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
private fun SignInForm(
    username: String,
    onUsernameChange: (String) -> Unit,
    password: String,
    onPasswordChange: (String) -> Unit,
    captchaToken: String,
    onCaptchaToken: (String) -> Unit,
    onCaptchaError: () -> Unit,
    captchaKey: Int,
    onReloadCaptcha: () -> Unit,
    dark: Boolean,
    loggingIn: Boolean,
    loginError: String?,
    message: String?,
    onSubmit: () -> Unit,
    onSignUp: () -> Unit,
    onReset: () -> Unit,
    onWebsiteLogin: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(
                imageVector = Icons.Default.AccountCircle,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(40.dp),
            )
            Column {
                Text(
                    text = stringResource(R.string.pornhoarder_account_sign_in),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = stringResource(R.string.pornhoarder_account_signed_out_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        OutlinedTextField(
            value = username,
            onValueChange = onUsernameChange,
            label = { Text(stringResource(R.string.pornhoarder_account_username)) },
            singleLine = true,
            enabled = !loggingIn,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Text,
                imeAction = ImeAction.Next,
            ),
            modifier = Modifier.fillMaxWidth(),
        )

        OutlinedTextField(
            value = password,
            onValueChange = onPasswordChange,
            label = { Text(stringResource(R.string.pornhoarder_account_password)) },
            singleLine = true,
            enabled = !loggingIn,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Password,
                imeAction = ImeAction.Done,
            ),
            keyboardActions = KeyboardActions(onDone = { onSubmit() }),
            modifier = Modifier.fillMaxWidth(),
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.pornhoarder_account_captcha),
                    style = MaterialTheme.typography.titleSmall,
                )
                Text(
                    text = stringResource(R.string.pornhoarder_account_captcha_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            TextButton(onClick = onReloadCaptcha, enabled = !loggingIn) {
                Text(stringResource(R.string.pornhoarder_account_captcha_reload))
            }
        }

        PornHoarderCaptcha(
            onToken = onCaptchaToken,
            onError = onCaptchaError,
            resetKey = captchaKey,
            dark = dark,
            solved = captchaToken.isNotBlank(),
        )

        loginError?.let { error ->
            Text(
                text = error,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        message?.let { text ->
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        Button(
            onClick = onSubmit,
            enabled = !loggingIn && username.isNotBlank() && password.isNotBlank() && captchaToken.isNotBlank(),
            modifier = Modifier.fillMaxWidth(),
        ) {
            if (loggingIn) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onPrimary,
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                stringResource(
                    if (loggingIn) R.string.pornhoarder_account_signing_in
                    else R.string.pornhoarder_account_sign_in
                )
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            TextButton(onClick = onSignUp, enabled = !loggingIn) {
                Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.pornhoarder_account_sign_up))
            }
            TextButton(onClick = onReset, enabled = !loggingIn) {
                Text(stringResource(R.string.pornhoarder_account_reset_password))
            }
        }

        TextButton(
            onClick = onWebsiteLogin,
            enabled = !loggingIn,
            modifier = Modifier.align(Alignment.CenterHorizontally),
        ) {
            Text(stringResource(R.string.pornhoarder_account_website_login))
        }
    }
}

@Composable
private fun SignedInCard(
    username: String,
    signingOut: Boolean,
    onOpenSite: () -> Unit,
    onOpenWatchlist: () -> Unit,
    onOpenFavourites: () -> Unit,
    onOpenSubscriptions: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenProfile: () -> Unit,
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
                        text = if (username.isNotBlank()) {
                            stringResource(R.string.pornhoarder_account_signed_in_as, username)
                        } else {
                            stringResource(R.string.pornhoarder_account_signed_in)
                        },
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
                onClick = onOpenFavourites,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Default.Favorite, contentDescription = null)
                Text(
                    text = stringResource(R.string.pornhoarder_favourite_videos),
                    modifier = Modifier.padding(start = 8.dp),
                )
            }
            OutlinedButton(
                onClick = onOpenSubscriptions,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Default.Star, contentDescription = null)
                Text(
                    text = stringResource(R.string.pornhoarder_subscriptions),
                    modifier = Modifier.padding(start = 8.dp),
                )
            }
            OutlinedButton(
                onClick = onOpenSettings,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Default.Settings, contentDescription = null)
                Text(
                    text = stringResource(R.string.pornhoarder_account_settings),
                    modifier = Modifier.padding(start = 8.dp),
                )
            }
            if (username.isNotBlank()) {
                OutlinedButton(
                    onClick = onOpenProfile,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Default.Person, contentDescription = null)
                    Text(
                        text = stringResource(R.string.pornhoarder_account_profile),
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }
            }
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
                onClick = onSignOut,
                enabled = !signingOut,
                modifier = Modifier.fillMaxWidth(),
            ) {
                if (signingOut) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                } else {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                }
                Text(
                    text = stringResource(R.string.pornhoarder_account_sign_out),
                    modifier = Modifier.padding(start = if (signingOut) 0.dp else 8.dp),
                )
            }
        }
    }
}