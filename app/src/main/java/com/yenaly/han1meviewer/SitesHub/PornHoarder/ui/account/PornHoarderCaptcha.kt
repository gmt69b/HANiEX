package com.yenaly.han1meviewer.SitesHub.PornHoarder.ui.account

import android.annotation.SuppressLint
import android.graphics.Color
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.yenaly.han1meviewer.SitesHub.PornHoarder.common.PornHoarderConstants
import com.yenaly.han1meviewer.USER_AGENT

/**
 * Renders the site's hCaptcha in a WebView and reports the response token back.
 *
 * The WebView needs enough vertical room for hCaptcha's challenge panel, so it stays tall until
 * a token is solved and then collapses to the checkbox height. [resetKey] reloads the widget
 * after an expired token or a failed login.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun PornHoarderCaptcha(
    onToken: (String) -> Unit,
    onError: () -> Unit,
    modifier: Modifier = Modifier,
    resetKey: Int = 0,
    dark: Boolean = true,
    solved: Boolean = false,
    expandedHeight: Dp = 380.dp,
) {
    val context = LocalContext.current
    val tokenCallback by rememberUpdatedState(onToken)
    val errorCallback by rememberUpdatedState(onError)
    var webView by remember { mutableStateOf<WebView?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            webView?.apply {
                stopLoading()
                destroy()
            }
            webView = null
        }
    }

    AndroidView(
        modifier = modifier
            .fillMaxWidth()
            .height(if (solved) 86.dp else expandedHeight),
        factory = {
            WebView(context).apply {
                setBackgroundColor(Color.TRANSPARENT)
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.userAgentString = USER_AGENT
                CookieManager.getInstance().setAcceptCookie(true)
                CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                addJavascriptInterface(object {
                    @JavascriptInterface
                    fun onToken(token: String) {
                        post { tokenCallback(token) }
                    }

                    @JavascriptInterface
                    fun onError() {
                        post { errorCallback() }
                    }
                }, "AndroidCaptcha")
                webViewClient = WebViewClient()
                tag = -1
                webView = this
            }
        },
        update = { view ->
            if (view.tag != resetKey) {
                view.tag = resetKey
                view.loadDataWithBaseURL(
                    "${PornHoarderConstants.BASE_URL}/",
                    captchaHtml(dark),
                    "text/html",
                    "utf-8",
                    null,
                )
            }
        },
    )
}

private fun captchaHtml(dark: Boolean): String = """
<!doctype html><html><head>
<meta name="viewport" content="width=device-width,initial-scale=1">
<style>
html,body{margin:0;padding:0;background:transparent;min-height:100%;display:flex;justify-content:center;align-items:flex-start;overflow-x:hidden}
#c{margin-top:6px}
</style>
<script src="https://js.hcaptcha.com/1/api.js?render=explicit&onload=onHcaptcha" async defer></script>
</head><body><div id="c"></div>
<script>
function onHcaptcha(){
  try{
    hcaptcha.render('c',{
      sitekey:'${PornHoarderConstants.HCAPTCHA_SITE_KEY}',
      theme:'${if (dark) "dark" else "light"}',
      callback:function(t){AndroidCaptcha.onToken(t)},
      'expired-callback':function(){AndroidCaptcha.onToken('')},
      'error-callback':function(){AndroidCaptcha.onError()}
    });
  }catch(e){AndroidCaptcha.onError()}
}
</script></body></html>
""".trimIndent()