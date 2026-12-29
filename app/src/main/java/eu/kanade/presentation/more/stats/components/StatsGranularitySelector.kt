package eu.kanade.presentation.more.stats.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.QueryStats
import androidx.compose.material.icons.outlined.ViewStream
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import tachiyomi.presentation.core.components.material.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import eu.kanade.presentation.design.DS

enum class StatsGranularity(
    val title: String,
    val icon: ImageVector,
) {
    MACRO("Macro", Icons.Outlined.Dashboard),
    MICRO("Micro", Icons.Outlined.QueryStats),
    ALL("All", Icons.Outlined.ViewStream),
}

/**
 * Granularity mode switcher (Macro Overview vs Micro Deep-Dive vs All).
 */
@Composable
fun StatsGranularitySelector(
    selectedMode: StatsGranularity,
    onSelectMode: (StatsGranularity) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = DS.radiusPill,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = DS.Spacing.xs),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(DS.Spacing.xs),
            horizontalArrangement = Arrangement.spacedBy(DS.Spacing.xs),
        ) {
            StatsGranularity.values().forEach { mode ->
                val isSelected = mode == selectedMode

                val containerColor by animateColorAsState(
                    targetValue = if (isSelected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        Color.Transparent
                    },
                    animationSpec = DS.Motion.emphasized(),
                    label = "granularityContainer",
                )

                val contentColor by animateColorAsState(
                    targetValue = if (isSelected) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    animationSpec = DS.Motion.emphasized(),
                    label = "granularityContent",
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(DS.radiusPill)
                        .background(containerColor, DS.radiusPill)
                        .clickable { onSelectMode(mode) }
                        .padding(vertical = DS.Spacing.statsCardHeaderGap),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(DS.Spacing.compact),
                    ) {
                        Icon(
                            imageVector = mode.icon,
                            contentDescription = null,
                            tint = contentColor,
                            modifier = Modifier.size(DS.Size.iconSmall),
                        )
                        Text(
                            text = mode.title,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = contentColor,
                            fontSize = DS.TypeScale.compact,
                        )
                    }
                }
            }
        }
    }
}
