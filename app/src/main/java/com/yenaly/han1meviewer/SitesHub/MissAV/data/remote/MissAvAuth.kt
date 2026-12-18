package com.yenaly.han1meviewer.SitesHub.MissAV.data.remote

import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteObjectsEntryPoint
import com.yenaly.han1meviewer.util.applicationContext
import android.util.Log
import com.yenaly.han1meviewer.SitesHub.MissAV.data.model.MissAvUser
import com.yenaly.han1meviewer.SitesHub.MissAV.data.parser.MissAvAccountParser
import com.yenaly.han1meviewer.Preferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.HttpUrl.Companion.toHttpUrl
import org.json.JSONObject
import dagger.Lazy
import com.yenaly.han1meviewer.util.ignoreErrors

class MissAvAuthException(message: String) : Exception(message)

@Singleton
class MissAvAuth @Inject constructor(
    private val missAvNetwork: Lazy<MissAvNetwork>,
) {

    private val _user = MutableStateFlow<MissAvUser?>(null)
    val user: StateFlow<MissAvUser?> = _user.asStateFlow()

    @Volatile
    private var restored = false

    private fun ensureRestored() {
        if (restored) return
        restored = true
        ignoreErrors {
            val raw = Preferences.preferenceSp.getString(PREF_USER, null) ?: return
            val o = JSONObject(raw)
            val host = Preferences.missAvBaseUrl.toHttpUrl().host

            if (MissAvCookieJar.hasSessionCookies(host)) {
                _user.value = MissAvUser(
                    name = o.optString("name").takeIf { it.isNotBlank() },
                    login = o.optString("login").takeIf { it.isNotBlank() },
                )
            }
        }
    }

    init {
        // The `user` flow is read directly by composables (video page actions etc.). It must be
        // restored up front, otherwise it stays null (= "please log in") until someone happens
        // to call currentUser().
        ensureRestored()
    }

    fun currentUser(): MissAvUser? {
        ensureRestored()
        return _user.value
    }

    val isLoggedIn: Boolean get() = currentUser() != null

    @Volatile
    private var notLoggedInStreak = 0

    private fun setUser(user: MissAvUser?) {
        notLoggedInStreak = 0
        _user.value = user
        Preferences.preferenceSp.edit().apply {
            if (user == null) remove(PREF_USER)
            else putString(
                PREF_USER,
                JSONObject().put("name", user.name ?: "").put("login", user.login ?: "").toString()
            )
        }.apply()
    }

    private fun base(): String = Preferences.missAvBaseUrl.trimEnd('/')

    suspend fun login(login: String, password: String, remember: Boolean): Result<MissAvUser> =
        withContext(Dispatchers.IO) {
            runCatching {
                ensureRestored()
                val service = missAvNetwork.get().missAvService
                val host = base().toHttpUrl().host

                if (MissAvCookieJar.xsrfToken(host) == null) {
                    service.getPageUrl("${base()}/en")
                }
                val payload = JSONObject()
                    .put("email", login)
                    .put("password", password)
                    .put("remember", remember)
                    .toString()
                    .toRequestBody("application/json".toMediaType())

                var response = service.postJson("${base()}/en/api/login", payload, xsrf = MissAvCookieJar.xsrfToken(host))
                if (response.code() == 419) {
                    service.getPageUrl("${base()}/en")
                    response = service.postJson("${base()}/en/api/login", payload, xsrf = MissAvCookieJar.xsrfToken(host))
                }
                val text = (if (response.isSuccessful) response.body() else response.errorBody())?.string().orEmpty()
                when {
                    response.isSuccessful -> {
                        val dto = MissAvAccountParser.parseLogin(text)
                        val user = MissAvUser(name = dto?.user?.name, login = login)
                        if (dto?.user == null && !text.contains("user")) {
                            throw MissAvAuthException("Unexpected login response")
                        }
                        setUser(user)
                        user
                    }
                    response.code() == 429 -> throw MissAvAuthException("Too many attempts, try again later")
                    response.code() == 403 -> throw MissAvAuthException("Blocked by Cloudflare (403). Open MissAV once to pass the check, then retry")
                    else -> throw MissAvAuthException(
                        MissAvAccountParser.parseErrorMessage(text) ?: "Login failed (${response.code()})"
                    )
                }
            }.onFailure { Log.w(TAG, "login failed", it) }
        }

    fun logout() {
        MissAvCookieJar.clearSessionCookies()
        setUser(null)
    }

    fun onSessionExpired() {
        if (_user.value != null) {
            Log.w(TAG, "Session expired")
            logout()
        }
    }

    /**
     * The "view" endpoint said whether the server sees a user. A single "no user" answer is not
     * enough to throw the session away (stale/cached response, token race, challenge page), so it
     * only logs out when the session cookies are gone or the server said so twice in a row.
     */
    fun onServerUserSeen(loggedIn: Boolean) {
        if (loggedIn) {
            notLoggedInStreak = 0
            return
        }
        if (_user.value == null) return
        val hasCookies = runCatching {
            MissAvCookieJar.hasSessionCookies(Preferences.missAvBaseUrl.toHttpUrl().host)
        }.getOrDefault(false)
        notLoggedInStreak++
        if (!hasCookies || notLoggedInStreak >= 2) {
            notLoggedInStreak = 0
            onSessionExpired()
        }
    }

    companion object {
        private const val TAG = "MissAvAuth"
        private const val PREF_USER = "missav_auth_user"

        fun instance(): MissAvAuth = SiteObjectsEntryPoint.get(applicationContext).missAvAuth()
    }
}
