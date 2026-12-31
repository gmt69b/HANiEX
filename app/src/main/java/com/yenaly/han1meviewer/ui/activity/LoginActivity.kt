package com.yenaly.han1meviewer.ui.activity

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Bitmap
import android.os.Bundle
import android.util.Log
import android.view.KeyEvent
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.setContent
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.lifecycleScope
import com.google.firebase.analytics.FirebaseAnalytics
import com.yenaly.han1meviewer.HANIME_LOGIN_URL
import com.yenaly.han1meviewer.HanimeConstants.HANIME_URL
import com.yenaly.han1meviewer.FirebaseConstants
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.USER_AGENT
import com.yenaly.han1meviewer.base.BaseActivity
import com.yenaly.han1meviewer.SitesHub.Hanime1.logic.NetworkRepo
import com.yenaly.han1meviewer.logic.state.WebsiteState
import com.yenaly.han1meviewer.login
import com.yenaly.han1meviewer.ui.component.GlobalToasts
import com.yenaly.han1meviewer.SitesHub.Hanime1.ui.screen.login.LoginDialog
import com.yenaly.han1meviewer.SitesHub.Hanime1.ui.screen.login.LoginScreen
import com.yenaly.han1meviewer.SitesHub.Hanime1.ui.screen.login.HANIME1_AUTOFILL_KEY
import com.yenaly.han1meviewer.util.autofill.LoginAutofill
import com.yenaly.han1meviewer.util.autofill.WebLoginAutofill
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import com.yenaly.han1meviewer.ui.theme.HanimeTheme
import com.yenaly.han1meviewer.util.HAnalytics
import kotlinx.coroutines.launch
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class LoginActivity : BaseActivity() {
    private lateinit var scannerLauncher: ActivityResultLauncher<Intent>
    private var isRefreshing by mutableStateOf(true)
    private var loadingProgress by mutableIntStateOf(0)
    private var showLoginDialog by mutableStateOf(false)
    private var isLoggingIn by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        HAnalytics.logScreenView("Login", "LoginActivity")
        registerForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { isGranted ->
            if (isGranted) {
                scannerLauncher.launch(Intent(this, ManualInputCookiesActivity::class.java))
            } else {
                GlobalToasts.show(getString(R.string.request_camera), level = GlobalToasts.ToastLevel.WARNING)
            }
        }

        scannerLauncher = registerForActivityResult(
            ActivityResultContracts.StartActivityForResult()
        ) { result ->
            if (result.resultCode == RESULT_OK) {
                val cookie = result.data?.getStringExtra("cookie")
                Log.i("LoginActivity", "扫描结果: ${if (cookie.isNullOrBlank()) "empty" else "received"}")

                HAnalytics.logEvent(
                    FirebaseAnalytics.Event.LOGIN,
                    FirebaseConstants.PARAM_METHOD to "qrcode_cookie",
                    FirebaseConstants.PARAM_RESULT to "success",
                )
                login(cookie.toString())
                setResult(RESULT_OK)
                finish()
            }
        }

        setContent {
            HanimeTheme {
                if (showLoginDialog) {
                    LoginDialog(
                        isLoggingIn = isLoggingIn,
                        onDismiss = { showLoginDialog = false },
                        onLogin = { username, password -> handleLogin(username, password) },
                    )
                }
                LoginScreen(
                    isRefreshing = isRefreshing,
                    progress = loadingProgress,
                    onBack = { onBackPressedDispatcher.onBackPressed() },
                    onRefresh = {
                        webView?.let { view ->
                            isRefreshing = true
                            view.loadUrl(HANIME_LOGIN_URL)
                        }
                    },
                    onShowLoginDialog = { showLoginDialog = true },
                    onOpenQrScanner = { openQrScanner() },
                    webViewFactory = { createWebView() },
                )
            }
        }
    }

    private var webView: WebView? = null

    private val webAutofill = WebLoginAutofill(HANIME1_AUTOFILL_KEY) { host ->
        val site = HANIME_LOGIN_URL.toHttpUrlOrNull()?.host
        site != null && (host == site || host.endsWith(".$site") || site.endsWith(".$host"))
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun createWebView(): WebView {
        return WebView(this).apply {
            webView = this
            CookieManager.getInstance().removeAllCookies(null)
            CookieManager.getInstance().flush()
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.userAgentString = USER_AGENT

            webViewClient = object : WebViewClient() {
                override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                    loadingProgress = 0
                    super.onPageStarted(view, url, favicon)
                }

                override fun onPageFinished(view: WebView, url: String) {
                    loadingProgress = 100
                    isRefreshing = false
                    webAutofill.onPageFinished(view, url)
                }

                override fun shouldOverrideUrlLoading(
                    view: WebView,
                    request: WebResourceRequest,
                ): Boolean {
                    val isSameUrl = HANIME_URL.contains(request.url.toString())
                    if (request.isRedirect && isSameUrl) {
                        val url = request.url
                        val cookieManager = CookieManager.getInstance().getCookie(url.host)
                        Log.d("login_cookie", "cookie received: ${!cookieManager.isNullOrBlank()}")

                        HAnalytics.logEvent(
                            FirebaseAnalytics.Event.LOGIN,
                            FirebaseConstants.PARAM_METHOD to "webview_cookie",
                            FirebaseConstants.PARAM_RESULT to "success",
                        )
                        webAutofill.commit()
                        login(cookieManager)
                        setResult(RESULT_OK)
                        finish()
                        return true
                    }
                    return super.shouldOverrideUrlLoading(view, request)
                }

                override fun onReceivedError(
                    view: WebView?,
                    request: WebResourceRequest?,
                    error: WebResourceError?,
                ) {
                    if (request?.isForMainFrame == true && !isDestroyed && !isFinishing) {

                        HAnalytics.logEvent(
                            FirebaseAnalytics.Event.LOGIN,
                            FirebaseConstants.PARAM_METHOD to "webview_cookie",
                            FirebaseConstants.PARAM_RESULT to "failure",
                            FirebaseConstants.PARAM_REASON to "webview_load_error",
                        )
                        loadingProgress = 100
                        isRefreshing = false
                        showLoginDialog = true
                    }
                }
            }
            webAutofill.install(this)
            webChromeClient = object : WebChromeClient() {
                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                    loadingProgress = newProgress
                }
            }
            loadUrl(HANIME_LOGIN_URL)
        }
    }

    private fun openQrScanner() {
        scannerLauncher.launch(Intent(this, ManualInputCookiesActivity::class.java))
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (keyCode == KeyEvent.KEYCODE_BACK && webView?.canGoBack() == true) {
            webView?.goBack()
            return true
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onDestroy() {
        super.onDestroy()
        webView?.removeAllViews()
        webView?.destroy()
    }

    private fun handleLogin(username: String, password: String) {
        isLoggingIn = true
        lifecycleScope.launch {
            NetworkRepo.login(username, password).collect { state ->
                when (state) {
                    WebsiteState.Loading -> Unit

                    is WebsiteState.Error -> {
                        isLoggingIn = false
                        state.throwable.printStackTrace()

                        HAnalytics.logEvent(
                            FirebaseAnalytics.Event.LOGIN,
                            FirebaseConstants.PARAM_METHOD to "password",
                            FirebaseConstants.PARAM_RESULT to "failure",
                            FirebaseConstants.PARAM_REASON to state.throwable.javaClass.simpleName,
                        )
                        if (state.throwable is IllegalStateException) {
                            GlobalToasts.show(
                                getString(R.string.account_or_password_wrong),
                                level = GlobalToasts.ToastLevel.ERROR
                            )
                        } else {
                            GlobalToasts.show(
                                getString(R.string.login_failed),
                                level = GlobalToasts.ToastLevel.ERROR
                            )
                        }
                    }

                    is WebsiteState.Success -> {
                        LoginAutofill.save(HANIME1_AUTOFILL_KEY, username, password)

                        HAnalytics.logEvent(
                            FirebaseAnalytics.Event.LOGIN,
                            FirebaseConstants.PARAM_METHOD to "password",
                            FirebaseConstants.PARAM_RESULT to "success",
                        )
                        login(state.info)
                        setResult(RESULT_OK)
                        showLoginDialog = false
                        GlobalToasts.show(
                            getString(R.string.login_success),
                            level = GlobalToasts.ToastLevel.SUCCESS
                        )
                        finish()
                    }
                }
            }
        }
    }
}
