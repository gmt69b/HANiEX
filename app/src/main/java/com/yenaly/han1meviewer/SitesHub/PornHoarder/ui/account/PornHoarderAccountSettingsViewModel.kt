package com.yenaly.han1meviewer.SitesHub.PornHoarder.ui.account

import android.content.ContentResolver
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SitesHub.PornHoarder.common.PornHoarderAuth
import com.yenaly.han1meviewer.SitesHub.PornHoarder.common.PornHoarderSettings
import com.yenaly.han1meviewer.SitesHub.PornHoarder.data.model.PornHoarderAccountSettings
import com.yenaly.han1meviewer.SitesHub.PornHoarder.data.model.PornHoarderAjaxResult
import com.yenaly.han1meviewer.SitesHub.PornHoarder.data.remote.PornHoarderRepo
import com.yenaly.han1meviewer.util.applicationContext
import dagger.Lazy
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.ByteArrayOutputStream
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class PornHoarderAccountSettingsUiState(
    val loading: Boolean = true,
    val error: String? = null,
    val settings: PornHoarderAccountSettings = PornHoarderAccountSettings(),
    val busy: String? = null,
)

@HiltViewModel
class PornHoarderAccountSettingsViewModel @Inject constructor(
    private val pornHoarderRepo: Lazy<PornHoarderRepo>,
) : ViewModel() {

    private companion object {
        const val MAX_IMAGE_BYTES = 2 * 1024 * 1024
    }

    private val _state = MutableStateFlow(PornHoarderAccountSettingsUiState())
    val state: StateFlow<PornHoarderAccountSettingsUiState> = _state.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private fun appString(res: Int): String = applicationContext.getString(res)

    fun load() {
        _state.update { it.copy(loading = true, error = null) }
        viewModelScope.launch {
            pornHoarderRepo.get().accountSettings()
                .onSuccess { settings ->
                    PornHoarderSettings.orientation = settings.orientation
                    _state.update {
                        it.copy(loading = false, error = null, settings = settings)
                    }
                }
                .onFailure { error ->
                    val raw = error.message.orEmpty()
                    if (raw.contains("Sign in", ignoreCase = true)) {
                        PornHoarderAuth.logout()
                    }
                    _state.update {
                        it.copy(
                            loading = false,
                            error = raw.ifBlank { appString(R.string.pornhoarder_settings_load_error) },
                        )
                    }
                }
        }
    }

    fun updateSettings(transform: (PornHoarderAccountSettings) -> PornHoarderAccountSettings) {
        _state.update { it.copy(settings = transform(it.settings)) }
    }

    private fun handleResult(
        result: Result<PornHoarderAjaxResult>,
        successFallback: Int,
    ) {
        _state.update { it.copy(busy = null) }
        result.onSuccess { res ->
            if (!res.ok && res.message.contains("logged in", ignoreCase = true)) {
                PornHoarderAuth.logout()
            }
            val text = if (res.ok) {
                res.message.ifBlank { appString(successFallback) }
            } else {
                res.message.ifBlank { appString(R.string.pornhoarder_action_failed) }
            }
            if (text.isNotBlank()) _messages.tryEmit(text)
        }.onFailure { error ->
            _messages.tryEmit(
                error.message?.takeIf { it.isNotBlank() }
                    ?: appString(R.string.pornhoarder_action_failed)
            )
        }
    }

    fun savePreferences() {
        if (_state.value.busy != null) return
        val settings = _state.value.settings
        _state.update { it.copy(busy = "preferences") }
        viewModelScope.launch {
            val result = pornHoarderRepo.get().savePreferences(settings)
            if (result.getOrNull()?.ok == true) {
                PornHoarderSettings.orientation = settings.orientation
            }
            handleResult(
                result,
                R.string.pornhoarder_settings_save_preferences,
            )
        }
    }

    fun saveEmail(email: String) {
        if (_state.value.busy != null) return
        _state.update { it.copy(busy = "email") }
        viewModelScope.launch {
            handleResult(
                pornHoarderRepo.get().saveEmail(email),
                R.string.pornhoarder_settings_save_email,
            )
        }
    }

    fun changePassword(current: String, newPassword: String, confirm: String) {
        if (_state.value.busy != null) return
        if (newPassword.isBlank()) {
            _messages.tryEmit(appString(R.string.pornhoarder_settings_password_required))
            return
        }
        if (newPassword != confirm) {
            _messages.tryEmit(appString(R.string.pornhoarder_settings_password_mismatch))
            return
        }
        _state.update { it.copy(busy = "password") }
        viewModelScope.launch {
            handleResult(
                pornHoarderRepo.get().changePassword(current, newPassword, confirm),
                R.string.pornhoarder_settings_change_password,
            )
        }
    }

    fun saveFeedKeywords(keywords: String) {
        if (_state.value.busy != null) return
        _state.update { it.copy(busy = "feed") }
        viewModelScope.launch {
            handleResult(
                pornHoarderRepo.get().saveFeedKeywords(keywords),
                R.string.pornhoarder_settings_save_feed,
            )
        }
    }

    fun uploadImage(field: String, uri: Uri) {
        if (_state.value.busy != null) return
        val busyKey = if (field == "background") "background" else "avatar"
        _state.update { it.copy(busy = busyKey) }
        viewModelScope.launch {
            val app = applicationContext
            val resolver = app.contentResolver
            val mime = (resolver.getType(uri) ?: "image/jpeg")
                .takeIf { it.startsWith("image/") } ?: "image/jpeg"
            val name = displayName(resolver, uri)
                ?: if (mime.contains("png", ignoreCase = true)) "image.png" else "image.jpg"
            val bytes = withContext(Dispatchers.IO) {
                runCatching { readLimited(resolver, uri) }.getOrNull()
            }
            if (bytes == null) {
                _state.update { it.copy(busy = null) }
                _messages.tryEmit(appString(R.string.pornhoarder_settings_image_too_big))
                return@launch
            }
            handleResult(
                pornHoarderRepo.get().uploadChannelImage(field, name, mime, bytes),
                R.string.pornhoarder_settings_image_uploaded,
            )
        }
    }

    private fun displayName(resolver: ContentResolver, uri: Uri): String? =
        runCatching {
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getString(0) else null
                }
        }.getOrNull()?.takeIf { it.isNotBlank() }

    private fun readLimited(resolver: ContentResolver, uri: Uri): ByteArray? {
        resolver.openInputStream(uri)?.use { input ->
            val out = ByteArrayOutputStream()
            val buffer = ByteArray(8192)
            var total = 0
            while (true) {
                val read = input.read(buffer)
                if (read <= 0) break
                total += read
                if (total > MAX_IMAGE_BYTES) return null
                out.write(buffer, 0, read)
            }
            return if (total == 0) null else out.toByteArray()
        }
        return null
    }
}
