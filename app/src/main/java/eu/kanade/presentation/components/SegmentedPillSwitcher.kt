package eu.kanade.presentation.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.boundsInParent
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import eu.kanade.presentation.design.DS
import eu.kanade.presentation.design.bouncyPress
import tachiyomi.presentation.core.components.material.Surface
import tachiyomi.presentation.core.design.AppearanceSurfaceCategory
import tachiyomi.presentation.core.design.LocalIosMode
import tachiyomi.presentation.core.design.appearanceSurface
import tachiyomi.presentation.core.design.iosBadgeBump
import tachiyomi.presentation.core.design.iosMotionTween
import tachiyomi.presentation.core.design.iosThumbSpec
import tachiyomi.presentation.core.design.rememberIosHaptics
import kotlin.math.floor
import kotlin.math.min

@Immutable
data class SegmentedPillOption(
    val label: String,
    val icon: ImageVector? = null,
    val count: Int? = null,
)

/**
 * Shared compact count badge used by media switchers and category tabs so both
 * read as the same shaped pill. Counts above 999 clamp to "999+". In iOS Mode the
 * badge bumps when the count changes.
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
        modifier = modifier
            .defaultMinSize(
                minWidth = DS.Size.countBadgeMinSize,
                minHeight = DS.Size.countBadgeMinSize,
            )
            .iosBadgeBump(count),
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
 * In iOS Mode the selected pill is a sliding thumb that stretches between options while it
 * moves, count badges bump on change, and selection gives haptic feedback.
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
    val iosConfig = LocalIosMode.current
    val haptics = rememberIosHaptics()
    val safeSelected = selectedIndex.coerceIn(0, (options.lastIndex).coerceAtLeast(0))
    val optionBounds = remember { mutableStateMapOf<Int, Rect>() }
    val thumbProgress = remember { Animatable(safeSelected.toFloat()) }
    val thumbSpec = iosThumbSpec<Float>()
    val dragOffset = remember { Animatable(0f) }
    val dragScope = rememberCoroutineScope()
    val dragThreshold = with(LocalDensity.current) { 40.dp.toPx() }

    LaunchedEffect(safeSelected, iosConfig.motionActive, thumbSpec) {
        if (iosConfig.motionActive) {
            thumbProgress.animateTo(safeSelected.toFloat(), thumbSpec)
        } else {
            thumbProgress.snapTo(safeSelected.toFloat())
        }
    }

    // iOS Mode: subtle neutral transparent track with a thin hairline border. The selected inner
    // pill carries the accent, so the outer capsule no longer reads as a heavy tinted slab.
    val containerModifier = if (iosConfig.enabled) {
        modifier
            .clip(CircleShape)
            .border(DS.strokeHairline, DS.Surface.outline(0.18f), CircleShape)
    } else {
        modifier.appearanceSurface(
            shape = CircleShape,
            containerColor = DS.Surface.raised(),
            accentTint = MaterialTheme.colorScheme.primary,
            borderColor = DS.Surface.outline(),
            borderWidth = DS.strokeHairline,
            shadowElevation = DS.elevationNone,
            category = AppearanceSurfaceCategory.TOP_BAR,
        )
    }
    Surface(
        shape = CircleShape,
        color = Color.Transparent,
        tonalElevation = DS.elevationNone,
        modifier = containerModifier,
    ) {
        Box(
            modifier = Modifier
                .padding(DS.Spacing.segmentedInset)
                .then(
                    if (iosConfig.pressActive && options.size > 1) {
                        Modifier.pointerInput(safeSelected, options.size, iosConfig.motionActive) {
                            detectHorizontalDragGestures(
                                onDragStart = {
                                    dragScope.launch { dragOffset.snapTo(0f) }
                                },
                                onDragCancel = {
                                    dragScope.launch { dragOffset.animateTo(0f, thumbSpec) }
                                },
                                onDragEnd = {
                                    val offset = dragOffset.value
                                    val target = when {
                                        offset <= -dragThreshold && safeSelected < options.lastIndex -> safeSelected + 1
                                        offset >= dragThreshold && safeSelected > 0 -> safeSelected - 1
                                        else -> safeSelected
                                    }
                                    if (target != safeSelected) {
                                        haptics.tap()
                                        onSelect(target)
                                    }
                                    dragScope.launch { dragOffset.animateTo(0f, thumbSpec) }
                                },
                                onHorizontalDrag = { change, amount ->
                                    change.consume()
                                    val atEdge = (safeSelected == 0 && amount > 0f) ||
                                        (safeSelected == options.lastIndex && amount < 0f)
                                    val next = dragOffset.value + amount * if (atEdge) 0.25f else 1f
                                    dragScope.launch { dragOffset.snapTo(next.coerceIn(-2000f, 2000f)) }
                                },
                            )
                        }
                    } else {
                        Modifier
                    },
                ),
        ) {
            val selectedFill = pillSelectedContainerColor()
            if (iosConfig.motionActive && options.size > 1) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .drawBehind {
                            val progress = thumbProgress.value
                            val low = floor(progress).toInt().coerceIn(0, options.lastIndex)
                            val high = min(low + 1, options.lastIndex)
                            val fraction = (progress - low).coerceIn(0f, 1f)
                            val from = optionBounds[low] ?: return@drawBehind
                            val to = optionBounds[high] ?: from
                            val left = from.left + (to.left - from.left) * fraction
                            val width = from.width + (to.width - from.width) * fraction
                            val top = from.top + (to.top - from.top) * fraction
                            val height = from.height + (to.height - from.height) * fraction
                            if (width > 0f && height > 0f) {
                                drawRoundRect(
                                    color = selectedFill,
                                    topLeft = Offset(left + dragOffset.value, top),
                                    size = Size(width, height),
                                    cornerRadius = CornerRadius(height / 2f, height / 2f),
                                )
                            }
                        },
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(DS.Spacing.tight),
            ) {
                options.forEachIndexed { index, option ->
                    val selected = safeSelected == index
                    val interactionSource = remember(index) { MutableInteractionSource() }
                    val containerColor by animateColorAsState(
                        targetValue = if (selected && !iosConfig.motionActive) selectedFill else Color.Transparent,
                        animationSpec = if (iosConfig.motionActive) {
                            iosMotionTween(DS.Motion.durationTap)
                        } else {
                            DS.Motion.fast()
                        },
                        label = "pill_container_$index",
                    )
                    val contentColor by animateColorAsState(
                        targetValue = if (selected) selectedContentColor else unselectedContentColor,
                        animationSpec = if (iosConfig.motionActive) {
                            iosMotionTween(DS.Motion.durationTap)
                        } else {
                            DS.Motion.fast()
                        },
                        label = "pill_content_$index",
                    )

                    Surface(
                        onClick = {
                            haptics.tap()
                            onSelect(index)
                        },
                        shape = CircleShape,
                        color = containerColor,
                        contentColor = contentColor,
                        interactionSource = interactionSource,
                        tonalElevation = DS.elevationNone,
                        modifier = Modifier
                            .defaultMinSize(minWidth = DS.Size.segmentedOptionMinWidth)
                            .onGloballyPositioned { coordinates ->
                                optionBounds[index] = coordinates.boundsInParent()
                            }
                            .bouncyPress(interactionSource = interactionSource)
                            .semantics {
                                role = Role.Tab
                                this.selected = selected
                            },
                    ) {
                        Row(
                            modifier = Modifier.padding(
                                horizontal = DS.Spacing.sm,
                                vertical = DS.Spacing.xs,
                            ),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(DS.Spacing.inline),
                        ) {
                            option.icon?.let { icon ->
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    modifier = Modifier.size(DS.Size.iconMedium),
                                )
                            }
                            Text(
                                text = option.label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Visible,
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
}
