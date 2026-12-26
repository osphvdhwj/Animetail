package eu.kanade.presentation.components

import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import eu.kanade.domain.ui.model.NavPillDensity
import eu.kanade.presentation.design.DS
import tachiyomi.presentation.core.design.AppearanceSurfaceCategory
import tachiyomi.presentation.core.design.appearanceSurface
import tachiyomi.presentation.core.design.bouncyPress

internal data class NavPillPresentation(
    val density: NavPillDensity,
    val alwaysShowLabel: Boolean,
)

internal fun navPillPresentation(
    requestedDensity: NavPillDensity,
    alwaysShowLabel: Boolean,
    itemCount: Int,
): NavPillPresentation = NavPillPresentation(
    density = if (itemCount >= 6) NavPillDensity.ICON_ONLY else requestedDensity,
    alwaysShowLabel = alwaysShowLabel && itemCount <= 3,
)

internal fun navPillUnitWidth(
    maxWidth: Dp,
    itemCount: Int,
    unselectedWeight: Float,
    selectedWeight: Float,
    gap: Dp,
): Dp {
    val safeItemCount = itemCount.coerceAtLeast(1)
    val totalGaps = gap * (safeItemCount - 1)
    val totalWeight = (safeItemCount - 1) * unselectedWeight + selectedWeight
    return (maxWidth - totalGaps).coerceAtLeast(0.dp) / totalWeight
}

internal fun navPillIndicatorOffset(
    unitWidth: Dp,
    gap: Dp,
    unselectedWeight: Float,
    selectedIndex: Int,
    itemCount: Int,
): Dp {
    if (itemCount <= 0) return 0.dp
    val safeIndex = selectedIndex.coerceIn(0, itemCount - 1)
    return (unitWidth * unselectedWeight + gap) * safeIndex
}

internal fun navPillIndicatorWidth(
    unitWidth: Dp,
    itemCount: Int,
    selectedWeight: Float,
): Dp = if (itemCount <= 0) 0.dp else unitWidth * selectedWeight

/**
 * Gives the selected destination extra room for its label while keeping the other
 * destinations evenly sized. The same weight is used by the moving indicator.
 */
internal fun navPillItemWeight(
    selected: Boolean,
    alwaysShowLabel: Boolean,
    density: NavPillDensity,
): Float = when {
    density == NavPillDensity.ICON_ONLY -> 1f
    selected || alwaysShowLabel -> 1.65f
    else -> 1f
}

/**
 * Floating navigation surface. The selected capsule is a single shared element
 * drawn behind the destinations, so it slides between items instead of appearing
 * independently inside each item.
 */
@Composable
fun FloatingIslandGlassPill(
    modifier: Modifier = Modifier,
    containerColor: Color = DS.Surface.raised(),
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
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
    selectedIndex: Int,
    itemCount: Int,
    alwaysShowLabel: Boolean,
    modifier: Modifier = Modifier,
    containerColor: Color = DS.Surface.raised(),
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    elevation: Dp = DS.elevationNavigation,
    density: NavPillDensity = NavPillDensity.STANDARD,
    content: @Composable RowScope.(NavPillDensity, Boolean) -> Unit,
) {
    val presentation = navPillPresentation(density, alwaysShowLabel, itemCount)
    val effectiveDensity = presentation.density
    val effectiveAlwaysShowLabel = presentation.alwaysShowLabel
    val barHeight = when (effectiveDensity) {
        NavPillDensity.COMPACT -> DS.Size.navigationBarCompactHeight
        NavPillDensity.ICON_ONLY -> DS.Size.navigationBarIconOnlyHeight
        NavPillDensity.STANDARD -> DS.Size.navigationBarStandardHeight
    }
    val safeItemCount = itemCount.coerceAtLeast(1)
    val safeSelectedIndex = selectedIndex.coerceIn(0, safeItemCount - 1)
    val unselectedItemWeight = navPillItemWeight(
        selected = false,
        alwaysShowLabel = effectiveAlwaysShowLabel,
        density = effectiveDensity,
    )
    val selectedItemWeight = navPillItemWeight(
        selected = true,
        alwaysShowLabel = effectiveAlwaysShowLabel,
        density = effectiveDensity,
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = DS.Spacing.navigationBarHorizontal)
            .padding(
                top = DS.Spacing.navigationBarVertical,
                bottom = DS.Spacing.navigationBarVertical + 8.dp,
            ),
        contentAlignment = Alignment.Center,
    ) {
        FloatingIslandGlassPill(
            modifier = Modifier.fillMaxWidth(),
            containerColor = containerColor,
            contentColor = contentColor,
            elevation = elevation,
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(barHeight)
                    .padding(
                        horizontal = DS.Spacing.navigationContentHorizontal,
                        vertical = DS.Spacing.navigationContentVertical,
                    ),
            ) {
                val unitWidth = navPillUnitWidth(
                    maxWidth = maxWidth,
                    itemCount = itemCount,
                    unselectedWeight = unselectedItemWeight,
                    selectedWeight = selectedItemWeight,
                    gap = DS.Spacing.tight,
                )
                val indicatorOffset by animateDpAsState(
                    targetValue = navPillIndicatorOffset(
                        unitWidth = unitWidth,
                        gap = DS.Spacing.tight,
                        unselectedWeight = unselectedItemWeight,
                        selectedIndex = safeSelectedIndex,
                        itemCount = itemCount,
                    ),
                    animationSpec = DS.Motion.slide(),
                    label = "floating_nav_indicator_offset",
                )
                val indicatorWidth by animateDpAsState(
                    targetValue = navPillIndicatorWidth(unitWidth, itemCount, selectedItemWeight),
                    animationSpec = DS.Motion.slide(),
                    label = "floating_nav_indicator_width",
                )

                Box(modifier = Modifier.fillMaxSize()) {
                    if (itemCount > 0) {
                        Box(
                            modifier = Modifier
                                .offset(x = indicatorOffset)
                                .width(indicatorWidth)
                                .height(
                                    when (effectiveDensity) {
                                        NavPillDensity.COMPACT -> DS.Size.navigationItemCompactHeight
                                        NavPillDensity.ICON_ONLY -> DS.Size.navigationItemIconOnlyHeight
                                        NavPillDensity.STANDARD -> DS.Size.navigationItemStandardHeight
                                    },
                                )
                                .align(Alignment.CenterStart)
                                .clip(DS.radiusPill)
                                .background(contentColor.copy(alpha = 0.14f), DS.radiusPill)
                                .border(
                                    width = DS.strokeHairline,
                                    color = contentColor.copy(alpha = 0.30f),
                                    shape = DS.radiusPill,
                                ),
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .selectableGroup(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(DS.Spacing.tight),
                        content = {
                            content(effectiveDensity, effectiveAlwaysShowLabel)
                        },
                    )
                }
            }
        }
    }
}

/**
 * Inactive destinations remain icon-only; the selected destination reveals its
 * label when labels are enabled. The shared parent indicator remains behind this
 * content throughout the slide animation.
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
    val showLabel = density != NavPillDensity.ICON_ONLY && (alwaysShowLabel || selected)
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

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(itemHeight)
            .clip(DS.radiusPill)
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
                        color = LocalContentColor.current,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
