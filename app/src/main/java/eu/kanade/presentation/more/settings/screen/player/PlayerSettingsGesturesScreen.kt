package eu.kanade.presentation.more.settings.screen.player

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Gesture
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.ZoomIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import eu.kanade.presentation.more.settings.Preference
import eu.kanade.presentation.more.settings.screen.SearchableSettings
import eu.kanade.presentation.util.Screen
import eu.kanade.tachiyomi.ui.player.SingleActionGesture
import eu.kanade.tachiyomi.ui.player.settings.GesturePreferences
import eu.kanade.tachiyomi.ui.player.settings.PlayerPreferences
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.collections.immutable.toPersistentMap
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.WheelTextPicker
import tachiyomi.presentation.core.i18n.stringResource
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get

object PlayerSettingsGesturesScreen : Screen(), SearchableSettings {

    @ReadOnlyComposable
    @Composable
    override fun getTitleRes() = AYMR.strings.pref_player_gestures

    @Composable
    override fun getPreferences(): List<Preference> {
        val gesturePreferences = remember { Injekt.get<GesturePreferences>() }

        return listOf(
            getSlidersGroup(gesturePreferences = gesturePreferences),
            getSeekingGroup(gesturePreferences = gesturePreferences),
            getDoubleTapGroup(gesturePreferences = gesturePreferences),
            getMediaControlsGroup(gesturePreferences = gesturePreferences),
        )
    }

    @Composable
    private fun getSlidersGroup(gesturePreferences: GesturePreferences): Preference.PreferenceGroup {
        val enableVolumeBrightnessGestures = gesturePreferences.gestureVolumeBrightness()
        val swapVol = gesturePreferences.swapVolumeBrightness()

        return Preference.PreferenceGroup(
            title = stringResource(AYMR.strings.pref_category_player_sliders),
            icon = Icons.Outlined.TouchApp,
            preferenceItems = persistentListOf(
                Preference.PreferenceItem.SwitchPreference(
                    preference = enableVolumeBrightnessGestures,
                    title = stringResource(AYMR.strings.enable_volume_brightness_gestures),
                    icon = Icons.Outlined.TouchApp,
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = swapVol,
                    title = stringResource(AYMR.strings.pref_controls_swap_vol_brightness),
                    icon = Icons.Outlined.SwapHoriz,
                ),
                Preference.PreferenceItem.ListPreference(
                    preference = gesturePreferences.horizontalDragSensitivity(),
                    entries = persistentMapOf(
                        50 to "50%",
                        75 to "75%",
                        100 to "100%",
                        125 to "125%",
                        150 to "150%",
                        200 to "200%",
                    ),
                    title = stringResource(TLMR.strings.pref_horizontal_drag_sensitivity_title),
                    icon = Icons.Outlined.SwapHoriz,
                ),
                Preference.PreferenceItem.ListPreference(
                    preference = gesturePreferences.verticalDragSensitivity(),
                    entries = persistentMapOf(
                        50 to "50%",
                        75 to "75%",
                        100 to "100%",
                        125 to "125%",
                        150 to "150%",
                        200 to "200%",
                    ),
                    title = stringResource(TLMR.strings.pref_vertical_drag_sensitivity_title),
                    icon = Icons.Outlined.SwapHoriz,
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = gesturePreferences.enablePinchToZoom(),
                    title = stringResource(TLMR.strings.pref_gesture_pinch_zoom_title),
                    subtitle = stringResource(TLMR.strings.pref_gesture_pinch_zoom_summary),
                    icon = Icons.Outlined.ZoomIn,
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = gesturePreferences.doubleBackUnlock(),
                    title = stringResource(TLMR.strings.pref_gesture_double_back_unlock_title),
                    subtitle = stringResource(TLMR.strings.pref_gesture_double_back_unlock_summary),
                    icon = Icons.Outlined.ArrowBack,
                ),
            ),
        )
    }

