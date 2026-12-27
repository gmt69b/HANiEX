package com.yenaly.han1meviewer

import android.content.SharedPreferences
import androidx.core.content.edit
import androidx.core.net.toUri
import com.yenaly.han1meviewer.HanimeConstants.HANIME_URL
import com.yenaly.han1meviewer.logic.network.SiteNetworkPrefs
import com.yenaly.han1meviewer.di.CoreEntryPoint
import com.yenaly.han1meviewer.logic.prefs.SettingsStore
import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.base.AppDisplayDensity
import com.yenaly.han1meviewer.base.AppFontScale
import com.yenaly.han1meviewer.logic.network.interceptor.SpeedLimitInterceptor
import com.yenaly.han1meviewer.ui.navigation.settings.SettingsPreferenceKeys
import com.yenaly.han1meviewer.ui.player.PlayerDefaults
import com.yenaly.han1meviewer.ui.player.kernel.KernelType
import com.yenaly.han1meviewer.util.CookieString
import com.yenaly.han1meviewer.util.SafFileManager
import com.yenaly.han1meviewer.util.applicationContext
import com.yenaly.han1meviewer.logic.prefs.LegacyFilePrefs
import com.yenaly.han1meviewer.worker.HanimeDownloadManagerV2
import kotlinx.coroutines.flow.MutableStateFlow
import kotlin.time.Duration.Companion.days
import kotlin.time.ExperimentalTime

enum class SiteSwitchLayout { GRID, LIST }

enum class SiteType {
    HANIME, MISSAV, HENTAIMAMA, JAVCHU, ONAIR, FAPFOLDER, SUPJAV, ROUVIDEO, XHAMSTER, BUONDUA, COSPLAYTELE, COSER, FULLVIDEOS, FUCKINGSESSION, REDGIFS, WUMAOBI, XXXTUBE, COOMER, LEAKGALLERY, STRAWBERRY, STRAWBERRYFIELDS, COSPLAYBOOBS, BLINKGIRL, HORNYSIMP, THOTVID, JAVMOST, PERVERZIJA, JAVDOCK, JAVGURU, COSPLAYPORNTUBE, BALBUMS, BESTBONDAGEVIDEOS, XFETISH, CANDIDSHINY, PORNONE, CAMCAPS, AZNUDE, PORNHUB, PIMPBUNNY, SXYPRN, LATESTLEAKS, XXXPARODYHD, PORNHOARDER
}

object MissAvConstants {
    val MISSAV_URL = arrayOf("https://missav.ws", "https://missav.live", "https://missav.ai")
}

object HentaiMamaConstants {
    const val BASE_URL = "https://hentaimama.io"
}

