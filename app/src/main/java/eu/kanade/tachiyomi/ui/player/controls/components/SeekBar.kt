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

import eu.kanade.presentation.design.DS
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dev.vivvvek.seeker.Segment
import eu.kanade.tachiyomi.animesource.model.ChapterType
import eu.kanade.tachiyomi.ui.player.SeekbarStyle
import eu.kanade.tachiyomi.ui.player.controls.LocalPlayerButtonsClickEvent
import `is`.xyz.mpv.Utils
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.sin

private val AB_LOOP_GOLD = Color(0xFFFFB300)

@Immutable
data class IndexedSegment(
    val name: String,
    val start: Float,
    val color: Color = Color.Unspecified,
    val index: Int = 0,
    val chapterType: ChapterType = ChapterType.Other,
) {
    companion object {
        val Unspecified = IndexedSegment(name = "", start = 0f)
    }

    fun toSegment(): Segment = Segment(name, start, color)
}

@Composable
fun SeekbarWithTimers(
    playerPosition: Float,
    seekPosition: Float,
    isGestureSeeking: Boolean,
    isSeeking: Boolean,
    duration: Float,
    readAheadValue: Float,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: (Float) -> Unit,
    timersInverted: Pair<Boolean, Boolean>,
    positionTimerOnClick: () -> Unit,
    durationTimerOnCLick: () -> Unit,
    chapters: ImmutableList<Segment>,
    modifier: Modifier = Modifier,
    isPlaying: Boolean = true,
    controlsVisible: Boolean = true,
    seekbarStyle: SeekbarStyle = SeekbarStyle.Wavy,
    abLoopA: Float? = null,
    abLoopB: Float? = null,
) {
    var internalSeekPosition by remember { mutableFloatStateOf(0f) }
    val safeDuration = duration.coerceAtLeast(1f)
    val rawPosition = when {
        isGestureSeeking -> seekPosition
        isSeeking -> internalSeekPosition
        else -> playerPosition
    }
    val position = rawPosition.coerceIn(0f, safeDuration)

    val clickEvent = LocalPlayerButtonsClickEvent.current
    Row(
        modifier = modifier.height(DS.Size.touchTarget),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(DS.Spacing.sm),
    ) {
        VideoTimer(
            value = position,
            isInverted = timersInverted.first,
            onClick = {
                clickEvent()
                positionTimerOnClick()
            },
            clickable = false,
            modifier = Modifier.widthIn(min = 54.dp),
        )

        MpvExSeekbar(
            position = position,
            duration = safeDuration,
            readAheadValue = readAheadValue.coerceIn(0f, safeDuration),
            chapters = chapters,
            style = seekbarStyle,
            isPlaying = isPlaying && !isSeeking && !isGestureSeeking,
            controlsVisible = controlsVisible,
            abLoopA = abLoopA,
            abLoopB = abLoopB,
            onSeekStart = { target ->
                internalSeekPosition = target
                onValueChange(target)
            },
            onSeekChange = { target ->
                internalSeekPosition = target
                onValueChange(target)
            },
            onSeekEnd = {
                onValueChangeFinished(internalSeekPosition)
            },
            modifier = Modifier.weight(1f),
        )

        VideoTimer(
            value = if (timersInverted.second) position - safeDuration else safeDuration,
            isInverted = timersInverted.second,
            onClick = {
                clickEvent()
                durationTimerOnCLick()
            },
            modifier = Modifier.widthIn(min = 54.dp),
        )
    }
}

