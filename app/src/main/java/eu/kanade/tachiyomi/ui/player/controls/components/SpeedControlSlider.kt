package eu.kanade.tachiyomi.ui.player.controls.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import tachiyomi.presentation.core.components.material.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import eu.kanade.presentation.design.DS
import eu.kanade.presentation.design.playerFrostedGlass
import java.math.BigDecimal
import kotlin.math.abs


private fun formatSpeedBadge(speed: Float): String {
    if (speed % 1f == 0f) return "${speed.toInt()}×"
    val clean = BigDecimal(speed.toString()).stripTrailingZeros().toPlainString()
    return "$clean×"
}

@Composable
private fun AnimatedFastForwardIcon(
    iconSize: androidx.compose.ui.unit.Dp,
    maxOffset: Float,
) {
    val infiniteTransition = rememberInfiniteTransition(label = "speed_chevron")
    val chevronOffset by infiniteTransition.animateFloat(
        initialValue = -maxOffset * 0.75f,
        targetValue = maxOffset,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = DS.Motion.durationPlayerSpeedPulse, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "chevron_offset",
    )
    Icon(
        imageVector = Icons.Filled.FastForward,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier
            .size(iconSize)
            .offset(x = chevronOffset.dp),
    )
}

/**
 * Material 3 hold-to-speed surface. Horizontal swipes adjust speed; vertical swipes lock or unlock it.
 */
@Composable
fun SpeedControlSlider(
    currentSpeed: Float,
    speedStops: List<Float>,
    isLocked: Boolean,
    onSpeedChange: (Float) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val minSpeed = speedStops.minOrNull() ?: 0.5f
    val maxSpeed = speedStops.maxOrNull() ?: 5f
    val trackFraction by animateFloatAsState(
        targetValue = ((currentSpeed - minSpeed) / (maxSpeed - minSpeed).coerceAtLeast(0.01f)).coerceIn(0f, 1f),
        animationSpec = DS.Motion.fast(),
        label = "speed_track_fraction",
    )

    Surface(
        modifier = modifier
            .widthIn(min = DS.Size.playerSpeedMinWidth, max = DS.Size.playerSpeedMaxWidth)
            .padding(horizontal = DS.Spacing.sm)
            .playerFrostedGlass(shape = DS.radiusHero, alpha = 0.88f),
        shape = DS.radiusHero,
        color = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shadowElevation = DS.Spacing.xs,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = DS.Spacing.lg, vertical = DS.Spacing.md),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(DS.Spacing.sm),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(DS.Spacing.compact),
                ) {
                    AnimatedFastForwardIcon(iconSize = DS.Spacing.skipPillTrailingGap, maxOffset = 2f)
                    Text(
                        text = "${formatSpeedBadge(currentSpeed)} Speed",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(MaterialTheme.colorScheme.onSurface.copy(alpha = DS.Opacity.playerSliderTrack))
                        .padding(horizontal = DS.Spacing.sm, vertical = DS.Spacing.xxs),
                ) {
                    Text(
                        text = if (isLocked) "↑↓ Unlock speed" else "←→ Change · ↑↓ Lock",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = DS.TypeScale.playerHint,
                            fontWeight = FontWeight.Medium,
                        ),
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = DS.Opacity.playerHint),
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(DS.Spacing.xs)
                    .clip(RoundedCornerShape(50))
                    .background(MaterialTheme.colorScheme.onSurface.copy(alpha = DS.Opacity.playerSliderTrack)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(trackFraction.coerceAtLeast(0.04f))
                        .clip(RoundedCornerShape(50))
                        .background(MaterialTheme.colorScheme.primary),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                speedStops.forEach { stop ->
                    val isSelected = abs(currentSpeed - stop) < 0.13f
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(
                                if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.22f) else Color.Transparent,
                                shape = CircleShape,
                            )
                            .padding(horizontal = 7.dp, vertical = DS.Spacing.xxs),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = formatSpeedBadge(stop),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                            ),
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurface.copy(alpha = DS.Opacity.secondary)
                            },
                        )
                    }
                }
            }
        }
    }
}

/**
 * Compact pill indicator shown by default during hold-for-2x, and collapsed back
 * from SpeedControlSlider ~1s after horizontal speed scrubbing stops.
 */
@Composable
fun CompactSpeedIndicator(
    currentSpeed: Float,
    isLocked: Boolean,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .height(DS.Size.playerCompactIndicatorHeight)
            .playerFrostedGlass(shape = DS.radiusPill, alpha = 0.88f),
        shape = DS.radiusPill,
        color = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shadowElevation = DS.Spacing.xs,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = DS.Spacing.playerHudHorizontal),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(DS.Spacing.compact),
        ) {
            AnimatedFastForwardIcon(iconSize = DS.Spacing.lg, maxOffset = 1.5f)
            Text(
                text = formatSpeedBadge(currentSpeed),
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                ),
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = if (isLocked) "↑↓ Unlock" else "←→ Speed · ↑↓ Lock",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
