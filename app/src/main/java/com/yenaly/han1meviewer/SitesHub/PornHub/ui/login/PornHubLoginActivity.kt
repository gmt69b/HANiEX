package com.yenaly.han1meviewer.SitesHub.PornHub.ui.login

import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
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
import android.widget.Toast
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
import androidx.compose.material3.TextButton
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
import com.yenaly.han1meviewer.DESKTOP_USER_AGENT
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SitesHub.PornHub.common.PornHubAuth
import com.yenaly.han1meviewer.SitesHub.PornHub.common.PornHubConstants
import com.yenaly.han1meviewer.base.AppLocale
import com.yenaly.han1meviewer.ui.component.appbar.HanimeScaffold
import com.yenaly.han1meviewer.ui.theme.HanimeTheme
import dagger.hilt.android.AndroidEntryPoint

/**
 * Signs in on Pornhub's own login page. Once the site sets its login cookie, the cookies are
 * copied to [PornHubAuth] and the screen closes. The last successful login is filled in again
 * next time unless auto-fill is turned off in settings.
 */
@AndroidEntryPoint
class PornHubLoginActivity : AppCompatActivity() {

    companion object {
        fun intent(context: Context): Intent = Intent(context, PornHubLoginActivity::class.java)
    }

    private val progressState = mutableIntStateOf(0)
    private var finished = false
    private val autofill = WebLoginAutofill("pornhub") { host ->
        val site = PornHubConstants.BASE_URL.toHttpUrlOrNull()?.host
        site != null && (host == site || host.endsWith(".$site") || site.endsWith(".$host"))
    }

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLocale.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val composeView = ComposeView(this)
        setContentView(composeView)
        composeView.setContent {
            HanimeTheme {
                PornHubLoginScreen(
                    progress = progressState.intValue,
                    onClose = { finish() },
                    onDone = { tryFinish(manual = true) },
                    webViewFactory = { createWebView() },
                )
            }
        }
    }

    private fun currentCookieHeader(): String =
        CookieManager.getInstance().getCookie(PornHubConstants.BASE_URL).orEmpty()

    /** Completes sign-in if the site's login cookie is present; returns whether it did. */
    private fun tryFinish(manual: Boolean = false): Boolean {
        if (finished) return true
        val header = currentCookieHeader()
        if (!PornHubAuth.hasLoginCookie(header)) {
            if (manual) {
                Toast.makeText(this, R.string.pornhub_login_not_detected, Toast.LENGTH_LONG).show()
            }
            return false
        }
        finished = true
        autofill.commit()
        CookieManager.getInstance().flush()
        PornHubAuth.onWebLoginFinished(header)
        setResult(Activity.RESULT_OK)
        finish()
        return true
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun createWebView(): WebView = WebView(this).apply {
        val wv = this
        settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            javaScriptCanOpenWindowsAutomatically = true
            userAgentString = DESKTOP_USER_AGENT
        }
        CookieManager.getInstance().apply {
            setAcceptCookie(true)
            setAcceptThirdPartyCookies(wv, true)
            // Skip the age notice so the login form is what loads.
            PornHubConstants.GATE_COOKIES.forEach { (name, value) ->
                setCookie(PornHubConstants.BASE_URL, "$name=$value; Path=/")
            }
            flush()
        }
        webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(
                view: WebView?,
                request: WebResourceRequest?,
            ): Boolean = false

            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                if (!tryFinish()) autofill.onPageFinished(view, url)
            }
        }
        webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                progressState.intValue = newProgress
            }
        }
        autofill.install(this)
        loadUrl(PornHubConstants.loginUrl())
    }
}

@Composable
private fun PornHubLoginScreen(
    progress: Int,
    onClose: () -> Unit,
    onDone: () -> Unit,
    webViewFactory: () -> WebView,
) {
    HanimeScaffold(
        title = stringResource(R.string.pornhub_sign_in),
        onBack = onClose,
        actions = {
            TextButton(onClick = onDone) { Text(stringResource(R.string.pornhub_login_done)) }
        },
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
                    text = stringResource(R.string.pornhub_login_tip),
                    modifier = Modifier.padding(12.dp),
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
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
        { launcher.launch(PornHubLoginActivity.intent(context)) }
    }
}
