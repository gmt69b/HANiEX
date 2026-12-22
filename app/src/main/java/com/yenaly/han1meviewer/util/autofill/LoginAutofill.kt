package com.yenaly.han1meviewer.util.autofill

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import androidx.core.content.edit
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.yenaly.han1meviewer.Preferences
import com.yenaly.han1meviewer.SitesHub.Strawberry.data.remote.StrawberryCredentialsStore
import com.yenaly.han1meviewer.util.applicationContext

/**
 * Remembers the last successful login of every site and fills it back in next time.
 *
 * Everything is stored in [EncryptedSharedPreferences]. If encryption is unavailable on the
 * device nothing is ever written (we never fall back to plain text).
 *
 * The feature is controlled by [Preferences.autofillLoginEnabled] (enabled by default). When it
 * is disabled nothing is read, nothing is saved, and [clearAll] can be used to wipe the data.
 */
object LoginAutofill {

    private const val TAG = "LoginAutofill"
    private const val FILE_NAME = "site_login_autofill"
    private const val USER = "user."
    private const val PASS = "pass."

    class Credentials(val username: String, val password: String)

    private val prefs: SharedPreferences? by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        runCatching {
            val context: Context = applicationContext
            EncryptedSharedPreferences.create(
                context,
                FILE_NAME,
                MasterKey.Builder(context).setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build(),
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
            )
        }.onFailure { Log.w(TAG, "encrypted prefs unavailable", it) }.getOrNull()
    }

    val isEnabled: Boolean
        get() = Preferences.autofillLoginEnabled

    /** [siteKey] is any stable id for the site, e.g. `"onair"` or a web host. */
    fun load(siteKey: String): Credentials? {
        if (!isEnabled) return null
        val key = normalize(siteKey)
        return runCatching {
            val p = prefs ?: return null
            val user = p.getString(USER + key, null)?.takeIf { it.isNotBlank() } ?: return null
            val pass = p.getString(PASS + key, null)?.takeIf { it.isNotEmpty() } ?: return null
            Credentials(user, pass)
        }.getOrNull()
    }

    fun username(siteKey: String): String = load(siteKey)?.username.orEmpty()

    fun password(siteKey: String): String = load(siteKey)?.password.orEmpty()

    /** Call only after the site has accepted the login. */
    fun save(siteKey: String, username: String, password: String) {
        if (!isEnabled) return
        val user = username.trim()
        if (user.isBlank() || password.isEmpty()) return
        val key = normalize(siteKey)
        runCatching {
            prefs?.edit(commit = true) {
                putString(USER + key, user)
                putString(PASS + key, password)
            }
        }.onFailure { Log.w(TAG, "save failed", it) }
    }

    fun clear(siteKey: String) {
        val key = normalize(siteKey)
        val _ = runCatching {
            prefs?.edit(commit = true) {
                remove(USER + key)
                remove(PASS + key)
            }
        }
    }

    fun clearAll() {
        val _ = runCatching { prefs?.edit(commit = true) { clear() } }
        // Strawberry predates this store and keeps its own copy.
        val _ = runCatching { StrawberryCredentialsStore.instance().clear() }
    }

    private fun normalize(siteKey: String): String =
        siteKey.trim().lowercase().removePrefix("www.")
}
