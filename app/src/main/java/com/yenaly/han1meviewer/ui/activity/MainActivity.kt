package com.yenaly.han1meviewer.ui.activity

import javax.inject.Inject
import com.yenaly.han1meviewer.SitesHub.Hanime1.logic.NotificationCenter
import com.yenaly.han1meviewer.logic.prefs.SettingsStore
import com.yenaly.han1meviewer.ui.component.player.PlayerMediaControl
import com.yenaly.han1meviewer.ui.component.player.PipSupport
import androidx.activity.compose.BackHandler
import androidx.compose.ui.res.stringResource
import android.view.KeyEvent
import dagger.hilt.android.AndroidEntryPoint
import android.Manifest
import android.annotation.SuppressLint
import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.SystemClock
import android.os.Looper
import android.util.Log
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import com.yenaly.han1meviewer.util.installApkPackage
import com.yenaly.han1meviewer.util.updateFile
import androidx.annotation.DrawableRes
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.fragment.app.FragmentActivity
import com.google.android.material.snackbar.Snackbar
import com.yenaly.han1meviewer.SitesHub.FapFolder.data.remote.FapFolderNetwork
import com.yenaly.han1meviewer.HanimeConstants
import com.yenaly.han1meviewer.SitesHub.OnAir.common.OnAirSitePreferences
import com.yenaly.han1meviewer.SitesHub.OnAir.data.remote.OnAirNetwork
import com.yenaly.han1meviewer.SitesHub.Strawberry.common.StrawberrySitePreferences
import com.yenaly.han1meviewer.SitesHub.Strawberry.data.remote.StrawberryNetwork
import com.yenaly.han1meviewer.PermissionRequester
import com.yenaly.han1meviewer.Preferences
import com.yenaly.han1meviewer.FirebaseConstants
import com.yenaly.han1meviewer.logic.network.SiteNetworkPrefs
import com.yenaly.han1meviewer.logic.network.SiteRotationMonitor
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.base.BaseFragmentActivity
import com.yenaly.han1meviewer.logout
import com.yenaly.han1meviewer.SitesHub.Hanime1.logic.network.HanimeNetwork
import com.yenaly.han1meviewer.ui.component.SiteSwitchDialog
import com.yenaly.han1meviewer.ui.bridge.VideoPageHost
import com.yenaly.han1meviewer.ui.navigation.CrossSiteNavigator
import com.yenaly.han1meviewer.ui.navigation.SiteDeepLink
import com.yenaly.han1meviewer.ui.navigation.NavigationManager
import com.yenaly.han1meviewer.ui.navigation.PendingVideoOpen
import com.yenaly.han1meviewer.ui.navigation.main.AccountRoute
import com.yenaly.han1meviewer.ui.navigation.main.UnifiedMainNavHost
import com.yenaly.han1meviewer.ui.component.GlobalToasts
import com.yenaly.han1meviewer.ui.navigation.main.HomeRoute
import com.yenaly.han1meviewer.ui.navigation.main.VideoRoute
import com.yenaly.han1meviewer.ui.navigation.settings.SettingsPreferenceKeys
import com.yenaly.han1meviewer.SitesHub.Hanime1.ui.screen.home.homepage.HomePageViewModel
import com.yenaly.han1meviewer.ui.screen.main.MainActivityContent
import com.yenaly.han1meviewer.logic.setup.SetupPreferences
import com.yenaly.han1meviewer.ui.navigation.settings.SettingsPreferenceKeys as PrefKeys
import com.yenaly.han1meviewer.ui.screen.setup.SetupFinishResult
import com.yenaly.han1meviewer.ui.screen.setup.SetupWizardHost
import com.yenaly.han1meviewer.videoUrlRegex
import com.yenaly.han1meviewer.util.textFromClipboard
import com.yenaly.han1meviewer.util.ClipboardVideoLinkGuard
import com.yenaly.han1meviewer.util.ActivityManager
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import com.yenaly.han1meviewer.util.HAnalytics
import kotlinx.coroutines.flow.MutableSharedFlow
import java.util.Locale
import com.yenaly.han1meviewer.SitesHub.MissAV.data.remote.MissAvNetwork
import com.yenaly.han1meviewer.SitesHub.HentaiMama.data.remote.HentaiMamaNetwork
import com.yenaly.han1meviewer.util.ignoreErrors