    @Composable
    private fun getSeekingGroup(gesturePreferences: GesturePreferences): Preference.PreferenceGroup {
        val scope = rememberCoroutineScope()
        val playerPreferences = remember { Injekt.get<PlayerPreferences>() }
        val enableHorizontalSeekGesture = gesturePreferences.gestureHorizontalSeek()
        val showSeekbar = gesturePreferences.showSeekBar()
        val defaultSkipIntroLength by gesturePreferences.defaultIntroLength().stateIn(scope).collectAsState()
        val skipLengthPreference = gesturePreferences.skipLengthPreference()
        val playerSmoothSeek = gesturePreferences.playerSmoothSeek()
        val enableHoldToSpeed = gesturePreferences.enableHoldToSpeed()
        val isHoldToSpeedEnabled by enableHoldToSpeed.stateIn(scope).collectAsState()
        val holdSpeedSteps = gesturePreferences.holdSpeedSteps()
        var showHoldSpeedStepsDialog by rememberSaveable { mutableStateOf(false) }
        var holdSpeedStepsDraft by rememberSaveable { mutableStateOf(holdSpeedSteps.get()) }
        val parsedHoldSpeedSteps = holdSpeedStepsDraft.split(",").mapNotNull { it.trim().toFloatOrNull() }
            .filter { it in 0.25f..5f }.distinct().sorted()
        val holdSpeedStepsValid = parsedHoldSpeedSteps.size >= 2 &&
            holdSpeedStepsDraft.split(",").all { token -> token.trim().toFloatOrNull()?.let { it in 0.25f..5f } == true }

        var showDialog by rememberSaveable { mutableStateOf(false) }
        if (showDialog) {
            SkipIntroLengthDialog(
                initialSkipIntroLength = defaultSkipIntroLength,
                onDismissRequest = { showDialog = false },
                onValueChanged = { skipIntroLength ->
                    gesturePreferences.defaultIntroLength().set(skipIntroLength)
                    showDialog = false
                },
            )
        }

        if (showHoldSpeedStepsDialog) {
            AlertDialog(
                onDismissRequest = { showHoldSpeedStepsDialog = false },
                title = { Text("Hold + swipe speed steps") },
                text = {
                    androidx.compose.foundation.layout.Column {
                        Text("Enter speeds separated by commas. Example: 0.5, 1, 2, 3.5, 4, 5")
                        OutlinedTextField(
                            value = holdSpeedStepsDraft,
                            onValueChange = { holdSpeedStepsDraft = it },
                            singleLine = false,
                            label = { Text("Playback speeds (x)") },
                            isError = !holdSpeedStepsValid,
                        )
                        if (!holdSpeedStepsValid) {
                            Text("Enter at least two unique speeds between 0.25x and 5x.")
                        }
                    }
                },
                confirmButton = {
                    TextButton(
                        enabled = holdSpeedStepsValid,
                        onClick = {
                            holdSpeedSteps.set(parsedHoldSpeedSteps.joinToString(","))
                            showHoldSpeedStepsDialog = false
                        },
                    ) { Text("Save") }
                },
                dismissButton = {
                    TextButton(onClick = { showHoldSpeedStepsDialog = false }) { Text("Cancel") }
                },
            )
        }

        return Preference.PreferenceGroup(
            title = stringResource(AYMR.strings.pref_category_player_seeking),
            icon = Icons.Outlined.Speed,
            preferenceItems = persistentListOf(
                Preference.PreferenceItem.SwitchPreference(
                    preference = enableHorizontalSeekGesture,
                    title = stringResource(AYMR.strings.enable_horizontal_seek_gesture),
                    subtitle = stringResource(AYMR.strings.enable_horizontal_seek_gesture_summary),
                    icon = Icons.Outlined.SwapHoriz,
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = showSeekbar,
                    title = stringResource(AYMR.strings.pref_show_seekbar),
                    icon = Icons.Outlined.Visibility,
                ),
                Preference.PreferenceItem.TextPreference(
                    title = stringResource(AYMR.strings.pref_default_intro_length),
                    subtitle = "${defaultSkipIntroLength}s",
                    icon = Icons.Outlined.Timer,
                    onClick = { showDialog = true },
                ),
                Preference.PreferenceItem.ListPreference(
                    preference = skipLengthPreference,
                    entries = persistentMapOf(
                        30 to stringResource(AYMR.strings.pref_skip_30),
                        20 to stringResource(AYMR.strings.pref_skip_20),
                        10 to stringResource(AYMR.strings.pref_skip_10),
                        5 to stringResource(AYMR.strings.pref_skip_5),
                        3 to stringResource(AYMR.strings.pref_skip_3),
                        0 to stringResource(AYMR.strings.pref_skip_disable),
                    ),
                    title = stringResource(AYMR.strings.pref_skip_length),
                    icon = Icons.Outlined.Timer,
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = playerSmoothSeek,
                    title = stringResource(AYMR.strings.pref_player_smooth_seek),
                    subtitle = stringResource(AYMR.strings.pref_player_smooth_seek_summary),
                    icon = Icons.Outlined.Speed,
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = enableHoldToSpeed,
                    title = stringResource(TLMR.strings.pref_gesture_hold_speed_title),
                    subtitle = "Hold to boost speed. Swipe left/right to adjust it, then swipe up/down to lock or unlock the selected speed.",
                    icon = Icons.Outlined.PlayArrow,
                ),
                Preference.PreferenceItem.ListPreference(
                    preference = gesturePreferences.defaultHoldSpeed(),
                    entries = persistentMapOf(
                        0.5f to "0.5x",
                        1.0f to "1.0x",
                        1.25f to "1.25x",
                        1.5f to "1.5x",
                        1.75f to "1.75x",
                        2.0f to "2.0x",
                        2.5f to "2.5x",
                        3.0f to "3.0x",
                        3.5f to "3.5x",
                        4.0f to "4.0x",
                        5.0f to "5.0x",
                    ),
                    title = stringResource(TLMR.strings.pref_hold_speed_title),
                    icon = Icons.Outlined.Speed,
                    enabled = isHoldToSpeedEnabled,
                ),
                Preference.PreferenceItem.TextPreference(
                    title = "Custom hold + swipe speed steps",
                    subtitle = holdSpeedSteps.get(),
                    icon = Icons.Outlined.Speed,
                    onClick = {
                        holdSpeedStepsDraft = holdSpeedSteps.get()
                        showHoldSpeedStepsDialog = true
                    },
                    enabled = isHoldToSpeedEnabled,
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = playerPreferences.holdSpeedSliderExpanded(),
                    title = "Expanded hold-to-speed slider",
                    subtitle = "Show the full speed slider card immediately on long-press instead of a compact speed pill",
                    icon = Icons.Outlined.Visibility,
                    enabled = isHoldToSpeedEnabled,
                ),
            ),
        )
    }

