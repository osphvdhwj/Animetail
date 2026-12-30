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

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import eu.kanade.presentation.design.bouncyPress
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
import androidx.compose.runtime.getValue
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
import eu.kanade.presentation.design.DS
import eu.kanade.presentation.design.appearanceSurface
import tachiyomi.presentation.core.design.AppearanceSurfaceCategory
import eu.kanade.tachiyomi.ui.player.controls.LocalPlayerButtonsClickEvent
import tachiyomi.presentation.core.components.material.Button
import tachiyomi.presentation.core.components.material.DISABLED_ALPHA
import tachiyomi.presentation.core.components.material.padding
import androidx.compose.material3.minimumInteractiveComponentSize

/** Whether player control buttons should hide their translucent circular/pill background. */
@Suppress("CompositionLocalAllowlist")
val LocalHidePlayerButtonsBackground = compositionLocalOf { false }

/** Row container matching mpvEx's DS.Spacing.xs spacing between individual Surface buttons. */
@Composable
fun ControlsGroup(
    modifier: Modifier = Modifier,
    horizontalSpacing: Dp = DS.Spacing.playerControlGap,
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

/** Shared Material 3 surface for player overlay controls, pills, and cards. */
@Composable
fun ControlsSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(50),
    hideBackground: Boolean = LocalHidePlayerButtonsBackground.current,
    alpha: Float = DS.Opacity.playerSurface,
    content: @Composable () -> Unit,
) {
    val surfaceColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = alpha)
    Surface(
        modifier = if (hideBackground) modifier else modifier.appearanceSurface(
            shape = shape,
            containerColor = surfaceColor,
            borderWidth = 0.dp,
            category = AppearanceSurfaceCategory.CONTROL,
        ),
        shape = shape,
        color = Color.Transparent,
        contentColor = if (hideBackground) Color.White else MaterialTheme.colorScheme.onSurface,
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
    iconSize: Dp = DS.Size.playerControlIcon,
    buttonSize: Dp = DS.Size.playerControlButton,
    enabled: Boolean = true,
    hideBackground: Boolean = LocalHidePlayerButtonsBackground.current,
    useSurface: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val clickEvent = LocalPlayerButtonsClickEvent.current
    val resolvedColor = color ?: MaterialTheme.colorScheme.onSurface
    val iconColor by animateColorAsState(
        targetValue = if (enabled) resolvedColor else resolvedColor.copy(alpha = DS.Opacity.disabled),
        animationSpec = DS.Motion.fast(),
        label = "controls_button_tint",
    )

    val visualContent: @Composable () -> Unit = {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(buttonSize).clip(CircleShape),
        ) {
            Icon(
                icon,
                title,
                tint = iconColor,
                modifier = Modifier.size(iconSize),
            )
        }
    }

    val visual: @Composable () -> Unit = if (useSurface) {
        {
            ControlsSurface(
                modifier = Modifier,
                shape = CircleShape,
                hideBackground = hideBackground,
                content = visualContent,
            )
        }
    } else {
        visualContent
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .padding(horizontal = horizontalSpacing)
            .alpha(if (enabled) 1f else DS.Opacity.disabled)
            .minimumInteractiveComponentSize()
            .clip(CircleShape)
            .bouncyPress(interactionSource = interactionSource)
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
        visual()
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
    buttonHeight: Dp = DS.Size.playerControlButton,
    hideBackground: Boolean = LocalHidePlayerButtonsBackground.current,
    useSurface: Boolean = true,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val clickEvent = LocalPlayerButtonsClickEvent.current
    val resolvedColor = color ?: MaterialTheme.colorScheme.onSurface

    val visualContent: @Composable () -> Unit = {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.height(buttonHeight).clip(RoundedCornerShape(50)).padding(horizontal = DS.Spacing.lg),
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

    val visual: @Composable () -> Unit = if (useSurface) {
        {
            ControlsSurface(
                modifier = Modifier,
                shape = RoundedCornerShape(50),
                hideBackground = hideBackground,
                content = visualContent,
            )
        }
    } else {
        visualContent
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(50))
            .bouncyPress(interactionSource = interactionSource)
            .combinedClickable(
                onClick = {
                    clickEvent()
                    onClick()
                },
                onLongClick = onLongClick,
                interactionSource = interactionSource,
                indication = ripple(),
            ),
    ) {
        visual()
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
