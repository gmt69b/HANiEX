package com.yenaly.han1meviewer

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.os.Process
import android.util.Log
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationManagerCompat
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.memory.MemoryCache
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import com.yenaly.han1meviewer.logic.network.NoFailureCacheStrategy
import com.developer.crashx.config.CrashConfig
import com.google.firebase.Firebase
import com.google.firebase.analytics.analytics
import com.google.firebase.crashlytics.crashlytics
import com.google.firebase.crashlytics.setCustomKeys
import com.google.firebase.database.database
import com.google.firebase.remoteconfig.remoteConfig
import com.google.firebase.remoteconfig.remoteConfigSettings
import com.yenaly.han1meviewer.SitesHub.HentaiMama.data.remote.HentaiMamaNetwork
import com.yenaly.han1meviewer.SitesHub.HentaiMama.settings.HentaiMamaCardSettings
import com.yenaly.han1meviewer.SitesHub.OnAir.data.remote.OnAirNetwork
import com.yenaly.han1meviewer.SitesHub.Strawberry.data.remote.StrawberryNetwork
import com.yenaly.han1meviewer.SitesHub.FapFolder.data.remote.FapFolderNetwork
import com.yenaly.han1meviewer.base.AppLocale
import com.yenaly.han1meviewer.logic.crash.CrashRecorder
import com.yenaly.han1meviewer.base.BaseApplication
import com.yenaly.han1meviewer.logic.network.HDns
import com.yenaly.han1meviewer.logic.network.HProxySelector
import com.yenaly.han1meviewer.logic.prefs.AppDataStore
import com.yenaly.han1meviewer.logic.prefs.SettingsStore
import com.yenaly.han1meviewer.ui.activity.MainActivity
import com.yenaly.han1meviewer.ui.component.shorts.ShortsSessionCache
import com.yenaly.han1meviewer.ui.viewmodel.AppViewModel
import com.yenaly.han1meviewer.util.AnimeShaders
import com.yenaly.han1meviewer.util.HAnalytics
import com.yenaly.han1meviewer.util.ThemeUtils
import dagger.hilt.android.HiltAndroidApp
import `is`.xyz.mpv.MPVLib
import okhttp3.OkHttpClient
import java.net.ProxySelector
import com.yenaly.han1meviewer.SitesHub.MissAV.data.remote.MissAvNetwork
import com.yenaly.han1meviewer.SitesHub.SupJav.common.SupJavImageLoader
import java.util.concurrent.TimeUnit
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import javax.inject.Inject

@HiltAndroidApp
class HanimeApplication : BaseApplication(), SingletonImageLoader.Factory, Configuration.Provider {

    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    @Inject
    lateinit var appViewModel: dagger.Lazy<AppViewModel>

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()

    companion object {
        const val TAG = "HanimeApplication"

        private const val IMAGE_MEMORY_CACHE_BYTES = 32L * 1024 * 1024
    }

    @OptIn(coil3.annotation.ExperimentalCoilApi::class)
    override fun newImageLoader(context: Context): ImageLoader {
        return ImageLoader.Builder(context)
            .memoryCache {
                MemoryCache.Builder()
                    .maxSizeBytes(IMAGE_MEMORY_CACHE_BYTES)
                    .build()
            }

            .components {
                add(
                    OkHttpNetworkFetcherFactory(
                        callFactory = {
                            OkHttpClient.Builder()
                                .connectTimeout(5, TimeUnit.SECONDS)
                                .dns(HDns())
                                .build()
                        },
                        cacheStrategy = { NoFailureCacheStrategy },
                    )
                )
            }
            .build()
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)

