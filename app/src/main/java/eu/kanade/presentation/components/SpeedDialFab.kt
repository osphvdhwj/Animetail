package eu.kanade.presentation.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SmallFloatingActionButton
import tachiyomi.presentation.core.components.material.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import eu.kanade.presentation.design.DS
import tachiyomi.presentation.core.design.bouncyPress

/**
 * Data item representing an individual action inside a Speed Dial stack.
 */
data class SpeedDialItem(
    val icon: ImageVector,
    val label: String,
    val onClick: () -> Unit,
    val containerColor: Color = Color.Unspecified,
    val contentColor: Color = Color.Unspecified,
)

/**
 * Contextual Floating Action Button with a shared, animated Speed Dial.
 *
 * Features:
 * - Collapses from Extended FAB (with label) to compact circle on scroll.
 * - Long-press or tap to open an animated vertical stack of quick-action pills.
 * - Rotating morph icon from primary action to Close (✕) when opened.
 * - Tap-outside scrim dismisser.
 */
@Composable
fun SpeedDialFab(
    mainIcon: ImageVector,
    mainLabel: String,
    items: List<SpeedDialItem>,
    modifier: Modifier = Modifier,
    isExpanded: Boolean = true,
    onMainClick: (() -> Unit)? = null,
    containerColor: Color = MaterialTheme.colorScheme.primaryContainer,
    contentColor: Color = MaterialTheme.colorScheme.onPrimaryContainer,
) {
    var isDialOpen by remember { mutableStateOf(false) }

    val rotationAngle by animateFloatAsState(
        targetValue = if (isDialOpen) 45f else 0f,
        animationSpec = DS.Motion.pop(),
        label = "fabRotation",
    )

    Box(
        modifier = modifier,
        contentAlignment = Alignment.BottomEnd,
    ) {
        if (isDialOpen) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { isDialOpen = false },
                    ),
            )
        }

        Column(
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(DS.Spacing.fabActionGap),
        ) {
            AnimatedVisibility(
                visible = isDialOpen,
                enter = fadeIn(DS.Motion.fast()) + scaleIn(DS.Motion.pop()),
                exit = fadeOut(DS.Motion.fast()) + scaleOut(DS.Motion.fast()),
            ) {
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(DS.Spacing.fabLabelGap),
                    modifier = Modifier.padding(bottom = DS.Spacing.fabActionInset, end = DS.Spacing.fabActionInset),
                ) {
                    items.forEachIndexed { index, item ->
                        SpeedDialActionRow(
                            item = item,
                            onDismiss = { isDialOpen = false },
                        )
                    }
                }
            }

            // Main Primary FAB
            val mainInteractionSource = remember(isExpanded && !isDialOpen) { MutableInteractionSource() }
            if (isExpanded && !isDialOpen) {
                ExtendedFloatingActionButton(
                    text = {
                        Text(
                            text = mainLabel,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = DS.TypeScale.body,
                        )
                    },
                    icon = {
                        Icon(
                            imageVector = mainIcon,
                            contentDescription = mainLabel,
                            modifier = Modifier.size(DS.Size.fabIcon),
                        )
                    },
                    onClick = {
                        if (items.isNotEmpty() && onMainClick == null) {
                            isDialOpen = !isDialOpen
                        } else {
                            onMainClick?.invoke()
                        }
                    },
                    interactionSource = mainInteractionSource,
                    modifier = Modifier.bouncyPress(interactionSource = mainInteractionSource),
                    shape = DS.radiusHero,
                    containerColor = containerColor,
                    contentColor = contentColor,
                    elevation = FloatingActionButtonDefaults.elevation(
                        defaultElevation = DS.Spacing.badgeHorizontal,
                        pressedElevation = DS.Spacing.compact,
                    ),
                )
            } else {
                FloatingActionButton(
                    onClick = {
                        if (items.isNotEmpty()) {
                            isDialOpen = !isDialOpen
                        } else {
                            onMainClick?.invoke()
                        }
                    },
                    interactionSource = mainInteractionSource,
                    shape = CircleShape,
                    containerColor = if (isDialOpen) MaterialTheme.colorScheme.surfaceContainerHighest else containerColor,
                    contentColor = if (isDialOpen) MaterialTheme.colorScheme.onSurface else contentColor,
                    elevation = FloatingActionButtonDefaults.elevation(
                        defaultElevation = DS.Spacing.xs,
                        pressedElevation = DS.elevationMedium,
                    ),
                    modifier = Modifier.bouncyPress(interactionSource = mainInteractionSource).size(DS.Size.fab),
                ) {
                    Icon(
                        imageVector = if (isDialOpen) Icons.Default.Close else mainIcon,
                        contentDescription = mainLabel,
                        modifier = Modifier
                            .size(DS.Spacing.xxl)
                            .rotate(if (isDialOpen) 0f else rotationAngle),
                    )
                }
            }
        }
    }
}

/**
 * Single action row in the speed dial stack containing an action label chip and a mini FAB.
 */
@Composable
private fun SpeedDialActionRow(
    item: SpeedDialItem,
    onDismiss: () -> Unit,
) {
    val labelInteraction = remember { MutableInteractionSource() }
    val fabInteraction = remember { MutableInteractionSource() }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(DS.Spacing.fabLabelGap),
    ) {
        // Label Chip
        Surface(
            shape = DS.radiusMedium,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = MaterialTheme.colorScheme.onSurface,
            tonalElevation = DS.Spacing.badgeHorizontal,
            shadowElevation = DS.elevationLow,
            modifier = Modifier
                .bouncyPress(interactionSource = labelInteraction)
                .clickable(
                    interactionSource = labelInteraction,
                    indication = androidx.compose.material3.ripple(bounded = true),
                ) {
                    item.onClick()
                    onDismiss()
                },
        ) {
            Text(
                text = item.label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(
                    horizontal = DS.Spacing.fabLabelHorizontal,
                    vertical = DS.Spacing.fabLabelVertical,
                ),
            )
        }

        // Mini FAB
        SmallFloatingActionButton(
            onClick = {
                item.onClick()
                onDismiss()
            },
            interactionSource = fabInteraction,
            shape = CircleShape,
            containerColor = if (item.containerColor != Color.Unspecified) {
                item.containerColor
            } else {
                MaterialTheme.colorScheme.secondaryContainer
            },
            contentColor = if (item.contentColor != Color.Unspecified) {
                item.contentColor
            } else {
                MaterialTheme.colorScheme.onSecondaryContainer
            },
            elevation = FloatingActionButtonDefaults.elevation(defaultElevation = DS.Spacing.xxs),
            modifier = Modifier.bouncyPress(interactionSource = fabInteraction).size(DS.Size.fabSmall),
        ) {
            Icon(
                imageVector = item.icon,
                contentDescription = item.label,
                modifier = Modifier.size(DS.Size.fabSmallIcon),
            )
        }
    }
}
