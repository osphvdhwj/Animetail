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

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.design.DS
import eu.kanade.presentation.design.playerFrostedGlass
import tachiyomi.presentation.core.components.material.padding
import eu.kanade.tachiyomi.ui.player.controls.components.ControlsButton
import eu.kanade.tachiyomi.ui.player.controls.components.FilledControlsButton
import eu.kanade.tachiyomi.ui.player.execute
import eu.kanade.tachiyomi.ui.player.executeLongPress
import `is`.xyz.mpv.MPV
import tachiyomi.domain.custombuttons.model.CustomButton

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
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (skipIntroButton != null) {
            FilledControlsButton(
                text = skipIntroButton,
                onClick = onPressSkipIntroButton,
                onLongClick = {},
            )
        } else if (customButton != null && controlsShown) {
            FilledControlsButton(
                text = customButtonTitle,
                onClick = { customButton.execute(mpv) },
                onLongClick = { customButton.executeLongPress(mpv) },
            )
        }

        if (controlsShown) {
            Row(
                modifier = Modifier
                    .playerFrostedGlass(shape = DS.radiusPill, alpha = 0.50f)
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (isPipAvailable) {
                    ControlsButton(
                        Icons.Default.PictureInPictureAlt,
                        onClick = onPipClick,
                        horizontalSpacing = MaterialTheme.padding.small,
                    )
                }

                ControlsButton(
                    Icons.Default.AspectRatio,
                    onClick = onAspectClick,
                    horizontalSpacing = MaterialTheme.padding.small,
                )
            }
        }
    }
}