        if (level >= TRIM_MEMORY_UI_HIDDEN) {
            SingletonImageLoader.get(this).memoryCache?.clear()
        }
    }

    private fun initCrashX() {
        CrashConfig.Builder.create()
            .backgroundMode(CrashConfig.BACKGROUND_MODE_SHOW_CUSTOM)
            .enabled(true)
            .includeDeviceInfo(true)
            .showErrorDetails(true)
            .showRestartButton(true)
            .showCloseButton(true)
            .showReportButton(true)
            .showCopyButtonInDetails(true)
            .logErrorOnRestart(true)
            .trackActivities(true)
            .minTimeBetweenCrashesMs(3000)
            .errorTitle(getString(R.string.crash_title))
            .errorDrawable(R.drawable.h_chan_cry)
            .errorMessage(getString(R.string.crash_message))
            .restartButtonText(getString(R.string.crash_restart))
            .closeButtonText(getString(R.string.crash_close))
            .detailsButtonText(getString(R.string.crash_details))
            .reportButtonText(getString(R.string.crash_report))
            .copyButtonText(getString(R.string.crash_copy))
            .restartActivity(MainActivity::class.java)
            .apply()
    }

    private fun isMainProcess(): Boolean {
        val pid = Process.myPid()
        val am = getSystemService(android.app.ActivityManager::class.java)
        return am?.runningAppProcesses?.firstOrNull { it.pid == pid }?.processName == packageName
    }

    override fun onCreate() {
        super.onCreate()
        if (!isMainProcess()) return

        AppDataStore.instance().init(this)

        SettingsStore.init(this)

        ShortsSessionCache.instance().onAppStart(this)

        SingletonImageLoader.setSafe { context -> SupJavImageLoader.buildGlobal(context) }

        initNetworks()

        HentaiMamaCardSettings.instance().load()

        initCrashX()
        com.yenaly.han1meviewer.util.LogRecorder.instance().init(this)
        AppearancePreferences.instance().init(this)
        ThemeUtils.applyDarkModeFromPreferences(this)
        ProxySelector.setDefault(HProxySelector())
        HProxySelector.rebuildNetwork()
        initFirebase()
        com.yenaly.han1meviewer.util.NativeCrashReporter.reportLast(this)
        initNotificationChannel()
        MPVLib.create(applicationContext)
        // Android 上禁止 mpv 的 ytdl hook：加载失败时它会启动 yt-dlp/youtube-dl 子进程，
        // 而当前 libmpv 的 raw clone 子进程路径可能触发 fdsan SIGABRT。
        // 必须在 MPVLib.init() 之前设置，避免内置 ytdl_hook.lua 被加载。
        val ytdlResult = MPVLib.setOptionString("ytdl", "no")
        if (ytdlResult < 0) {
            Log.e(TAG, "Failed to disable MPV ytdl hook: $ytdlResult")
        }
        MPVLib.init()

        if (AnimeShaders.copyShaderAssets(applicationContext) <= 0) {
            Log.w(TAG, "Shader 复制失败")
        }
        if (AnimeShaders.copyCertAssets(applicationContext) <= 0) {
            Log.w(TAG, "cert 复制失败")
        }
        val selected = Preferences.fakeLauncherIcon
        switchLauncher(selected)
        // 放在最后安装，以便串联前面已注册的异常处理器
        CrashRecorder.init(this)
    }

    private fun initNetworks() {
        try {
            HentaiMamaNetwork.get().rebuildNetwork()
            Log.d(TAG, "HentaiMamaNetwork initialized successfully")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize HentaiMamaNetwork", e)
        }

        try {
            HentaiMamaCardSettings.instance().load()
            Log.d(TAG, "HentaiMamaCardSettings loaded successfully")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load HentaiMamaCardSettings", e)
        }

        try {
            FapFolderNetwork.get().initialize()
            Log.d(TAG, "FapFolderNetwork initialized successfully")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize FapFolderNetwork", e)
        }
    }

    private fun initFirebase() {
        Firebase.analytics.setAnalyticsCollectionEnabled(Preferences.isAnalyticsEnabled)
        Firebase.crashlytics.apply {
            isCrashlyticsCollectionEnabled = !BuildConfig.DEBUG
            setCustomKeys {
                key(
                    FirebaseConstants.APP_LANGUAGE,
                    AppLocale.preferredLanguage.toLanguageTag()
                )
                key(
                    FirebaseConstants.VERSION_SOURCE,
                    BuildConfig.VERSION_SOURCE,
                )
            }

            HAnalytics.updateNetworkContextKeys()
        }
        Firebase.remoteConfig.apply {
            setConfigSettingsAsync(remoteConfigSettings {
                minimumFetchIntervalInSeconds = if (BuildConfig.DEBUG) 0 else 3 * 60 * 60
                fetchTimeoutInSeconds = 10
            })
            setDefaultsAsync(FirebaseConstants.remoteConfigDefaults)
            fetchAndActivate().addOnCompleteListener {
                if (Preferences.autoCheckUpdate) {
                    appViewModel.get().getLatestVersion(delayMillis = 200)
                }
            }
        }
        Firebase.database.setPersistenceEnabled(true)
    }

    private fun initNotificationChannel() {
        val nm = NotificationManagerCompat.from(this)

        val hanimeDownloadChannel = NotificationChannelCompat.Builder(
            DOWNLOAD_NOTIFICATION_CHANNEL,
            NotificationManagerCompat.IMPORTANCE_HIGH,
        ).setName(getString(R.string.notification_channel_download)).build()
        nm.createNotificationChannel(hanimeDownloadChannel)

        val pausedDownloadChannel = NotificationChannelCompat.Builder(
            DOWNLOAD_PAUSED_NOTIFICATION_CHANNEL,
            NotificationManagerCompat.IMPORTANCE_MIN,
        ).setName(getString(R.string.notification_channel_download_paused))
            .setShowBadge(false)
            .build()
        nm.createNotificationChannel(pausedDownloadChannel)

        val appUpdateChannel = NotificationChannelCompat.Builder(
            UPDATE_NOTIFICATION_CHANNEL,
            NotificationManagerCompat.IMPORTANCE_HIGH,
        ).setName(getString(R.string.notification_channel_update)).build()
        nm.createNotificationChannel(appUpdateChannel)
    }

    fun switchLauncher(alias: String) {
        val pm = packageManager
        val defaultAlias = "com.yenaly.han1meviewer.LauncherAliasDefault"
        val allAliases = listOf(
            defaultAlias,
            "com.yenaly.han1meviewer.LauncherFakeCalc",
            "com.yenaly.han1meviewer.LauncherFakeCornhub",
            "com.yenaly.han1meviewer.LauncherFakeXxt",
        )
        // An unknown stored value must never leave the app without a launcher entry.
        val target = alias.takeIf { it in allAliases } ?: defaultAlias

        // Enable the target first, then disable the rest. Components that are already in the
        // wanted state are left untouched: rewriting them notifies the system that the package
        // changed, which can break the task kept in Recents.
        allAliases.sortedByDescending { it == target }.forEach { a ->
            val component = ComponentName(this, a)
            val wanted = a == target
            val enabled = when (pm.getComponentEnabledSetting(component)) {
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED -> true
                // DEFAULT means the manifest value: only the default alias is enabled there.
                PackageManager.COMPONENT_ENABLED_STATE_DEFAULT -> a == defaultAlias
                else -> false
            }
            if (enabled == wanted) return@forEach

            pm.setComponentEnabledSetting(
                component,
                if (wanted) PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                else PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                PackageManager.DONT_KILL_APP,
            )
        }
    }
}
