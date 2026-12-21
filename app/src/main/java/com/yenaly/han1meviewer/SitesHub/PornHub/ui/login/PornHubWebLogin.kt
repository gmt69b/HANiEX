package com.yenaly.han1meviewer.SitesHub.PornHub.ui.login

import android.webkit.CookieManager
import android.webkit.WebView
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.yenaly.han1meviewer.DESKTOP_USER_AGENT
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SitesHub.PornHub.common.PornHubAuth
import com.yenaly.han1meviewer.SitesHub.PornHub.common.PornHubConstants
import com.yenaly.han1meviewer.ui.activity.SiteLoginActivity
import com.yenaly.han1meviewer.ui.activity.SiteWebLogin
import com.yenaly.han1meviewer.util.autofill.WebLoginAutofill
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

/**
 * Signs in on Pornhub's own login page. Once the site sets its login cookie, the cookies are
 * copied to [PornHubAuth] and the screen closes. The last successful login is filled in again
 * next time unless auto-fill is turned off in settings.
 */
class PornHubWebLogin : SiteWebLogin() {

    override val titleRes = R.string.pornhub_sign_in
    override val tipRes = R.string.pornhub_login_tip
    override val doneLabelRes = R.string.pornhub_login_done
    override val userAgent = DESKTOP_USER_AGENT
    override val startUrl: String get() = PornHubConstants.loginUrl()
    override val autofill = WebLoginAutofill("pornhub") { host ->
        val site = PornHubConstants.BASE_URL.toHttpUrlOrNull()?.host
        site != null && (host == site || host.endsWith(".$site") || site.endsWith(".$host"))
    }

    override fun prepareCookies(cookies: CookieManager) {
        // Skip the age notice so the login form is what loads.
        PornHubConstants.GATE_COOKIES.forEach { (name, value) ->
            cookies.setCookie(PornHubConstants.BASE_URL, "$name=$value; Path=/")
        }
        cookies.flush()
    }

    override fun onPageFinished(view: WebView?, url: String?) {
        if (!tryFinish()) autofill.onPageFinished(view, url)
    }

    override fun onDone() {
        if (!tryFinish()) {
            context?.let {
                Toast.makeText(it, R.string.pornhub_login_not_detected, Toast.LENGTH_LONG).show()
            }
        }
    }

    /** Completes sign-in if the site's login cookie is present; returns whether it did. */
    private fun tryFinish(): Boolean {
        if (isFinished) return true
        val header = CookieManager.getInstance().getCookie(PornHubConstants.BASE_URL).orEmpty()
        if (!PornHubAuth.hasLoginCookie(header)) return false
        complete { PornHubAuth.onWebLoginFinished(header) }
        return true
    }
}

@Composable
fun rememberPornHubLoginLauncher(onFinished: (Boolean) -> Unit = {}): () -> Unit {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        PornHubAuth.reload()
        onFinished(PornHubAuth.isLoggedIn)
    }
    return remember(launcher, context) {
        { launcher.launch(SiteLoginActivity.intent(context, SiteLoginActivity.PORN_HUB)) }
    }
}
