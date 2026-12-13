package com.yenaly.han1meviewer.ui.navigation.settings

import com.yenaly.han1meviewer.ui.screen.settings.PlayerMediaControlsSetting
import com.yenaly.han1meviewer.ui.component.SettingNavigationItem
import com.yenaly.han1meviewer.ui.component.SettingSectionHeader
import com.yenaly.han1meviewer.ui.component.ChoiceDialog
import com.yenaly.han1meviewer.util.PlayerOrientation
import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.ui.screen.settings.PlayerSiteSelector
import com.yenaly.han1meviewer.ui.screen.settings.SitePlayerSettingsScreen
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.content.edit
import com.yenaly.han1meviewer.Preferences
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.ui.player.PlayerDefaults
import com.yenaly.han1meviewer.ui.player.kernel.KernelType
import com.yenaly.han1meviewer.ui.screen.settings.PlayerSettingsScreen
import com.yenaly.han1meviewer.ui.screen.settings.PlayerSettingsUiState

private const val PLAYER_SWITCH_PLAYER_KERNEL = "switch_player_kernel"
private const val PLAYER_SHOW_BOTTOM_PROGRESS = "show_bottom_progress"
private const val PLAYER_SPEED = "player_speed"
private const val PLAYER_SLIDE_SENSITIVITY = "slide_sensitivity"
private const val PLAYER_LONG_PRESS_SPEED_TIMES = "long_press_speed_times"

@Composable
fun PlayerSettingsRouteScreen(
    onNavigateToMpvSettings: () -> Unit,
    onNavigateToMediaControls: () -> Unit = {},
) {
    val context = LocalContext.current
    var refreshKey by remember { mutableIntStateOf(0) }
    val uiState = remember(refreshKey, context) { buildPlayerSettingsUiState(context) }

    val pipToggle = com.yenaly.han1meviewer.ui.component.player.rememberPipEnableHandler {
        saveBoolean(SettingsPreferenceKeys.ALLOW_PIP_MODE, it)
        refreshKey++
    }

    var selectedSite by rememberSaveable { mutableStateOf(SiteType.HANIME) }
    val header: @Composable () -> Unit = {
        Column {
            SettingSectionHeader(stringResource(R.string.site_player_section_global))
            FullscreenOrientationSetting()
            PlayerMediaControlsSetting(onClick = onNavigateToMediaControls)
            PlayerSiteSelector(selected = selectedSite, onSelect = { selectedSite = it })
        }
    }
    if (selectedSite != SiteType.HANIME && selectedSite != SiteType.JAVCHU) {
        SitePlayerSettingsScreen(
            site = selectedSite,
            modifier = Modifier.fillMaxSize(),
            header = header,
        )
        return
    }
    PlayerSettingsScreen(
        state = uiState,
        header = header,
        kernelOptions = KernelType.entries.map { it.name to it.name },
        speedOptions = PlayerDefaults.speedStringArray.zip(PlayerDefaults.speedArray.map { it.toString() }),
        longPressSpeedOptions = listOf(
            stringResource(R.string.d_speed_times, 1f) to "1",
            stringResource(R.string.d_speed_times, 1.5f) to "1.5",
            stringResource(R.string.d_speed_times, 2f) to "2",
            "${
                stringResource(
                    R.string.d_speed_times,
                    2.5f
                )
            } (${stringResource(R.string.default_)})" to "2.5",
            stringResource(R.string.d_speed_times, 2.8f) to "2.8",
            stringResource(R.string.d_speed_times, 3f) to "3",
            stringResource(R.string.d_speed_times, 3.2f) to "3.2",
            stringResource(R.string.d_speed_times, 3.5f) to "3.5",
            stringResource(R.string.d_speed_times, 3.8f) to "3.8",
            stringResource(R.string.d_speed_times, 4f) to "4",
        ),
        onKernelChange = {
            saveString(PLAYER_SWITCH_PLAYER_KERNEL, it)
            refreshKey++
        },
        onShowBottomProgressChange = {
            saveBoolean(PLAYER_SHOW_BOTTOM_PROGRESS, it)
            refreshKey++
        },
        onPlayerSpeedChange = {
            saveString(PLAYER_SPEED, it)
            refreshKey++
        },
        onLongPressSpeedChange = {
            saveString(PLAYER_LONG_PRESS_SPEED_TIMES, it)
            refreshKey++
        },
        onSlideSensitivityChange = {
            Preferences.preferenceSp.edit { putInt(PLAYER_SLIDE_SENSITIVITY, it) }
            refreshKey++
        },
        onOpenMpvSettings = onNavigateToMpvSettings,
        onPinVideoChange = {
            saveBoolean(SettingsPreferenceKeys.PIN_VIDEO_TO_TOP, it)
            refreshKey++
        },
        onAllowPipModeChange = pipToggle,
        onPinchZoomChange = {
            saveBoolean(SettingsPreferenceKeys.PINCH_ZOOM_FULLSCREEN, it)
            refreshKey++
        },
        onSwipeUpFullscreenChange = {
            saveBoolean(SettingsPreferenceKeys.SWIPE_UP_FULLSCREEN, it)
            refreshKey++
        },
    )
}