@AndroidEntryPoint
class MainActivity : BaseFragmentActivity(), PermissionRequester {

    @Inject
    lateinit var notificationCenter: NotificationCenter

    val viewModel: HomePageViewModel by viewModels()

    lateinit var navigator: com.yenaly.han1meviewer.ui.navigation.Navigator

    private val isHanimeFamilySite: Boolean
        get() = Preferences.siteType == SiteType.HANIME || Preferences.siteType == SiteType.JAVCHU

    val isNavigatorReady: Boolean
        get() = ::navigator.isInitialized
    val snackbarHostState = SnackbarHostState()
    private var showAuthGuard by mutableStateOf(true)

    private var showSetup by mutableStateOf(false)

    private var lastStopElapsed = 0L
    /** True while the app lock is closed: on a cold start or after the relock timeout. */
    private var awaitingUnlock = false
    private var authInProgress = false
    private var autoPrompt = false
    private var autoRetried = false
    private var showLockCover by mutableStateOf(false)

    private val pendingNavigationRequests = Channel<Intent>(Channel.BUFFERED)
    private var currentVideoHost: VideoPageHost? = null
    private var pendingClipboardCheck = false

    var showSiteSwitchConfirm by mutableStateOf(false)
        private set
    var showLogoutConfirm by mutableStateOf(false)
        private set

    var rotatedSite by mutableStateOf<String?>(null)
        private set
    private var logoutCloseCurrentPage = false

    private var showSiteSelectDialog by mutableStateOf(false)

    var crossSiteRequest by mutableStateOf<PendingVideoOpen?>(null)
        private set

    private var pendingOpenAfterSwitch: PendingVideoOpen? = null

    private val _siteChanged = mutableStateOf(0L)

    private val _siteSwitchState = MutableStateFlow<SiteType?>(null)
    private val siteSwitchState = _siteSwitchState.asStateFlow()

    companion object {
        private const val REQUEST_WRITE_EXTERNAL_STORAGE = 1234
        const val ACTION_TOGGLE_PLAY = "com.yenaly.han1meviewer.ACTION_TOGGLE_PLAY"

        private const val TAG = "MainActivity"
        private const val KEY_INSTALL_TIME = "app_install_time"

        private const val SITE_SWITCH_SETTLE_DELAY_MS = 450L
        private const val SITE_SWITCH_NAVIGATION_DELAY_MS = 50L
        private const val SITE_SWITCH_TOAST_DELAY_MS = 650L
        private const val UNLOCK_RETRY_DELAY_MS = 500L
    }

