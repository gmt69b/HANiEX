package com.yenaly.han1meviewer.SitesHub.Strawberry.data.remote

import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteObjectsEntryPoint
import dagger.hilt.android.qualifiers.ApplicationContext
import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.yenaly.han1meviewer.util.applicationContext
import com.yenaly.han1meviewer.util.autofill.LoginAutofill

@Singleton
class StrawberryCredentialsStore @Inject constructor(
    @ApplicationContext private val context: Context,
) {

    private val preferences: SharedPreferences? by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        runCatching {
            EncryptedSharedPreferences.create(
                context,
                FILE_NAME,
                MasterKey.Builder(context)
                    .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                    .build(),
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
            )
        }.getOrNull()
    }

    fun save(username: String, password: String) {
        if (!LoginAutofill.isEnabled) return
        if (username.isBlank() || password.isBlank()) return
        preferences?.edit(commit = true) {
            putString(KEY_USERNAME, username)
            putString(KEY_PASSWORD, password)
        }
    }

    fun username(): String = runCatching {
        if (!LoginAutofill.isEnabled) return@runCatching ""
        preferences?.getString(KEY_USERNAME, "").orEmpty()
    }.getOrDefault("")

    fun password(): String = runCatching {
        if (!LoginAutofill.isEnabled) return@runCatching ""
        preferences?.getString(KEY_PASSWORD, "").orEmpty()
    }.getOrDefault("")

    fun clear() {
        preferences?.edit(commit = true) {
            remove(KEY_USERNAME)
            remove(KEY_PASSWORD)
        }
    }

    companion object {
        private const val FILE_NAME = "strawberry_login_credentials"
        private const val KEY_USERNAME = "username"
        private const val KEY_PASSWORD = "password"

        fun instance(): StrawberryCredentialsStore = SiteObjectsEntryPoint.get(applicationContext).strawberryCredentialsStore()
    }
}