@Composable
private fun MpvExSeekbar(
    position: Float,
    duration: Float,
    readAheadValue: Float,
    chapters: ImmutableList<Segment>,
    style: SeekbarStyle,
    isPlaying: Boolean,
    controlsVisible: Boolean,
    abLoopA: Float?,
    abLoopB: Float?,
    onSeekStart: (Float) -> Unit,
    onSeekChange: (Float) -> Unit,
    onSeekEnd: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var isDragging by remember { mutableStateOf(false) }
    val wavePhase = remember { Animatable(0f) }

    LaunchedEffect(style, isPlaying, controlsVisible, isDragging) {
        if (style == SeekbarStyle.Wavy && isPlaying && controlsVisible && !isDragging) {
            while (isPlaying && controlsVisible && !isDragging) {
                val start = wavePhase.value
                wavePhase.animateTo(
                    targetValue = start + (2f * PI).toFloat(),
                    animationSpec = tween(durationMillis = 1200, easing = LinearEasing),
                )
                if (wavePhase.value > 100f * PI.toFloat()) {
                    wavePhase.snapTo(wavePhase.value % (2f * PI).toFloat())
                }
            }
        }
    }

    val targetAmplitude = if (style == SeekbarStyle.Wavy && isPlaying && !isDragging) 3.5.dp else 0.dp
    val waveAmplitude by animateDpAsState(
        targetValue = targetAmplitude,
        animationSpec = tween(220),
        label = "seekbar_wave_amplitude",
    )

    val primaryColor = MaterialTheme.colorScheme.primary
    val trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.28f)
    val bufferedColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.52f)
    val chapterDotColor = Color.White.copy(alpha = 0.85f)
    val thumbColor = primaryColor

    val progressFraction = (position / duration).coerceIn(0f, 1f)
    val bufferedFraction = (readAheadValue / duration).coerceIn(0f, 1f)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxHeight()
            .semantics {
                progressBarRangeInfo = ProgressBarRangeInfo(
                    current = position,
                    range = 0f..duration,
                )
                setProgress { target ->
                    onSeekChange(target.coerceIn(0f, duration))
                    true
                }
            }
            .pointerInput(duration) {
                detectTapGestures { offset ->
                    val width = size.width.toFloat().coerceAtLeast(1f)
                    val fraction = (offset.x / width).coerceIn(0f, 1f)
                    val target = fraction * duration
                    onSeekStart(target)
                    onSeekEnd()
                }
            }
            .pointerInput(duration) {
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        isDragging = true
                        val width = size.width.toFloat().coerceAtLeast(1f)
                        val fraction = (offset.x / width).coerceIn(0f, 1f)
                        onSeekStart(fraction * duration)
                    },
                    onDragEnd = {
                        isDragging = false
                        onSeekEnd()
                    },
                    onDragCancel = {
                        isDragging = false
                        onSeekEnd()
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        val width = size.width.toFloat().coerceAtLeast(1f)
                        val fraction = (change.position.x / width).coerceIn(0f, 1f)
                        onSeekChange(fraction * duration)
                    },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        if (isDragging) {
            Text(
                text = Utils.prettyTime(position.toInt(), false),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset(x = ((maxWidth - 56.dp).coerceAtLeast(0.dp) * progressFraction))
                    .background(MaterialTheme.colorScheme.inverseSurface, RoundedCornerShape(DS.Spacing.compact))
                    .padding(horizontal = DS.Spacing.compact, vertical = 3.dp),
                color = MaterialTheme.colorScheme.inverseOnSurface,
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
            )
        }
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp),
        ) {
            val width = size.width
            val centerY = size.height / 2f
            if (width <= 0f) return@Canvas

            val trackStrokePx = when (style) {
                SeekbarStyle.Thick -> DS.Spacing.playerHudHorizontal.toPx()
                SeekbarStyle.Standard -> DS.Spacing.compact.toPx()
                SeekbarStyle.Wavy -> 4.5.dp.toPx()
            }
            val thumbWidthPx = 5.dp.toPx()
            val thumbHeightPx = if (isDragging) 28.dp.toPx() else DS.Spacing.xxl.toPx()
            val thumbGapPx = DS.Spacing.xs.toPx()

            val thumbCenterX = (progressFraction * width).coerceIn(thumbWidthPx / 2f, width - thumbWidthPx / 2f)
            val activeEndX = (thumbCenterX - thumbGapPx - thumbWidthPx / 2f).coerceAtLeast(0f)
            val inactiveStartX = (thumbCenterX + thumbGapPx + thumbWidthPx / 2f).coerceAtMost(width)

            // 1. Inactive background track
            if (inactiveStartX < width) {
                drawLine(
                    color = trackColor,
                    start = Offset(inactiveStartX, centerY),
                    end = Offset(width, centerY),
                    strokeWidth = trackStrokePx,
                    cap = StrokeCap.Round,
                )
            }

            // 2. Buffered read-ahead segment on the inactive side
            val bufferedX = bufferedFraction * width
            if (bufferedX > inactiveStartX) {
                drawLine(
                    color = bufferedColor,
                    start = Offset(inactiveStartX, centerY),
                    end = Offset(bufferedX.coerceAtMost(width), centerY),
                    strokeWidth = trackStrokePx,
                    cap = StrokeCap.Round,
                )
            }

            // 3. Active progress track (squiggly wave in Wavy mode, rounded bar otherwise)
            if (activeEndX > 0f) {
                val ampPx = waveAmplitude.toPx()
                if (style == SeekbarStyle.Wavy && ampPx > 0.3f) {
                    val wavelengthPx = 28.dp.toPx()
                    val stepPx = 3.dp.toPx()
                    val path = Path()
                    val steps = ceil(activeEndX / stepPx).toInt().coerceAtLeast(1)
                    for (i in 0..steps) {
                        val x = (i * stepPx).coerceAtMost(activeEndX)
                        val theta = (x / wavelengthPx) * (2f * PI.toFloat()) - wavePhase.value
                        val y = centerY + sin(theta) * ampPx
                        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    }
                    drawPath(
                        path = path,
                        color = primaryColor,
                        style = Stroke(
                            width = trackStrokePx,
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round,
                        ),
                    )
                } else {
                    drawLine(
                        color = primaryColor,
                        start = Offset(0f, centerY),
                        end = Offset(activeEndX, centerY),
                        strokeWidth = trackStrokePx,
                        cap = StrokeCap.Round,
                    )
                }
            }

            // 4. Chapter ticks
            val dotRadius = if (style == SeekbarStyle.Thick) 2.5.dp.toPx() else DS.Spacing.xxs.toPx()
            chapters.forEach { segment ->
                if (segment.start > 0f && segment.start < duration) {
                    val cx = (segment.start / duration).coerceIn(0f, 1f) * width
                    if (kotlin.math.abs(cx - thumbCenterX) > thumbWidthPx + thumbGapPx) {
                        drawCircle(
                            color = chapterDotColor,
                            radius = dotRadius,
                            center = Offset(cx, centerY),
                        )
                    }
                }
            }

            // 5. A-B Loop markers and span fill
            if (abLoopA != null) {
                val aX = (abLoopA / duration).coerceIn(0f, 1f) * width
                val bX = abLoopB?.let { (it / duration).coerceIn(0f, 1f) * width }
                if (bX != null && bX > aX) {
                    drawLine(
                        color = AB_LOOP_GOLD.copy(alpha = 0.72f),
                        start = Offset(aX, centerY),
                        end = Offset(bX, centerY),
                        strokeWidth = (trackStrokePx + DS.Spacing.xxs.toPx()),
                        cap = StrokeCap.Round,
                    )
                    drawRoundRect(
                        color = AB_LOOP_GOLD,
                        topLeft = Offset(bX - 1.5.dp.toPx(), centerY - DS.Spacing.skipPillVertical.toPx()),
                        size = Size(3.dp.toPx(), DS.Spacing.xl.toPx()),
                        cornerRadius = CornerRadius(DS.Spacing.xxs.toPx(), DS.Spacing.xxs.toPx()),
                    )
                }
                drawRoundRect(
                    color = AB_LOOP_GOLD,
                    topLeft = Offset(aX - 1.5.dp.toPx(), centerY - DS.Spacing.skipPillVertical.toPx()),
                    size = Size(3.dp.toPx(), DS.Spacing.xl.toPx()),
                    cornerRadius = CornerRadius(DS.Spacing.xxs.toPx(), DS.Spacing.xxs.toPx()),
                )
            }

            // 6. Detached M3 vertical pill thumb
            drawRoundRect(
                color = thumbColor,
                topLeft = Offset(thumbCenterX - thumbWidthPx / 2f, centerY - thumbHeightPx / 2f),
                size = Size(thumbWidthPx, thumbHeightPx),
                cornerRadius = CornerRadius(thumbWidthPx / 2f, thumbWidthPx / 2f),
            )
        }
    }
}

@Composable
fun VideoTimer(
    value: Float,
    isInverted: Boolean,
    modifier: Modifier = Modifier,
    clickable: Boolean = true,
    onClick: () -> Unit = {},
) {
    val interactionSource = remember { MutableInteractionSource() }
    val clickModifier = if (clickable) {
        Modifier.clickable(
            interactionSource = interactionSource,
            indication = ripple(),
            onClick = onClick,
        )
    } else {
        Modifier
    }
    Text(
        modifier = modifier
            .fillMaxHeight()
            .then(clickModifier)
            .wrapContentHeight(Alignment.CenterVertically),
        text = Utils.prettyTime(value.toInt(), isInverted),
        color = MaterialTheme.colorScheme.onSurface,
        style = MaterialTheme.typography.bodyMedium.copy(
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.SemiBold,
        ),
        textAlign = TextAlign.Center,
    )
}

@Preview
@Composable
private fun PreviewSeekBar() {
    SeekbarWithTimers(
        5f,
        5f,
        false,
        false,
        20f,
        4f,
        {},
        {},
        Pair(false, true),
        {},
        {},
        persistentListOf(),
    )
}
