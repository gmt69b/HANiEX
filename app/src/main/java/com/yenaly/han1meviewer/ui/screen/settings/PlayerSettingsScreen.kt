package com.yenaly.han1meviewer.ui.screen.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.ui.component.ChoiceDialog
import com.yenaly.han1meviewer.ui.component.SettingNavigationItem
import com.yenaly.han1meviewer.ui.component.SettingSectionHeader
import com.yenaly.han1meviewer.ui.component.SettingSliderItem
import com.yenaly.han1meviewer.ui.component.SettingSwitchItem
import com.yenaly.han1meviewer.ui.component.lazy.LazyColumn
import com.yenaly.han1meviewer.ui.preview.ComponentPreview

data class PlayerSettingsUiState(
    val kernel: String,
    val kernelDisplay: String,
    val mpvSettingsEnabled: Boolean,
    val mpvSettingsSummary: String,
    val showBottomProgress: Boolean,
    val playerSpeed: String,
    val playerSpeedLabel: String,
    val longPressSpeedTimes: String,
    val longPressSpeedTimesLabel: String,
    val slideSensitivity: Int,
    val slideSensitivitySummary: String,
    val pinVideoToTop: Boolean = false,
    val allowPipMode: Boolean = false,
    val pinchZoom: Boolean = false,
    val swipeUpFullscreen: Boolean = true,
)

private enum class PlayerChoiceDialog {
    Kernel,
    Speed,
    LongPressSpeed,
}

