package com.yenaly.han1meviewer.SitesHub.PornHoarder.ui.login

import android.webkit.CookieManager
import android.webkit.WebView
import android.widget.Toast
import androidx.annotation.StringRes
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SitesHub.PornHoarder.common.PornHoarderAuth
import com.yenaly.han1meviewer.SitesHub.PornHoarder.common.PornHoarderConstants
import com.yenaly.han1meviewer.SitesHub.PornHoarder.common.PornHoarderLoginMode
import com.yenaly.han1meviewer.SitesHub.PornHoarder.data.remote.PornHoarderNetwork
import com.yenaly.han1meviewer.ui.activity.SiteLoginActivity
import com.yenaly.han1meviewer.ui.activity.SiteWebLogin
import com.yenaly.han1meviewer.util.autofill.WebLoginAutofill
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

/**
 * Signs in on PornHoarder's own login page. The page uses hCaptcha, so the challenge has to be
 * solved in the WebView; once `/watchlist/` answers with the account page instead of the login
 * form, the cookies are stored and the screen closes.
 *
 * Sign-up and password reset use the same page with a query flag, which is what
 * [PornHoarderLoginMode] selects.
 */
class PornHoarderWebLogin(modeName: String?) : SiteWebLogin() {

    private val mode = runCatching { PornHoarderLoginMode.valueOf(modeName.orEmpty()) }
        .getOrDefault(PornHoarderLoginMode.LOGIN)
    private val baseUrl = PornHoarderConstants.BASE_URL
    private val siteHost = baseUrl.toHttpUrlOrNull()?.host
    private var currentUrl: String? = null

    // Don't steal an open sign-up/reset page when an account is already signed in; only the
    // login page (or a first-time sign-up) may close itself once the session is detected.
    private val canAutoFinish = mode == PornHoarderLoginMode.LOGIN || !PornHoarderAuth.isLoggedIn

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var checkJob: Job? = null

    override val titleRes = when (mode) {
        PornHoarderLoginMode.SIGNUP -> R.string.pornhoarder_account_sign_up
        PornHoarderLoginMode.RESET -> R.string.pornhoarder_account_reset_password
        PornHoarderLoginMode.LOGIN -> R.string.pornhoarder_account_sign_in
    }

    override val tipRes = when (mode) {
        PornHoarderLoginMode.SIGNUP -> R.string.pornhoarder_account_signup_tip
        PornHoarderLoginMode.RESET -> R.string.pornhoarder_account_reset_tip
        PornHoarderLoginMode.LOGIN -> R.string.pornhoarder_account_login_tip
    }

    override val doneLabelRes = R.string.pornhoarder_login_done

    override val startUrl: String = when (mode) {
        PornHoarderLoginMode.SIGNUP -> "$baseUrl/login/?action=signup"
        PornHoarderLoginMode.RESET -> "$baseUrl/login/?action=reset"
        PornHoarderLoginMode.LOGIN -> "$baseUrl/login/"
    }

    override val autofill = WebLoginAutofill("pornhoarder") { host ->
        val site = siteHost
        site != null && (host == site || host.endsWith(".$site"))
    }

    private fun currentHeader(): String =
        CookieManager.getInstance().getCookie(currentUrl ?: startUrl).orEmpty()

    private fun finishWithSession(wasLoggedIn: Boolean, showFailure: Boolean) {
        checkJob?.cancel()
        checkJob = scope.launch {
            if (PornHoarderAuth.checkSession() == true) {
                if (wasLoggedIn) {
                    // The app already had a valid session; the WebView may be anonymous or hold
                    // older cookies, so keep the saved session instead of overwriting it.
                    complete { }
                } else {
                    val fresh = currentHeader()
                    if (fresh.isNotBlank()) {
                        complete { PornHoarderAuth.onWebLoginFinished(fresh) }
                    } else if (showFailure) {
                        toast(R.string.pornhoarder_account_login_failed)
                    }
                }
            } else if (showFailure) {
                toast(R.string.pornhoarder_account_login_failed)
            }
        }
    }

    override fun onPageFinished(view: WebView?, url: String?) {
        if (isFinished) return
        currentUrl = url
        val header = CookieManager.getInstance().getCookie(url ?: startUrl).orEmpty()
        autofill.onPageFinished(view, url)
        if (header.isBlank()) return
        val wasLoggedIn = PornHoarderAuth.isLoggedIn
        // The WebView now holds the freshest cookies; copy them into the app's jar before probing.
        // When the app already has a session, keep it: the WebView can be anonymous after a
        // process restart, and replacing the saved cookies with those would sign the user out.
        runCatching { PornHoarderNetwork.get().applyBrowserCookies(preferBrowser = !wasLoggedIn) }
        if (canAutoFinish) finishWithSession(wasLoggedIn, showFailure = false)
    }

    override fun onDone() {
        if (isFinished) return
        val header = currentHeader()
        if (header.isBlank()) {
            toast(R.string.pornhoarder_account_login_failed)
            return
        }
        val wasLoggedIn = PornHoarderAuth.isLoggedIn
        runCatching {
            PornHoarderNetwork.get().applyBrowserCookies(preferBrowser = !wasLoggedIn)
        }
        finishWithSession(wasLoggedIn, showFailure = true)
    }

    private fun toast(@StringRes res: Int) {
        context?.let { Toast.makeText(it, res, Toast.LENGTH_LONG).show() }
    }
}

@Composable
fun rememberPornHoarderLoginLauncher(
    onFinished: (Boolean) -> Unit = {},
): (PornHoarderLoginMode) -> Unit {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        PornHoarderAuth.reload()
        onFinished(PornHoarderAuth.isLoggedIn)
    }
    // A double tap used to open two login screens (and then two logins racing each other).
    val lastLaunch = remember { longArrayOf(0L) }
    return remember(launcher, context) {
        { mode: PornHoarderLoginMode ->
            val now = android.os.SystemClock.elapsedRealtime()
            if (now - lastLaunch[0] >= 1500L) {
                lastLaunch[0] = now
                launcher.launch(SiteLoginActivity.intent(context, SiteLoginActivity.PORN_HOARDER, mode.name))
            }
        }
    }
}