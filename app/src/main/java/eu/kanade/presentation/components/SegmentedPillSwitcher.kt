package eu.kanade.presentation.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.design.DS
import eu.kanade.presentation.design.bouncyPress
import tachiyomi.presentation.core.design.appearanceSurface
import tachiyomi.presentation.core.design.AppearanceSurfaceCategory

@Immutable
data class SegmentedPillOption(
    val label: String,
    val icon: ImageVector,
    val count: Int? = null,
)

/**
 * Shared Material 3 segmented pill switcher used across top-level dual-mode toolbars
 * (Anime/Manga switchers and Home/Tracker switcher) for uniform typography, spacing,
 * dimensions, and selected states.
 */
@Composable
fun SegmentedPillSwitcher(
    selectedIndex: Int,
    options: List<SegmentedPillOption>,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    selectedContentColor: Color = MaterialTheme.colorScheme.onPrimary,
    unselectedContentColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
) {
    Surface(
        shape = CircleShape,
        color = Color.Transparent,
        tonalElevation = DS.elevationNone,
        modifier = modifier.appearanceSurface(
            shape = CircleShape,
            containerColor = DS.Surface.raised(),
            accentTint = MaterialTheme.colorScheme.primary,
            borderColor = DS.Surface.outline(),
            borderWidth = DS.strokeHairline,
            shadowElevation = DS.elevationNone,
            category = AppearanceSurfaceCategory.CONTROL,
        ),
    ) {
        Row(
            modifier = Modifier.padding(DS.Spacing.segmentedInset),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(DS.Spacing.tight),
        ) {
            options.forEachIndexed { index, option ->
                val selected = selectedIndex == index
                val interactionSource = remember(index) { MutableInteractionSource() }
                val containerColor by animateColorAsState(
                    targetValue = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                    animationSpec = DS.Motion.fast(),
                    label = "pill_container_$index",
                )
                val contentColor by animateColorAsState(
                    targetValue = if (selected) selectedContentColor else unselectedContentColor,
                    animationSpec = DS.Motion.fast(),
                    label = "pill_content_$index",
                )

                Surface(
                    onClick = { onSelect(index) },
                    shape = CircleShape,
                    color = containerColor,
                    contentColor = contentColor,
                    interactionSource = interactionSource,
                    modifier = Modifier
                        .bouncyPress(interactionSource = interactionSource)
                        .semantics {
                            role = Role.Tab
                            this.selected = selected
                        },
                ) {
                    Row(
                        modifier = Modifier.padding(
                            horizontal = DS.Spacing.segmentedHorizontal,
                            vertical = DS.Spacing.segmentedVertical,
                        ),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(DS.Spacing.inline),
                    ) {
                        Icon(
                            imageVector = option.icon,
                            contentDescription = null,
                            modifier = Modifier.size(DS.Size.iconSmall),
                        )
                        Text(
                            text = option.label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            maxLines = 1,
                            softWrap = false,
                        )
                        if (option.count != null && option.count > 0) {
                            Text(
                                text = option.count.toString(),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Medium,
                                color = contentColor.copy(alpha = 0.85f),
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                }
            }
        }
    }
}