    private val loginDataLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == RESULT_OK) {
                viewModel.getHomePage()
            }
        }

    private var hasAuthenticated = false

    private val pipActionReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            Log.i("pipmode", "✅ onReceive called with action: ${intent?.action}")
            when (intent?.action) {
                ACTION_TOGGLE_PLAY -> {
                    Log.i("pipmode", "🎬 ACTION_TOGGLE_PLAY triggered")
                    togglePlayPause()
                }
            }
        }
    }

    private fun initData() {
        observeSiteRotation()
        setContent {

            LaunchedEffect(siteSwitchState, _siteChanged) {
                siteSwitchState.collect { siteType ->
                    siteType?.let {
                        kotlinx.coroutines.delay(SITE_SWITCH_SETTLE_DELAY_MS)
                        Log.d(TAG, "LaunchedEffect: navigating")

                        NavigationManager.clearBackStack()
                        val pendingOpen = pendingOpenAfterSwitch
                        pendingOpenAfterSwitch = null
                        NavigationManager.switchSite(it, pendingOpen)

                        _siteSwitchState.value = null
                    }
                }
            }

            if (showSetup) {
                com.yenaly.han1meviewer.ui.theme.HanimeTheme {
                    SetupWizardHost(
                        activity = this@MainActivity,
                        onFinished = { onSetupFinished(it) },
                    )
                }
            } else {
                MainActivityContent(
                    activity = this,
                    viewModel = viewModel,
                    pendingNavigationRequests = remember { pendingNavigationRequests.receiveAsFlow() },
                    snackbarHostState = snackbarHostState,
                    showAuthGuard = showAuthGuard,
                    onLogoutClick = { requestLogout(false) },
                    onRequireLogin = { gotoLoginActivity() },
                    onSwitchSiteClick = { requestSiteSwitch() },
                    onNavigatorReady = {
                        navigator = it
                        Log.d(TAG, "Navigator ready for site: ${Preferences.siteType}")
                    },
                    siteChangeKey = _siteChanged.value,
                )

                if (showSiteSelectDialog) {
                    SiteSelectionDialog(
                        onDismiss = { showSiteSelectDialog = false },
                        onSiteSelected = { siteType ->
                            switchToSite(siteType)
                            showSiteSelectDialog = false
                        }
                    )
                }
            }

            if (showLockCover) {
                LockCover()
            }
        }
    }

    @Composable
    private fun LockCover() {
        BackHandler { moveTaskToBack(true) }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .clickable(enabled = true, onClick = {}),
            contentAlignment = Alignment.Center,
        ) {
            Button(onClick = { startUnlock() }) {
                Text(stringResource(R.string.app_lock_unlock))
            }
        }
    }

    private fun startUnlock() {
        if (!awaitingUnlock || authInProgress || Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return
        authInProgress = true
        authenticate(
            this,
            onSuccess = {
                authInProgress = false
                awaitingUnlock = false
                autoRetried = false
                lastStopElapsed = 0L
                showLockCover = false
                // First unlock of this activity: the real content has not been set up yet.
                if (!hasAuthenticated) {
                    hasAuthenticated = true
                    showAuthGuard = false
                    initData()
                }
            },
            // Never close the app here. It stays locked, and the button asks again.
            onFailed = { errorCode ->
                authInProgress = false
                val cancelled = errorCode == BiometricPrompt.ERROR_CANCELED ||
                        errorCode == BiometricPrompt.ERROR_USER_CANCELED
                if (cancelled && !autoRetried) {
                    autoRetried = true
                    window.decorView.postDelayed({
                        if (hasWindowFocus()) startUnlock()
                    }, UNLOCK_RETRY_DELAY_MS)
                }
            },
        )
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (PlayerMediaControl.handleKey(event)) return true
        return super.dispatchKeyEvent(event)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            installSplashScreen().apply {
                // The lock screen must be drawn, otherwise the window never gets focus for the prompt.
                setKeepOnScreenCondition { !hasAuthenticated && !awaitingUnlock }
            }
        }
        // State saved by a previously installed build may not be readable by this one
        // (renamed or obfuscated classes), so it is dropped after an update.
        val restoredState = savedInstanceState?.takeIf {
            it.getLong(KEY_INSTALL_TIME) == installTime()
        }
        super.onCreate(restoredState)

        val prefs = SettingsStore.sharedPreferencesFor(this)
        showSetup = !SetupPreferences.isCompleted(this)
        val useLock = prefs.getBoolean("use_lock_screen", false)

        if (useLock && isDeviceSecureCompat(this)) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                // The prompt starts in onWindowFocusChanged: when opened from Recents, a prompt
                // shown from onCreate is cancelled by the system during the task transition.
                awaitingUnlock = true
                autoPrompt = true
                setContent { LockCover() }
            } else {
                GlobalToasts.show(
                    getString(R.string.not_compact_lock_screen),
                    level = GlobalToasts.ToastLevel.WARNING
                )
                hasAuthenticated = true
                showAuthGuard = false
                initData()
            }
        } else {
            hasAuthenticated = true
            showAuthGuard = false
            initData()
        }
        // Reopening from Recents must not replay the old link or install request.
        val fromRecents = intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0
        if (savedInstanceState == null && !fromRecents) {
            handleInstallUpdateIntent(intent)
            pendingNavigationRequests.trySend(intent)
        }
    }

    private fun installTime(): Long =
        packageManager.getPackageInfo(packageName, 0).lastUpdateTime

    private fun handleInstallUpdateIntent(intent: Intent?) {
        if (intent?.action != com.yenaly.han1meviewer.worker.HUpdateWorker.ACTION_INSTALL_UPDATE) return
        intent.action = null
        val file = updateFile
        if (file.exists()) {
            lifecycleScope.launch {
                com.yenaly.han1meviewer.logic.update.UpdateManager.instance().install(this@MainActivity)
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putLong(KEY_INSTALL_TIME, installTime())
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleInstallUpdateIntent(intent)
        pendingNavigationRequests.trySend(intent)
    }

    fun requestSiteSwitch() {
        if (Preferences.confirmSiteSwitch) {
            showSiteSwitchConfirm = true
        } else {
            showSiteSwitchConfirm = false
            showSiteSelectDialog = true
        }
    }

    fun requestCrossSiteOpen(request: PendingVideoOpen) {
        if (CrossSiteNavigator.instance().needsSwitch(request.site)) {
            crossSiteRequest = request
        } else if (request.route != null) {
            NavigationManager.navigateToRoute(request.route)
        } else {
            NavigationManager.navigateToVideo(
                request.videoCode,
                request.path,
                request.resumePosition,
                request.autoPlay,
            )
        }
    }

    fun handleDeepLinkIntent(intent: Intent): Boolean {
        if (intent.action != Intent.ACTION_VIEW) return false
        val uri = intent.data ?: return false
        if (uri.scheme != "http" && uri.scheme != "https") return false

        intent.action = null

        when (val result = SiteDeepLink.resolve(uri.toString())) {
            is SiteDeepLink.Result.Open -> requestCrossSiteOpen(result.request)
            is SiteDeepLink.Result.Unavailable -> {
                val message = result.site?.let {
                    getString(
                        R.string.deep_link_unavailable_for_site,
                        CrossSiteNavigator.instance().siteLabel(it),
                    )
                } ?: getString(R.string.deep_link_unavailable)
                GlobalToasts.show(message, level = GlobalToasts.ToastLevel.WARNING)
            }
        }
        return true
    }

    fun dismissCrossSiteRequest() {
        crossSiteRequest = null
    }

    fun confirmCrossSiteOpen(request: PendingVideoOpen) {
        crossSiteRequest = null
        switchToSite(request.site, request)
    }

    fun dismissSiteSwitch() {
        showSiteSwitchConfirm = false
    }

    private fun observeSiteRotation() {
        lifecycleScope.launch {
            SiteRotationMonitor.proposedSite.collect { rotatedSite = it }
        }
    }

    fun dismissSiteRotation() = SiteRotationMonitor.dismiss()

    fun confirmSiteRotation() {
        val newSite = rotatedSite ?: return
        SiteRotationMonitor.dismiss()
        HAnalytics.logEvent(
            FirebaseConstants.EVENT_SITE_SWITCH,
            FirebaseConstants.PARAM_FROM_URL to SiteNetworkPrefs.baseUrl(SiteType.HANIME),
            FirebaseConstants.PARAM_TO_URL to newSite,
        )
        lifecycleScope.launch {
            if (SiteNetworkPrefs.useCustomMirror(SiteType.HANIME)) {
                SiteNetworkPrefs.setCustomMirror(
                    SiteType.HANIME,
                    enabled = true,
                    url = newSite,
                    appendPath = SiteNetworkPrefs.appendCustomPath(SiteType.HANIME),
                )
            } else {
                SiteNetworkPrefs.setSelectedMirrorUrl(SiteType.HANIME, newSite)
            }
            logout()
            Handler(Looper.getMainLooper()).postDelayed({
                ActivityManager.restart(killProcess = true)
            }, 500)
        }
    }

    fun confirmSiteSwitch() {
        showSiteSwitchConfirm = false
        showSiteSelectDialog = true
    }

    fun requestLogout(closeCurrentPageOnConfirm: Boolean) {
        logoutCloseCurrentPage = closeCurrentPageOnConfirm
        showLogoutConfirm = true
    }

    fun dismissLogoutConfirm() {
        showLogoutConfirm = false
    }

    fun confirmLogout() {
        showLogoutConfirm = false

        HAnalytics.logEvent(FirebaseConstants.EVENT_LOGOUT)
        if (logoutCloseCurrentPage) {
            if (::navigator.isInitialized) navigator.goBack()
        }
        logoutWithRefresh()
    }

    fun logoutWithRefresh() {
        logout()
        viewModel.getHomePage()
        NavigationManager.clearBackStack()
        NavigationManager.navigateToHome()
    }

    private fun rebuildNetworkFor(siteType: SiteType) {
        when (siteType) {
            SiteType.HANIME, SiteType.JAVCHU -> {
                HanimeNetwork.rebuildNetwork()
            }

            else -> com.yenaly.han1meviewer.sites.SiteRegistry.rebuildNetwork(siteType)
        }
    }

    private fun onSetupFinished(result: SetupFinishResult?) {
        if (result != null) {
            if (result.siteChanged) {
                rebuildNetworkFor(result.site)
                _siteChanged.value = System.currentTimeMillis()
                if (result.site == SiteType.HANIME || result.site == SiteType.JAVCHU) {
                    viewModel.getHomePage(force = true)
                }
            }
            if (result.launcherSwitchFailed) {
                GlobalToasts.show(
                    getString(R.string.setup_icon_failed),
                    level = GlobalToasts.ToastLevel.WARNING,
                )
            }
        }
        showSetup = false
    }

    fun switchToSite(siteType: SiteType, thenOpen: PendingVideoOpen? = null) {
        Log.d(TAG, "switchToSite called: $siteType")
        pendingOpenAfterSwitch = thenOpen
        Log.d(TAG, "Current baseUrl before: ${Preferences.baseUrl}")

        Preferences.siteType = siteType

        rebuildNetworkFor(siteType)

        Log.d(TAG, "New baseUrl after: ${Preferences.baseUrl}")
        Log.d(TAG, "New displayUrl: ${Preferences.displayUrl}")

        _siteChanged.value = System.currentTimeMillis()

        if (siteType == SiteType.HANIME || siteType == SiteType.JAVCHU) {
            viewModel.getHomePage(force = true)
        }

        Handler(Looper.getMainLooper()).postDelayed({
            if (Preferences.siteType == siteType) {
                Log.d(TAG, "Emitting siteSwitchState=$siteType after settle delay")
                _siteSwitchState.value = siteType
            } else {
                Log.d(TAG, "Skipping stale site switch to $siteType")
            }
        }, SITE_SWITCH_NAVIGATION_DELAY_MS)

        Handler(Looper.getMainLooper()).postDelayed({
            val urlDisplay = when (siteType) {
                SiteType.JAVCHU -> getString(R.string.site_label_javchu)
                SiteType.ONAIR -> getString(R.string.site_label_onair, OnAirSitePreferences.currentHostname())
                SiteType.STRAWBERRY -> getString(R.string.site_label_strawberry, StrawberrySitePreferences.currentHostname())
                SiteType.FAPFOLDER -> getString(R.string.site_label_fapfolder, Preferences.displayUrl)
                else -> Preferences.displayUrl
            }
            GlobalToasts.show(
                getString(R.string.switched_to_site, urlDisplay),
                level = GlobalToasts.ToastLevel.SUCCESS
            )
        }, SITE_SWITCH_TOAST_DELAY_MS)
    }

    fun gotoLoginActivity() {
        val intent = Intent(this, LoginActivity::class.java)
        loginDataLauncher.launch(intent)
    }

    fun showVideoDetailFragment(videoCode: String, fileUri: String? = null) {
        if (isHanimeFamilySite && ::navigator.isInitialized) {

            navigator.navigateSafely(VideoRoute(videoCode, fileUri))
        } else {
            NavigationManager.navigateToVideo(videoCode)
        }
    }

    fun registerCurrentVideoHost(host: VideoPageHost?) {
        currentVideoHost = host
    }

    fun unregisterCurrentVideoHost(host: VideoPageHost): Boolean {
        if (currentVideoHost !== host) return false
        currentVideoHost = null
        return true
    }

    private var onGranted: (() -> Unit)? = null
    private var onDenied: (() -> Unit)? = null
    private var onPermanentlyDenied: (() -> Unit)? = null

    override fun requestStoragePermission(
        onGranted: () -> Unit,
        onDenied: () -> Unit,
        onPermanentlyDenied: () -> Unit
    ) {
        if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P) {
            val permission = Manifest.permission.WRITE_EXTERNAL_STORAGE
            if (ContextCompat.checkSelfPermission(
                    this,
                    permission
                ) == PackageManager.PERMISSION_GRANTED
            ) {
                onGranted()
            } else {
                this.onGranted = onGranted
                this.onDenied = onDenied
                this.onPermanentlyDenied = onPermanentlyDenied
                ActivityCompat.requestPermissions(
                    this,
                    arrayOf(permission),
                    REQUEST_WRITE_EXTERNAL_STORAGE
                )
            }
        } else {
            onGranted()
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)

        if (requestCode == REQUEST_WRITE_EXTERNAL_STORAGE) {
            val permission = permissions.getOrNull(0)
            val grantResult = grantResults.getOrNull(0)

            if (permission == Manifest.permission.WRITE_EXTERNAL_STORAGE) {
                when {
                    grantResult == PackageManager.PERMISSION_GRANTED -> {
                        onGranted?.invoke()
                    }
                    shouldShowRequestPermissionRationale(permission) -> {
                        onDenied?.invoke()
                    }
                    else -> {
                        onPermanentlyDenied?.invoke()
                    }
                }
                onGranted = null
                onDenied = null
                onPermanentlyDenied = null
            }
        }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        val currentFragment = currentVideoHost

        Log.i("pipmode", "enter pip mode?\n$currentFragment\n")

        if (currentFragment?.shouldEnterPip() == true) {
            Log.i("pipmode", "enter pip mode")
            currentFragment.enterPipMode()
        }
    }

    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: Configuration
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        PipSupport.instance().updateInPip(isInPictureInPictureMode)
        currentVideoHost?.onPipModeChanged(isInPictureInPictureMode)
    }

    fun togglePlayPause() {
        currentVideoHost?.togglePlayPause()
    }

    private fun isDeviceSecureCompat(context: Context): Boolean {
        val km = context.getSystemService(KEYGUARD_SERVICE) as KeyguardManager
        return km.isDeviceSecure
    }

    private fun authenticate(
        activity: FragmentActivity,
        onSuccess: () -> Unit,
        onFailed: (Int) -> Unit
    ) {
        val executor = ContextCompat.getMainExecutor(activity)
        val biometricPrompt = BiometricPrompt(
            activity,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    onSuccess()
                }

                override fun onAuthenticationFailed() {}

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    onFailed(errorCode)
                }
            }
        )

        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle(getString(R.string.auth_request))
            .setSubtitle(getString(R.string.unlock_method))
            .setDescription(getString(R.string.unlock_desc))
            .setAllowedAuthenticators(
                BiometricManager.Authenticators.BIOMETRIC_WEAK or
                        BiometricManager.Authenticators.DEVICE_CREDENTIAL
            )
            .build()

        biometricPrompt.authenticate(promptInfo)
    }

    override fun onStart() {
        super.onStart()
        registerPipReceiver()
        pendingClipboardCheck = true
        maybeRelock()
        if (awaitingUnlock) {
            autoPrompt = true
            autoRetried = false
        }
    }

    private fun maybeRelock() {
        if (!hasAuthenticated || awaitingUnlock || showSetup || lastStopElapsed == 0L) return
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P || isInPictureInPictureMode) return
        val prefs = SettingsStore.sharedPreferencesFor(this)
        if (!prefs.getBoolean(PrefKeys.USE_LOCK_SCREEN, false)) return
        val timeout = prefs.getInt(PrefKeys.APP_LOCK_TIMEOUT, -1)
        if (timeout < 0) return
        if (SystemClock.elapsedRealtime() - lastStopElapsed < timeout * 1000L) return
        if (!isDeviceSecureCompat(this)) return
        awaitingUnlock = true
        showLockCover = true
    }

    override fun onResume() {
        super.onResume()
        PipSupport.instance().updateInPip(isInPictureInPictureMode)
        PipSupport.instance().verifyPermission(this)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)

        if (hasFocus && awaitingUnlock && autoPrompt) {
            autoPrompt = false
            startUnlock()
        }

        if (hasFocus && pendingClipboardCheck && !awaitingUnlock) {
            pendingClipboardCheck = false
            ClipboardVideoLinkGuard.instance().findNewVideoCode()?.let(::showClipboardLinkSnackbar)
        }
    }

    private fun registerPipReceiver() {
        val filter = IntentFilter().apply {
            addAction(ACTION_TOGGLE_PLAY)
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(pipActionReceiver, filter, RECEIVER_NOT_EXPORTED)
            Log.i("pipmode", "✅ registerReceiver with RECEIVER_NOT_EXPORTED")
        } else {
            @SuppressLint("UnspecifiedRegisterReceiverFlag")
            registerReceiver(pipActionReceiver, filter)
            Log.i("pipmode", "✅ registerReceiver (legacy)")
        }
    }

    override fun onStop() {
        super.onStop()
        if (!awaitingUnlock) lastStopElapsed = SystemClock.elapsedRealtime()
        PipSupport.instance().updateInPip(isInPictureInPictureMode)
        ignoreErrors { unregisterReceiver(pipActionReceiver) }
    }

    override fun onSupportNavigateUp(): Boolean {

        return super.onSupportNavigateUp()
    }

    private fun showClipboardLinkSnackbar(videoCode: String) {
        lifecycleScope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            val result = snackbarHostState.showSnackbar(
                message = getString(R.string.detect_ha1_related_link_in_clipboard),
                actionLabel = getString(R.string.enter),
                withDismissAction = true,
                duration = SnackbarDuration.Long,
            )
            if (result == SnackbarResult.ActionPerformed) {

                HAnalytics.logEvent(
                    FirebaseConstants.EVENT_CLIPBOARD_LINK_OPEN,
                    FirebaseConstants.PARAM_VIDEO_CODE to videoCode,
                )
                showVideoDetailFragment(videoCode)
            }
        }
    }

    @Composable
    private fun SiteSelectionDialog(
        onDismiss: () -> Unit,
        onSiteSelected: (SiteType) -> Unit,
    ) {
        com.yenaly.han1meviewer.ui.theme.HanimeTheme {
            SiteSwitchDialog(
                currentSite = Preferences.siteType,
                onDismiss = onDismiss,
                onSiteSelected = onSiteSelected,
                onExtensionsClick = {
                    startActivity(Intent(this@MainActivity, com.yenaly.han1meviewer.extensions.ExtensionHubActivity::class.java))
                    onDismiss()
                },
            )
        }
    }
}
