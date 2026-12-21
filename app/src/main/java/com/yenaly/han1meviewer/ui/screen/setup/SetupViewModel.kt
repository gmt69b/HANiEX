package com.yenaly.han1meviewer.ui.screen.setup

import androidx.lifecycle.ViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import android.content.Context
import android.content.Intent
import android.content.res.Resources
import android.net.Uri
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import androidx.core.net.toUri
import androidx.documentfile.provider.DocumentFile
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.yenaly.han1meviewer.AppearancePreferences
import com.yenaly.han1meviewer.HanimeApplication
import com.yenaly.han1meviewer.Preferences
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.base.AppFontScale
import com.yenaly.han1meviewer.base.AppLocale
import com.yenaly.han1meviewer.logic.BackupInfo
import com.yenaly.han1meviewer.logic.BackupInvalidException
import com.yenaly.han1meviewer.logic.BackupManager
import com.yenaly.han1meviewer.logic.setup.AppLockTimeout
import com.yenaly.han1meviewer.logic.setup.AppearanceDraft
import com.yenaly.han1meviewer.logic.setup.SecurityDraft
import com.yenaly.han1meviewer.logic.setup.SettingsGroup
import com.yenaly.han1meviewer.logic.setup.SetupPreferences
import com.yenaly.han1meviewer.logic.setup.SetupStep
import com.yenaly.han1meviewer.logic.setup.StorageDraft
import com.yenaly.han1meviewer.logic.setup.WebsiteDraft
import com.yenaly.han1meviewer.ui.component.DefaultSiteSwitchOptions
import com.yenaly.han1meviewer.ui.navigation.settings.SettingsPreferenceKeys
import com.yenaly.han1meviewer.ui.theme.ThemeColorPreset
import com.yenaly.han1meviewer.util.SafFileManager
import com.yenaly.han1meviewer.util.ScreenSecurity
import com.yenaly.han1meviewer.util.ThemeUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import dagger.Lazy
import com.yenaly.han1meviewer.util.ignoreErrors

sealed interface BackupUiState {
    data object Idle : BackupUiState
    data object Reading : BackupUiState
    data class Ready(val uri: Uri, val info: BackupInfo) : BackupUiState
    data object Restoring : BackupUiState
    data class Restored(val categoryCount: Int, val storageReset: Boolean) : BackupUiState

    data class Error(val reason: BackupInvalidException.Reason?) : BackupUiState
}

data class SetupFinishResult(
    val site: SiteType,
    val siteChanged: Boolean,
    val launcherSwitchFailed: Boolean,
)

