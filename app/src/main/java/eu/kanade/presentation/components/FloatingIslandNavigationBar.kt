package eu.kanade.presentation.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import eu.kanade.domain.ui.model.NavPillStyle
import eu.kanade.presentation.design.DS
import tachiyomi.presentation.core.design.LocalIosMode
import tachiyomi.presentation.core.design.iosStandardSpec
import tachiyomi.presentation.core.design.iosTapSpec
import tachiyomi.presentation.core.design.iosThumbSpec
import tachiyomi.presentation.core.design.rememberIosHaptics

private val FloatingBarHorizontalPadding = 16.dp
private val FloatingBarTopPadding = 8.dp
private val FloatingBarBottomPadding = 12.dp
private val FloatingBarContentHorizontalPadding = 6.dp
private val FloatingBarContentVerticalPadding = 4.dp
private val FloatingStyleIndicatorGap = 4.dp

// iOS Mode: slimmer neutral floating bar with tighter vertical padding.
private val IosBarTopPadding = 6.dp
private val IosBarBottomPadding = 8.dp
private val IosBarContentVerticalPadding = 3.dp

/**
 * Item width weight for the floating pill. Expanding and compact styles give the
 * selected item extra room for its label. Glass style keeps equal widths because
 * every item stacks its label below the icon. Weights are static: they never
 * animate per frame, so the bar height and Scaffold padding stay stable.
 */
internal fun navPillItemWeight(
    style: NavPillStyle,
    selected: Boolean,
): Float = when (style) {
    NavPillStyle.EXPANDING_PILL,
    NavPillStyle.COMPACT_INNER_PILL,
    -> if (selected) 2.4f else 1f
    NavPillStyle.GLASS_STACKED -> 1f
}

private fun floatingBarHeight(style: NavPillStyle, iosMode: Boolean = false): Dp = when (style) {
    NavPillStyle.EXPANDING_PILL -> if (iosMode) 52.dp else 56.dp
    NavPillStyle.GLASS_STACKED -> if (iosMode) 58.dp else 64.dp
    NavPillStyle.COMPACT_INNER_PILL -> if (iosMode) 48.dp else 52.dp
}

private fun floatingItemHeight(style: NavPillStyle, iosMode: Boolean = false): Dp = when (style) {
    NavPillStyle.EXPANDING_PILL -> if (iosMode) 40.dp else 44.dp
    NavPillStyle.GLASS_STACKED -> if (iosMode) 48.dp else 54.dp
    NavPillStyle.COMPACT_INNER_PILL -> if (iosMode) 38.dp else 42.dp
}

@Immutable
private data class FloatingPillPalette(
    val container: Color,
    val border: Color,
    val selectedContainer: Color,
    val selectedContent: Color,
    val unselectedContent: Color,
    val elevation: Dp,
)

@Composable
private fun floatingPillPalette(style: NavPillStyle): FloatingPillPalette {
    if (LocalIosMode.current.enabled) {
        val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
        val container = if (dark) {
            Color(0xFF141416).copy(alpha = 0.90f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.94f)
        }
        return FloatingPillPalette(
            container = container,
            border = if (dark) {
                Color.White.copy(alpha = 0.10f)
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.40f)
            },
            selectedContainer = MaterialTheme.colorScheme.primary,
            selectedContent = MaterialTheme.colorScheme.onPrimary,
            unselectedContent = if (dark) {
                Color.White.copy(alpha = 0.70f)
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            elevation = DS.elevationSubtle,
        )
    }
    return when (style) {
    NavPillStyle.EXPANDING_PILL -> FloatingPillPalette(
        container = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.96f),
        border = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.36f),
        selectedContainer = MaterialTheme.colorScheme.primaryContainer,
        selectedContent = MaterialTheme.colorScheme.onPrimaryContainer,
        unselectedContent = MaterialTheme.colorScheme.onSurfaceVariant,
        elevation = DS.elevationNavigation,
    )

    NavPillStyle.GLASS_STACKED -> FloatingPillPalette(
        container = Color(0xFF17171D).copy(alpha = 0.78f),
        border = Color.White.copy(alpha = 0.18f),
        selectedContainer = Color.White.copy(alpha = 0.20f),
        selectedContent = Color.White,
        unselectedContent = Color.White.copy(alpha = 0.74f),
        elevation = 4.dp,
    )

    NavPillStyle.COMPACT_INNER_PILL -> FloatingPillPalette(
        container = Color(0xFF141418).copy(alpha = 0.94f),
        border = Color.White.copy(alpha = 0.12f),
        selectedContainer = MaterialTheme.colorScheme.primary,
        selectedContent = MaterialTheme.colorScheme.onPrimary,
        unselectedContent = Color.White.copy(alpha = 0.82f),
        elevation = DS.elevationNavigation,
    )
    }
}

