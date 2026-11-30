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

package eu.kanade.tachiyomi.ui.player.controls.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CatchingPokemon
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.design.bouncyPress
import eu.kanade.tachiyomi.ui.player.controls.LocalPlayerButtonsClickEvent
import tachiyomi.presentation.core.components.material.Button
import tachiyomi.presentation.core.components.material.DISABLED_ALPHA
import tachiyomi.presentation.core.components.material.padding

/** Whether player control buttons should hide their translucent circular/pill background. */
@Suppress("CompositionLocalAllowlist")
val LocalHidePlayerButtonsBackground = compositionLocalOf { false }

/** Row container matching mpvEx's 4.dp spacing between individual Surface buttons. */
@Composable
fun ControlsGroup(
    modifier: Modifier = Modifier,
    horizontalSpacing: Dp = 4.dp,
    content: @Composable () -> Unit,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(horizontalSpacing),
    ) {
        content()
    }
}

/** Shared mpvEx translucent M3 Expressive surface for player controls, pills, and cards. */
@Composable
fun ControlsSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(50),
    hideBackground: Boolean = LocalHidePlayerButtonsBackground.current,
    alpha: Float = 0.55f,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = modifier,
        shape = shape,
        color = if (hideBackground) Color.Transparent else MaterialTheme.colorScheme.surfaceContainer.copy(alpha = alpha),
        contentColor = if (hideBackground) Color.White else MaterialTheme.colorScheme.onSurface,
        border = if (hideBackground) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
        content = content,
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ControlsButton(
    icon: ImageVector,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {},
    title: String? = null,
    color: Color? = null,
    horizontalSpacing: Dp = 0.dp,
    iconSize: Dp = 20.dp,
    buttonSize: Dp = 45.dp,
    enabled: Boolean = true,
    hideBackground: Boolean = LocalHidePlayerButtonsBackground.current,
    useSurface: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val clickEvent = LocalPlayerButtonsClickEvent.current
    val resolvedColor = color ?: MaterialTheme.colorScheme.onSurface
    val iconColor = if (enabled) resolvedColor else resolvedColor.copy(alpha = DISABLED_ALPHA)

    val content: @Composable () -> Unit = {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(buttonSize)
                .clip(CircleShape)
                .combinedClickable(
                    enabled = enabled,
                    onClick = {
                        clickEvent()
                        onClick()
                    },
                    onLongClick = onLongClick,
                    interactionSource = interactionSource,
                    indication = ripple(),
                ),
        ) {
            Icon(
                icon,
                title,
                tint = iconColor,
                modifier = Modifier.size(iconSize),
            )
        }
    }

    if (useSurface) {
        ControlsSurface(
            modifier = modifier
                .padding(horizontal = horizontalSpacing)
                .bouncyPress(enabled = enabled, pressedScale = 0.88f, interactionSource = interactionSource)
                .alpha(if (enabled) 1f else 0.5f),
            shape = CircleShape,
            hideBackground = hideBackground,
            content = content,
        )
    } else {
        Box(
            modifier = modifier
                .padding(horizontal = horizontalSpacing)
                .bouncyPress(enabled = enabled, pressedScale = 0.88f, interactionSource = interactionSource),
            contentAlignment = Alignment.Center,
        ) {
            content()
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ControlsButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: () -> Unit = {},
    color: Color? = null,
    buttonHeight: Dp = 45.dp,
    hideBackground: Boolean = LocalHidePlayerButtonsBackground.current,
    useSurface: Boolean = true,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val clickEvent = LocalPlayerButtonsClickEvent.current
    val resolvedColor = color ?: MaterialTheme.colorScheme.onSurface

    val innerContent: @Composable () -> Unit = {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .height(buttonHeight)
                .clip(RoundedCornerShape(50))
                .combinedClickable(
                    onClick = {
                        clickEvent()
                        onClick()
                    },
                    onLongClick = onLongClick,
                    interactionSource = interactionSource,
                    indication = ripple(),
                )
                .padding(horizontal = 16.dp),
        ) {
            Text(
                text = text,
                color = resolvedColor,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.SemiBold,
                ),
            )
        }
    }

    if (useSurface) {
        ControlsSurface(
            modifier = modifier.bouncyPress(pressedScale = 0.90f, interactionSource = interactionSource),
            shape = RoundedCornerShape(50),
            hideBackground = hideBackground,
            content = innerContent,
        )
    } else {
        Box(
            modifier = modifier.bouncyPress(pressedScale = 0.90f, interactionSource = interactionSource),
            contentAlignment = Alignment.Center,
        ) {
            innerContent()
        }
    }
}

@Composable
fun FilledControlsButton(
    text: String,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val clickEvent = LocalPlayerButtonsClickEvent.current

    Button(
        onClick = {
            clickEvent()
            onClick()
        },
        onLongClick = {
            clickEvent()
            onLongClick()
        },
        modifier = modifier.padding(end = MaterialTheme.padding.small),
    ) {
        Text(text = text)
    }
}

@Preview
@Composable
private fun PreviewControlsButton() {
    ControlsButton(
        Icons.Default.CatchingPokemon,
        onClick = {},
    )
}
