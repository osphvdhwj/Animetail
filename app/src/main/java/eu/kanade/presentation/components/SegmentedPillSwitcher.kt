package eu.kanade.presentation.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import eu.kanade.presentation.design.DS
import eu.kanade.presentation.design.bouncyPress
import tachiyomi.presentation.core.components.material.Surface
import tachiyomi.presentation.core.design.AppearanceSurfaceCategory
import tachiyomi.presentation.core.design.appearanceSurface

@Immutable
data class SegmentedPillOption(
    val label: String,
    val icon: ImageVector,
    val count: Int? = null,
)

/**
 * Shared compact count badge used by media switchers and category tabs so both
 * read as the same shaped pill. Counts above 999 clamp to "999+".
 */
@Composable
fun PillCountBadge(
    count: Int,
    selected: Boolean,
    modifier: Modifier = Modifier,
    contentColor: Color = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    },
) {
    Surface(
        shape = CircleShape,
        color = contentColor.copy(alpha = if (selected) 0.24f else 0.12f),
        contentColor = contentColor,
        tonalElevation = DS.elevationNone,
        modifier = modifier.defaultMinSize(
            minWidth = DS.Size.countBadgeMinSize,
            minHeight = DS.Size.countBadgeMinSize,
        ),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = if (count > 999) "999+" else count.toString(),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.padding(
                    horizontal = DS.Spacing.compact,
                    vertical = DS.Spacing.badgeVertical,
                ),
            )
        }
    }
}

/**
 * Shared Material 3 segmented pill switcher used across top-level dual-mode toolbars
 * (Anime/Manga switchers and Home/Tracker switcher) for uniform typography, spacing,
 * dimensions, and selected states.
 *
 * The container is kept visually compact; each option still keeps a 48dp touch target.
 */
@Composable
fun SegmentedPillSwitcher(
    selectedIndex: Int,
    options: List<SegmentedPillOption>,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    selectedContentColor: Color = Color.White,
    unselectedContentColor: Color = pillUnselectedContentColor(),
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
            category = AppearanceSurfaceCategory.TOP_BAR,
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
                    targetValue = if (selected) pillSelectedContainerColor() else Color.Transparent,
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
                    tonalElevation = DS.elevationNone,
                    modifier = Modifier
                        .bouncyPress(interactionSource = interactionSource)
                        .semantics {
                            role = Role.Tab
                            this.selected = selected
                        },
                ) {
                    Row(
                        modifier = Modifier.padding(
                            horizontal = DS.Spacing.md,
                            vertical = DS.Spacing.xs,
                        ),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(DS.Spacing.inline),
                    ) {
                        Icon(
                            imageVector = option.icon,
                            contentDescription = null,
                            modifier = Modifier.size(DS.Size.iconMedium),
                        )
                        Text(
                            text = option.label,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            maxLines = 1,
                            softWrap = false,
                        )
                        option.count?.takeIf { it > 0 }?.let { count ->
                            PillCountBadge(
                                count = count,
                                selected = selected,
                                contentColor = contentColor,
                            )
                        }
                    }
                }
            }
        }
    }
}
