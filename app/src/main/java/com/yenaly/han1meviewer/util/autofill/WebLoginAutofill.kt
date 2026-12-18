package com.yenaly.han1meviewer.util.autofill

import android.webkit.JavascriptInterface
import android.webkit.WebView
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import org.json.JSONObject

/**
 * Auto-fill for sites whose login page is a real web page shown in a [WebView].
 *
 * - [install] once per WebView, [onPageFinished] from the WebViewClient: the last saved login is
 *   filled into the visible username/password fields (registration forms are left alone).
 * - What the user types is remembered as "pending" and only written to [LoginAutofill] when the
 *   screen calls [commit] after it has detected a successful login.
 *
 * Saved values are only ever pushed into the page when its host passes [isAllowedHost]; the page
 * can write to the bridge but never read from it.
 */
class WebLoginAutofill(
    private val siteKey: String,
    private val isAllowedHost: (String) -> Boolean,
) {

    @Volatile private var pendingUser: String = ""
    @Volatile private var pendingPass: String = ""
    @Volatile private var installed = false

    private inner class Bridge {
        @JavascriptInterface
        fun pending(user: String?, pass: String?) {
            val u = user?.trim().orEmpty()
            // Two-step logins ask for the username first, so keep the last non-blank one.
            if (u.isNotEmpty()) pendingUser = u
            pendingPass = pass.orEmpty()
        }
    }

    fun install(webView: WebView) {
        if (installed || !LoginAutofill.isEnabled) return
        webView.addJavascriptInterface(Bridge(), BRIDGE_NAME)
        installed = true
    }

    fun onPageFinished(view: WebView?, url: String?) {
        if (view == null || !installed || !LoginAutofill.isEnabled) return
        val host = url?.toHttpUrlOrNull()?.host ?: return
        if (!isAllowedHost(host)) return
        val saved = LoginAutofill.load(siteKey)
        val user = JSONObject.quote(saved?.username.orEmpty())
        val pass = JSONObject.quote(saved?.password.orEmpty())
        view.evaluateJavascript("($SCRIPT)($user,$pass);", null)
    }

    /** Call after the site accepted the login. */
    fun commit() {
        val user = pendingUser
        val pass = pendingPass
        if (user.isNotBlank() && pass.isNotEmpty()) LoginAutofill.save(siteKey, user, pass)
        pendingUser = ""
        pendingPass = ""
    }

    companion object {
        private const val BRIDGE_NAME = "HaniAutofill"

        private val SCRIPT = """
function (U, P) {
  if (window.__haniAfStop) window.__haniAfStop();
  var tries = 0, filledFor = null;
  function visible(e) {
    var r = e.getBoundingClientRect(), s = getComputedStyle(e);
    return r.width > 0 && r.height > 0 && s.visibility !== 'hidden' && s.display !== 'none';
  }
  function setVal(el, v) {
    var d = Object.getOwnPropertyDescriptor(Object.getPrototypeOf(el), 'value');
    if (d && d.set) d.set.call(el, v); else el.value = v;
    el.dispatchEvent(new Event('input', { bubbles: true }));
    el.dispatchEvent(new Event('change', { bubbles: true }));
  }
  function findPair() {
    var pws = [].slice.call(document.querySelectorAll('input[type=password]')).filter(visible);
    if (!pws.length) return null;
    var pw = pws[0];
    var scope = pw.form || document;
    var user = null;
    [].slice.call(scope.querySelectorAll('input')).forEach(function (i) {
      var t = (i.type || 'text').toLowerCase();
      if ((t === 'text' || t === 'email' || t === 'tel') && visible(i) && !i.disabled && !i.readOnly &&
          (i.compareDocumentPosition(pw) & Node.DOCUMENT_POSITION_FOLLOWING)) user = i;
    });
    return { user: user, pw: pw };
  }
  function bind(pair) {
    if (pair.pw.__haniAf) return;
    pair.pw.__haniAf = true;
    var report = function () {
      try { HaniAutofill.pending(pair.user ? pair.user.value : '', pair.pw.value); } catch (e) {}
    };
    ['input', 'change', 'keyup'].forEach(function (ev) {
      pair.pw.addEventListener(ev, report, true);
      if (pair.user) pair.user.addEventListener(ev, report, true);
    });
  }
  function step() {
    var pair = findPair();
    if (pair && (pair.pw.autocomplete || '').toLowerCase() !== 'new-password') {
      bind(pair);
      if (P && filledFor !== pair.pw && !pair.pw.value && (!pair.user || !pair.user.value)) {
        if (pair.user && U) setVal(pair.user, U);
        setVal(pair.pw, P);
        filledFor = pair.pw;
      }
    }
    if (++tries >= 30) stop();
  }
  var timer = setInterval(step, 400);
  function stop() { clearInterval(timer); window.__haniAfStop = null; }
  window.__haniAfStop = stop;
  step();
}
""".trimIndent()
    }
}