@Singleton
class Preferences @Inject constructor(
    private val settingsStore: SettingsStore,
) {

    val preferenceSp: SharedPreferences
        get() = settingsStore.sharedPreferences

    private val packageFile get() = LegacyFilePrefs.packageFile()

    var isAlreadyLogin: Boolean
        get() = LegacyFilePrefs.getBoolean(packageFile, ALREADY_LOGIN, false)
        set(value) {
            loginStateFlow.value = value
            LegacyFilePrefs.putBoolean(packageFile, ALREADY_LOGIN, value)
        }

    val loginStateFlow = MutableStateFlow(isAlreadyLogin)

    var usageNoticeAccepted: Boolean
        get() = preferenceSp.getBoolean(USAGE_NOTICE_ACCEPTED, false)
        set(value) = preferenceSp.edit { putBoolean(USAGE_NOTICE_ACCEPTED, value) }

    var yearReviewPromptDate: String
        get() = preferenceSp.getString(YEAR_REVIEW_PROMPT_DATE, "") ?: ""
        set(value) = preferenceSp.edit { putString(YEAR_REVIEW_PROMPT_DATE, value) }

    var lastHandledClipboard: String
        get() = LegacyFilePrefs.getString(packageFile, LAST_HANDLED_CLIPBOARD, EMPTY_STRING)
        set(value) = LegacyFilePrefs.putString(packageFile, LAST_HANDLED_CLIPBOARD, value)

    val savedUserId: String
        get() = preferenceSp.getString(SAVED_USER_ID,"") ?: ""

    var loginCookie
        get() = CookieString(LegacyFilePrefs.getString(packageFile, LOGIN_COOKIE, EMPTY_STRING))
        set(value) {
            loginCookieStateFlow.value = value
            LegacyFilePrefs.putString(packageFile, LOGIN_COOKIE, value.cookie)
        }

    val loginCookieStateFlow = MutableStateFlow(loginCookie)

    var cloudFlareCookie
        get() = CookieString(LegacyFilePrefs.getString(packageFile, CLOUDFLARE_COOKIE, EMPTY_STRING))
        set(value) {
            cloudFlareCookieStateFlow.value = value
            LegacyFilePrefs.putString(packageFile, CLOUDFLARE_COOKIE, value.cookie)
        }
    val cloudFlareCookieStateFlow = MutableStateFlow(cloudFlareCookie)

    var updateNodeId: String
        get() = LegacyFilePrefs.getString(packageFile, UPDATE_NODE_ID, EMPTY_STRING)
        set(value) = LegacyFilePrefs.putString(packageFile, UPDATE_NODE_ID, value)

    var lastUpdatePopupTime
        get() = LegacyFilePrefs.getLong(packageFile, SettingsPreferenceKeys.LAST_UPDATE_POPUP_TIME, 0L)
        set(value) = LegacyFilePrefs.putLong(packageFile, SettingsPreferenceKeys.LAST_UPDATE_POPUP_TIME, value)

    val updatePopupIntervalDays
        get() = preferenceSp.getInt(SettingsPreferenceKeys.UPDATE_POPUP_INTERVAL_DAYS, 0)

    val autoCheckUpdate
        get() = preferenceSp.getBoolean(SettingsPreferenceKeys.AUTO_CHECK_UPDATE, true)

    val updateInstaller: String
        get() = preferenceSp.getString(SettingsPreferenceKeys.UPDATE_INSTALLER, "system") ?: "system"

    val useCIUpdateChannel
        get() = preferenceSp.getBoolean(SettingsPreferenceKeys.USE_CI_UPDATE_CHANNEL, false)

    @OptIn(ExperimentalTime::class)
    val isUpdateDialogVisible: Boolean
        get() {
            val now = kotlin.time.Clock.System.now()
            val lastCheckTime = kotlin.time.Instant.fromEpochSeconds(lastUpdatePopupTime)
            val interval = updatePopupIntervalDays
            return now > lastCheckTime + interval.days
        }

    var siteType: SiteType
        get() = try {
            SiteType.valueOf(preferenceSp.getString("site_type", SiteType.HANIME.name) ?: SiteType.HANIME.name)
        } catch (_: IllegalArgumentException) {
            SiteType.HANIME
        }
        set(value) = preferenceSp.edit { putString("site_type", value.name) }

    var disabledSites: Set<SiteType>
        get() = preferenceSp.getStringSet(DISABLED_SITES, emptySet()).orEmpty()
            .mapNotNull { name -> SiteType.entries.firstOrNull { it.name == name } }
            .toSet()
        set(value) = preferenceSp.edit { putStringSet(DISABLED_SITES, value.map { it.name }.toSet()) }

    var confirmSiteSwitch: Boolean
        get() = preferenceSp.getBoolean(CONFIRM_SITE_SWITCH, true)
        set(value) = preferenceSp.edit { putBoolean(CONFIRM_SITE_SWITCH, value) }

    var siteSwitchLayout: SiteSwitchLayout
        get() = preferenceSp.getString(SITE_SWITCH_LAYOUT, null)
            ?.let { name -> SiteSwitchLayout.entries.firstOrNull { it.name == name } }
            ?: SiteSwitchLayout.GRID
        set(value) = preferenceSp.edit { putString(SITE_SWITCH_LAYOUT, value.name) }

    fun isSiteEnabled(site: SiteType): Boolean = site !in disabledSites

    fun setSiteEnabled(site: SiteType, enabled: Boolean): Boolean {
        if (!enabled && site == siteType) return false
        disabledSites = if (enabled) disabledSites - site else disabledSites + site
        if (!enabled) unpinSite(site)
        return true
    }

    var pinnedSites: List<SiteType>
        get() = preferenceSp.getString(PINNED_SITES, null).orEmpty()
            .split(',')
            .mapNotNull { name -> SiteType.entries.firstOrNull { it.name == name } }
            .distinct()
        set(value) = preferenceSp.edit {
            putString(PINNED_SITES, value.distinct().joinToString(",") { it.name })
        }

    fun isSitePinned(site: SiteType): Boolean = site in pinnedSites

    fun pinSite(site: SiteType) {
        if (site !in pinnedSites) pinnedSites = pinnedSites + site
    }

    fun unpinSite(site: SiteType) {
        if (site in pinnedSites) pinnedSites = pinnedSites - site
    }

    val missAvBaseUrl: String
        get() = SiteNetworkPrefs.baseUrl(SiteType.MISSAV)

    var missAvLockQuality: Boolean
        get() = preferenceSp.getBoolean("missav_lock_quality", false)
        set(value) = preferenceSp.edit { putBoolean("missav_lock_quality", value) }

    var missAvSubtitleSource: String
        get() = preferenceSp.getString("missav_subtitle_source", "subtitlecat") ?: "subtitlecat"
        set(value) = preferenceSp.edit { putString("missav_subtitle_source", value) }

    var missAvSubtitleCatLanguage: String
        get() = preferenceSp.getString("missav_subtitlecat_language", "en") ?: "en"
        set(value) = preferenceSp.edit { putString("missav_subtitlecat_language", value) }

    var missAvSubtitleCatTranslate: Boolean
        get() = preferenceSp.getBoolean("missav_subtitlecat_translate", true)
        set(value) = preferenceSp.edit { putBoolean("missav_subtitlecat_translate", value) }

    var missAvPreferredQuality: String
        get() = preferenceSp.getString("missav_preferred_quality", "auto") ?: "auto"
        set(value) = preferenceSp.edit { putString("missav_preferred_quality", value) }

    fun resetMissAvCustomization() {
        preferenceSp.edit {
            remove("missav_lock_quality")
            remove("missav_subtitle_source")
            remove("missav_subtitlecat_language")
            remove("missav_subtitlecat_translate")
            remove("missav_preferred_quality")
        }
    }

    val hentaiMamaBaseUrl: String
        get() = SiteNetworkPrefs.baseUrl(SiteType.HENTAIMAMA)

    val fapFolderBaseUrl: String
        get() = SiteNetworkPrefs.baseUrl(SiteType.FAPFOLDER)

    val supJavBaseUrl: String
        get() = SiteNetworkPrefs.baseUrl(SiteType.SUPJAV)

    val rouVideoBaseUrl: String
        get() = SiteNetworkPrefs.baseUrl(SiteType.ROUVIDEO)

    val xHamsterBaseUrl: String
        get() = SiteNetworkPrefs.baseUrl(SiteType.XHAMSTER)

    val buonduaBaseUrl: String
        get() = SiteNetworkPrefs.baseUrl(SiteType.BUONDUA)

    val blinkgirlBaseUrl: String
        get() = SiteNetworkPrefs.baseUrl(SiteType.BLINKGIRL)

    val cosplayteleBaseUrl: String
        get() = SiteNetworkPrefs.baseUrl(SiteType.COSPLAYTELE)
    val cosplayboobsBaseUrl: String
        get() = SiteNetworkPrefs.baseUrl(SiteType.COSPLAYBOOBS)
    val strawberryFieldsBaseUrl: String
        get() = SiteNetworkPrefs.baseUrl(SiteType.STRAWBERRYFIELDS)

    val coserBaseUrl: String
        get() = SiteNetworkPrefs.baseUrl(SiteType.COSER)

    val coomerBaseUrl: String
        get() = SiteNetworkPrefs.baseUrl(SiteType.COOMER)

    val leakgalleryBaseUrl: String
        get() = SiteNetworkPrefs.baseUrl(SiteType.LEAKGALLERY)

    val fullVideosBaseUrl: String
        get() = SiteNetworkPrefs.baseUrl(SiteType.FULLVIDEOS)

    val wumaobiBaseUrl: String
        get() = SiteNetworkPrefs.baseUrl(SiteType.WUMAOBI)

    val fuckingSessionBaseUrl: String
        get() = SiteNetworkPrefs.baseUrl(SiteType.FUCKINGSESSION)

    val bestBondageVideosBaseUrl: String
        get() = SiteNetworkPrefs.baseUrl(SiteType.BESTBONDAGEVIDEOS)

    val hornySimpBaseUrl: String
        get() = SiteNetworkPrefs.baseUrl(SiteType.HORNYSIMP)

    val redGifsBaseUrl: String
        get() = SiteNetworkPrefs.baseUrl(SiteType.REDGIFS)

    val xxxTubeBaseUrl: String
        get() = SiteNetworkPrefs.baseUrl(SiteType.XXXTUBE)
    val pimpBunnyBaseUrl: String
        get() = SiteNetworkPrefs.baseUrl(SiteType.PIMPBUNNY)
    val sxyprnBaseUrl: String
        get() = SiteNetworkPrefs.baseUrl(SiteType.SXYPRN)

    val latestLeaksBaseUrl: String
        get() = SiteNetworkPrefs.baseUrl(SiteType.LATESTLEAKS)

    val xxxParodyHdBaseUrl: String
        get() = SiteNetworkPrefs.baseUrl(SiteType.XXXPARODYHD)

    val pornHoarderBaseUrl: String
        get() = SiteNetworkPrefs.baseUrl(SiteType.PORNHOARDER)

    val pornOneBaseUrl: String
        get() = SiteNetworkPrefs.baseUrl(SiteType.PORNONE)

    val pornHubBaseUrl: String
        get() = SiteNetworkPrefs.baseUrl(SiteType.PORNHUB)

    val cosplayPornTubeBaseUrl: String
        get() = SiteNetworkPrefs.baseUrl(SiteType.COSPLAYPORNTUBE)

    val balbumsBaseUrl: String
        get() = SiteNetworkPrefs.baseUrl(SiteType.BALBUMS)

    val xfetishBaseUrl: String
        get() = SiteNetworkPrefs.baseUrl(SiteType.XFETISH)

    val candidShinyBaseUrl: String
        get() = SiteNetworkPrefs.baseUrl(SiteType.CANDIDSHINY)

    val camCapsBaseUrl: String
        get() = SiteNetworkPrefs.baseUrl(SiteType.CAMCAPS)

    val azNudeBaseUrl: String
        get() = SiteNetworkPrefs.baseUrl(SiteType.AZNUDE)

    val thotvidBaseUrl: String
        get() = SiteNetworkPrefs.baseUrl(SiteType.THOTVID)

    val javMostBaseUrl: String
        get() = SiteNetworkPrefs.baseUrl(SiteType.JAVMOST)

    val perverZijaBaseUrl: String
        get() = SiteNetworkPrefs.baseUrl(SiteType.PERVERZIJA)

    val javDockBaseUrl: String
        get() = SiteNetworkPrefs.baseUrl(SiteType.JAVDOCK)
    val javGuruBaseUrl: String
        get() = SiteNetworkPrefs.baseUrl(SiteType.JAVGURU)

    val javchuBaseUrl: String
        get() = SiteNetworkPrefs.baseUrl(SiteType.JAVCHU)

    val onAirBaseUrl: String
        get() = SiteNetworkPrefs.baseUrl(SiteType.ONAIR)

    val strawberryBaseUrl: String
        get() = SiteNetworkPrefs.baseUrl(SiteType.STRAWBERRY)

    val allowPipMode: Boolean
        get() = preferenceSp.getBoolean(SettingsPreferenceKeys.ALLOW_PIP_MODE, false)

    val pinVideoToTop: Boolean
        get() = preferenceSp.getBoolean(SettingsPreferenceKeys.PIN_VIDEO_TO_TOP, false)

    val pinchZoomFullscreen: Boolean
        get() = preferenceSp.getBoolean(SettingsPreferenceKeys.PINCH_ZOOM_FULLSCREEN, false)

    val swipeUpFullscreen: Boolean
        get() = preferenceSp.getBoolean(SettingsPreferenceKeys.SWIPE_UP_FULLSCREEN, true)

    val switchPlayerKernel: String
        get() = preferenceSp.getString(
            SettingsPreferenceKeys.SWITCH_PLAYER_KERNEL,
            KernelType.ExoPlayer.name
        ) ?: KernelType.ExoPlayer.name

    val showBottomProgress: Boolean
        get() = preferenceSp.getBoolean(
            SettingsPreferenceKeys.SHOW_BOTTOM_PROGRESS,
            true
        )

    val playerSpeed: Float
        get() = preferenceSp.getString(
            SettingsPreferenceKeys.PLAYER_SPEED,
            PlayerDefaults.DEF_SPEED.toString()
        )?.toFloat() ?: PlayerDefaults.DEF_SPEED

    val slideSensitivity: Int
        get() = preferenceSp.getInt(
            SettingsPreferenceKeys.SLIDE_SENSITIVITY,
            PlayerDefaults.DEF_PROGRESS_SLIDE_SENSITIVITY
        )

    val longPressSpeedTime: Float
        get() = preferenceSp.getString(
            SettingsPreferenceKeys.LONG_PRESS_SPEED_TIMES,
            PlayerDefaults.DEF_LONG_PRESS_SPEED_TIMES.toString()
        )?.toFloat() ?: PlayerDefaults.DEF_LONG_PRESS_SPEED_TIMES

    val videoLanguage: String
        get() = preferenceSp.getString(SettingsPreferenceKeys.VIDEO_LANGUAGE, "zhs") ?: "zht"

    val videoQuality: String
        get() = preferenceSp.getString(SettingsPreferenceKeys.DEFAULT_VIDEO_QUALITY, "1080P") ?: "1080P"

    val showPlayedIndicator: Boolean
        get() = settingsStore.preferences.getBoolean(SettingsPreferenceKeys.SHOW_PLAYED_INDICATOR, true)

    val watchedProgressThreshold: Int
        get() = preferenceSp.getInt(SettingsPreferenceKeys.WATCHED_PROGRESS_THRESHOLD, 90)

    val autoPlayNext: Boolean
        get() = preferenceSp.getBoolean(SettingsPreferenceKeys.AUTO_PLAY_NEXT, false)

    val reverseSeriesOrder: Boolean
        get() = preferenceSp.getBoolean(SettingsPreferenceKeys.REVERSE_SERIES_ORDER, false)

    val autoPlayOnEnter: Boolean
        get() = preferenceSp.getBoolean(SettingsPreferenceKeys.AUTO_PLAY_ON_ENTER, false)

    val relatedVideoAsTab: Boolean
        get() = preferenceSp.getBoolean(SettingsPreferenceKeys.RELATED_VIDEO_AS_TAB, false)

    val searchPagination: Boolean
        get() = preferenceSp.getBoolean(SettingsPreferenceKeys.SEARCH_PAGINATION, false)

    val searchGridColumnsConfig: SearchGridColumnsConfig
        get() = SearchGridColumnsConfig(
            compactColumns = preferenceSp.getInt(
                SettingsPreferenceKeys.SEARCH_GRID_COLUMNS_COMPACT,
                SearchGridColumnsConfig.DEFAULT_COMPACT_COLUMNS,
            ),
            mediumColumns = preferenceSp.getInt(
                SettingsPreferenceKeys.SEARCH_GRID_COLUMNS_MEDIUM,
                SearchGridColumnsConfig.DEFAULT_MEDIUM_COLUMNS,
            ),
            expandedColumns = preferenceSp.getInt(
                SettingsPreferenceKeys.SEARCH_GRID_COLUMNS_EXPANDED,
                SearchGridColumnsConfig.DEFAULT_EXPANDED_COLUMNS,
            ),
            largeColumns = preferenceSp.getInt(
                SettingsPreferenceKeys.SEARCH_GRID_COLUMNS_LARGE,
                SearchGridColumnsConfig.DEFAULT_LARGE_COLUMNS,
            ),
        )

    val videoGridColumnsConfig: SearchGridColumnsConfig
        get() {
            val legacy = searchGridColumnsConfig
            return SearchGridColumnsConfig(
                compactColumns = preferenceSp.getInt(
                    SettingsPreferenceKeys.VIDEO_GRID_COLUMNS_COMPACT, legacy.compactColumns,
                ),
                mediumColumns = preferenceSp.getInt(
                    SettingsPreferenceKeys.VIDEO_GRID_COLUMNS_MEDIUM, legacy.mediumColumns,
                ),
                expandedColumns = preferenceSp.getInt(
                    SettingsPreferenceKeys.VIDEO_GRID_COLUMNS_EXPANDED, legacy.expandedColumns,
                ),
                largeColumns = preferenceSp.getInt(
                    SettingsPreferenceKeys.VIDEO_GRID_COLUMNS_LARGE, legacy.largeColumns,
                ),
            )
        }

    val horizontalCardCountConfig: HorizontalCardCountConfig
        get() = HorizontalCardCountConfig(
            narrowCount = preferenceSp.getString(
                SettingsPreferenceKeys.HORIZONTAL_CARD_COUNT_NARROW,
                HorizontalCardCountConfig.DEFAULT_NARROW_COUNT.toString(),
            )?.toFloatOrNull() ?: HorizontalCardCountConfig.DEFAULT_NARROW_COUNT,
            compactCount = preferenceSp.getString(
                SettingsPreferenceKeys.HORIZONTAL_CARD_COUNT_COMPACT,
                HorizontalCardCountConfig.DEFAULT_COMPACT_COUNT.toString(),
            )?.toFloatOrNull() ?: HorizontalCardCountConfig.DEFAULT_COMPACT_COUNT,
            mediumCount = preferenceSp.getString(
                SettingsPreferenceKeys.HORIZONTAL_CARD_COUNT_MEDIUM,
                HorizontalCardCountConfig.DEFAULT_MEDIUM_COUNT.toString(),
            )?.toFloatOrNull() ?: HorizontalCardCountConfig.DEFAULT_MEDIUM_COUNT,
            expandedCount = preferenceSp.getString(
                SettingsPreferenceKeys.HORIZONTAL_CARD_COUNT_EXPANDED,
                HorizontalCardCountConfig.DEFAULT_EXPANDED_COUNT.toString(),
            )?.toFloatOrNull() ?: HorizontalCardCountConfig.DEFAULT_EXPANDED_COUNT,
        )

    val fakeLauncherIcon: String
        get() = preferenceSp.getString(
            SettingsPreferenceKeys.FAKE_LAUNCHER_ICON,
            "com.yenaly.han1meviewer.LauncherAliasDefault") ?: "com.yenaly.han1meviewer.LauncherAliasDefault"

    val isAvSite: Boolean
        get() = siteType == SiteType.JAVCHU || baseUrl == HANIME_URL[3]

    val baseUrl: String
        get() = SiteNetworkPrefs.baseUrl(siteType)

    val homeUrl: String
        get() = SiteNetworkPrefs.homeUrl(siteType)

    val useCustomMirrorSite: Boolean
        get() = SiteNetworkPrefs.useCustomMirror(siteType)

    val customMirrorSite: String
        get() = SiteNetworkPrefs.customMirror(siteType)

    val appendCustomMirrorPath: Boolean
        get() = SiteNetworkPrefs.appendCustomPath(siteType)

    val displayUrl: String
        get() = SiteNetworkPrefs.displayUrl(siteType)

    val selectedBaseUrl: String
        get() = preferenceSp.getString(SettingsPreferenceKeys.SELECTED_BASE_URL, HANIME_URL[0])
            ?: HANIME_URL[0]

    val useBuiltInHosts: Boolean
        get() = SiteNetworkPrefs.useBuiltInHosts(siteType)

    val useBackupMediaCdn: Boolean
        get() = preferenceSp.getBoolean(SettingsPreferenceKeys.USE_BACKUP_MEDIA_CDN, false)

    val customHostsData: String
        get() = SiteNetworkPrefs.customHostsData(siteType)

    val useDoH: Boolean
        get() = SiteNetworkPrefs.useDoH(siteType)

    val dohPreset: String
        get() = SiteNetworkPrefs.dohPreset(siteType)

    val dohCustomUrl: String
        get() = SiteNetworkPrefs.dohCustomUrl(siteType)

    val dohBootstrapIps: String
        get() = SiteNetworkPrefs.dohBootstrapIps(siteType)

    val dohTimeoutSeconds: Int
        get() = SiteNetworkPrefs.dohTimeoutSeconds(siteType)

    val whenCountdownRemind: Int
        get() = preferenceSp.getInt(
            SettingsPreferenceKeys.WHEN_COUNTDOWN_REMIND,
            PlayerDefaults.DEF_COUNTDOWN_SEC
        ) * 1_000

    val showCommentWhenCountdown: Boolean
        get() = preferenceSp.getBoolean(
            SettingsPreferenceKeys.SHOW_COMMENT_WHEN_COUNTDOWN,
            false
        )

    val hKeyframesEnable: Boolean
        get() = preferenceSp.getBoolean(
            SettingsPreferenceKeys.H_KEYFRAMES_ENABLE,
            true
        )

    val sharedHKeyframesEnable: Boolean
        get() = preferenceSp.getBoolean(
            SettingsPreferenceKeys.SHARED_H_KEYFRAMES_ENABLE,
            true
        )

    val sharedHKeyframesUseFirst: Boolean
        get() = preferenceSp.getBoolean(
            SettingsPreferenceKeys.SHARED_H_KEYFRAMES_USE_FIRST,
            false
        )

    val proxyType: Int
        get() = SiteNetworkPrefs.proxyType(siteType)

    val proxyIp: String
        get() = SiteNetworkPrefs.proxyIp(siteType)

    val proxyPort: Int
        get() = SiteNetworkPrefs.proxyPort(siteType)

    val isAnalyticsEnabled: Boolean
        get() = preferenceSp.getBoolean(SettingsPreferenceKeys.USE_ANALYTICS, true)

    val downloadCountLimit: Int
        get() = preferenceSp.getInt(
            SettingsPreferenceKeys.DOWNLOAD_COUNT_LIMIT,
            HanimeDownloadManagerV2.MAX_CONCURRENT_DOWNLOAD_DEF
        )

    val collapseDownloadedGroup: Boolean
        get() = preferenceSp.getBoolean(SettingsPreferenceKeys.COLLAPSE_DOWNLOADED_GROUP,false)

    var downloadAutoGroup: Boolean
        get() = preferenceSp.getBoolean(SettingsPreferenceKeys.DOWNLOAD_AUTO_GROUP, true)
        set(value) = preferenceSp.edit {
            putBoolean(SettingsPreferenceKeys.DOWNLOAD_AUTO_GROUP, value)
        }

    var downloadGroupNameFromSeriesName: Boolean
        get() = preferenceSp.getBoolean(
            SettingsPreferenceKeys.DOWNLOAD_GROUP_NAME_FROM_SERIES_NAME,
            false,
        )
        set(value) = preferenceSp.edit {
            putBoolean(SettingsPreferenceKeys.DOWNLOAD_GROUP_NAME_FROM_SERIES_NAME, value)
        }

    var downloadGroupNameTraditional: Boolean
        get() = preferenceSp.getBoolean(
            SettingsPreferenceKeys.DOWNLOAD_GROUP_TRADITIONAL,
            videoLanguage == "zht",
        )
        set(value) = preferenceSp.edit {
            putBoolean(SettingsPreferenceKeys.DOWNLOAD_GROUP_TRADITIONAL, value)
        }
    val isUsePrivateStorage: Boolean
        get() = preferenceSp.getBoolean(SettingsPreferenceKeys.USE_PRIVATE_STORAGE,true)
    val safDownloadPath: String?
        get() = preferenceSp.getString(SafFileManager.KEY_TREE_URI,null)

    val useDarkMode: String
        get() = preferenceSp.getString(SettingsPreferenceKeys.USE_DARK_MODE,"always_off") ?: "always_off"
    val themeColor: String?
        get() = preferenceSp.getString(SettingsPreferenceKeys.THEME_COLOR, null)
    val pureBlackDarkMode: Boolean
        get() = preferenceSp.getBoolean(SettingsPreferenceKeys.PURE_BLACK_DARK_MODE, false)
    val autoHideBottomNavBar: Boolean
        get() = preferenceSp.getBoolean(SettingsPreferenceKeys.AUTO_HIDE_BOTTOM_NAV_BAR, false)
    val allowResumePlayback: Boolean
        get() = preferenceSp.getBoolean(SettingsPreferenceKeys.ALLOW_RESUME_PLAYBACK,true)

    val searchArtistIgnoreVideoType: Boolean
        get() = preferenceSp.getBoolean(SettingsPreferenceKeys.SEARCH_ARTIST_IGNORE_VIDEO_TYPE,false)

    val disableMobileDataWarning: Boolean
        get() = preferenceSp.getBoolean(SettingsPreferenceKeys.DISABLE_MOBILE_DATA_WARNING,false)

    val hideAppPreview: Boolean
        get() = preferenceSp.getBoolean(SettingsPreferenceKeys.HIDE_APP_PREVIEW, false)

    /** Auto-fill (and remember) the last successful login of every site. On by default. */
    val autofillLoginEnabled: Boolean
        get() = preferenceSp.getBoolean(SettingsPreferenceKeys.AUTOFILL_LOGIN, true)

    val downloadWifiOnly: Boolean
        get() = preferenceSp.getBoolean(SettingsPreferenceKeys.DOWNLOAD_WIFI_ONLY, false)

    val appFontScale: AppFontScale
        get() = AppFontScale.fromKey(
            preferenceSp.getString(SettingsPreferenceKeys.APP_FONT_SCALE, AppFontScale.DEFAULT.key)
        )

    val ignoreSystemDisplaySize: Boolean
        get() = preferenceSp.getBoolean(
            SettingsPreferenceKeys.IGNORE_SYSTEM_DISPLAY_SIZE,
            AppDisplayDensity.DEFAULT_ENABLED,
        )

    val showExitConfirm: Boolean
        get() = preferenceSp.getBoolean(SettingsPreferenceKeys.SHOW_EXIT_CONFIRM, true)

    val mpvProfile: String
        get() = preferenceSp.getString(SettingsPreferenceKeys.MPV_PROFILE, "fast") ?: "fast"

    val enableGPUNextRenderer: Boolean
        get() = preferenceSp.getBoolean(SettingsPreferenceKeys.ENABLE_GPU_NEXT_RENDERER, false)

    val mpvInterpolation: Boolean
        get() = preferenceSp.getBoolean(SettingsPreferenceKeys.MPV_INTERPOLATION, false)

    val mpvDeband: Boolean
        get() = preferenceSp.getBoolean(SettingsPreferenceKeys.MPV_DEBAND, true)

    val mpvFramedrop: Boolean
        get() = preferenceSp.getBoolean(SettingsPreferenceKeys.MPV_FRAMEDROP, true)

    val mpvHwdec: String
        get() = preferenceSp.getString(SettingsPreferenceKeys.MPV_HWDEC, "Auto")?: "Auto"

    val mpvCacheSecs: Int
        get() = preferenceSp.getInt(SettingsPreferenceKeys.MPV_CACHE_SECS, 60)

    val mpvTlsVerify: Boolean
        get() = preferenceSp.getBoolean(SettingsPreferenceKeys.MPV_TLS_VERIFY, true)

    val mpvNetworkTimeout: Int
        get() = preferenceSp.getInt(SettingsPreferenceKeys.MPV_NETWORK_TIMEOUT, 10)

    val customMpvParams: String
        get() = preferenceSp.getString(SettingsPreferenceKeys.CUSTOM_PARAMS,"")?: ""

    val downloadSpeedLimit: Long
        get() {
            val index = preferenceSp.getInt(
                SettingsPreferenceKeys.DOWNLOAD_SPEED_LIMIT,
                SpeedLimitInterceptor.NO_LIMIT_INDEX
            )
            return SpeedLimitInterceptor.SPEED_BYTES[index]
        }

    val missAvUuid: String
        get() {
            var uuid = preferenceSp.getString("missav_uuid", null)
            if (uuid == null) {
                uuid = java.util.UUID.randomUUID().toString()
                preferenceSp.edit { putString("missav_uuid", uuid) }
            }
            return uuid
        }

    companion object {
        private const val USAGE_NOTICE_ACCEPTED = "usage_notice_accepted"
        private const val YEAR_REVIEW_PROMPT_DATE = "year_review_prompt_date"
        private const val LAST_HANDLED_CLIPBOARD = "last_handled_clipboard"
        private const val UPDATE_NODE_ID = "update_node_id"
        private const val DISABLED_SITES = "disabled_sites"
        private const val CONFIRM_SITE_SWITCH = "confirm_site_switch"
        private const val PINNED_SITES = "pinned_sites"
        private const val SITE_SWITCH_LAYOUT = "site_switch_layout"

        fun get(): Preferences = CoreEntryPoint.get(applicationContext).preferences()

        val preferenceSp: SharedPreferences
            get() = get().preferenceSp

        var isAlreadyLogin: Boolean
            get() = get().isAlreadyLogin
            set(value) { get().isAlreadyLogin = value }

        val loginStateFlow
            get() = get().loginStateFlow

        var usageNoticeAccepted: Boolean
            get() = get().usageNoticeAccepted
            set(value) { get().usageNoticeAccepted = value }

        var yearReviewPromptDate: String
            get() = get().yearReviewPromptDate
            set(value) { get().yearReviewPromptDate = value }

        var lastHandledClipboard: String
            get() = get().lastHandledClipboard
            set(value) { get().lastHandledClipboard = value }

        val savedUserId: String
            get() = get().savedUserId

        var loginCookie
            get() = get().loginCookie
            set(value) { get().loginCookie = value }

        val loginCookieStateFlow
            get() = get().loginCookieStateFlow

        var cloudFlareCookie
            get() = get().cloudFlareCookie
            set(value) { get().cloudFlareCookie = value }

        val cloudFlareCookieStateFlow
            get() = get().cloudFlareCookieStateFlow

        var updateNodeId: String
            get() = get().updateNodeId
            set(value) { get().updateNodeId = value }

        var lastUpdatePopupTime
            get() = get().lastUpdatePopupTime
            set(value) { get().lastUpdatePopupTime = value }

        val updatePopupIntervalDays
            get() = get().updatePopupIntervalDays

        val autoCheckUpdate
            get() = get().autoCheckUpdate

        val updateInstaller: String
            get() = get().updateInstaller

        val useCIUpdateChannel
            get() = get().useCIUpdateChannel

        @OptIn(ExperimentalTime::class)
        val isUpdateDialogVisible: Boolean
            get() = get().isUpdateDialogVisible

        var siteType: SiteType
            get() = get().siteType
            set(value) { get().siteType = value }

        var disabledSites: Set<SiteType>
            get() = get().disabledSites
            set(value) { get().disabledSites = value }

        var confirmSiteSwitch: Boolean
            get() = get().confirmSiteSwitch
            set(value) { get().confirmSiteSwitch = value }

        var siteSwitchLayout: SiteSwitchLayout
            get() = get().siteSwitchLayout
            set(value) { get().siteSwitchLayout = value }

        fun isSiteEnabled(site: SiteType): Boolean = get().isSiteEnabled(site)

        fun setSiteEnabled(site: SiteType, enabled: Boolean): Boolean = get().setSiteEnabled(site, enabled)

        var pinnedSites: List<SiteType>
            get() = get().pinnedSites
            set(value) { get().pinnedSites = value }

        fun isSitePinned(site: SiteType): Boolean = get().isSitePinned(site)

        fun pinSite(site: SiteType) = get().pinSite(site)

        fun unpinSite(site: SiteType) = get().unpinSite(site)

        val missAvBaseUrl: String
            get() = get().missAvBaseUrl

        var missAvLockQuality: Boolean
            get() = get().missAvLockQuality
            set(value) { get().missAvLockQuality = value }

        var missAvSubtitleSource: String
            get() = get().missAvSubtitleSource
            set(value) { get().missAvSubtitleSource = value }

        var missAvSubtitleCatLanguage: String
            get() = get().missAvSubtitleCatLanguage
            set(value) { get().missAvSubtitleCatLanguage = value }

        var missAvSubtitleCatTranslate: Boolean
            get() = get().missAvSubtitleCatTranslate
            set(value) { get().missAvSubtitleCatTranslate = value }

        var missAvPreferredQuality: String
            get() = get().missAvPreferredQuality
            set(value) { get().missAvPreferredQuality = value }

        fun resetMissAvCustomization() = get().resetMissAvCustomization()

        val hentaiMamaBaseUrl: String
            get() = get().hentaiMamaBaseUrl

        val fapFolderBaseUrl: String
            get() = get().fapFolderBaseUrl

        val supJavBaseUrl: String
            get() = get().supJavBaseUrl

        val rouVideoBaseUrl: String
            get() = get().rouVideoBaseUrl

        val xHamsterBaseUrl: String
            get() = get().xHamsterBaseUrl

        val buonduaBaseUrl: String
            get() = get().buonduaBaseUrl

        val blinkgirlBaseUrl: String
            get() = get().blinkgirlBaseUrl

        val cosplayteleBaseUrl: String
            get() = get().cosplayteleBaseUrl

        val cosplayboobsBaseUrl: String
            get() = get().cosplayboobsBaseUrl

        val strawberryFieldsBaseUrl: String
            get() = get().strawberryFieldsBaseUrl

        val coserBaseUrl: String
            get() = get().coserBaseUrl

        val coomerBaseUrl: String
            get() = get().coomerBaseUrl

        val leakgalleryBaseUrl: String
            get() = get().leakgalleryBaseUrl

        val fullVideosBaseUrl: String
            get() = get().fullVideosBaseUrl

        val wumaobiBaseUrl: String
            get() = get().wumaobiBaseUrl

        val fuckingSessionBaseUrl: String
            get() = get().fuckingSessionBaseUrl

        val bestBondageVideosBaseUrl: String
            get() = get().bestBondageVideosBaseUrl

        val hornySimpBaseUrl: String
            get() = get().hornySimpBaseUrl

        val redGifsBaseUrl: String
            get() = get().redGifsBaseUrl

        val xxxTubeBaseUrl: String
            get() = get().xxxTubeBaseUrl
        val pimpBunnyBaseUrl: String
            get() = get().pimpBunnyBaseUrl
        val sxyprnBaseUrl: String
            get() = get().sxyprnBaseUrl
        val latestLeaksBaseUrl: String
            get() = get().latestLeaksBaseUrl
        val xxxParodyHdBaseUrl: String
            get() = get().xxxParodyHdBaseUrl
        val pornHoarderBaseUrl: String
            get() = get().pornHoarderBaseUrl
        val pornOneBaseUrl: String
            get() = get().pornOneBaseUrl
        val pornHubBaseUrl: String
            get() = get().pornHubBaseUrl

        val cosplayPornTubeBaseUrl: String
            get() = get().cosplayPornTubeBaseUrl

        val balbumsBaseUrl: String
            get() = get().balbumsBaseUrl

        val xfetishBaseUrl: String
            get() = get().xfetishBaseUrl

        val candidShinyBaseUrl: String
            get() = get().candidShinyBaseUrl

        val camCapsBaseUrl: String
            get() = get().camCapsBaseUrl

        val azNudeBaseUrl: String
            get() = get().azNudeBaseUrl

        val thotvidBaseUrl: String
            get() = get().thotvidBaseUrl

        val javMostBaseUrl: String
            get() = get().javMostBaseUrl

        val perverZijaBaseUrl: String
            get() = get().perverZijaBaseUrl

        val javDockBaseUrl: String
            get() = get().javDockBaseUrl

        val javGuruBaseUrl: String
            get() = get().javGuruBaseUrl

        val javchuBaseUrl: String
            get() = get().javchuBaseUrl

        val onAirBaseUrl: String
            get() = get().onAirBaseUrl

        val strawberryBaseUrl: String
            get() = get().strawberryBaseUrl

        val allowPipMode: Boolean
            get() = get().allowPipMode

        val pinVideoToTop: Boolean
            get() = get().pinVideoToTop

        val pinchZoomFullscreen: Boolean
            get() = get().pinchZoomFullscreen

        val swipeUpFullscreen: Boolean
            get() = get().swipeUpFullscreen

        val switchPlayerKernel: String
            get() = get().switchPlayerKernel

        val showBottomProgress: Boolean
            get() = get().showBottomProgress

        val playerSpeed: Float
            get() = get().playerSpeed

        val slideSensitivity: Int
            get() = get().slideSensitivity

        val longPressSpeedTime: Float
            get() = get().longPressSpeedTime

        val videoLanguage: String
            get() = get().videoLanguage

        val videoQuality: String
            get() = get().videoQuality

        val showPlayedIndicator: Boolean
            get() = get().showPlayedIndicator

        val watchedProgressThreshold: Int
            get() = get().watchedProgressThreshold

        val autoPlayNext: Boolean
            get() = get().autoPlayNext

        val reverseSeriesOrder: Boolean
            get() = get().reverseSeriesOrder

        val autoPlayOnEnter: Boolean
            get() = get().autoPlayOnEnter

        val relatedVideoAsTab: Boolean
            get() = get().relatedVideoAsTab

        val searchPagination: Boolean
            get() = get().searchPagination

        val searchGridColumnsConfig: SearchGridColumnsConfig
            get() = get().searchGridColumnsConfig

        val videoGridColumnsConfig: SearchGridColumnsConfig
            get() = get().videoGridColumnsConfig

        val horizontalCardCountConfig: HorizontalCardCountConfig
            get() = get().horizontalCardCountConfig

        val fakeLauncherIcon: String
            get() = get().fakeLauncherIcon

        val isAvSite: Boolean
            get() = get().isAvSite

        val baseUrl: String
            get() = get().baseUrl

        val homeUrl: String
            get() = get().homeUrl

        val useCustomMirrorSite: Boolean
            get() = get().useCustomMirrorSite

        val customMirrorSite: String
            get() = get().customMirrorSite

        val appendCustomMirrorPath: Boolean
            get() = get().appendCustomMirrorPath

        val displayUrl: String
            get() = get().displayUrl

        val selectedBaseUrl: String
            get() = get().selectedBaseUrl

        val useBuiltInHosts: Boolean
            get() = get().useBuiltInHosts

        val useBackupMediaCdn: Boolean
            get() = get().useBackupMediaCdn

        val customHostsData: String
            get() = get().customHostsData

        val useDoH: Boolean
            get() = get().useDoH

        val dohPreset: String
            get() = get().dohPreset

        val dohCustomUrl: String
            get() = get().dohCustomUrl

        val dohBootstrapIps: String
            get() = get().dohBootstrapIps

        val dohTimeoutSeconds: Int
            get() = get().dohTimeoutSeconds

        val whenCountdownRemind: Int
            get() = get().whenCountdownRemind

        val showCommentWhenCountdown: Boolean
            get() = get().showCommentWhenCountdown

        val hKeyframesEnable: Boolean
            get() = get().hKeyframesEnable

        val sharedHKeyframesEnable: Boolean
            get() = get().sharedHKeyframesEnable

        val sharedHKeyframesUseFirst: Boolean
            get() = get().sharedHKeyframesUseFirst

        val proxyType: Int
            get() = get().proxyType

        val proxyIp: String
            get() = get().proxyIp

        val proxyPort: Int
            get() = get().proxyPort

        val isAnalyticsEnabled: Boolean
            get() = get().isAnalyticsEnabled

        val downloadCountLimit: Int
            get() = get().downloadCountLimit

        val collapseDownloadedGroup: Boolean
            get() = get().collapseDownloadedGroup

        var downloadAutoGroup: Boolean
            get() = get().downloadAutoGroup
            set(value) { get().downloadAutoGroup = value }

        var downloadGroupNameFromSeriesName: Boolean
            get() = get().downloadGroupNameFromSeriesName
            set(value) { get().downloadGroupNameFromSeriesName = value }

        var downloadGroupNameTraditional: Boolean
            get() = get().downloadGroupNameTraditional
            set(value) { get().downloadGroupNameTraditional = value }

        val isUsePrivateStorage: Boolean
            get() = get().isUsePrivateStorage

        val safDownloadPath: String?
            get() = get().safDownloadPath

        val useDarkMode: String
            get() = get().useDarkMode

        val themeColor: String?
            get() = get().themeColor

        val pureBlackDarkMode: Boolean
            get() = get().pureBlackDarkMode

        val autoHideBottomNavBar: Boolean
            get() = get().autoHideBottomNavBar

        val allowResumePlayback: Boolean
            get() = get().allowResumePlayback

        val searchArtistIgnoreVideoType: Boolean
            get() = get().searchArtistIgnoreVideoType

        val disableMobileDataWarning: Boolean
            get() = get().disableMobileDataWarning

        val hideAppPreview: Boolean
            get() = get().hideAppPreview

        val autofillLoginEnabled: Boolean
            get() = get().autofillLoginEnabled

        val downloadWifiOnly: Boolean
            get() = get().downloadWifiOnly

        val appFontScale: AppFontScale
            get() = get().appFontScale

        val ignoreSystemDisplaySize: Boolean
            get() = get().ignoreSystemDisplaySize

        val showExitConfirm: Boolean
            get() = get().showExitConfirm

        val mpvProfile: String
            get() = get().mpvProfile

        val enableGPUNextRenderer: Boolean
            get() = get().enableGPUNextRenderer

        val mpvInterpolation: Boolean
            get() = get().mpvInterpolation

        val mpvDeband: Boolean
            get() = get().mpvDeband

        val mpvFramedrop: Boolean
            get() = get().mpvFramedrop

        val mpvHwdec: String
            get() = get().mpvHwdec

        val mpvCacheSecs: Int
            get() = get().mpvCacheSecs

        val mpvTlsVerify: Boolean
            get() = get().mpvTlsVerify

        val mpvNetworkTimeout: Int
            get() = get().mpvNetworkTimeout

        val customMpvParams: String
            get() = get().customMpvParams

        val downloadSpeedLimit: Long
            get() = get().downloadSpeedLimit

        val missAvUuid: String
            get() = get().missAvUuid
    }
}