/**
 * Floating navigation surface. Each style draws its own capsule and selection
 * treatment. The moving indicator (glass style) runs in the draw phase, so the
 * animation does not recompose or re-measure the Home content.
 */
@Composable
fun FloatingIslandNavigationBar(
    selectedIndex: Int,
    itemCount: Int,
    style: NavPillStyle,
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    val iosConfig = LocalIosMode.current
    val palette = floatingPillPalette(style)
    val barHeight = floatingBarHeight(style, iosConfig.enabled)
    val safeItemCount = itemCount.coerceAtLeast(1)
    val safeSelectedIndex = selectedIndex.coerceIn(0, safeItemCount - 1)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = FloatingBarHorizontalPadding)
            .padding(
                top = if (iosConfig.enabled) IosBarTopPadding else FloatingBarTopPadding,
                bottom = if (iosConfig.enabled) IosBarBottomPadding else FloatingBarBottomPadding,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(barHeight)
                .shadow(palette.elevation, DS.radiusPill)
                .clip(DS.radiusPill)
                .background(palette.container, DS.radiusPill)
                .border(DS.strokeHairline, palette.border, DS.radiusPill),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        horizontal = FloatingBarContentHorizontalPadding,
                        vertical = if (iosConfig.enabled) IosBarContentVerticalPadding else FloatingBarContentVerticalPadding,
                    ),
            ) {
                if (style == NavPillStyle.GLASS_STACKED) {
                    val indicatorProgress = animateFloatAsState(
                        targetValue = safeSelectedIndex.toFloat(),
                        animationSpec = if (iosConfig.motionActive) {
                            iosThumbSpec()
                        } else {
                            DS.Motion.slide()
                        },
                        label = "floating_nav_indicator",
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .drawBehind {
                                val gap = FloatingStyleIndicatorGap.toPx()
                                val count = safeItemCount
                                val itemWidth = ((size.width - gap * (count - 1)) / count)
                                    .coerceAtLeast(0f)
                                val maxOffset = (size.width - itemWidth).coerceAtLeast(0f)
                                val x = ((itemWidth + gap) * indicatorProgress.value)
                                    .coerceIn(0f, maxOffset)
                                val inset = 2.dp.toPx()
                                val indicatorHeight = (size.height - inset * 2f).coerceAtLeast(0f)
                                if (indicatorHeight > 0f) {
                                    val radius = if (iosConfig.enabled) {
                                        14.dp.toPx().coerceAtMost(indicatorHeight / 2f)
                                    } else {
                                        indicatorHeight / 2f
                                    }
                                    drawRoundRect(
                                        color = palette.selectedContainer,
                                        topLeft = Offset(x, inset),
                                        size = Size(itemWidth, indicatorHeight),
                                        cornerRadius = CornerRadius(radius, radius),
                                    )
                                }
                            },
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .selectableGroup(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(FloatingStyleIndicatorGap),
                    content = content,
                )
            }
        }
    }
}

