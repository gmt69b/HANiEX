package com.yenaly.han1meviewer.SitesHub.RouVideo.ui.login

import android.webkit.CookieManager
import android.webkit.WebView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SitesHub.RouVideo.common.RouVideoConstants
import com.yenaly.han1meviewer.SitesHub.RouVideo.data.remote.RouVideoAuth
import com.yenaly.han1meviewer.SitesHub.RouVideo.data.remote.RouVideoCookieJar
import com.yenaly.han1meviewer.ui.activity.SiteLoginActivity
import com.yenaly.han1meviewer.ui.activity.SiteWebLogin
import com.yenaly.han1meviewer.util.autofill.WebLoginAutofill
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

class RouVideoWebLogin(mode: String?) : SiteWebLogin() {

    private val register = mode.toBoolean()
    private var registerClicked = false
    private val siteHost = RouVideoConstants.BASE_URL.toHttpUrlOrNull()?.host

    override val titleRes = if (register) R.string.rouvideo_register else R.string.rouvideo_sign_in
    override val tipRes = R.string.rouvideo_login_tip
    override val startUrl: String get() = RouVideoConstants.signInUrl()
    override val useAutofill = !register
    override val autofill = WebLoginAutofill("rouvideo") { host ->
        host == RouVideoConstants.AUTH_HOST || host == siteHost
    }

    override fun onPageFinished(view: WebView?, url: String?) {
        val host = url?.toHttpUrlOrNull()?.host ?: return

        if (host == RouVideoConstants.AUTH_HOST) {
            if (!register) autofill.onPageFinished(view, url)

            if (register && !registerClicked && url.contains("openid-connect/auth")) {
                registerClicked = true
                view?.evaluateJavascript(CLICK_REGISTER_JS, null)
            }
            return
        }

        if (siteHost != null && host == siteHost && !isFinished) {
            val header = CookieManager.getInstance().getCookie(RouVideoConstants.BASE_URL).orEmpty()
            if (header.contains("${RouVideoCookieJar.SESSION_COOKIE}=")) {
                complete { RouVideoAuth.instance().onWebLoginFinished(header) }
            }
        }
    }
}

private const val CLICK_REGISTER_JS = """
(function () {
  var link = document.querySelector('a[href*="login-actions/registration"]')
          || document.querySelector('#kc-registration a');
  if (link) { link.click(); return true; }
  return false;
})();
"""


@Composable
fun rememberRouVideoLoginLauncher(onFinished: (Boolean) -> Unit = {}): (register: Boolean) -> Unit {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        RouVideoAuth.instance().reload()
        onFinished(RouVideoAuth.instance().isLoggedIn)
    }
    // A double tap used to open two login screens (and then two logins racing each other).
    val lastLaunch = remember { longArrayOf(0L) }
    return remember(launcher, context) {
        { register: Boolean ->
            val now = android.os.SystemClock.elapsedRealtime()
            if (now - lastLaunch[0] >= 1500L) {
                lastLaunch[0] = now
                launcher.launch(SiteLoginActivity.intent(context, SiteLoginActivity.ROU_VIDEO, register.toString()))
            }
        }
    }
}