@Composable
fun PlayerSettingsScreen(
    state: PlayerSettingsUiState,
    kernelOptions: List<Pair<String, String>>,
    speedOptions: List<Pair<String, String>>,
    longPressSpeedOptions: List<Pair<String, String>>,
    onKernelChange: (String) -> Unit,
    onShowBottomProgressChange: (Boolean) -> Unit,
    onPlayerSpeedChange: (String) -> Unit,
    onLongPressSpeedChange: (String) -> Unit,
    onSlideSensitivityChange: (Int) -> Unit,
    onOpenMpvSettings: () -> Unit,
    onPinVideoChange: (Boolean) -> Unit = {},
    onAllowPipModeChange: (Boolean) -> Unit = {},
    onPinchZoomChange: (Boolean) -> Unit = {},
    onSwipeUpFullscreenChange: (Boolean) -> Unit = {},
    header: @Composable () -> Unit = {},
) {
    var activeDialog by rememberSaveable { mutableStateOf<PlayerChoiceDialog?>(null) }

    ChoiceDialog(
        visible = activeDialog == PlayerChoiceDialog.Kernel,
        title = stringResource(R.string.switch_player_kernel),
        options = kernelOptions,
        selectedValue = state.kernel,
        onDismiss = { activeDialog = null },
        onSelect = {
            activeDialog = null
            onKernelChange(it)
        },
    )

    ChoiceDialog(
        visible = activeDialog == PlayerChoiceDialog.Speed,
        title = stringResource(R.string.default_playback_speed),
        options = speedOptions,
        selectedValue = state.playerSpeed,
        onDismiss = { activeDialog = null },
        onSelect = {
            activeDialog = null
            onPlayerSpeedChange(it)
        },
    )

    ChoiceDialog(
        visible = activeDialog == PlayerChoiceDialog.LongPressSpeed,
        title = stringResource(R.string.long_press_speed_multiplier),
        options = longPressSpeedOptions,
        selectedValue = state.longPressSpeedTimes,
        onDismiss = { activeDialog = null },
        onSelect = {
            activeDialog = null
            onLongPressSpeedChange(it)
        },
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        item(key = "header") { header() }

        item(key = "section_engine") {
            SettingSectionHeader(stringResource(R.string.site_player_group_engine))
        }

        item {
            SettingNavigationItem(
                title = stringResource(R.string.switch_player_kernel),
                valueText = state.kernelDisplay,
                iconRes = R.drawable.baseline_atomic_24,
                onClick = { activeDialog = PlayerChoiceDialog.Kernel },
            )
        }

        item {
            SettingNavigationItem(
                title = stringResource(R.string.mpv_advanced_settings),
                summary = state.mpvSettingsSummary,
                iconRes = R.drawable.baseline_player_24,
                onClick = onOpenMpvSettings,
                enabled = state.mpvSettingsEnabled,
                valueText = null,
            )
        }

        item(key = "section_playback") {
            SettingSectionHeader(stringResource(R.string.site_player_group_playback))
        }

        item {
            SettingNavigationItem(
                title = stringResource(R.string.default_playback_speed),
                valueText = state.playerSpeedLabel,
                iconRes = R.drawable.baseline_speed2_24,
                onClick = { activeDialog = PlayerChoiceDialog.Speed },
            )
        }

        item(key = "section_display") {
            SettingSectionHeader(stringResource(R.string.site_player_group_display))
        }

        item {
            SettingSwitchItem(
                title = stringResource(R.string.site_player_pin_video_title),
                summary = stringResource(R.string.site_player_pin_video_summary),
                checked = state.pinVideoToTop,
                iconRes = R.drawable.ic_settings_aspect_ratio_24,
                onCheckedChange = onPinVideoChange,
            )
        }

        item {
            SettingSwitchItem(
                title = stringResource(R.string.site_player_auto_pip_title),
                summary = stringResource(R.string.site_player_auto_pip_summary),
                checked = state.allowPipMode,
                iconRes = R.drawable.ic_pip_mode,
                onCheckedChange = onAllowPipModeChange,
            )
        }

        item {
            SettingSwitchItem(
                title = stringResource(R.string.site_player_pinch_zoom_title),
                summary = stringResource(R.string.site_player_pinch_zoom_summary),
                checked = state.pinchZoom,
                iconRes = R.drawable.ic_settings_touch_app_24,
                onCheckedChange = onPinchZoomChange,
            )
        }

        item {
            SettingSwitchItem(
                title = stringResource(R.string.site_player_swipe_up_fullscreen_title),
                summary = stringResource(R.string.site_player_swipe_up_fullscreen_summary),
                checked = state.swipeUpFullscreen,
                iconRes = R.drawable.ic_settings_fullscreen_24,
                onCheckedChange = onSwipeUpFullscreenChange,
            )
        }

        item(key = "section_gestures") {
            SettingSectionHeader(stringResource(R.string.site_player_group_gestures))
        }

        item {
            SettingNavigationItem(
                title = stringResource(R.string.long_press_speed_multiplier),
                valueText = state.longPressSpeedTimesLabel,
                iconRes = R.drawable.baseline_touch_24,
                onClick = { activeDialog = PlayerChoiceDialog.LongPressSpeed },
            )
        }

        item {
            SettingSliderItem(
                title = stringResource(R.string.slide_sensitivity),
                summary = state.slideSensitivitySummary,
                value = state.slideSensitivity,
                valueRange = 1..9,
                iconRes = R.drawable.baseline_speed_24,
                onValueChange = onSlideSensitivityChange,
            )
        }

        item(key = "section_controls") {
            SettingSectionHeader(stringResource(R.string.site_player_group_controls))
        }

        item {
            SettingSwitchItem(
                title = stringResource(R.string.show_bottom_progress),
                checked = state.showBottomProgress,
                iconRes = R.drawable.baseline_seek_24,
                onCheckedChange = onShowBottomProgressChange,
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 420, heightDp = 760)
@Composable
private fun PlayerSettingsScreenPreview() {
    ComponentPreview {
        PlayerSettingsScreen(
            state = PlayerSettingsUiState(
                kernel = "ExoPlayer",
                kernelDisplay = "ExoPlayer",
                mpvSettingsEnabled = false,
                mpvSettingsSummary = stringResource(R.string.mpv_settings_disabled_summary),
                showBottomProgress = true,
                playerSpeed = "1.0",
                playerSpeedLabel = "1.0x",
                longPressSpeedTimes = "2.5",
                longPressSpeedTimesLabel = "2.5倍",
                slideSensitivity = 5,
                slideSensitivitySummary = stringResource(
                    R.string.current_slide_sensitivity,
                    stringResource(R.string.moderate)
                ),
            ),
            kernelOptions = listOf(
                "MediaPlayer" to "MediaPlayer",
                "ExoPlayer" to "ExoPlayer",
                "MpvPlayer" to "MpvPlayer"
            ),
            speedOptions = listOf("1.0x" to "1.0", "1.25x" to "1.25", "1.5x" to "1.5"),
            longPressSpeedOptions = listOf("2.0倍" to "2", "2.5倍" to "2.5", "3.0倍" to "3"),
            onKernelChange = {},
            onShowBottomProgressChange = {},
            onPlayerSpeedChange = {},
            onLongPressSpeedChange = {},
            onSlideSensitivityChange = {},
            onOpenMpvSettings = {},
        )
    }
}
