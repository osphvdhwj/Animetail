package eu.kanade.presentation.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInParent
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.design.DS
import eu.kanade.presentation.design.appearanceSurface
import kotlinx.coroutines.launch
import tachiyomi.presentation.core.design.LocalIosMode
import tachiyomi.presentation.core.design.iosBadgeBump
import tachiyomi.presentation.core.design.iosCapsuleBorderColor
import tachiyomi.presentation.core.design.iosCapsuleContainerColor
import tachiyomi.presentation.core.design.iosMotionTween
import tachiyomi.presentation.core.design.iosPillSpec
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
 * read as the same shaped pill. Counts above 999 clamp to "999+". The badge is always
 * a solid pill with contrasting text so it stays readable on every theme and AMOLED.
 * In iOS Mode the badge bumps when the count changes.
 */
@Composable
fun PillCountBadge(
    count: Int,
    selected: Boolean,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    // Solid high-contrast pill. The selected badge uses the accent fill; the unselected
    // badge uses a solid neutral surface so text never sits on a translucent tint.
    val containerColor = if (selected) scheme.primary else scheme.surfaceContainerHighest
    val contentColor = if (selected) scheme.onPrimary else scheme.onSurface
    Box(
        modifier = modifier
            .defaultMinSize(
                minWidth = DS.Size.countBadgeMinSize,
                minHeight = DS.Size.countBadgeMinSize,
            )
            .clip(CircleShape)
            .background(containerColor)
            .iosBadgeBump(count)
            .padding(horizontal = DS.Spacing.compact, vertical = DS.Spacing.badgeVertical),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = if (count > 999) "999+" else count.toString(),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = contentColor,
            maxLines = 1,
            softWrap = false,
        )
    }
}

