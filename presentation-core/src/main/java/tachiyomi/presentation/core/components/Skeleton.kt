package tachiyomi.presentation.core.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import tachiyomi.presentation.core.design.DS

/**
 * Shared skeleton placeholder box. Use it instead of a bare spinner when a
 * screen knows the shape of the content it is waiting for. The alpha pulses
 * so the placeholder reads as loading without extra work from callers.
 */
@Composable
fun SkeletonBox(
    modifier: Modifier = Modifier,
    width: Dp? = null,
    height: Dp = 16.dp,
    shape: RoundedCornerShape = DS.radiusSmall,
    color: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
) {
    val transition = rememberInfiniteTransition(label = "skeleton")
    val alpha by transition.animateFloat(
        initialValue = 0.45f,
        targetValue = 0.9f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "skeletonAlpha",
    )

    Box(
        modifier = modifier
            .then(if (width != null) Modifier.width(width) else Modifier.fillMaxWidth())
            .height(height)
            .clip(shape)
            .background(color.copy(alpha = alpha)),
    )
}

/**
 * Shared skeleton row used by list screens while paging. Keeps item height
 * stable so lists do not jump when data arrives.
 */
@Composable
fun SkeletonList(
    count: Int = 6,
    modifier: Modifier = Modifier,
    itemHeight: Dp = 72.dp,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(DS.Spacing.sm),
    ) {
        repeat(count) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(itemHeight)
                    .padding(horizontal = DS.Spacing.lg, vertical = DS.Spacing.sm),
                horizontalArrangement = Arrangement.spacedBy(DS.Spacing.md),
            ) {
                SkeletonBox(width = 48.dp, height = 48.dp, shape = DS.radiusMedium)
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(DS.Spacing.xs),
                ) {
                    SkeletonBox(height = 14.dp)
                    SkeletonBox(height = 12.dp, width = 120.dp)
                }
            }
        }
    }
}