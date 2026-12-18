package com.yenaly.han1meviewer.SitesHub.RouVideo.ui.login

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
import com.yenaly.han1meviewer.base.AppLocale
import com.yenaly.han1meviewer.SitesHub.RouVideo.common.RouVideoConstants
import com.yenaly.han1meviewer.SitesHub.RouVideo.data.remote.RouVideoAuth
import com.yenaly.han1meviewer.SitesHub.RouVideo.data.remote.RouVideoCookieJar
import com.yenaly.han1meviewer.USER_AGENT
import com.yenaly.han1meviewer.ui.component.appbar.HanimeScaffold
import com.yenaly.han1meviewer.ui.theme.HanimeTheme
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class RouVideoLoginActivity : AppCompatActivity() {

    companion object {
        private const val EXTRA_REGISTER = "register"

        fun intent(context: Context, register: Boolean = false): Intent =
            Intent(context, RouVideoLoginActivity::class.java).putExtra(EXTRA_REGISTER, register)
    }

    private val progressState = mutableIntStateOf(0)
    private var finished = false
    private var registerClicked = false
    private val autofill = WebLoginAutofill("rouvideo") { host ->
        host == RouVideoConstants.AUTH_HOST ||
            host == RouVideoConstants.BASE_URL.toHttpUrlOrNull()?.host
    }

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLocale.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        val wantRegister = intent.getBooleanExtra(EXTRA_REGISTER, false)

        val composeView = ComposeView(this)
        setContentView(composeView)
        composeView.setContent {
            HanimeTheme {
                RouVideoLoginScreen(
                    register = wantRegister,
                    progress = progressState.intValue,
                    onClose = { finish() },
                    webViewFactory = { createWebView(wantRegister) },
                )
            }
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun createWebView(wantRegister: Boolean): WebView {
        val baseUrl = RouVideoConstants.BASE_URL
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

                    if (host == RouVideoConstants.AUTH_HOST) {
                        if (!wantRegister) autofill.onPageFinished(view, url)

                        if (wantRegister && !registerClicked && url.contains("openid-connect/auth")) {
                            registerClicked = true
                            view?.evaluateJavascript(CLICK_REGISTER_JS, null)
                        }
                        return
                    }

                    if (siteHost != null && host == siteHost && !finished) {
                        val header = cookies.getCookie(baseUrl).orEmpty()
                        if (header.contains("${RouVideoCookieJar.SESSION_COOKIE}=")) {
                            finished = true
                            if (!wantRegister) autofill.commit()
                            cookies.flush()
                            RouVideoAuth.instance().onWebLoginFinished(header)
                            setResult(Activity.RESULT_OK)
                            finish()
                        }
                    }
                }
            }

            webChromeClient = object : WebChromeClient() {
                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                    progressState.intValue = newProgress
                }
            }

            if (!wantRegister) autofill.install(this)
            loadUrl(RouVideoConstants.signInUrl())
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
private fun RouVideoLoginScreen(
    register: Boolean,
    progress: Int,
    onClose: () -> Unit,
    webViewFactory: () -> WebView,
) {
    HanimeScaffold(
        title = stringResource(
            if (register) R.string.rouvideo_register else R.string.rouvideo_sign_in
        ),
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
                    text = stringResource(R.string.rouvideo_login_tip),
                    modifier = Modifier.padding(12.dp),
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}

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
                launcher.launch(RouVideoLoginActivity.intent(context, register))
            }
        }
    }
}
