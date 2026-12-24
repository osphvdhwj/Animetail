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

import tachiyomi.i18n.aniyomi.AYMR
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeDown
import androidx.compose.material.icons.automirrored.filled.VolumeMute
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.BrightnessHigh
import androidx.compose.material.icons.filled.BrightnessLow
import androidx.compose.material.icons.filled.BrightnessMedium
import androidx.compose.material.icons.filled.ModeNight
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.design.DS
import eu.kanade.presentation.design.glassSurface
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.stringResource
import java.text.NumberFormat
import kotlin.math.roundToInt

private fun percentage(value: Float, range: ClosedFloatingPointRange<Float>): Float {
    val span = range.endInclusive - range.start
    if (span <= 0f) return 0f
    return ((value - range.start) / span).coerceIn(0f, 1f)
}

private fun percentage(value: Int, range: ClosedRange<Int>): Float {
    val span = range.endInclusive - range.start
    if (span <= 0) return 0f
    return ((value - range.start).toFloat() / span).coerceIn(0f, 1f)
}

@Composable
fun VerticalSlider(
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    modifier: Modifier = Modifier,
    overflowValue: Float? = null,
    overflowRange: ClosedFloatingPointRange<Float>? = null,
    onValueChange: (Float) -> Unit = {},
    accessibilityValue: Float = value,
    accessibilityRange: ClosedFloatingPointRange<Float> = range,
) {
    val clamped = value.coerceIn(range.start, range.endInclusive)
    VerticalSliderInternal(
        percentage = percentage(clamped, range),
        overflowPercentage = overflowValue?.let { ov ->
            overflowRange?.let { or ->
                percentage(ov.coerceIn(or.start, or.endInclusive), or)
            }
        },
        modifier = modifier,
        progressValue = accessibilityValue.coerceIn(accessibilityRange.start, accessibilityRange.endInclusive),
        progressRange = accessibilityRange,
        onValueChange = onValueChange,
    )
}

@Composable
fun VerticalSlider(
    value: Int,
    range: ClosedRange<Int>,
    modifier: Modifier = Modifier,
    overflowValue: Int? = null,
    overflowRange: ClosedRange<Int>? = null,
    onValueChange: (Float) -> Unit = {},
    accessibilityValue: Float = value.toFloat(),
    accessibilityRange: ClosedFloatingPointRange<Float> = range.start.toFloat()..range.endInclusive.toFloat(),
) {
    val safeStart = range.start
    val safeEnd = range.endInclusive.coerceAtLeast(safeStart)
    val clamped = value.coerceIn(safeStart, safeEnd)
    VerticalSliderInternal(
        percentage = percentage(clamped, safeStart..safeEnd),
        overflowPercentage = overflowValue?.let { ov ->
            overflowRange?.let { or ->
                val oEnd = or.endInclusive.coerceAtLeast(or.start)
                percentage(ov.coerceIn(or.start, oEnd), or.start..oEnd)
            }
        },
        modifier = modifier,
        progressValue = accessibilityValue.coerceIn(accessibilityRange.start, accessibilityRange.endInclusive),
        progressRange = accessibilityRange,
        onValueChange = onValueChange,
    )
}

@Composable
private fun VerticalSliderInternal(
    percentage: Float,
    modifier: Modifier = Modifier,
    overflowPercentage: Float? = null,
    progressValue: Float,
    progressRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
) {
    Box(
        modifier = modifier
            .height(DS.Size.playerSliderHeight)
            .width(DS.Size.playerSliderWidth)
            .semantics {
                progressBarRangeInfo = ProgressBarRangeInfo(
                    current = progressValue,
                    range = progressRange,
                )
                setProgress { target ->
                    onValueChange(target.coerceIn(progressRange.start, progressRange.endInclusive))
                    true
                }
            }
            .glassSurface(
                shape = DS.radiusPill,
                containerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.22f),
                borderWidth = DS.strokeHairline,
            ),
        contentAlignment = Alignment.BottomCenter,
    ) {
        val targetHeight by animateFloatAsState(
            targetValue = percentage.coerceIn(0f, 1f),
            animationSpec = DS.Motion.fast(),
            label = "vsliderheight",
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(targetHeight)
                .clip(RoundedCornerShape(50))
                .background(MaterialTheme.colorScheme.primary),
        )
        if (overflowPercentage != null && overflowPercentage > 0f) {
            val overflowHeight by animateFloatAsState(
                targetValue = overflowPercentage.coerceIn(0f, 1f),
                animationSpec = DS.Motion.fast(),
                label = "vslideroverflowheight",
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(overflowHeight)
                    .clip(RoundedCornerShape(50))
                    .background(MaterialTheme.colorScheme.errorContainer),
            )
        }
    }
}