/**
 * Floating navigation destination.
 *
 * - [NavPillStyle.EXPANDING_PILL]: the selected item expands into a capsule with
 *   icon and label; unselected items are compact icon-only.
 * - [NavPillStyle.GLASS_STACKED]: every item shows its icon above a short label;
 *   the selected item gets an inner pill highlight drawn by the bar.
 * - [NavPillStyle.COMPACT_INNER_PILL]: the selected item is an inner pill with
 *   icon and label; unselected items show a compact icon with a small label.
 *
 * Labels never use an ellipsis. The item width is sized for the short tab titles,
 * and the last-resort overflow is clip instead of dots.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun RowScope.FloatingIslandNavItem(
    selected: Boolean,
    onClick: () -> Unit,
    icon: @Composable () -> Unit,
    label: String,
    style: NavPillStyle,
    onLongClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val palette = floatingPillPalette(style)
    val interactionSource = remember { MutableInteractionSource() }
    val haptic = LocalHapticFeedback.current
    val iosConfig = LocalIosMode.current
    val iosHaptics = rememberIosHaptics()
    val pressed by interactionSource.collectIsPressedAsState()
    val pressScale = animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = if (iosConfig.motionActive) iosTapSpec() else DS.Motion.pop(),
        label = "island_item_press_scale",
    )
    val iconScale = animateFloatAsState(
        targetValue = if (selected) 1.08f else 1f,
        animationSpec = if (iosConfig.motionActive) iosThumbSpec() else DS.Motion.pop(),
        label = "island_icon_scale",
    )
    val highlightProgress = animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = if (iosConfig.motionActive) iosStandardSpec() else DS.Motion.pop(),
        label = "island_item_highlight",
    )

    val itemHeight = floatingItemHeight(style, iosConfig.enabled)
    val showLabel = when (style) {
        NavPillStyle.EXPANDING_PILL -> selected
        NavPillStyle.GLASS_STACKED -> true
        NavPillStyle.COMPACT_INNER_PILL -> true
    }
    val verticalLayout = when (style) {
        NavPillStyle.GLASS_STACKED -> true
        NavPillStyle.COMPACT_INNER_PILL -> !selected
        NavPillStyle.EXPANDING_PILL -> false
    }
    val horizontalPadding = when (style) {
        NavPillStyle.EXPANDING_PILL -> if (iosConfig.enabled) { if (selected) 8.dp else 2.dp } else if (selected) 10.dp else 4.dp
        NavPillStyle.GLASS_STACKED -> 2.dp
        NavPillStyle.COMPACT_INNER_PILL -> if (iosConfig.enabled) { if (selected) 6.dp else 2.dp } else if (selected) 8.dp else 2.dp
    }
    val labelSize = if (style == NavPillStyle.COMPACT_INNER_PILL) 9.sp else 10.sp
    val itemContentColor = if (selected) palette.selectedContent else palette.unselectedContent

    val highlightModifier = if (style == NavPillStyle.GLASS_STACKED) {
        Modifier
    } else {
        Modifier.drawBehind {
            val alpha = highlightProgress.value.coerceIn(0f, 1f)
            if (alpha > 0.01f) {
                val inset = if (style == NavPillStyle.COMPACT_INNER_PILL) 3.dp.toPx() else 0f
                val radius = if (style == NavPillStyle.COMPACT_INNER_PILL) {
                    14.dp.toPx()
                } else {
                    size.height / 2f
                }
                val width = (size.width - inset * 2f).coerceAtLeast(0f)
                val height = (size.height - inset * 2f).coerceAtLeast(0f)
                if (width > 0f && height > 0f) {
                    drawRoundRect(
                        color = palette.selectedContainer.copy(
                            alpha = palette.selectedContainer.alpha * alpha,
                        ),
                        topLeft = Offset(inset, inset),
                        size = Size(width, height),
                        cornerRadius = CornerRadius(radius, radius),
                    )
                }
            }
        }
    }

    Box(
        modifier = modifier
            .height(itemHeight)
            .clip(DS.radiusPill)
            .then(highlightModifier)
            .graphicsLayer {
                scaleX = pressScale.value
                scaleY = pressScale.value
            }
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    iosHaptics.tap()
                    onClick()
                },
                onLongClick = onLongClick?.let { handler ->
                    {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        handler()
                    }
                },
            )
            .semantics { this.contentDescription = label }
            .padding(horizontal = horizontalPadding),
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(LocalContentColor provides itemContentColor) {
            if (verticalLayout) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Box(
                        modifier = Modifier.graphicsLayer {
                            scaleX = iconScale.value
                            scaleY = iconScale.value
                        },
                    ) {
                        icon()
                    }
                    if (showLabel) {
                        Spacer(modifier = Modifier.height(if (style == NavPillStyle.COMPACT_INNER_PILL) 1.dp else 2.dp))
                        FloatingNavItemLabel(
                            label = label,
                            selected = selected,
                            fontSize = if (style == NavPillStyle.COMPACT_INNER_PILL) 8.sp else labelSize,
                            color = itemContentColor,
                        )
                    }
                }
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Box(
                        modifier = Modifier.graphicsLayer {
                            scaleX = iconScale.value
                            scaleY = iconScale.value
                        },
                    ) {
                        icon()
                    }
                    if (showLabel) {
                        Spacer(modifier = Modifier.width(4.dp))
                        FloatingNavItemLabel(
                            label = label,
                            selected = selected,
                            fontSize = labelSize,
                            color = itemContentColor,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FloatingNavItemLabel(
    label: String,
    selected: Boolean,
    fontSize: TextUnit,
    color: Color,
) {
    Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        fontSize = fontSize,
        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
        color = color,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Clip,
    )
}
