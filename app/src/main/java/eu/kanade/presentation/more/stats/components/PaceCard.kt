package eu.kanade.presentation.more.stats.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import eu.kanade.presentation.design.DS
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import tachiyomi.presentation.core.components.material.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.util.Locale

/**
 * Consumption Velocity & Habits Card.
 *
 * Displays micro-metrics including:
 * - Average episodes/chapters per title
 * - Average watch/read duration per unit
 * - Total consumed vs total available with animated progress bar
 * - Estimated backlog completion timeline
 */
@Composable
fun PaceCard(
    isAnime: Boolean,
    consumedCount: Int,
    totalCount: Int,
    totalDurationMs: Long,
    activeTitleCount: Int,
    averagePerTitle: Double,
    modifier: Modifier = Modifier,
) {
    val progressFraction = if (totalCount > 0) (consumedCount.toFloat() / totalCount).coerceIn(0f, 1f) else 0f
    val remainingCount = (totalCount - consumedCount).coerceAtLeast(0)

    val avgDurationMinutes = if (consumedCount > 0) {
        (totalDurationMs / 60_000L) / consumedCount
    } else {
        if (isAnime) 24L else 5L
    }

    var targetProgress by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(progressFraction) {
        delay(150L)
        targetProgress = progressFraction
    }
    val animatedProgress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = tween(durationMillis = 1000, easing = FastOutSlowInEasing),
        label = "paceProgress",
    )

    Surface(
        shape = DS.radiusHero,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = DS.elevationSubtle,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(DS.Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(DS.Spacing.paceCardSectionGap),
        ) {
            // Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(DS.Spacing.paceCardHeaderGap),
                ) {
                    Box(
                        modifier = Modifier
                            .size(DS.Size.compactIconContainer)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Speed,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(DS.Size.iconMedium),
                        )
                    }
                    Column {
                        Text(
                            text = if (isAnime) "Watching Pace & Velocity" else "Reading Pace & Velocity",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = if (isAnime) "Consumption analytics & backlog" else "Reading habit analytics & backlog",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = DS.TypeScale.dense,
                        )
                    }
                }

                Surface(
                    shape = DS.radiusMedium,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                ) {
                    Text(
                        text = "${(progressFraction * 100).toInt()}% Done",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = DS.Spacing.sm, vertical = DS.Spacing.xs),
                    )
                }
            }

            // Progress Bar
            Column(verticalArrangement = Arrangement.spacedBy(DS.Spacing.xs)) {
                LinearProgressIndicator(
                    progress = { animatedProgress },
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(DS.Size.paceProgressTrackHeight)
                        .clip(CircleShape),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "$consumedCount ${if (isAnime) "episodes" else "chapters"} completed",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = DS.TypeScale.tiny,
                    )
                    Text(
                        text = "$remainingCount remaining in library",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = DS.TypeScale.tiny,
                    )
                }
            }

            // Metric Triplet
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceAround,
            ) {
                MetricColumn(
                    value = String.format(Locale.US, "%.1f", averagePerTitle),
                    label = if (isAnime) "Avg Ep / Title" else "Avg Ch / Title",
                )
                MetricDivider()
                MetricColumn(
                    value = "$avgDurationMinutes min",
                    label = if (isAnime) "Avg Duration/Ep" else "Avg Read Time/Ch",
                )
                MetricDivider()
                MetricColumn(
                    value = activeTitleCount.toString(),
                    label = if (isAnime) "In Progress" else "Active Reads",
                )
            }
        }
    }
}

@Composable
private fun MetricColumn(
    value: String,
    label: String,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(DS.Spacing.tight),
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Black,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = DS.TypeScale.tiny,
        )
    }
}

@Composable
private fun MetricDivider() {
    Box(
        modifier = Modifier
            .width(DS.strokeThin)
            .height(DS.Size.paceMetricDividerHeight)
            .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
    )
}