    @Composable
    private fun getDoubleTapGroup(gesturePreferences: GesturePreferences): Preference.PreferenceGroup {
        val playerPreferences = remember { Injekt.get<PlayerPreferences>() }
        val leftDoubleTap = gesturePreferences.leftDoubleTapGesture()
        val centerDoubleTap = gesturePreferences.centerDoubleTapGesture()
        val rightDoubleTap = gesturePreferences.rightDoubleTapGesture()
        val showDoubleTapOvals = playerPreferences.showDoubleTapOvals()
        val showSeekIcon = playerPreferences.showSeekIcon()
        val showSeekTimeWhileSeeking = playerPreferences.showSeekTimeWhileSeeking()

        return Preference.PreferenceGroup(
            title = stringResource(AYMR.strings.pref_category_double_tap),
            icon = Icons.Outlined.Gesture,
            preferenceItems = persistentListOf(
                Preference.PreferenceItem.ListPreference(
                    preference = leftDoubleTap,
                    entries = listOf(
                        SingleActionGesture.None,
                        SingleActionGesture.Seek,
                        SingleActionGesture.PlayPause,
                        SingleActionGesture.Switch,
                        SingleActionGesture.Custom,
                    ).associateWith { stringResource(it.stringRes) }.toPersistentMap(),
                    title = stringResource(AYMR.strings.pref_left_double_tap),
                    icon = Icons.Outlined.TouchApp,
                ),
                Preference.PreferenceItem.ListPreference(
                    preference = centerDoubleTap,
                    entries = listOf(
                        SingleActionGesture.None,
                        SingleActionGesture.PlayPause,
                        SingleActionGesture.Custom,
                    ).associateWith { stringResource(it.stringRes) }.toPersistentMap(),
                    title = stringResource(AYMR.strings.pref_center_double_tap),
                    icon = Icons.Outlined.TouchApp,
                ),
                Preference.PreferenceItem.ListPreference(
                    preference = rightDoubleTap,
                    entries = listOf(
                        SingleActionGesture.None,
                        SingleActionGesture.Seek,
                        SingleActionGesture.PlayPause,
                        SingleActionGesture.Switch,
                        SingleActionGesture.Custom,
                    ).associateWith { stringResource(it.stringRes) }.toPersistentMap(),
                    title = stringResource(AYMR.strings.pref_right_double_tap),
                    icon = Icons.Outlined.TouchApp,
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = showDoubleTapOvals,
                    title = stringResource(TLMR.strings.show_splash_ovals_on_double_tap_to_seek),
                    icon = Icons.Outlined.Visibility,
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = showSeekIcon,
                    title = stringResource(TLMR.strings.show_seek_icon),
                    icon = Icons.Outlined.PlayArrow,
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = showSeekTimeWhileSeeking,
                    title = stringResource(TLMR.strings.show_seek_time),
                    icon = Icons.Outlined.Timer,
                ),
                Preference.PreferenceItem.InfoPreference(
                    title = stringResource(AYMR.strings.pref_double_tap_info),
                ),
            ),
        )
    }

