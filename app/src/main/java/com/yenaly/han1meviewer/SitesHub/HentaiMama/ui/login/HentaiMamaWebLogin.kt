package com.yenaly.han1meviewer.SitesHub.HentaiMama.ui.login

import android.webkit.CookieManager
import android.webkit.WebView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SitesHub.HentaiMama.data.model.HentaiMamaLoginMode
import com.yenaly.han1meviewer.SitesHub.HentaiMama.data.remote.HentaiMamaAuth
import com.yenaly.han1meviewer.SitesHub.HentaiMama.data.remote.HentaiMamaCookieJar
import com.yenaly.han1meviewer.SitesHub.HentaiMama.data.remote.HentaiMamaNetwork
import com.yenaly.han1meviewer.ui.activity.SiteLoginActivity
import com.yenaly.han1meviewer.ui.activity.SiteWebLogin
import com.yenaly.han1meviewer.util.autofill.WebLoginAutofill
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

class HentaiMamaWebLogin(modeName: String?) : SiteWebLogin() {

    private val mode = runCatching {
        HentaiMamaLoginMode.valueOf(modeName.orEmpty())
    }.getOrDefault(HentaiMamaLoginMode.LOGIN)
    private val baseUrl = HentaiMamaNetwork.get().baseUrl
    private val siteHost = baseUrl.toHttpUrlOrNull()?.host

    override val titleRes = when (mode) {
        HentaiMamaLoginMode.LOGIN -> R.string.hm_acc_sign_in
        HentaiMamaLoginMode.SIGN_UP -> R.string.hm_acc_sign_up
        HentaiMamaLoginMode.FORGOT_PASSWORD -> R.string.hm_acc_forgot_password
        HentaiMamaLoginMode.ACCOUNT -> R.string.hm_acc_manage_on_site
    }
    override val tipRes = when (mode) {
        HentaiMamaLoginMode.FORGOT_PASSWORD -> R.string.hm_acc_forgot_tip
        HentaiMamaLoginMode.SIGN_UP -> R.string.hm_acc_signup_tip
        HentaiMamaLoginMode.LOGIN -> R.string.hm_acc_login_tip
        HentaiMamaLoginMode.ACCOUNT -> R.string.hm_acc_manage_tip
    }
    override val startUrl: String = baseUrl.trimEnd('/').let { base ->
        if (mode == HentaiMamaLoginMode.ACCOUNT) "$base/my-account/#settings"
        else "$base/my-account/?action=${mode.action}"
    }
    override val useAutofill = mode == HentaiMamaLoginMode.LOGIN
    override val autofill = WebLoginAutofill("hentaimama") { host -> host == siteHost }

    override fun onPageFinished(view: WebView?, url: String?) {
        val host = url?.toHttpUrlOrNull()?.host ?: return
        if (useAutofill) autofill.onPageFinished(view, url)
        if (mode == HentaiMamaLoginMode.ACCOUNT || siteHost == null || host != siteHost || isFinished) return
        val header = CookieManager.getInstance().getCookie(baseUrl).orEmpty()
        if (header.contains(HentaiMamaCookieJar.SESSION_COOKIE_PREFIX)) {
            complete { HentaiMamaAuth.instance().onWebLoginFinished(header) }
        }
    }
}

@Composable
fun rememberHentaiMamaLoginLauncher(
    onFinished: (Boolean) -> Unit = {},
): (HentaiMamaLoginMode) -> Unit {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        HentaiMamaAuth.instance().reload()
        onFinished(HentaiMamaAuth.instance().isLoggedIn)
    }
    // A double tap used to open two login screens (and then two logins racing each other).
    val lastLaunch = remember { longArrayOf(0L) }
    return remember(launcher, context) {
        { mode: HentaiMamaLoginMode ->
            val now = android.os.SystemClock.elapsedRealtime()
            if (now - lastLaunch[0] >= 1500L) {
                lastLaunch[0] = now
                launcher.launch(SiteLoginActivity.intent(context, SiteLoginActivity.HENTAI_MAMA, mode.name))
            }
        }
    }
}
