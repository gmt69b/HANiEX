package com.yenaly.han1meviewer.SitesHub.HentaiMama.ui.login

import com.yenaly.han1meviewer.util.autofill.WebLoginAutofill
import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SitesHub.HentaiMama.data.model.HentaiMamaLoginMode
import com.yenaly.han1meviewer.SitesHub.HentaiMama.data.remote.HentaiMamaAuth
import com.yenaly.han1meviewer.SitesHub.HentaiMama.data.remote.HentaiMamaCookieJar
import com.yenaly.han1meviewer.SitesHub.HentaiMama.data.remote.HentaiMamaNetwork
import com.yenaly.han1meviewer.USER_AGENT
import com.yenaly.han1meviewer.base.AppLocale
import com.yenaly.han1meviewer.ui.component.appbar.HanimeScaffold
import com.yenaly.han1meviewer.ui.theme.HanimeTheme
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class HentaiMamaLoginActivity : AppCompatActivity() {

    companion object {
        private const val EXTRA_MODE = "mode"

        fun intent(context: Context, mode: HentaiMamaLoginMode = HentaiMamaLoginMode.LOGIN): Intent =
            Intent(context, HentaiMamaLoginActivity::class.java).putExtra(EXTRA_MODE, mode.name)

        fun urlFor(mode: HentaiMamaLoginMode): String {
            val base = HentaiMamaNetwork.get().baseUrl.trimEnd('/')
            return if (mode == HentaiMamaLoginMode.ACCOUNT) "$base/my-account/#settings"
            else "$base/my-account/?action=${mode.action}"
        }
    }

    private val progressState = mutableIntStateOf(0)
    private var finished = false
    private val autofill = WebLoginAutofill("hentaimama") { host ->
        host == HentaiMamaNetwork.get().baseUrl.toHttpUrlOrNull()?.host
    }

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLocale.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        val mode = runCatching {
            HentaiMamaLoginMode.valueOf(intent.getStringExtra(EXTRA_MODE).orEmpty())
        }.getOrDefault(HentaiMamaLoginMode.LOGIN)

        val composeView = ComposeView(this)
        setContentView(composeView)
        composeView.setContent {
            HanimeTheme {
                HentaiMamaLoginScreen(
                    mode = mode,
                    progress = progressState.intValue,
                    onClose = { finish() },
                    webViewFactory = { createWebView(mode) },
                )
            }
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun createWebView(mode: HentaiMamaLoginMode): WebView {
        val baseUrl = HentaiMamaNetwork.get().baseUrl
        val siteHost = baseUrl.toHttpUrlOrNull()?.host
        return WebView(this).apply {
            val wv = this
            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                javaScriptCanOpenWindowsAutomatically = true
                userAgentString = USER_AGENT
            }
            val cookies = CookieManager.getInstance().apply {
                setAcceptCookie(true)
                setAcceptThirdPartyCookies(wv, true)
            }

            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(
                    view: WebView?,
                    request: WebResourceRequest?,
                ): Boolean = false

                override fun onPageFinished(view: WebView?, url: String?) {
                    super.onPageFinished(view, url)
                    val host = url?.toHttpUrlOrNull()?.host ?: return
                    if (mode == HentaiMamaLoginMode.LOGIN) autofill.onPageFinished(view, url)
                    if (mode == HentaiMamaLoginMode.ACCOUNT || siteHost == null || host != siteHost || finished) return
                    val header = cookies.getCookie(baseUrl).orEmpty()
                    if (header.contains(HentaiMamaCookieJar.SESSION_COOKIE_PREFIX)) {
                        finished = true
                        if (mode == HentaiMamaLoginMode.LOGIN) autofill.commit()
                        cookies.flush()
                        HentaiMamaAuth.instance().onWebLoginFinished(header)
                        setResult(Activity.RESULT_OK)
                        finish()
                    }
                }
            }

            webChromeClient = object : WebChromeClient() {
                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                    progressState.intValue = newProgress
                }
            }

            if (mode == HentaiMamaLoginMode.LOGIN) autofill.install(this)
            loadUrl(urlFor(mode))
        }
    }
}

@Composable
private fun HentaiMamaLoginScreen(
    mode: HentaiMamaLoginMode,
    progress: Int,
    onClose: () -> Unit,
    webViewFactory: () -> WebView,
) {
    val titleRes = when (mode) {
        HentaiMamaLoginMode.LOGIN -> R.string.hm_acc_sign_in
        HentaiMamaLoginMode.SIGN_UP -> R.string.hm_acc_sign_up
        HentaiMamaLoginMode.FORGOT_PASSWORD -> R.string.hm_acc_forgot_password
        HentaiMamaLoginMode.ACCOUNT -> R.string.hm_acc_manage_on_site
    }
    val tipRes = when (mode) {
        HentaiMamaLoginMode.FORGOT_PASSWORD -> R.string.hm_acc_forgot_tip
        HentaiMamaLoginMode.SIGN_UP -> R.string.hm_acc_signup_tip
        HentaiMamaLoginMode.LOGIN -> R.string.hm_acc_login_tip
        HentaiMamaLoginMode.ACCOUNT -> R.string.hm_acc_manage_tip
    }
    HanimeScaffold(
        title = stringResource(titleRes),
        onBack = onClose,
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            AndroidView(
                factory = { webViewFactory() },
                modifier = Modifier.fillMaxSize(),
            )
            if (progress in 1..99) {
                LinearProgressIndicator(
                    progress = { progress / 100f },
                    modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter),
                    strokeCap = StrokeCap.Round,
                )
            }
            Card(
                modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                ),
            ) {
                Text(
                    text = stringResource(tipRes),
                    modifier = Modifier.padding(12.dp),
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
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
                launcher.launch(HentaiMamaLoginActivity.intent(context, mode))
            }
        }
    }
}
