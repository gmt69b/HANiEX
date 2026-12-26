package com.yenaly.han1meviewer.ui.screen.setup

import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.view.WindowManager
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.logic.setup.AppLockTimeout
import com.yenaly.han1meviewer.util.ignoreErrors

private const val ALIAS_PREFIX = "com.yenaly.han1meviewer."

private data class AliasOption(val alias: String, val nameRes: Int, val iconRes: Int)

private val aliasOptions = listOf(
    AliasOption("${ALIAS_PREFIX}LauncherAliasDefault", R.string.hanime_app_name, R.drawable.ic_launcher_preview_new),
    AliasOption("${ALIAS_PREFIX}LauncherFakeCalc", R.string.app_name_fake_calc, R.drawable.ic_launcher_preview_calc),
    AliasOption("${ALIAS_PREFIX}LauncherFakeCornhub", R.string.app_name_fake_cornhub, R.drawable.ic_launcher_preview_cornhub),
    AliasOption("${ALIAS_PREFIX}LauncherFakeXxt", R.string.app_name_fake_xxt, R.drawable.ic_launcher_preview_xxt),
)

private enum class LockSupport { SUPPORTED, NO_SCREEN_LOCK, UNSUPPORTED_OS }

private fun lockSupport(context: Context): LockSupport {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return LockSupport.UNSUPPORTED_OS
    val result = BiometricManager.from(context).canAuthenticate(
        BiometricManager.Authenticators.BIOMETRIC_WEAK or BiometricManager.Authenticators.DEVICE_CREDENTIAL
    )
    return if (result == BiometricManager.BIOMETRIC_SUCCESS) LockSupport.SUPPORTED
    else LockSupport.NO_SCREEN_LOCK
}

private fun verifyDeviceAuth(activity: FragmentActivity, onResult: (Boolean) -> Unit) {
    val prompt = BiometricPrompt(
        activity,
        ContextCompat.getMainExecutor(activity),
        object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) =
                onResult(true)

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) =
                onResult(false)
        },
    )
    val info = BiometricPrompt.PromptInfo.Builder()
        .setTitle(activity.getString(R.string.setup_lock_verify_title))
        .setSubtitle(activity.getString(R.string.setup_lock_verify_sub))
        .setAllowedAuthenticators(
            BiometricManager.Authenticators.BIOMETRIC_WEAK or BiometricManager.Authenticators.DEVICE_CREDENTIAL
        )
        .build()
    prompt.authenticate(info)
}

@Composable
fun SecurityStep(vm: SetupViewModel, activity: FragmentActivity, showMessage: (String) -> Unit) {
    val context = LocalContext.current
    val s = vm.security
    val support = remember { lockSupport(context) }
    val lockFailed = stringResource(R.string.setup_lock_verify_failed)
    val shotFailed = stringResource(R.string.setup_shot_failed)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        SetupHeading(
            title = stringResource(R.string.setup_security_title),
            subtitle = stringResource(R.string.setup_security_subtitle),
        )

        SetupLabel(stringResource(R.string.setup_lock_title))
        SetupSwitchRow(
            title = stringResource(R.string.use_lock_screen),
            summary = when (support) {
                LockSupport.SUPPORTED ->
                    stringResource(if (s.appLock) R.string.setup_lock_verified else R.string.setup_lock_sum)
                LockSupport.NO_SCREEN_LOCK -> stringResource(R.string.not_set_sys_lock)
                LockSupport.UNSUPPORTED_OS -> stringResource(R.string.not_compact_lock_screen)
            },
            checked = s.appLock,
            enabled = support == LockSupport.SUPPORTED || s.appLock,
            onCheckedChange = { on ->
                if (!on) {
                    vm.updateSecurity { it.copy(appLock = false) }
                } else {
                    verifyDeviceAuth(activity) { ok ->
                        if (ok) vm.updateSecurity { it.copy(appLock = true) } else showMessage(lockFailed)
                    }
                }
            },
        )
        if (support == LockSupport.NO_SCREEN_LOCK) {
            TextButton(onClick = {
                ignoreErrors { context.startActivity(Intent(Settings.ACTION_SECURITY_SETTINGS)) }
            }) { Text(stringResource(R.string.go_to_settings)) }
        }
        if (s.appLock) {
            Text(
                stringResource(R.string.setup_lock_timeout),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            SetupChoiceChips(
                options = AppLockTimeout.options,
                selected = s.lockTimeoutSeconds,
                onSelect = { v -> vm.updateSecurity { it.copy(lockTimeoutSeconds = v) } },
                label = {
                    when (it) {
                        AppLockTimeout.ON_START_ONLY -> stringResource(R.string.setup_lock_on_start)
                        else -> stringResource(R.string.setup_lock_minutes, it / 60)
                    }
                },
            )
            SetupNote(stringResource(R.string.setup_lock_fallback))
        }

        SetupSpacer(6)
        SetupLabel(stringResource(R.string.setup_shot_title))
        SetupSwitchRow(
            title = stringResource(R.string.hide_app_preview),
            summary = stringResource(R.string.setup_shot_sum),
            checked = s.screenshotProtection,
            onCheckedChange = { on ->
                val flags = activity.window.apply {
                    if (on) addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                    else clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }.attributes.flags
                val active = flags and WindowManager.LayoutParams.FLAG_SECURE != 0
                if (active == on) vm.updateSecurity { it.copy(screenshotProtection = on) }
                else showMessage(shotFailed)
            },
        )
        SetupNote(stringResource(R.string.setup_shot_limits))

        SetupSpacer(6)
        SetupLabel(stringResource(R.string.setup_icon_title))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            aliasOptions.forEach { option ->
                val selected = option.alias == s.launcherAlias
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(
                        if (selected) 1.5.dp else 1.dp,
                        if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .clickable { vm.updateSecurity { it.copy(launcherAlias = option.alias) } },
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Image(
                            painter = painterResource(option.iconRes),
                            contentDescription = null,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(10.dp)),
                        )
                        Text(
                            stringResource(option.nameRes),
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
        SetupNote(stringResource(R.string.setup_icon_note))
    }
}
