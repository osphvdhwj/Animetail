/*
 * Copyright 2024 Abdallah Mehiz
 * https://github.com/abdallahmehiz/mpvKt
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package eu.kanade.tachiyomi.ui.player.controls.components.sheets

import android.text.format.DateUtils
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.filled.KeyboardAlt
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.outlined.Flip
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Nightlight
import androidx.compose.material.icons.outlined.RepeatOne
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import tachiyomi.presentation.core.components.AppIconButton
import androidx.compose.material3.MaterialTheme
import tachiyomi.presentation.core.components.material.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.components.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.combinedClickable
import eu.kanade.presentation.design.DS
import eu.kanade.presentation.design.appearanceSurface
import tachiyomi.presentation.core.design.AppearanceSurfaceCategory
import eu.kanade.presentation.player.components.PlayerSheet
import eu.kanade.tachiyomi.ui.player.ABLoopState
import eu.kanade.tachiyomi.ui.player.Decoder
import eu.kanade.tachiyomi.ui.player.PlayerViewModel.MediaInfoSnapshot
import eu.kanade.tachiyomi.ui.player.SeekbarStyle
import eu.kanade.tachiyomi.ui.player.execute
import eu.kanade.tachiyomi.ui.player.executeLongPress
import eu.kanade.tachiyomi.ui.player.settings.AdvancedPlayerPreferences
import eu.kanade.tachiyomi.ui.player.settings.AudioChannels
import eu.kanade.tachiyomi.ui.player.settings.AudioPreferences
import eu.kanade.tachiyomi.ui.player.settings.PlayerPreferences
import `is`.xyz.mpv.MPV
import kotlinx.collections.immutable.ImmutableList
import tachiyomi.domain.custombuttons.model.CustomButton
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.collectAsState
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get

@Composable
fun MoreSheet(
    mpv: MPV,
    selectedDecoder: Decoder,
    onSelectDecoder: (Decoder) -> Unit,
    remainingTime: Int,
    onStartTimer: (Int) -> Unit,
    abLoopState: ABLoopState,
    onToggleABLoop: () -> Unit,
    onClearABLoop: () -> Unit,
    loopFileEnabled: Boolean = false,
    onToggleLoopFile: () -> Unit = {},
    mirrorHorizontal: Boolean = false,
    onToggleMirrorHorizontal: () -> Unit = {},
    flipVertical: Boolean = false,
    onToggleFlipVertical: () -> Unit = {},
    nightModeEnabled: Boolean = false,
    onToggleNightMode: () -> Unit = {},
    onFrameStep: (Boolean) -> Unit = {},
    getMediaInfo: () -> MediaInfoSnapshot? = { null },
    onDismissRequest: () -> Unit,
    onEnterFiltersPanel: () -> Unit,
    customButtons: ImmutableList<CustomButton>,
    modifier: Modifier = Modifier,
) {
    val advancedPreferences = remember { Injekt.get<AdvancedPlayerPreferences>() }
    val audioPreferences = remember { Injekt.get<AudioPreferences>() }
    val playerPreferences = remember { Injekt.get<PlayerPreferences>() }
    val statisticsPage by advancedPreferences.playerStatisticsPage().collectAsState()
    val seekbarStyle by playerPreferences.seekbarStyle().collectAsState()
    val hideButtonsBackground by playerPreferences.hidePlayerButtonsBackground().collectAsState()
    var showMediaInfo by remember { mutableStateOf(false) }
    val mediaInfo = remember(showMediaInfo) { if (showMediaInfo) getMediaInfo() else null }

    PlayerSheet(
        onDismissRequest = onDismissRequest,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(MaterialTheme.padding.medium)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small),
        ) {
            // mpvEx-style header: Title + Sleep Timer & Filters TextButtons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(AYMR.strings.player_sheets_more_title),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    var isSleepTimerDialogShown by remember { mutableStateOf(false) }
                    TextButton(onClick = { isSleepTimerDialogShown = true }) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.extraSmall),
                        ) {
                            Icon(imageVector = Icons.Outlined.Timer, contentDescription = null)
                            Text(
                                text = if (remainingTime == 0) {
                                    stringResource(AYMR.strings.timer_title)
                                } else {
                                    stringResource(
                                        AYMR.strings.timer_remaining,
                                        DateUtils.formatElapsedTime(remainingTime.toLong()),
                                    )
                                },
                            )
                        }
                    }
                    if (isSleepTimerDialogShown) {
                        TimePickerDialog(
                            remainingTime = remainingTime,
                            onDismissRequest = { isSleepTimerDialogShown = false },
                            onTimeSelect = onStartTimer,
                        )
                    }
                    TextButton(onClick = onEnterFiltersPanel) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.extraSmall),
                        ) {
                            Icon(imageVector = Icons.Rounded.Tune, contentDescription = null)
                            Text(text = stringResource(AYMR.strings.player_sheets_filters_title))
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small)) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.extraSmall),
                    horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small),
                ) {
                    FilterChip(
                        selected = loopFileEnabled,
                        onClick = onToggleLoopFile,
                        leadingIcon = { Icon(imageVector = Icons.Outlined.RepeatOne, contentDescription = null) },
                        label = { Text(text = "Loop") },
                    )
                    FilterChip(
                        selected = nightModeEnabled,
                        onClick = onToggleNightMode,
                        leadingIcon = { Icon(imageVector = Icons.Outlined.Nightlight, contentDescription = null) },
                        label = { Text(text = "Night") },
                    )
                    FilterChip(
                        selected = mirrorHorizontal,
                        onClick = onToggleMirrorHorizontal,
                        leadingIcon = { Icon(imageVector = Icons.Outlined.Flip, contentDescription = null) },
                        label = { Text(text = "Mirror") },
                    )
                    FilterChip(
                        selected = flipVertical,
                        onClick = onToggleFlipVertical,
                        leadingIcon = { Icon(imageVector = Icons.Outlined.SwapVert, contentDescription = null) },
                        label = { Text(text = "Flip") },
                    )
                    FilterChip(
                        selected = hideButtonsBackground,
                        onClick = { playerPreferences.hidePlayerButtonsBackground().set(!hideButtonsBackground) },
                        label = { Text(text = "Minimal HUD") },
                    )
                    FilterChip(
                        selected = showMediaInfo,
                        onClick = { showMediaInfo = !showMediaInfo },
                        leadingIcon = { Icon(imageVector = Icons.Outlined.Info, contentDescription = null) },
                        label = { Text(text = "Media Info") },
                    )
                }

                // Frame step controls (mpvEx style single-frame seek)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Frame Step",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f),
                    )
                    FilterChip(
                        selected = false,
                        onClick = { onFrameStep(false) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                                contentDescription = null,
                                modifier = Modifier.size(DS.Size.playerControlIconSmall),
                            )
                        },
                        label = { Text("-1f") },
                    )
                    FilterChip(
                        selected = false,
                        onClick = { onFrameStep(true) },
                        trailingIcon = {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                contentDescription = null,
                                modifier = Modifier.size(DS.Size.playerControlIconSmall),
                            )
                        },
                        label = { Text("+1f") },
                    )
                }

                AnimatedVisibility(visible = showMediaInfo && mediaInfo != null) {
                    mediaInfo?.let { info ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = DS.radiusCard,
                            color = MaterialTheme.colorScheme.surfaceContainer,
                        ) {
                            Column(
                                modifier = Modifier.padding(MaterialTheme.padding.mediumSmall),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = "Stream Diagnostics",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Text(
                                    text = "Video: ${info.resolution} • ${info.videoCodec} • ${info.fps} (${info.pixelFormat})",
                                    style = MaterialTheme.typography.bodySmall,
                                )
                                Text(
                                    text = "Audio: ${info.audioCodec} • Decoder: ${info.hwDecoder} • Buffer: ${info.cacheDurationSec}s",
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                        }
                    }
                }
            }

            Text(
                text = "Seekbar Style",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small),
            ) {
                items(
                    items = SeekbarStyle.entries,
                    key = { "seekbar_${it.name}" },
                ) { style ->
                    FilterChip(
                        selected = seekbarStyle == style,
                        onClick = { playerPreferences.seekbarStyle().set(style) },
                        label = { Text(text = style.title) },
                    )
                }
            }

            Text(
                text = stringResource(AYMR.strings.player_hwdec_mode),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            val decoders = remember { Decoder.entries }
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small),
            ) {
                items(
                    items = decoders,
                    key = { it.name },
                    contentType = { "decoder_chip" },
                ) { decoder ->
                    FilterChip(
                        selected = decoder == selectedDecoder,
                        onClick = { onSelectDecoder(decoder) },
                        label = { Text(text = decoder.title) },
                    )
                }
            }

            Text(
                text = stringResource(AYMR.strings.player_sheets_stats_page_title),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
            )
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small),
            ) {
                items(
                    count = 6,
                    key = { "stats_$it" },
                    contentType = { "stats_chip" },
                ) { page ->
                    FilterChip(
                        label = {
                            Text(
                                stringResource(
                                    if (page == 0) {
                                        AYMR.strings.player_sheets_tracks_off
                                    } else {
                                        AYMR.strings.player_sheets_stats_page_chip
                                    },
                                    page,
                                ),
                            )
                        },
                        onClick = {
                            if ((page == 0) xor (statisticsPage == 0)) {
                                mpv.command("script-binding", "stats/display-stats-toggle")
                            }
                            if (page != 0) {
                                mpv.command("script-binding", "stats/display-page-$page")
                            }
                            advancedPreferences.playerStatisticsPage().set(page)
                        },
                        selected = statisticsPage == page,
                    )
                }
            }

            Text(
                text = stringResource(TLMR.strings.player_sheet_ab_loop_title),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
            )
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small),
            ) {
                item(
                    key = "ab_loop_toggle",
                    contentType = "ab_loop_chip",
                ) {
                    FilterChip(
                        selected = abLoopState.pointB != null,
                        onClick = onToggleABLoop,
                        label = {
                            Text(
                                text = stringResource(
                                    when {
                                        abLoopState.pointB != null -> TLMR.strings.player_sheet_ab_loop_active
                                        abLoopState.pointA != null -> TLMR.strings.player_sheet_ab_loop_set_b
                                        else -> TLMR.strings.player_sheet_ab_loop_set_a
                                    },
                                ),
                            )
                        },
                    )
                }
                if (abLoopState.pointA != null || abLoopState.pointB != null) {
                    item(
                        key = "ab_loop_clear",
                        contentType = "ab_loop_chip",
                    ) {
                        FilterChip(
                            selected = false,
                            onClick = onClearABLoop,
                            label = { Text(text = stringResource(TLMR.strings.player_sheet_ab_loop_clear)) },
                        )
                    }
                }
            }

            if (customButtons.isNotEmpty()) {
                Text(
                    text = stringResource(AYMR.strings.player_sheets_custom_buttons_title),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                )
                FlowRow(
                    verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.mediumSmall),
                    horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small),
                    maxItemsInEachRow = Int.MAX_VALUE,
                ) {
                    customButtons.forEach { button ->
                        Surface(
                            shape = DS.radiusSmall,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier
                                .clip(DS.radiusSmall)
                                .combinedClickable(
                                    onClick = { button.execute(mpv) },
                                    onLongClick = { button.executeLongPress(mpv) },
                                ),
                        ) {
                            Text(
                                text = button.name,
                                style = MaterialTheme.typography.labelLarge,
                                modifier = Modifier.padding(horizontal = DS.Spacing.playerHudHorizontal, vertical = DS.Spacing.sm),
                            )
                        }
                    }
                }
            }
            Text(
                text = stringResource(AYMR.strings.pref_audio_channels),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
            )
            val audioChannels by audioPreferences.audioChannels().collectAsState()
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small),
            ) {
                items(
                    items = AudioChannels.entries,
                    key = { it.name },
                    contentType = { "audio_channel_chip" },
                ) {
                    FilterChip(
                        selected = audioChannels == it,
                        onClick = {
                            audioPreferences.audioChannels().set(it)
                            if (it == AudioChannels.ReverseStereo) {
                                mpv.setPropertyString(AudioChannels.AutoSafe.property, AudioChannels.AutoSafe.value)
                            } else {
                                mpv.setPropertyString(AudioChannels.ReverseStereo.property, "")
                            }
                            mpv.setPropertyString(it.property, it.value)
                        },
                        label = { Text(text = stringResource(it.titleRes)) },
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun TimePickerDialog(
    onDismissRequest: () -> Unit,
    onTimeSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    remainingTime: Int = 0,
) {
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = androidx.compose.ui.graphics.Color.Transparent,
            tonalElevation = DS.elevationMedium,
            modifier = modifier
                .width(DS.Size.playerMoreDialogWidth)
                .padding(MaterialTheme.padding.medium)
                .appearanceSurface(
                    shape = MaterialTheme.shapes.extraLarge,
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shadowElevation = DS.elevationMedium,
                    category = AppearanceSurfaceCategory.CONTROL,
                ),
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(DS.Spacing.xxl),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(DS.Spacing.compact),
            ) {
                var currentLayoutType by rememberSaveable { mutableIntStateOf(0) }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = stringResource(AYMR.strings.timer_title),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.size(DS.Spacing.sm))
                    Text(
                        text = stringResource(
                            if (currentLayoutType == 1) {
                                AYMR.strings.timer_picker_pick_time
                            } else {
                                AYMR.strings.timer_picker_enter_timer
                            },
                        ),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }

                val state = rememberTimePickerState(
                    remainingTime / 3600,
                    (remainingTime % 3600) / 60,
                    is24Hour = true,
                )
                Box(contentAlignment = Alignment.Center) {
                    if (currentLayoutType == 1) {
                        TimePicker(state = state)
                    } else {
                        TimeInput(state = state)
                    }
                }

                // Quick presets (mpvEx style)
                Column(
                    horizontalAlignment = Alignment.Start,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "Quick Presets",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(bottom = DS.Spacing.sm),
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(DS.Spacing.sm),
                        verticalArrangement = Arrangement.spacedBy(DS.Spacing.sm),
                    ) {
                        listOf(15, 30, 45, 60).forEach { minutes ->
                            FilterChip(
                                selected = false,
                                onClick = {
                                    onTimeSelect(minutes * 60)
                                    onDismissRequest()
                                },
                                label = { Text("${minutes}m") },
                                leadingIcon = null,
                            )
                        }
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    AppIconButton(onClick = { currentLayoutType = if (currentLayoutType == 0) 1 else 0 }) {
                        Icon(
                            imageVector = if (currentLayoutType == 0) {
                                Icons.Outlined.Schedule
                            } else {
                                Icons.Default.KeyboardAlt
                            },
                            contentDescription = null,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(DS.Spacing.sm)) {
                        if (remainingTime > 0) {
                            TextButton(onClick = {
                                onTimeSelect(0)
                                onDismissRequest()
                            }) {
                                Text(stringResource(AYMR.strings.timer_cancel_timer))
                            }
                        }
                        TextButton(
                            onClick = {
                                onTimeSelect(state.hour * 3600 + state.minute * 60)
                                onDismissRequest()
                            },
                        ) {
                            Text(stringResource(MR.strings.action_ok))
                        }
                    }
                }
            }
        }
    }
}
