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

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.design.DS
import eu.kanade.tachiyomi.ui.player.settings.PlayerPreferences
import eu.kanade.tachiyomi.ui.player.settings.GesturePreferences
import `is`.xyz.mpv.Utils
import kotlinx.coroutines.delay
import tachiyomi.presentation.core.util.collectAsState
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get
import kotlin.math.abs

@Composable
fun PlayerUpdate(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit = {},
) {
    ControlsSurface(
        modifier = modifier
            .height(45.dp)
            .animateContentSize(),
        shape = RoundedCornerShape(50),
        hideBackground = false,
        alpha = 0.68f,
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 16.dp),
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
    val deltaText = "$sign${Utils.prettyTime(abs(deltaInt))}"
    val fraction = if (duration > 1f) (targetSec / duration).coerceIn(0f, 1f) else null

    ControlsSurface(
        modifier = modifier.animateContentSize(),
        shape = RoundedCornerShape(22.dp),
        hideBackground = false,
        alpha = 0.72f,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = Utils.prettyTime(targetSec),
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
                        .padding(horizontal = 8.dp, vertical = 2.dp),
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
            if (fraction != null) {
                Box(
                    modifier = Modifier
                        .width(148.dp)
                        .height(4.dp)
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
    onSpeedChange: (Float) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val playerPreferences = remember { Injekt.get<PlayerPreferences>() }
    val gesturePreferences = remember { Injekt.get<GesturePreferences>() }
    val speedStopsRaw by gesturePreferences.holdSpeedSteps().collectAsState()
    val speedStops = remember(speedStopsRaw) {
        speedStopsRaw.split(",").mapNotNull { it.trim().toFloatOrNull() }
            .filter { it in 0.25f..5f }.distinct().sorted()
            .ifEmpty { listOf(0.5f, 1f, 1.5f, 2f, 2.5f, 3f, 3.5f, 4f, 5f) }
    }
    val alwaysExpandSlider by playerPreferences.holdSpeedSliderExpanded().collectAsState()
    var showFullBar by remember { mutableStateOf(false) }
    val initialSpeed = remember { speed }
    var hasDragged by remember { mutableStateOf(false) }

    LaunchedEffect(speed) {
        if (!hasDragged) {
            if (abs(speed - initialSpeed) < 0.001) {
                return@LaunchedEffect
            }
            hasDragged = true
        }
        showFullBar = true
        delay(1000)
        showFullBar = false
    }

    AnimatedContent(
        targetState = alwaysExpandSlider || showFullBar,
        transitionSpec = {
            (fadeIn(DS.Motion.fast()) + scaleIn(initialScale = 0.94f, animationSpec = DS.Motion.fast()))
                .togetherWith(fadeOut(DS.Motion.fast()) + scaleOut(targetScale = 0.94f, animationSpec = DS.Motion.fast()))
        },
        modifier = modifier,
        label = "speed_update_collapse",
    ) { expanded ->
        if (expanded) {
            SpeedControlSlider(
                currentSpeed = speed.toFloat(),
                speedStops = speedStops,
                isLocked = isLocked,
                onSpeedChange = onSpeedChange,
            )
        } else {
            CompactSpeedIndicator(currentSpeed = speed.toFloat(), isLocked = isLocked)
        }
    }
}
