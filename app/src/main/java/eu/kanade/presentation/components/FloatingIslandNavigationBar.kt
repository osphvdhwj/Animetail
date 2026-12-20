package eu.kanade.presentation.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.minimumInteractiveComponentSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import eu.kanade.domain.ui.model.NavPillDensity
import eu.kanade.presentation.design.DS
import tachiyomi.presentation.core.design.bouncyPress
import tachiyomi.presentation.core.design.appearanceSurface
import tachiyomi.presentation.core.design.AppearanceSurfaceCategory

/**
 * Compact, flat Material 3 floating pill navigation bar shell.
 */
@Composable
fun FloatingIslandGlassPill(
    modifier: Modifier = Modifier,
    containerColor: Color = DS.Surface.raised(),
    contentColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    elevation: Dp = DS.elevationNavigation,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = modifier.appearanceSurface(
            shape = DS.radiusPill,
            containerColor = containerColor,
            accentTint = MaterialTheme.colorScheme.primary,
            borderColor = DS.Surface.outline(),
            borderWidth = DS.strokeHairline,
            shadowElevation = elevation,
            category = AppearanceSurfaceCategory.NAVIGATION,
        ),
        shape = DS.radiusPill,
        color = Color.Transparent,
        contentColor = contentColor,
        tonalElevation = DS.elevationNone,
        shadowElevation = DS.elevationNone,
        content = content,
    )
}

@Composable
fun FloatingIslandNavigationBar(
    modifier: Modifier = Modifier,
    containerColor: Color = DS.Surface.raised(),
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    elevation: Dp = DS.elevationNavigation,
    density: NavPillDensity = NavPillDensity.STANDARD,
    content: @Composable RowScope.() -> Unit,
) {
    val barHeight = when (density) {
        NavPillDensity.COMPACT -> DS.Size.navigationBarCompactHeight
        NavPillDensity.ICON_ONLY -> DS.Size.navigationBarIconOnlyHeight
        NavPillDensity.STANDARD -> DS.Size.navigationBarStandardHeight
    }
    Box(
        modifier = modifier
            .wrapContentSize()
            .navigationBarsPadding()
            .padding(
                horizontal = DS.Spacing.navigationBarHorizontal,
                top = DS.Spacing.navigationBarVertical,
                bottom = DS.Spacing.navigationBarVertical + 8.dp,
            ),
        contentAlignment = Alignment.Center,
    ) {
        FloatingIslandGlassPill(
            containerColor = containerColor,
            contentColor = contentColor,
            elevation = elevation,
        ) {
            Row(
                modifier = Modifier
                    .height(barHeight)
                    .padding(
                        horizontal = DS.Spacing.navigationContentHorizontal,
                        vertical = DS.Spacing.navigationContentVertical,
                    )
                    .selectableGroup(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(DS.Spacing.tight),
                content = content,
            )
        }
    }
}

/**
 * Pill navigation item: inactive tabs display clean icons, while the active tab
 * expands smoothly horizontally into an inline pill showing icon + label (unless [density]
 * is [NavPillDensity.ICON_ONLY] or [alwaysShowLabel] is false). Supports optional [onLongClick]
 * quick shortcuts with haptic feedback.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun RowScope.FloatingIslandNavItem(
    selected: Boolean,
    onClick: () -> Unit,
    icon: @Composable () -> Unit,
    label: String,
    alwaysShowLabel: Boolean = true,
    density: NavPillDensity = NavPillDensity.STANDARD,
    onLongClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val haptic = LocalHapticFeedback.current
    val showLabel = selected && alwaysShowLabel && density != NavPillDensity.ICON_ONLY
    val itemHeight = when (density) {
        NavPillDensity.COMPACT -> DS.Size.navigationItemCompactHeight
        NavPillDensity.ICON_ONLY -> DS.Size.navigationItemIconOnlyHeight
        NavPillDensity.STANDARD -> DS.Size.navigationItemStandardHeight
    }
    val horizontalPad by animateDpAsState(
        targetValue = when (density) {
            NavPillDensity.COMPACT -> if (showLabel) {
                DS.Spacing.navigationItemCompactExpandedHorizontal
            } else {
                DS.Spacing.navigationItemCompactHorizontal
            }
            NavPillDensity.ICON_ONLY -> DS.Spacing.navigationItemIconOnlyHorizontal
            NavPillDensity.STANDARD -> if (showLabel) {
                DS.Spacing.navigationItemStandardExpandedHorizontal
            } else {
                DS.Spacing.navigationItemStandardHorizontal
            }
        },
        animationSpec = DS.Motion.pop(),
        label = "island_item_pad",
    )
    val iconScale by animateFloatAsState(
        targetValue = if (selected) 1.08f else 1f,
        animationSpec = DS.Motion.pop(),
        label = "island_icon_scale",
    )

    val capsuleColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
        } else {
            Color.Transparent
        },
        animationSpec = DS.Motion.emphasized(),
        label = "island_capsule_color",
    )

    val contentColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = DS.Motion.emphasized(),
        label = "island_item_content",
    )

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(itemHeight)
            .clip(DS.radiusPill)
            .background(capsuleColor, DS.radiusPill)
            .then(
                if (selected) {
                    Modifier.border(
                        width = DS.strokeHairline,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
                        shape = DS.radiusPill,
                    )
                } else {
                    Modifier
                },
            )
            .bouncyPress(interactionSource = interactionSource)
            .combinedClickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true),
                onClick = onClick,
                onLongClick = onLongClick?.let { handler ->
                    {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        handler()
                    }
                },
            )
            .semantics { this.contentDescription = label }
            .padding(horizontal = horizontalPad),
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(LocalContentColor provides contentColor) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Box(modifier = Modifier.scale(iconScale)) {
                    icon()
                }

                AnimatedVisibility(
                    visible = showLabel,
                    enter = expandHorizontally(
                        animationSpec = DS.Motion.pop(),
                        expandFrom = Alignment.Start,
                    ) + fadeIn(animationSpec = DS.Motion.fast()),
                    exit = shrinkHorizontally(
                        animationSpec = DS.Motion.foldFast(),
                        shrinkTowards = Alignment.Start,
                    ) + fadeOut(animationSpec = DS.Motion.fast()),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Spacer(modifier = Modifier.width(DS.Spacing.navigationLabelGap))
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            fontSize = DS.TypeScale.compact,
                            fontWeight = FontWeight.SemiBold,
                            color = contentColor,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}
