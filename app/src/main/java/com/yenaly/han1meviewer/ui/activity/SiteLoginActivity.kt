package com.yenaly.han1meviewer.ui.activity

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
import androidx.activity.enableEdgeToEdge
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.yenaly.han1meviewer.SitesHub.HentaiMama.ui.login.HentaiMamaWebLogin
import com.yenaly.han1meviewer.SitesHub.PornHoarder.ui.login.PornHoarderWebLogin
import com.yenaly.han1meviewer.SitesHub.PornHub.ui.login.PornHubWebLogin
import com.yenaly.han1meviewer.SitesHub.RouVideo.ui.login.RouVideoWebLogin
import com.yenaly.han1meviewer.USER_AGENT
import com.yenaly.han1meviewer.base.AppLocale
import com.yenaly.han1meviewer.ui.component.appbar.HanimeScaffold
import com.yenaly.han1meviewer.ui.theme.HanimeTheme
import com.yenaly.han1meviewer.util.autofill.WebLoginAutofill
import dagger.hilt.android.AndroidEntryPoint

/** What differs between one site's web login and another's. */
abstract class SiteWebLogin {
    abstract val titleRes: Int
    abstract val tipRes: Int
    abstract val startUrl: String
    abstract val autofill: WebLoginAutofill
    open val useAutofill: Boolean = true
    open val userAgent: String = USER_AGENT

    /** Label of an optional top bar button that calls [onDone]. */
    open val doneLabelRes: Int? = null

    private var activity: Activity? = null
    private var finished = false
    protected val isFinished: Boolean get() = finished
    protected val context: Context? get() = activity

    fun attach(activity: Activity) {
        this.activity = activity
    }

    open fun prepareCookies(cookies: CookieManager) = Unit

    abstract fun onPageFinished(view: WebView?, url: String?)

    open fun onDone() = Unit

    /** Saves the session once, reports success and closes the screen. */
    protected fun complete(saveSession: () -> Unit) {
        if (finished) return
        finished = true
        if (useAutofill) autofill.commit()
        CookieManager.getInstance().flush()
        saveSession()
        activity?.setResult(Activity.RESULT_OK)
        activity?.finish()
    }
}

/** The only web login screen. A new site adds a [SiteWebLogin] and a line in [createLogin]. */
@AndroidEntryPoint
class SiteLoginActivity : AppCompatActivity() {

    companion object {
        const val HENTAI_MAMA = "hentaimama"
        const val ROU_VIDEO = "rouvideo"
        const val PORN_HUB = "pornhub"
        const val PORN_HOARDER = "pornhoarder"

        private const val EXTRA_SITE = "login_site"
        private const val EXTRA_MODE = "login_mode"

        fun intent(context: Context, site: String, mode: String? = null): Intent =
            Intent(context, SiteLoginActivity::class.java)
                .putExtra(EXTRA_SITE, site)
                .putExtra(EXTRA_MODE, mode)

        private fun createLogin(site: String?, mode: String?): SiteWebLogin? = when (site) {
            HENTAI_MAMA -> HentaiMamaWebLogin(mode)
            ROU_VIDEO -> RouVideoWebLogin(mode)
            PORN_HUB -> PornHubWebLogin()
            PORN_HOARDER -> PornHoarderWebLogin(mode)
            else -> null
        }
    }

    private val progressState = mutableIntStateOf(0)

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLocale.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        val login = createLogin(
            intent.getStringExtra(EXTRA_SITE),
            intent.getStringExtra(EXTRA_MODE),
        ) ?: run {
            finish()
            return
        }
        login.attach(this)

        val composeView = ComposeView(this)
        setContentView(composeView)
        composeView.setContent {
            HanimeTheme {
                SiteLoginScreen(
                    login = login,
                    progress = progressState.intValue,
                    onClose = { finish() },
                    webViewFactory = { createWebView(login) },
                )
            }
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun createWebView(login: SiteWebLogin): WebView = WebView(this).apply {
        val wv = this
        settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            javaScriptCanOpenWindowsAutomatically = true
            userAgentString = login.userAgent
        }
        CookieManager.getInstance().apply {
            setAcceptCookie(true)
            setAcceptThirdPartyCookies(wv, true)
            login.prepareCookies(this)
        }
        webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(
                view: WebView?,
                request: WebResourceRequest?,
            ): Boolean = false

            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                login.onPageFinished(view, url)
            }
        }
        webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                progressState.intValue = newProgress
            }
        }
        if (login.useAutofill) login.autofill.install(this)
        loadUrl(login.startUrl)
    }
}

@Composable
private fun SiteLoginScreen(
    login: SiteWebLogin,
    progress: Int,
    onClose: () -> Unit,
    webViewFactory: () -> WebView,
) {
    HanimeScaffold(
        title = stringResource(login.titleRes),
        onBack = onClose,
        actions = {
            login.doneLabelRes?.let { label ->
                TextButton(onClick = { login.onDone() }) { Text(stringResource(label)) }
            }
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
                    text = stringResource(login.tipRes),
                    modifier = Modifier.padding(12.dp),
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}
