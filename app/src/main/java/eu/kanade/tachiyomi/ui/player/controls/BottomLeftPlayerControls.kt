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

package eu.kanade.tachiyomi.ui.player.controls

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.vivvvek.seeker.Segment
import eu.kanade.presentation.design.DS
import eu.kanade.tachiyomi.ui.player.ABLoopState
import eu.kanade.tachiyomi.ui.player.Sheets
import eu.kanade.tachiyomi.ui.player.controls.components.ControlsButton
import eu.kanade.tachiyomi.ui.player.controls.components.ControlsGroup
import eu.kanade.tachiyomi.ui.player.controls.components.CurrentChapter
import eu.kanade.tachiyomi.ui.player.settings.PlayerPreferences
import tachiyomi.presentation.core.util.collectAsState
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get
import kotlin.math.abs

private val AB_GOLD = Color(0xFFFFB300)

@Composable
fun BottomLeftPlayerControls(
    playbackSpeed: Float,
    currentChapter: Segment?,
    onLockControls: () -> Unit,
    onCycleRotation: () -> Unit,
    onPlaybackSpeedChange: (Float) -> Unit,
    onOpenSheet: (Sheets) -> Unit,
    modifier: Modifier = Modifier,
    buttonSize: Dp = DS.Size.playerControlButton,
    loopFileEnabled: Boolean = false,
    onToggleLoopFile: () -> Unit = {},
    abLoopState: ABLoopState = ABLoopState(),
    onToggleABLoop: () -> Unit = {},
    onClearABLoop: () -> Unit = {},
    holdFor2xButton: @Composable () -> Unit = {},
) {
    val playerPreferences = remember { Injekt.get<PlayerPreferences>() }
    val showCurrentChapter by playerPreferences.showCurrentChapter().collectAsState()
    val showLockButton by playerPreferences.showLockButton().collectAsState()
    val showRotateButton by playerPreferences.showRotateButton().collectAsState()
    val showSpeedButton by playerPreferences.showSpeedButton().collectAsState()
    val showRepeatButton by playerPreferences.showRepeatButton().collectAsState()
    val showAbLoopButton by playerPreferences.showAbLoopButton().collectAsState()

    ControlsGroup(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalSpacing = DS.Spacing.xs,
    ) {
        if (showLockButton) {
            ControlsButton(
                icon = Icons.Default.LockOpen,
                title = "Lock controls",
                onClick = onLockControls,
                buttonSize = buttonSize,
            )
        }
        if (showRotateButton) {
            ControlsButton(
                icon = Icons.Default.ScreenRotation,
                title = "Rotate screen",
                onClick = onCycleRotation,
                buttonSize = buttonSize,
            )
        }
        if (showSpeedButton) {
            if (abs(playbackSpeed - 1f) < 0.01f) {
                ControlsButton(
                    icon = Icons.Default.Speed,
                    title = "Playback speed",
                    onClick = { onOpenSheet(Sheets.PlaybackSpeed) },
                    onLongClick = {
                        onPlaybackSpeedChange(1.0f)
                        playerPreferences.playerSpeed().set(1.0f)
                    },
                    buttonSize = buttonSize,
                )
            } else {
                ControlsButton(
                    text = String.format("%.2g×", playbackSpeed),
                    onClick = { onOpenSheet(Sheets.PlaybackSpeed) },
                    onLongClick = {
                        onPlaybackSpeedChange(1.0f)
                        playerPreferences.playerSpeed().set(1.0f)
                    },
                    color = MaterialTheme.colorScheme.primary,
                    buttonHeight = buttonSize,
                )
            }
        }
        holdFor2xButton()
        if (showRepeatButton) {
            ControlsButton(
                icon = Icons.Default.Repeat,
                title = "Loop",
                onClick = onToggleLoopFile,
                color = if (loopFileEnabled) MaterialTheme.colorScheme.primary else null,
                buttonSize = buttonSize,
            )
        }
        if (showAbLoopButton) {
            val abLabel = when {
                abLoopState.pointB != null -> "A↔B"
                abLoopState.pointA != null -> "A…"
                else -> "AB"
            }
            ControlsButton(
                text = abLabel,
                onClick = onToggleABLoop,
                onLongClick = onClearABLoop,
                color = if (abLoopState.pointA != null) AB_GOLD else null,
                buttonHeight = buttonSize,
            )
        }
        AnimatedVisibility(
            visible = currentChapter != null && showCurrentChapter,
            enter = fadeIn(DS.Motion.fast()),
        ) {
            currentChapter?.let {
                CurrentChapter(
                    chapter = it,
                    onClick = { onOpenSheet(Sheets.Chapters) },
                )
            }
        }
    }
}
