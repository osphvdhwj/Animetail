/*
 * Copyright 2026 Animetail
 * SPDX-License-Identifier: Apache-2.0
 */

package eu.kanade.tachiyomi.ui.player.controls

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import eu.kanade.tachiyomi.ui.player.controls.components.CompactSpeedIndicator
import eu.kanade.tachiyomi.ui.player.controls.components.SpeedControlSlider
import kotlinx.coroutines.delay

internal const val HOLD_FOR_2X_SPEED = 2f

internal fun validHoldRestoreSpeed(speed: Float): Float? =
    speed.takeIf { it.isFinite() && it > 0f }

internal fun holdRestoreSpeed(existingRestoreSpeed: Float?, currentSpeed: Float): Float? =
    if (existingRestoreSpeed == null) validHoldRestoreSpeed(currentSpeed) else null

/**
 * An accessible temporary 2× playback-speed control.
 *
 * A short tap only keeps the player controls visible. Holding temporarily applies 2× speed
 * and restores the exact pre-hold speed when the pointer is released or cancelled.
 */
@Composable
fun HoldFor2xButton(
    reduceMotion: Boolean,
    currentSpeed: Float,
    expandedIndicator: Boolean,
    speedStops: List<Float>,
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

    LaunchedEffect(isHolding, reduceMotion) {
        if (isHolding) {
            showIndicator = true
        } else if (showIndicator) {
            if (!reduceMotion) delay(600)
            showIndicator = false
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            if (activated || accessibilityHolding) {
                activated = false
                accessibilityHolding = false
                isHolding = false
                runCatching { latestOnHoldEnd.value.invoke() }
            }
        }
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(DS.Spacing.xs),
    ) {
        AnimatedVisibility(
            visible = showIndicator,
            enter = if (reduceMotion) EnterTransition.None else fadeIn(DS.Motion.fast()),
            exit = if (reduceMotion) ExitTransition.None else fadeOut(DS.Motion.fast()),
        ) {
            val displayedSpeed = if (isHolding) HOLD_FOR_2X_SPEED else currentSpeed
            if (expandedIndicator) {
                SpeedControlSlider(
                    currentSpeed = displayedSpeed,
                    speedStops = speedStops,
                )
            } else {
                CompactSpeedIndicator(currentSpeed = displayedSpeed)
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
                                        activated = false
                                        isHolding = false
                                        latestOnHoldEnd.value.invoke()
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
                                    accessibilityHolding = false
                                    isHolding = false
                                    latestOnHoldEnd.value.invoke()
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
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(DS.Size.playerControlIcon),
                )
            }
        }
    }
}
