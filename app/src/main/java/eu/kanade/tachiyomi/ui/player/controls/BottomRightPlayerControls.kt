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

import eu.kanade.presentation.design.DS
import dev.icerock.moko.resources.compose.stringResource
import tachiyomi.i18n.MR
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.ZoomIn
import androidx.compose.material.icons.outlined.ZoomOut
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.player.components.AniSkipOverlayPill
import eu.kanade.tachiyomi.animesource.model.TimeStamp
import eu.kanade.tachiyomi.ui.player.controls.components.ControlsButton
import eu.kanade.tachiyomi.ui.player.controls.components.ControlsGroup
import eu.kanade.tachiyomi.ui.player.controls.components.ControlsSurface
import eu.kanade.tachiyomi.ui.player.controls.components.FilledControlsButton
import eu.kanade.tachiyomi.ui.player.execute
import eu.kanade.tachiyomi.ui.player.executeLongPress
import eu.kanade.tachiyomi.ui.player.settings.PlayerPreferences
import `is`.xyz.mpv.MPV
import tachiyomi.domain.custombuttons.model.CustomButton
import tachiyomi.presentation.core.util.collectAsState
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get

@Composable
fun BottomRightPlayerControls(
    mpv: MPV,
    customButton: CustomButton?,
    customButtonTitle: String,
    skipIntroButton: String?,
    onPressSkipIntroButton: () -> Unit,
    isPipAvailable: Boolean,
    onAspectClick: () -> Unit,
    onPipClick: () -> Unit,
    controlsShown: Boolean = true,
    modifier: Modifier = Modifier,
    buttonSize: Dp = DS.Size.playerControlButton,
    onFrameStep: (Boolean) -> Unit = {},
    onSnapshotClick: () -> Unit = {},
    onAspectLongClick: () -> Unit = {},
    onZoomIn: (() -> Unit)? = null,
    onZoomOut: (() -> Unit)? = null,
    onPanLeft: (() -> Unit)? = null,
    onPanRight: (() -> Unit)? = null,
) {
    val playerPreferences = remember { Injekt.get<PlayerPreferences>() }
    val showSnapshotButton by playerPreferences.showSnapshotButton().collectAsState()
    val showAspectButton by playerPreferences.showAspectButton().collectAsState()
    val enablePip by playerPreferences.enablePip().collectAsState()
    var showFramePill by remember { mutableStateOf(false) }

    ControlsGroup(
        modifier = modifier.horizontalScroll(rememberScrollState()),
        horizontalSpacing = DS.Spacing.compact,
    ) {
        if (skipIntroButton != null) {
            AniSkipOverlayPill(
                visible = true,
                timeStamp = TimeStamp(start = 0.0, end = 0.0, name = skipIntroButton),
                skipLabel = skipIntroButton,
                onSkipClick = onPressSkipIntroButton,
            )
        } else if (customButton != null && controlsShown) {
            FilledControlsButton(
                text = customButtonTitle,
                onClick = { customButton.execute(mpv) },
                onLongClick = { customButton.executeLongPress(mpv) },
            )
        }

        if (controlsShown) {
            ControlsGroup {
                if (showSnapshotButton) {
                    AnimatedVisibility(
                        visible = showFramePill,
                        enter = expandHorizontally(animationSpec = DS.Motion.fold()) +
                            fadeIn(animationSpec = DS.Motion.fast()),
                        exit = shrinkHorizontally(animationSpec = DS.Motion.fold()) +
                            fadeOut(animationSpec = DS.Motion.fast()),
                    ) {
                        ControlsSurface(
                            modifier = Modifier.height(buttonSize),
                            shape = RoundedCornerShape(50),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(DS.Spacing.xxs),
                            ) {
                                ControlsButton(
                                    text = "-1f",
                                    onClick = { onFrameStep(false) },
                                    buttonHeight = buttonSize,
                                    useSurface = false,
                                )
                                ControlsButton(
                                    icon = Icons.Default.CameraAlt,
                                    title = "Snapshot",
                                    onClick = onSnapshotClick,
                                    onLongClick = { showFramePill = false },
                                    buttonSize = buttonSize,
                                    useSurface = false,
                                )
                                ControlsButton(
                                    text = "+1f",
                                    onClick = { onFrameStep(true) },
                                    buttonHeight = buttonSize,
                                    useSurface = false,
                                )
                            }
                        }
                    }
                    if (!showFramePill) {
                        ControlsButton(
                            icon = Icons.Default.CameraAlt,
                            title = "Frame navigation & snapshot",
                            onClick = { showFramePill = true },
                            onLongClick = onSnapshotClick,
                            buttonSize = buttonSize,
                        )
                    }
                }
                if (isPipAvailable && enablePip) {
                    ControlsButton(
                        icon = Icons.Default.PictureInPictureAlt,
                        title = "Picture-in-Picture",
                        onClick = onPipClick,
                        buttonSize = buttonSize,
                    )
                }
                if (onZoomIn != null) {
                    ControlsButton(
                        icon = Icons.Outlined.ZoomIn,
                        title = stringResource(MR.strings.action_zoom_in),
                        onClick = { onZoomIn?.invoke() },
                        buttonSize = buttonSize,
                    )
                }
                if (onZoomOut != null) {
                    ControlsButton(
                        icon = Icons.Outlined.ZoomOut,
                        title = stringResource(MR.strings.action_zoom_out),
                        onClick = { onZoomOut?.invoke() },
                        buttonSize = buttonSize,
                    )
                }
                if (onPanLeft != null) {
                    ControlsButton(
                        icon = Icons.Outlined.ChevronLeft,
                        title = stringResource(MR.strings.action_pan_left),
                        onClick = { onPanLeft?.invoke() },
                        buttonSize = buttonSize,
                    )
                }
                if (onPanRight != null) {
                    ControlsButton(
                        icon = Icons.Outlined.ChevronRight,
                        title = stringResource(MR.strings.action_pan_right),
                        onClick = { onPanRight?.invoke() },
                        buttonSize = buttonSize,
                    )
                }
                if (showAspectButton) {
                    ControlsButton(
                        icon = Icons.Default.AspectRatio,
                        title = "Aspect ratio",
                        onClick = onAspectClick,
                        onLongClick = onAspectLongClick,
                        buttonSize = buttonSize,
                    )
                }
            }
        }
    }
}