@Composable
private fun FullscreenOrientationSetting() {
    var mode by remember { mutableStateOf(PlayerOrientation.instance().mode) }
    var showDialog by rememberSaveable { mutableStateOf(false) }
    val options = listOf(
        stringResource(R.string.player_orientation_auto) to PlayerOrientation.AUTO,
        stringResource(R.string.player_orientation_landscape) to PlayerOrientation.LANDSCAPE,
        stringResource(R.string.player_orientation_portrait) to PlayerOrientation.PORTRAIT,
    )
    ChoiceDialog(
        visible = showDialog,
        title = stringResource(R.string.player_fullscreen_orientation),
        options = options,
        selectedValue = mode,
        onDismiss = { showDialog = false },
        onSelect = {
            showDialog = false
            PlayerOrientation.instance().mode = it
            mode = it
        },
    )
    SettingNavigationItem(
        title = stringResource(R.string.player_fullscreen_orientation),
        summary = stringResource(R.string.player_fullscreen_orientation_summary),
        iconRes = R.drawable.ic_screen_rotation_24,
        valueText = options.firstOrNull { it.second == mode }?.first,
        onClick = { showDialog = true },
    )
}

private fun buildPlayerSettingsUiState(context: Context): PlayerSettingsUiState {
    val kernel = Preferences.switchPlayerKernel
    val isMpvPlayer = kernel == KernelType.MpvPlayer.name
    val currentSpeed = Preferences.playerSpeed
    val currentLongPressSpeed = Preferences.longPressSpeedTime
    val speedDisplay = PlayerDefaults.speedStringArray.getOrElse(
        PlayerDefaults.speedArray.indexOfFirst { it == currentSpeed }.takeIf { it >= 0 }
            ?: PlayerDefaults.DEF_SPEED_INDEX
    ) { PlayerDefaults.speedStringArray[PlayerDefaults.DEF_SPEED_INDEX] }
    val longPressDisplay = context.getString(R.string.d_speed_times, currentLongPressSpeed)
    return PlayerSettingsUiState(
        kernel = kernel,
        kernelDisplay = kernel,
        mpvSettingsEnabled = isMpvPlayer,
        mpvSettingsSummary = if (isMpvPlayer) {
            context.getString(R.string.mpv_advanced_settings_summary)
        } else {
            context.getString(R.string.mpv_settings_disabled_summary)
        },
        showBottomProgress = Preferences.showBottomProgress,
        playerSpeed = currentSpeed.toString(),
        playerSpeedLabel = speedDisplay,
        longPressSpeedTimes = currentLongPressSpeed.toString(),
        longPressSpeedTimesLabel = longPressDisplay,
        slideSensitivity = Preferences.slideSensitivity,
        slideSensitivitySummary = toPrettySensitivityString(context, Preferences.slideSensitivity),
        pinVideoToTop = Preferences.pinVideoToTop,
        allowPipMode = Preferences.allowPipMode,
        pinchZoom = Preferences.pinchZoomFullscreen,
        swipeUpFullscreen = Preferences.swipeUpFullscreen,
    )
}