@HiltViewModel
class SetupViewModel @Inject constructor(
    @ApplicationContext private val application: Context,
    private val savedState: SavedStateHandle,
    private val appearancePreferences: Lazy<AppearancePreferences>,
) : ViewModel() {

    private val app: Context get() = application

    val allSites: List<SiteType> = DefaultSiteSwitchOptions.map { it.siteType }

    var stepIndex by mutableIntStateOf(
        (savedState.get<Int>(KEY_STEP) ?: 0).coerceIn(0, SetupStep.entries.lastIndex)
    )
        private set

    val step: SetupStep get() = SetupStep.entries[stepIndex]

    fun goTo(index: Int) {
        stepIndex = index.coerceIn(0, SetupStep.entries.lastIndex)
        savedState[KEY_STEP] = stepIndex
    }

    fun next() = goTo(stepIndex + 1)
    fun back() = goTo(stepIndex - 1)
    fun goTo(step: SetupStep) = goTo(step.ordinal)

    private var initialWebsite = loadWebsites()
    private var initialStorage = loadStorage()
    private var initialAppearance = loadAppearance()
    private var initialSecurity = loadSecurity()

    var website by mutableStateOf(initialWebsite)
        private set
    var storage by mutableStateOf(initialStorage)
        private set
    var appearance by mutableStateOf(initialAppearance)
        private set
    var security by mutableStateOf(initialSecurity)
        private set

    private var takenTreeUri: String? = null

    private fun loadWebsites(): WebsiteDraft {
        val disabled = Preferences.disabledSites.filterTo(mutableSetOf()) { it in allSites }
        if (disabled.size >= allSites.size) disabled.clear()
        var default = Preferences.siteType
        if (default !in allSites || default in disabled) {
            default = allSites.first { it !in disabled }
        }
        return WebsiteDraft(disabled = disabled, defaultSite = default)
    }

    private fun loadStorage(): StorageDraft {
        val uri = Preferences.safDownloadPath
        return StorageDraft(
            useCustom = !Preferences.isUsePrivateStorage && !uri.isNullOrBlank(),
            treeUri = uri?.takeIf { it.isNotBlank() },
        )
    }

    private fun loadAppearance(): AppearanceDraft {
        val state = appearancePreferences.get().state.value
        val prefs = Preferences.preferenceSp
        val systemScale = Resources.getSystem().configuration.fontScale
        val fontScale =
            if (!prefs.contains(SettingsPreferenceKeys.APP_FONT_SCALE) && systemScale > 1.05f) {
                AppFontScale.System
            } else {
                state.fontScale
            }
        return AppearanceDraft(
            darkMode = state.darkMode,
            themeColor = state.themeColor.ifBlank { ThemeColorPreset.DEFAULT.key },
            uiStyle = state.uiStyle,
            fontScale = fontScale,
            uiDensity = state.uiDensity,
            animationsEnabled = state.animationsEnabled,
        )
    }

    private fun loadSecurity(): SecurityDraft {
        val prefs = Preferences.preferenceSp
        return SecurityDraft(
            appLock = prefs.getBoolean(SettingsPreferenceKeys.USE_LOCK_SCREEN, false),
            lockTimeoutSeconds = prefs.getInt(
                SettingsPreferenceKeys.APP_LOCK_TIMEOUT,
                AppLockTimeout.ON_START_ONLY,
            ),
            screenshotProtection = Preferences.hideAppPreview,
            launcherAlias = Preferences.fakeLauncherIcon,
        )
    }

    private fun reloadDrafts() {
        initialWebsite = loadWebsites()
        initialStorage = loadStorage()
        initialAppearance = loadAppearance()
        initialSecurity = loadSecurity()
        website = initialWebsite
        storage = initialStorage
        appearance = initialAppearance
        security = initialSecurity
    }

    fun resetStep(step: SetupStep) {
        when (step) {
            SetupStep.BACKUP -> if (backupState !is BackupUiState.Restored) backupState =
                BackupUiState.Idle

            SetupStep.WEBSITES -> website = initialWebsite
            SetupStep.STORAGE -> {
                releaseTakenUri()
                storage = initialStorage
            }

            SetupStep.APPEARANCE -> appearance = initialAppearance
            SetupStep.SECURITY -> security = initialSecurity
            SetupStep.WELCOME, SetupStep.REVIEW -> Unit
        }
    }

    val enabledSiteCount: Int get() = allSites.count { it !in website.disabled }

    fun setSiteEnabled(site: SiteType, enabled: Boolean): Boolean {
        val current = website
        if (enabled) {
            website = current.copy(disabled = current.disabled - site)
            return true
        }
        val newDisabled = current.disabled + site
        val firstEnabled = allSites.firstOrNull { it !in newDisabled } ?: return false
        website = WebsiteDraft(
            disabled = newDisabled,
            defaultSite = if (current.defaultSite == site) firstEnabled else current.defaultSite,
        )
        return true
    }

    fun selectAllSites() {
        website = website.copy(disabled = emptySet())
    }

    fun deselectAllSites() {
        website = website.copy(disabled = allSites.toSet() - website.defaultSite)
    }

    fun setDefaultSite(site: SiteType) {
        website = WebsiteDraft(
            disabled = website.disabled - site,
            defaultSite = site,
        )
    }

    fun chooseCustomFolder(data: Intent?): Boolean {
        val uri = data?.data ?: return false
        val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        val resolver = app.contentResolver
        val granted = runCatching { resolver.takePersistableUriPermission(uri, flags) }.isSuccess
        val writable = granted && runCatching {
            DocumentFile.fromTreeUri(app, uri)?.let { it.isDirectory && it.canWrite() } == true
        }.getOrDefault(false)
        if (!writable) {
            if (granted && uri.toString() != initialStorage.treeUri) {
                ignoreErrors { resolver.releasePersistableUriPermission(uri, flags) }
            }
            return false
        }
        if (takenTreeUri != null && takenTreeUri != uri.toString()) releaseTakenUri()
        takenTreeUri = uri.toString()
        storage = StorageDraft(useCustom = true, treeUri = uri.toString())
        return true
    }

    fun useDefaultStorage() {
        releaseTakenUri()
        storage = StorageDraft(useCustom = false, treeUri = null)
    }

    fun useChosenCustomStorage() {
        val uri = storage.treeUri ?: takenTreeUri ?: initialStorage.treeUri ?: return
        storage = StorageDraft(useCustom = true, treeUri = uri)
    }

    private fun releaseTakenUri() {
        val uri = takenTreeUri ?: return
        takenTreeUri = null
        if (uri == initialStorage.treeUri) return
        val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        ignoreErrors { app.contentResolver.releasePersistableUriPermission(uri.toUri(), flags) }
    }

    fun updateAppearance(transform: (AppearanceDraft) -> AppearanceDraft) {
        appearance = transform(appearance)
    }

    fun updateSecurity(transform: (SecurityDraft) -> SecurityDraft) {
        security = transform(security)
    }

    var backupState by mutableStateOf<BackupUiState>(BackupUiState.Idle)
        private set

    var restoreSections by mutableStateOf<Set<BackupManager.Section>>(emptySet())
        private set

    var restoreSettingsGroups by mutableStateOf<Set<SettingsGroup>>(emptySet())
        private set

    val canRestore: Boolean
        get() = backupState is BackupUiState.Ready &&
                (restoreSections.isNotEmpty() || restoreSettingsGroups.isNotEmpty())

    fun settingsGroupsInBackup(): Set<SettingsGroup> =
        (backupState as? BackupUiState.Ready)?.let {
            if (BackupManager.Section.SETTINGS in it.info.sections) {
                SettingsGroup.presentIn(it.info.settingsKeys)
            } else emptySet()
        }.orEmpty()

    fun inspectBackup(uri: Uri) {
        backupState = BackupUiState.Reading
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching { BackupManager.inspect(app, uri) }
            }
            result.onSuccess { info ->
                restoreSections = info.sections - BackupManager.Section.SETTINGS
                restoreSettingsGroups =
                    if (BackupManager.Section.SETTINGS in info.sections) {
                        SettingsGroup.presentIn(info.settingsKeys)
                    } else emptySet()
                backupState = BackupUiState.Ready(uri, info)
            }.onFailure { error ->
                Log.w(TAG, "Backup rejected", error)
                backupState = BackupUiState.Error((error as? BackupInvalidException)?.reason)
            }
        }
    }

    fun clearBackup() {
        if (backupState is BackupUiState.Restoring) return
        backupState = BackupUiState.Idle
        restoreSections = emptySet()
        restoreSettingsGroups = emptySet()
    }

    fun toggleRestoreSection(section: BackupManager.Section) {
        restoreSections =
            if (section in restoreSections) restoreSections - section else restoreSections + section
    }

    fun toggleRestoreGroup(group: SettingsGroup) {
        restoreSettingsGroups =
            if (group in restoreSettingsGroups) restoreSettingsGroups - group
            else restoreSettingsGroups + group
    }

    fun setAllRestoreSelected(selected: Boolean) {
        val ready = backupState as? BackupUiState.Ready ?: return
        restoreSections = if (selected) ready.info.sections - BackupManager.Section.SETTINGS
        else emptySet()
        restoreSettingsGroups = if (selected) settingsGroupsInBackup() else emptySet()
    }

    fun restore() {
        val ready = backupState as? BackupUiState.Ready ?: return
        val groups = restoreSettingsGroups
        val sections = restoreSections +
                (if (groups.isNotEmpty()) setOf(BackupManager.Section.SETTINGS) else emptySet())
        if (sections.isEmpty()) return

        val present = settingsGroupsInBackup()
        val filter: ((String) -> Boolean)? =
            if (groups.isEmpty() || groups.containsAll(present)) null
            else { key -> SettingsGroup.of(key) in groups }

        val languageBefore = appearancePreferences.get().state.value.language
        val darkModeBefore = appearancePreferences.get().state.value.darkMode
        backupState = BackupUiState.Restoring
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching { BackupManager.importFrom(app, ready.uri, sections, filter) }
            }
            result.onSuccess {
                val storageReset = withContext(Dispatchers.IO) { sanitizeRestoredStorage() }
                val state = appearancePreferences.get().state.value
                if (state.language != languageBefore) AppLocale.applyAppLanguage(state.language)
                if (state.darkMode != darkModeBefore) ThemeUtils.applyDarkModeFromPreferences(app)
                reloadDrafts()
                backupState = BackupUiState.Restored(sections.size, storageReset)
            }.onFailure { error ->
                Log.e(TAG, "Backup restore failed", error)
                backupState = BackupUiState.Error(null)
            }
        }
    }

    private fun sanitizeRestoredStorage(): Boolean {
        val uriString = Preferences.safDownloadPath
        if (Preferences.isUsePrivateStorage && uriString.isNullOrBlank()) return false
        val usable = !uriString.isNullOrBlank() && runCatching {
            val uri = uriString.toUri()
            app.contentResolver.persistedUriPermissions.any {
                it.uri == uri && it.isWritePermission
            }
        }.getOrDefault(false)
        if (usable) return false
        Preferences.preferenceSp.edit(commit = true) {
            putBoolean(SettingsPreferenceKeys.USE_PRIVATE_STORAGE, true)
            remove(SafFileManager.KEY_TREE_URI)
        }
        return true
    }

    fun skipSetup() {
        releaseTakenUri()
        SetupPreferences.markCompleted(app, SetupPreferences.Outcome.SKIPPED)
    }

    fun finish(): Result<SetupFinishResult> = runCatching {
        val prefs = Preferences.preferenceSp
        val previousSite = Preferences.siteType

        if (website != initialWebsite) {
            Preferences.siteType = website.defaultSite
            Preferences.disabledSites = website.disabled
            website.disabled.forEach { Preferences.unpinSite(it) }
        }

        if (storage != initialStorage) {
            prefs.edit(commit = true) {
                val uri = storage.treeUri
                if (storage.useCustom && uri != null) {
                    putBoolean(SettingsPreferenceKeys.USE_PRIVATE_STORAGE, false)
                    putString(SafFileManager.KEY_TREE_URI, uri)
                } else {
                    putBoolean(SettingsPreferenceKeys.USE_PRIVATE_STORAGE, true)
                    remove(SafFileManager.KEY_TREE_URI)
                }
            }
        }

        val darkModeChanged = appearance.darkMode != initialAppearance.darkMode
        if (appearance != initialAppearance) {
            prefs.edit(commit = true) {
                putString(SettingsPreferenceKeys.USE_DARK_MODE, appearance.darkMode)
                putString(SettingsPreferenceKeys.THEME_COLOR, appearance.themeColor)
                putString(SettingsPreferenceKeys.UI_STYLE, appearance.uiStyle.key)
                putString(SettingsPreferenceKeys.UI_DENSITY, appearance.uiDensity.key)
                putString(SettingsPreferenceKeys.APP_FONT_SCALE, appearance.fontScale.key)
                putBoolean(SettingsPreferenceKeys.UI_ANIMATIONS, appearance.animationsEnabled)
            }
        }

        if (security != initialSecurity) {
            prefs.edit(commit = true) {
                putBoolean(SettingsPreferenceKeys.USE_LOCK_SCREEN, security.appLock)
                putInt(SettingsPreferenceKeys.APP_LOCK_TIMEOUT, security.lockTimeoutSeconds)
                putBoolean(SettingsPreferenceKeys.HIDE_APP_PREVIEW, security.screenshotProtection)
            }
            ScreenSecurity.applyToCurrent()
        }

        SetupPreferences.markCompleted(app, SetupPreferences.Outcome.FINISHED)

        if (darkModeChanged) ThemeUtils.applyDarkModeFromPreferences(app)

        var launcherFailed = false
        if (security.launcherAlias != initialSecurity.launcherAlias) {
            launcherFailed = !switchLauncherVerified(security.launcherAlias, initialSecurity.launcherAlias)
            if (!launcherFailed) {
                prefs.edit(commit = true) {
                    putString(SettingsPreferenceKeys.FAKE_LAUNCHER_ICON, security.launcherAlias)
                }
            }
        }

        SetupFinishResult(
            site = Preferences.siteType,
            siteChanged = Preferences.siteType != previousSite,
            launcherSwitchFailed = launcherFailed,
        )
    }

    private fun switchLauncherVerified(alias: String, previous: String): Boolean {
        val application = app as? HanimeApplication ?: return false
        return runCatching {
            application.switchLauncher(alias)
            val state = app.packageManager.getComponentEnabledSetting(
                android.content.ComponentName(app, alias)
            )
            val applied = state == android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_ENABLED ||
                (alias.endsWith(".LauncherAliasDefault") &&
                    state == android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_DEFAULT)
            if (!applied) application.switchLauncher(previous)
            applied
        }.getOrElse {
            Log.e(TAG, "Launcher switch failed", it)
            ignoreErrors { application.switchLauncher(previous) }
            false
        }
    }

    fun folderDisplayName(context: Context, uri: String): String = runCatching {
        DocumentFile.fromTreeUri(context, uri.toUri())?.name
    }.getOrNull() ?: uri.toUri().lastPathSegment ?: uri

    companion object {
        private const val TAG = "SetupViewModel"
        private const val KEY_STEP = "setup_step"
    }
}
