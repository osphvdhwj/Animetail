/*
 * Copyright 2026 Animetail
 * SPDX-License-Identifier: Apache-2.0
 */

package eu.kanade.tachiyomi.ui.player.controls

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.design.DS
import eu.kanade.tachiyomi.ui.player.controls.components.ControlsSurface
import kotlinx.coroutines.delay

/**
 * An accessible alternative to the player-surface hold gesture.
 *
 * A short tap only keeps the player controls visible. Holding temporarily applies 2× speed
 * and restores the exact pre-hold speed when the pointer is released or cancelled.
 */
@Composable
fun HoldFor2xButton(
    reduceMotion: Boolean,
    onHoldStart: () -> Boolean,
    onHoldEnd: () -> Unit,
) {
    var isHolding by remember { mutableStateOf(false) }
    var showIndicator by remember { mutableStateOf(false) }
    var activated by remember { mutableStateOf(false) }
    var accessibilityHolding by remember { mutableStateOf(false) }
    val haptics = LocalHapticFeedback.current
    val clickEvent = LocalPlayerButtonsClickEvent.current
    val latestClickEvent = rememberUpdatedState(clickEvent)
    val latestOnHoldStart = rememberUpdatedState(onHoldStart)
    val latestOnHoldEnd = rememberUpdatedState(onHoldEnd)

    val active = isHolding || accessibilityHolding
    val iconTint by animateColorAsState(
        targetValue = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
        animationSpec = DS.Motion.fast(),
        label = "hold2x_tint",
    )
    val iconScale by animateFloatAsState(
        targetValue = if (active) 1.18f else 1f,
        animationSpec = DS.Motion.emphasized(),
        label = "hold2x_scale",
    )

    LaunchedEffect(isHolding, reduceMotion) {
        if (isHolding) {
            showIndicator = true
        } else if (showIndicator) {
            if (!reduceMotion) delay(600)
            showIndicator = false
        }
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(DS.Spacing.xs),
    ) {
        AnimatedVisibility(
            visible = showIndicator,
            enter = if (reduceMotion) {
                EnterTransition.None
            } else {
                fadeIn(DS.Motion.fast()) + scaleIn(initialScale = 0.72f, animationSpec = DS.Motion.emphasized())
            },
            exit = if (reduceMotion) {
                ExitTransition.None
            } else {
                fadeOut(DS.Motion.fast()) + scaleOut(targetScale = 0.8f, animationSpec = DS.Motion.fast())
            },
        ) {
            ControlsSurface(shape = RoundedCornerShape(50)) {
                Box(
                    modifier = Modifier.sizeIn(minWidth = 40.dp, minHeight = 32.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "2×",
                        modifier = Modifier.padding(horizontal = DS.Spacing.sm, vertical = DS.Spacing.xs),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }

        ControlsSurface(
            modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp),
            shape = CircleShape,
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onTap = { latestClickEvent.value.invoke() },
                            onLongPress = {
                                if (latestOnHoldStart.value.invoke()) {
                                    activated = true
                                    isHolding = true
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                }
                            },
                            onPress = {
                                try {
                                    tryAwaitRelease()
                                } finally {
                                    if (activated) {
                                        latestOnHoldEnd.value.invoke()
                                        activated = false
                                        isHolding = false
                                    }
                                }
                            },
                        )
                    }
                    .semantics {
                        contentDescription = "Hold for 2× speed"
                        role = Role.Button
                        onClick(label = "Player controls") {
                            latestClickEvent.value.invoke()
                            true
                        }
                        customActions = listOf(
                            CustomAccessibilityAction(
                                label = if (accessibilityHolding) "Release 2× speed" else "Start 2× speed",
                            ) {
                                if (accessibilityHolding) {
                                    latestOnHoldEnd.value.invoke()
                                    accessibilityHolding = false
                                    isHolding = false
                                    true
                                } else if (latestOnHoldStart.value.invoke()) {
                                    accessibilityHolding = true
                                    isHolding = true
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    true
                                } else {
                                    false
                                }
                            },
                        )
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Default.FastForward,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier
                        .size(DS.Size.playerControlIcon)
                        .scale(iconScale),
                )
            }
        }
    }
}