/**
 * Shared Material 3 segmented pill switcher used across top-level dual-mode toolbars
 * (Anime/Manga switchers and Home/Tracker switcher) for uniform typography, spacing,
 * dimensions, and selected states.
 *
 * Telegram-style floating capsule: a neutral translucent dark glass track with a 1dp hairline
 * border, a subtle selected pill that slides with a critically damped spring, and text-only
 * labels that never truncate. Each option keeps a 48dp touch target while the visible track is
 * 44dp and the selected pill is 40dp tall, matching the circular top bar action buttons.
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
    val density = LocalDensity.current
    val safeSelected = selectedIndex.coerceIn(0, (options.lastIndex).coerceAtLeast(0))
    val optionBounds = remember { mutableStateMapOf<Int, Rect>() }
    val thumbProgress = remember { Animatable(safeSelected.toFloat()) }
    val dragOffset = remember { Animatable(0f) }
    val dragScope = rememberCoroutineScope()
    val dragThreshold = with(density) { 40.dp.toPx() }
    val darkTheme = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val pillSpec = if (iosConfig.motionActive) {
        iosPillSpec<Float>()
    } else {
        spring(dampingRatio = DS.Motion.pillDamping, stiffness = DS.Motion.pillStiffness)
    }

    LaunchedEffect(safeSelected, iosConfig.motionActive, pillSpec) {
        if (iosConfig.motionActive) {
            thumbProgress.animateTo(safeSelected.toFloat(), pillSpec)
        } else {
            thumbProgress.snapTo(safeSelected.toFloat())
        }
    }

    val selectedFill = if (iosConfig.enabled) {
        MaterialTheme.colorScheme.primary.copy(alpha = if (darkTheme) 0.26f else 0.16f)
    } else {
        pillSelectedContainerColor()
    }
    val selectedTextColor = if (iosConfig.enabled && !darkTheme) {
        MaterialTheme.colorScheme.primary
    } else {
        selectedContentColor
    }
    val unselectedTextColor = if (iosConfig.enabled) {
        if (darkTheme) Color.White.copy(alpha = 0.65f) else unselectedContentColor.copy(alpha = 0.75f)
    } else {
        unselectedContentColor
    }
    val colorSpec: androidx.compose.animation.core.AnimationSpec<Color> = if (iosConfig.motionActive) {
        iosMotionTween<Color>(DS.Motion.durationTap)
    } else {
        DS.Motion.fast<Color>()
    }

    val touchHeight = DS.Size.pickerTouchHeight
    val trackHeight = DS.Size.segmentedVisualHeight
    val pillHeight = trackHeight - 4.dp

    val trackModifier = Modifier.appearanceSurface(
        shape = CircleShape,
        containerColor = if (iosConfig.enabled) iosCapsuleContainerColor() else DS.Surface.raised(),
        accentTint = MaterialTheme.colorScheme.primary,
        borderColor = if (iosConfig.enabled) iosCapsuleBorderColor() else DS.Surface.outline(),
        borderWidth = if (iosConfig.enabled) DS.strokeThin else DS.strokeHairline,
        shadowElevation = DS.elevationNone,
        category = tachiyomi.presentation.core.design.AppearanceSurfaceCategory.TOP_BAR,
    )

    Box(
        modifier = modifier.height(touchHeight),
        contentAlignment = Alignment.Center,
    ) {
        // Neutral capsule track: 44dp visible track centered inside the 48dp touch area.
        Box(
            modifier = Modifier
                .matchParentSize()
                .padding(vertical = DS.Spacing.xxs)
                .then(trackModifier),
        )
        Box(
            modifier = Modifier
                .padding(horizontal = DS.Spacing.segmentedInset)
                .then(
                    if (iosConfig.pressActive && options.size > 1) {
                        Modifier.pointerInput(safeSelected, options.size, iosConfig.motionActive) {
                            detectHorizontalDragGestures(
                                onDragStart = {
                                    dragScope.launch { dragOffset.snapTo(0f) }
                                },
                                onDragCancel = {
                                    dragScope.launch { dragOffset.animateTo(0f, pillSpec) }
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
                                    dragScope.launch { dragOffset.animateTo(0f, pillSpec) }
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
            // Selected pill: interpolates position and width between option bounds.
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
                        val centerY = from.top + (to.top - from.top) * fraction + from.height / 2f
                        val heightPx = pillHeight.toPx()
                        if (width > 0f && heightPx > 0f) {
                            drawRoundRect(
                                color = selectedFill,
                                topLeft = Offset(left + dragOffset.value, centerY - heightPx / 2f),
                                size = Size(width, heightPx),
                                cornerRadius = CornerRadius(heightPx / 2f, heightPx / 2f),
                            )
                        }
                    },
            )
            Row(
                modifier = Modifier.height(touchHeight),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(DS.Spacing.tight),
            ) {
                options.forEachIndexed { index, option ->
                    val selected = safeSelected == index
                    val interactionSource = remember(index) { MutableInteractionSource() }
                    val contentColor by animateColorAsState(
                        targetValue = if (selected) selectedTextColor else unselectedTextColor,
                        animationSpec = colorSpec,
                        label = "pill_content_$index",
                    )

                    Box(
                        modifier = Modifier
                            .height(touchHeight)
                            .clickable(
                                interactionSource = interactionSource,
                                indication = ripple(bounded = true, color = contentColor),
                                role = Role.Tab,
                                onClick = {
                                    haptics.tap()
                                    onSelect(index)
                                },
                            )
                            .onGloballyPositioned { coordinates ->
                                optionBounds[index] = coordinates.boundsInParent()
                            }
                            .semantics {
                                role = Role.Tab
                                this.selected = selected
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = DS.Spacing.compact),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(DS.Spacing.inline),
                        ) {
                            option.icon?.let { icon ->
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = contentColor,
                                    modifier = Modifier.size(DS.Size.iconMedium),
                                )
                            }
                            Text(
                                text = option.label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                color = contentColor,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Visible,
                            )
                            option.count?.takeIf { it > 0 }?.let { count ->
                                PillCountBadge(
                                    count = count,
                                    selected = selected,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