@Composable
fun BrightnessSlider(
    brightness: Float,
    positiveRange: ClosedFloatingPointRange<Float>,
    negativeRange: ClosedFloatingPointRange<Float>,
    modifier: Modifier = Modifier,
    onValueChange: (Float) -> Unit = {},
) {
    val overflowMax = negativeRange.endInclusive
    val brightnessPercent = (brightness * 100f).roundToInt()
    ControlsSurface(
        modifier = modifier,
        shape = RoundedCornerShape(DS.Spacing.xxl),
        alpha = DS.Opacity.playerSurface,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = DS.Spacing.playerHudHorizontal, vertical = DS.Spacing.playerHudVertical),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small),
        ) {
            Text(
                text = "$brightnessPercent%",
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                ),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            VerticalSlider(
                value = brightness.coerceIn(0f, 1f),
                range = positiveRange,
                overflowRange = negativeRange,
                overflowValue = if (brightness < 0f) (-brightness).coerceIn(0f, overflowMax) else 0f,
                onValueChange = onValueChange,
                accessibilityValue = brightness,
                accessibilityRange = -negativeRange.endInclusive..positiveRange.endInclusive,
            )
            Icon(
                imageVector = when {
                    brightness < 0f -> Icons.Default.ModeNight
                    brightness <= 0.3f -> Icons.Default.BrightnessLow
                    brightness <= 0.6f -> Icons.Default.BrightnessMedium
                    else -> Icons.Default.BrightnessHigh
                },
                contentDescription = null,
                tint = if (brightness < 0f) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(DS.Size.iconMedium),
            )
        }
    }
}

@Composable
fun VolumeSlider(
    volume: Int,
    mpvVolume: Int,
    range: ClosedRange<Int>,
    boostRange: ClosedRange<Int>?,
    modifier: Modifier = Modifier,
    displayAsPercentage: Boolean = true,
    onValueChange: (Float) -> Unit = {},
) {
    val pctFloat = percentage(volume, range)
    val percentageInt = (pctFloat * 100f).roundToInt()
    val boostVolume = (mpvVolume - 100).coerceAtLeast(0)
    val totalPercent = percentageInt + boostVolume
    ControlsSurface(
        modifier = modifier,
        shape = RoundedCornerShape(DS.Spacing.xxl),
        alpha = 0.68f,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = DS.Spacing.playerHudHorizontal, vertical = DS.Spacing.lg),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small),
        ) {
            Text(
                text = "$totalPercent%",
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                ),
                color = if (boostVolume > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            VerticalSlider(
                value = percentageInt,
                range = 0..100,
                overflowValue = boostVolume,
                overflowRange = boostRange,
                onValueChange = onValueChange,
                accessibilityValue = totalPercent.toFloat(),
                accessibilityRange = 0f..(100 + (boostRange?.endInclusive ?: 0)).toFloat(),
            )
            Icon(
                imageVector = when {
                    totalPercent == 0 -> Icons.AutoMirrored.Default.VolumeOff
                    percentageInt <= 30 -> Icons.AutoMirrored.Default.VolumeMute
                    percentageInt <= 60 -> Icons.AutoMirrored.Default.VolumeDown
                    else -> Icons.AutoMirrored.Default.VolumeUp
                },
                contentDescription = null,
                tint = if (boostVolume > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

@Composable
fun SpeedSlider(
    speed: Float,
    range: ClosedFloatingPointRange<Float>,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.extraSmall),
    ) {
        Text(
            text = stringResource(AYMR.strings.player_speed, speed),
            style = MaterialTheme.typography.bodySmall,
            textAlign = TextAlign.Center,
        )
        VerticalSlider(
            value = speed.coerceIn(range),
            range = range,
        )
        Icon(
            imageVector = Icons.Default.Speed,
            contentDescription = null,
        )
    }
}

val getVolumeSliderText: @Composable (Int, Int, Int, Boolean) -> Pair<String, String> =
    { volume, boostVolume, percentageInt, displayAsPercentage ->
        val percentFormat = remember { NumberFormat.getPercentInstance() }
        val integerFormat = remember { NumberFormat.getIntegerInstance() }
        val percentage = percentageInt / 100f

        val deviceVolumeString = if (displayAsPercentage) {
            percentFormat.format(percentage)
        } else {
            integerFormat.format(volume)
        }

        val boostVolumeString = when (boostVolume) {
            0 -> ""
            in 0..1000 -> "+${integerFormat.format(boostVolume)}"
            in -100..-1 -> "-${integerFormat.format(-boostVolume)}"
            else -> integerFormat.format(boostVolume)
        }

        Pair(deviceVolumeString, boostVolumeString)
    }
