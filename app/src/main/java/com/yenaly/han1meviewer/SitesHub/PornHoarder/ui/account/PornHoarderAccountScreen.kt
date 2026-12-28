package com.yenaly.han1meviewer.SitesHub.PornHoarder.ui.account

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Subscriptions
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedSecureTextField
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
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
import com.yenaly.han1meviewer.ui.component.SiteIconBadge
import com.yenaly.han1meviewer.ui.component.SiteTopAppBar
import com.yenaly.han1meviewer.ui.component.text.rememberSyncedTextFieldState
import com.yenaly.han1meviewer.util.autofill.LoginAutofill
import kotlinx.coroutines.launch

private const val AUTOFILL_KEY = "pornhoarder"

private data class PornHoarderAccountRow(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val onClick: () -> Unit,
)

@OptIn(ExperimentalMaterial3Api::class)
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
    val keyboard = LocalSoftwareKeyboardController.current
    val loggedIn by PornHoarderAuth.loggedIn.collectAsStateWithLifecycle()
    val signedInUsername by PornHoarderAuth.username.collectAsStateWithLifecycle()
    val launchLogin = rememberPornHoarderLoginLauncher { signedIn ->
        if (signedIn) PornHoarderAuth.reload()
    }
    var message by remember { mutableStateOf<String?>(null) }
    var signingOut by remember { mutableStateOf(false) }

    var username by remember { mutableStateOf(LoginAutofill.username(AUTOFILL_KEY)) }
    var password by remember { mutableStateOf(LoginAutofill.password(AUTOFILL_KEY)) }
    var passwordVisible by remember { mutableStateOf(false) }
    var captchaToken by remember { mutableStateOf("") }
    var captchaKey by remember { mutableIntStateOf(0) }
    var loggingIn by remember { mutableStateOf(false) }
    var loginError by remember { mutableStateOf<String?>(null) }

    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val expiredText = stringResource(R.string.pornhoarder_account_session_expired)
    val loginFailedText = stringResource(R.string.pornhoarder_account_login_error)
    val captchaFailedText = stringResource(R.string.pornhoarder_account_captcha_error)
    val networkText = stringResource(R.string.pornhoarder_account_login_network)
    val credentialsText = stringResource(R.string.pornhoarder_account_credentials_required)
    val captchaRequiredText = stringResource(R.string.pornhoarder_account_captcha_required)

    suspend fun refresh() {
        if (!PornHoarderAuth.hasSavedSession) {
            PornHoarderAuth.reload()
            message = null
            return
        }
        // Verify a cached session in the background without a blocking "checking" screen:
        // the form stays usable and a valid session flips to the signed-in state when the
        // bounded probe completes. The probe has its own timeout + call timeout.
        val ok = runCatching {
            kotlinx.coroutines.withTimeoutOrNull(12_000L) {
                PornHoarderAuth.checkSession()
            }
        }.getOrNull()
        when (ok) {
            false -> {
                PornHoarderAuth.reload()
                message = expiredText
            }

            true -> message = null
            // null: transient network/challenge result. Keep the saved session untouched.
            else -> Unit
        }
    }

    LaunchedEffect(Unit) {
        refresh()
    }

    LaunchedEffect(loggedIn) {
        if (loggedIn) {
            loginError = null
            password = ""
            passwordVisible = false
            captchaToken = ""
            captchaKey++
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
        keyboard?.hide()
        loggingIn = true
        loginError = null
        message = null
        scope.launch {
            val result = PornHoarderRepo.instance().login(name, pass, token)
            loggingIn = false
            result.onSuccess {
                LoginAutofill.save(AUTOFILL_KEY, name, pass)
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
            if (!loggedIn) {
                SignInForm(
                    username = username,
                    onUsernameChange = {
                        username = it
                        loginError = null
                    },
                    password = password,
                    onPasswordChange = {
                        password = it
                        loginError = null
                    },
                    passwordVisible = passwordVisible,
                    onTogglePasswordVisible = { passwordVisible = !passwordVisible },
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
            } else {
                SignedInContent(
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
                                password = ""
                                passwordVisible = false
                                captchaToken = ""
                                captchaKey++
                                LoginAutofill.clear(AUTOFILL_KEY)
                            }
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun AuthBanner(text: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.errorContainer,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = Icons.Default.ErrorOutline,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SignInForm(
    username: String,
    onUsernameChange: (String) -> Unit,
    password: String,
    onPasswordChange: (String) -> Unit,
    passwordVisible: Boolean,
    onTogglePasswordVisible: () -> Unit,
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
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer,
            ),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Image(
                    painter = painterResource(R.drawable.s_switch_pornhoarder),
                    contentDescription = null,
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(14.dp)),
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "PornHoarder",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    Text(
                        text = stringResource(R.string.pornhoarder_tagline),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = stringResource(R.string.pornhoarder_account_login_heading),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = stringResource(R.string.pornhoarder_account_login_desc),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        message?.let { text -> AuthBanner(text) }

        OutlinedTextField(
            state = rememberSyncedTextFieldState(username, onUsernameChange),
            label = { Text(stringResource(R.string.pornhoarder_account_username)) },
            lineLimits = TextFieldLineLimits.SingleLine,
            enabled = !loggingIn,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Text,
                imeAction = ImeAction.Next,
            ),
            modifier = Modifier.fillMaxWidth(),
        )

        OutlinedSecureTextField(
            state = rememberSyncedTextFieldState(password, onPasswordChange),
            label = { Text(stringResource(R.string.pornhoarder_account_password)) },
            enabled = !loggingIn,
            textObfuscationMode = if (passwordVisible) {
                TextObfuscationMode.Visible
            } else {
                TextObfuscationMode.Hidden
            },
            trailingIcon = {
                IconButton(onClick = onTogglePasswordVisible) {
                    Icon(
                        imageVector = if (passwordVisible) {
                            Icons.Filled.VisibilityOff
                        } else {
                            Icons.Filled.Visibility
                        },
                        contentDescription = stringResource(
                            if (passwordVisible) R.string.pornhoarder_hide_password
                            else R.string.pornhoarder_show_password,
                        ),
                    )
                }
            },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Password,
                imeAction = ImeAction.Done,
            ),
            onKeyboardAction = { onSubmit() },
            modifier = Modifier.fillMaxWidth(),
        )

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            ),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.pornhoarder_account_captcha),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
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
            }
        }

        loginError?.let { error -> AuthBanner(error) }

        Button(
            onClick = onSubmit,
            enabled = !loggingIn && username.isNotBlank() && password.isNotBlank() && captchaToken.isNotBlank(),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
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
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            TextButton(
                onClick = onSignUp,
                enabled = !loggingIn,
                modifier = Modifier.weight(1f),
            ) {
                Icon(
                    imageVector = Icons.Default.PersonAdd,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.pornhoarder_account_sign_up),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            TextButton(
                onClick = onReset,
                enabled = !loggingIn,
                modifier = Modifier.weight(1f),
            ) {
                Text(
                    text = stringResource(R.string.pornhoarder_account_reset_password),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        TextButton(
            onClick = onWebsiteLogin,
            enabled = !loggingIn,
            modifier = Modifier.align(Alignment.CenterHorizontally),
        ) {
            Icon(
                imageVector = Icons.Default.OpenInBrowser,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = stringResource(R.string.pornhoarder_account_website_login),
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun SignedInContent(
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
    val host = PornHoarderConstants.hostOf(PornHoarderConstants.BASE_URL)
        .ifBlank { "ww8.pornhoarder.org" }
    val rows = buildList {
        if (username.isNotBlank()) {
            add(
                PornHoarderAccountRow(
                    title = stringResource(R.string.pornhoarder_account_profile),
                    subtitle = stringResource(R.string.pornhoarder_account_profile_summary),
                    icon = Icons.Default.Person,
                    onClick = onOpenProfile,
                )
            )
        }
        add(
            PornHoarderAccountRow(
                title = stringResource(R.string.pornhoarder_account_open_watchlist),
                subtitle = stringResource(R.string.pornhoarder_account_watchlist_summary),
                icon = Icons.Default.Bookmark,
                onClick = onOpenWatchlist,
            )
        )
        add(
            PornHoarderAccountRow(
                title = stringResource(R.string.pornhoarder_favourite_videos),
                subtitle = stringResource(R.string.pornhoarder_account_favourites_summary),
                icon = Icons.Default.Favorite,
                onClick = onOpenFavourites,
            )
        )
        add(
            PornHoarderAccountRow(
                title = stringResource(R.string.pornhoarder_subscriptions),
                subtitle = stringResource(R.string.pornhoarder_subscriptions_feed_hint),
                icon = Icons.Default.Subscriptions,
                onClick = onOpenSubscriptions,
            )
        )
        add(
            PornHoarderAccountRow(
                title = stringResource(R.string.pornhoarder_account_settings),
                subtitle = stringResource(R.string.pornhoarder_account_settings_summary),
                icon = Icons.Default.Settings,
                onClick = onOpenSettings,
            )
        )
        add(
            PornHoarderAccountRow(
                title = stringResource(R.string.pornhoarder_account_open_site),
                subtitle = stringResource(R.string.pornhoarder_account_open_site_summary),
                icon = Icons.Default.OpenInBrowser,
                onClick = onOpenSite,
            )
        )
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 4.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(60.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center,
                ) {
                    val initial = username.trim().firstOrNull()?.uppercase().orEmpty()
                    if (initial.isNotBlank()) {
                        Text(
                            text = initial,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(30.dp),
                        )
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = username.ifBlank { stringResource(R.string.pornhoarder_account_signed_in) },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = stringResource(R.string.pornhoarder_account_signed_in_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                    )
                    Text(
                        text = host,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.72f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        rows.forEach { row -> AccountRowItem(row) }

        OutlinedButton(
            onClick = onSignOut,
            enabled = !signingOut,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
        ) {
            if (signingOut) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                )
            } else {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Logout,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                stringResource(
                    if (signingOut) R.string.pornhoarder_account_signing_out
                    else R.string.pornhoarder_account_sign_out
                )
            )
        }
    }
}

@Composable
private fun AccountRowItem(row: PornHoarderAccountRow) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = row.onClick),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            SiteIconBadge(imageVector = row.icon)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = row.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = row.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