    @Composable
    private fun getMediaControlsGroup(gesturePreferences: GesturePreferences): Preference.PreferenceGroup {
        val mediaPrevious = gesturePreferences.mediaPreviousGesture()
        val mediaPlayPause = gesturePreferences.mediaPlayPauseGesture()
        val mediaNext = gesturePreferences.mediaNextGesture()

        return Preference.PreferenceGroup(
            title = stringResource(AYMR.strings.pref_category_media_controls),
            icon = Icons.Outlined.PlayArrow,
            preferenceItems = persistentListOf(
                Preference.PreferenceItem.ListPreference(
                    preference = mediaPrevious,
                    entries = listOf(
                        SingleActionGesture.None,
                        SingleActionGesture.Seek,
                        SingleActionGesture.PlayPause,
                        SingleActionGesture.Switch,
                        SingleActionGesture.Custom,
                    ).associateWith { stringResource(it.stringRes) }.toPersistentMap(),
                    title = stringResource(AYMR.strings.pref_media_previous),
                    icon = Icons.Outlined.ArrowBack,
                ),
                Preference.PreferenceItem.ListPreference(
                    preference = mediaPlayPause,
                    entries = listOf(
                        SingleActionGesture.None,
                        SingleActionGesture.PlayPause,
                        SingleActionGesture.Custom,
                    ).associateWith { stringResource(it.stringRes) }.toPersistentMap(),
                    title = stringResource(AYMR.strings.pref_media_playpause),
                    icon = Icons.Outlined.PlayArrow,
                ),
                Preference.PreferenceItem.ListPreference(
                    preference = mediaNext,
                    entries = listOf(
                        SingleActionGesture.None,
                        SingleActionGesture.Seek,
                        SingleActionGesture.PlayPause,
                        SingleActionGesture.Switch,
                        SingleActionGesture.Custom,
                    ).associateWith { stringResource(it.stringRes) }.toPersistentMap(),
                    title = stringResource(AYMR.strings.pref_media_next),
                    icon = Icons.Outlined.PlayArrow,
                ),
                Preference.PreferenceItem.InfoPreference(
                    title = stringResource(AYMR.strings.pref_media_info),
                ),
            ),
        )
    }

    @Composable
    fun SkipIntroLengthDialog(
        initialSkipIntroLength: Int,
        onDismissRequest: () -> Unit,
        onValueChanged: (skipIntroLength: Int) -> Unit,
    ) {
        val skipIntroLengthValue by rememberSaveable { mutableStateOf(initialSkipIntroLength) }
        var newLength = 0
        AlertDialog(
            onDismissRequest = onDismissRequest,
            title = { Text(text = stringResource(AYMR.strings.pref_intro_length)) },
            text = {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    content = {
                        WheelTextPicker(
                            modifier = Modifier.align(Alignment.Center),
                            items = remember { 0..255 }.map {
                                stringResource(
                                    MR.strings.seconds_short,
                                    it,
                                )
                            }.toImmutableList(),
                            onSelectionChanged = {
                                newLength = it
                            },
                            startIndex = skipIntroLengthValue,
                        )
                    },
                )
            },
            dismissButton = {
                TextButton(onClick = onDismissRequest) {
                    Text(text = stringResource(MR.strings.action_cancel))
                }
            },
            confirmButton = {
                TextButton(onClick = { onValueChanged(newLength) }) {
                    Text(text = stringResource(MR.strings.action_ok))
                }
            },
        )
    }
}
