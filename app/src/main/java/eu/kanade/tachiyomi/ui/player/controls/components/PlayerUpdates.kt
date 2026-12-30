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

import eu.kanade.presentation.design.bouncyPress

import eu.kanade.presentation.design.DS
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.math.BigDecimal
import kotlin.math.abs

@Composable
fun PlayerUpdate(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit = {},
) {
    ControlsSurface(
        modifier = modifier
            .height(DS.Size.playerControlButton)
            .animateContentSize(),
        shape = RoundedCornerShape(50),
        hideBackground = false,
        alpha = 0.68f,
    ) {
        Box(
            modifier = Modifier.padding(horizontal = DS.Spacing.lg),
            contentAlignment = Alignment.Center,
        ) {
            content()
        }
    }
}

@Composable
fun TextPlayerUpdate(
    text: String,
    modifier: Modifier = Modifier,
) {
    PlayerUpdate(modifier) {
        Text(
            text = text,
            color = MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
            ),
        )
    }
}

@Composable
fun SeekPlayerUpdate(
    currentTime: Float,
    delta: Float,
    duration: Float = 0f,
    modifier: Modifier = Modifier,
) {
    val maxSec = if (duration > 0f) duration.toInt() else Int.MAX_VALUE
    val targetSec = (currentTime + delta).toInt().coerceIn(0, maxSec)
    val deltaInt = delta.toInt()
    val sign = if (deltaInt >= 0) "+" else "-"
    val deltaText = "$sign${prettyTime(abs(deltaInt))}"
    val targetFraction = if (duration > 1f) (targetSec / duration).coerceIn(0f, 1f) else null
    val fraction by animateFloatAsState(
        targetValue = targetFraction ?: 0f,
        animationSpec = DS.Motion.fast(),
        label = "seek_update_fraction",
    )

    ControlsSurface(
        modifier = modifier.animateContentSize(),
        shape = RoundedCornerShape(22.dp),
        hideBackground = false,
        alpha = 0.72f,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = DS.Spacing.skipPillTrailingGap, vertical = DS.Spacing.skipPillVertical),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(DS.Spacing.compact),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(DS.Spacing.sm),
            ) {
                Text(
                    text = prettyTime(targetSec),
                    color = MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                    ),
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.22f))
                        .padding(horizontal = DS.Spacing.sm, vertical = DS.Spacing.xxs),
                ) {
                    Text(
                        text = deltaText,
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                        ),
                    )
                }
            }
            if (targetFraction != null) {
                Box(
                    modifier = Modifier
                        .width(148.dp)
                        .height(DS.Spacing.xs)
                        .clip(RoundedCornerShape(50))
                        .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f)),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(fraction)
                            .clip(RoundedCornerShape(50))
                            .background(MaterialTheme.colorScheme.primary),
                    )
                }
            }
        }
    }
}

@Composable
fun SpeedPlayerUpdate(
    speed: Double,
    isLocked: Boolean,
    onToggleLock: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val speedText = BigDecimal.valueOf(speed)
        .stripTrailingZeros()
        .toPlainString() + "×"

    ControlsSurface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .bouncyPress()
            .clickable(
                onClickLabel = if (isLocked) "Unlock playback speed" else "Lock playback speed",
                onClick = onToggleLock,
            )
            .animateContentSize(),
        shape = RoundedCornerShape(50),
        hideBackground = false,
        alpha = 0.78f,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = DS.Spacing.lg, vertical = DS.Spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(DS.Spacing.sm),
        ) {
            Icon(
                imageVector = if (isLocked) Icons.Filled.Lock else Icons.Filled.LockOpen,
                contentDescription = if (isLocked) "Speed locked" else "Speed unlocked",
                tint = if (isLocked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(DS.Size.iconMedium),
            )
            Text(
                text = speedText,
                color = if (isLocked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                ),
            )
        }
    }
}


private fun prettyTime(totalSeconds: Int): String {
    val seconds = totalSeconds.coerceAtLeast(0)
    val hours = seconds / 3600
    val minutes = (seconds % 3600) / 60
    val remainder = seconds % 60
    return if (hours > 0) {
        "%d:%02d:%02d".format(hours, minutes, remainder)
    } else {
        "%d:%02d".format(minutes, remainder)
    }
}
