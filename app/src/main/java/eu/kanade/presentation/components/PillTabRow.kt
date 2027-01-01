package eu.kanade.presentation.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.design.DS
import eu.kanade.presentation.design.appearanceSurface
import kotlinx.coroutines.flow.first
import tachiyomi.presentation.core.design.LocalIosMode
import tachiyomi.presentation.core.design.iosCapsuleBorderColor
import tachiyomi.presentation.core.design.iosCapsuleContainerColor
import tachiyomi.presentation.core.design.iosMotionTween
import tachiyomi.presentation.core.design.iosPillSpec
import tachiyomi.presentation.core.design.rememberIosHaptics
import kotlin.math.abs

private val PillEdgeFade = 20.dp

@Immutable
data class PillTab(
    val label: String,
    val badgeCount: Int? = null,
)

/** Selected pill fill: the theme accent darkened when needed so white content stays readable. */
@Composable
internal fun pillSelectedContainerColor(): Color {
    val primary = MaterialTheme.colorScheme.primary
    return if (primary.luminance() > 0.5f) lerp(primary, Color.Black, 0.45f) else primary
}

/** Unselected pill content: bright white on dark themes, readable dark tone on light themes. */
@Composable
internal fun pillUnselectedContentColor(): Color =
    if (MaterialTheme.colorScheme.surface.luminance() < 0.5f) {
        Color.White
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

/**
 * Shared scrollable pill tab row used for every tab/pager strip
 * (Library categories, Browse pager, History, Tracker, Stats, Updates, dialogs, and future screens).
 *
 * Each pill is a floating capsule with a neutral glass surface and a 1dp hairline border in iOS
 * Mode. Padding is applied as LazyRow content padding so the first and last pills always keep
 * their edge gap; the selected pill scrolls toward the viewport center with a critically damped
 * spring, and the scroll delta is clamped by the lazy list to 0..maxScroll so the first pill is
 * never pushed to a negative offset and the last pill is never cut at the end edge.
 */
@Composable
fun PillTabRow(
    tabs: List<PillTab>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(
        horizontal = DS.Spacing.screenHorizontal,
        vertical = DS.Spacing.xs,
    ),
    compact: Boolean = false,
) {
    if (tabs.isEmpty()) return
    val selected = selectedIndex.coerceIn(0, tabs.lastIndex)
    val iosConfig = LocalIosMode.current
    val listState = rememberLazyListState()
    val centerSpec = if (iosConfig.motionActive) {
        iosPillSpec<Float>()
    } else {
        spring(dampingRatio = DS.Motion.pillDamping, stiffness = DS.Motion.pillStiffness)
    }
    // Center the selected pill only with a scroll delta that the lazy list clamps to
    // [0, maxScroll]. Negative and oversized targets can therefore never push the first pill
    // off the start edge or cut the last pill at the end edge.
    LaunchedEffect(selected, tabs.size, contentPadding, iosConfig.motionActive) {
        if (listState.layoutInfo.visibleItemsInfo.none { it.index == selected }) {
            listState.scrollToItem(selected)
        }
        val layout = snapshotFlow { listState.layoutInfo }
            .first { info ->
                info.viewportEndOffset > info.viewportStartOffset &&
                    info.visibleItemsInfo.any { it.index == selected }
            }
        val item = layout.visibleItemsInfo.first { it.index == selected }
        val viewportWidth = (layout.viewportEndOffset - layout.viewportStartOffset).toFloat()
        val itemCenter = (item.offset - layout.viewportStartOffset) + item.size / 2f
        // Positive delta scrolls forward (content moves left), negative delta scrolls back to 0.
        val delta = itemCenter - viewportWidth / 2f
        if (abs(delta) > 1f) {
            listState.animateScrollBy(delta, centerSpec)
        }
    }

    val canScrollBackward = listState.canScrollBackward
    val canScrollForward = listState.canScrollForward
    // Fade the viewport edges while more pills exist, so a pill that peeks past an edge fades out
    // instead of being cut mid-word. No layer is added when every pill fits on screen.
    val edgeFade = if (canScrollBackward || canScrollForward) {
        val fadePx = with(LocalDensity.current) { PillEdgeFade.toPx() }
        Modifier
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithContent {
                drawContent()
                if (canScrollBackward) {
                    drawRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(Color.Black, Color.Transparent),
                            startX = 0f,
                            endX = fadePx,
                        ),
                        blendMode = BlendMode.DstOut,
                    )
                }
                if (canScrollForward) {
                    drawRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(Color.Transparent, Color.Black),
                            startX = size.width - fadePx,
                            endX = size.width,
                        ),
                        blendMode = BlendMode.DstOut,
                    )
                }
            }
    } else {
        Modifier
    }

    LazyRow(
        state = listState,
        modifier = modifier.fillMaxWidth().then(edgeFade),
        contentPadding = contentPadding,
        horizontalArrangement = Arrangement.spacedBy(if (compact) DS.Spacing.xs else DS.Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        itemsIndexed(tabs) { index, tab ->
            PillTabItem(
                tab = tab,
                selected = index == selected,
                compact = compact,
                onClick = { onSelect(index) },
            )
        }
    }
}

@Composable
private fun PillTabItem(
    tab: PillTab,
    selected: Boolean,
    compact: Boolean,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val haptics = rememberIosHaptics()
    val iosConfig = LocalIosMode.current
    val darkTheme = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val selectedContainer = if (iosConfig.enabled) {
        MaterialTheme.colorScheme.primary.copy(alpha = if (darkTheme) 0.26f else 0.16f)
    } else {
        pillSelectedContainerColor()
    }
    val unselectedContainer = if (iosConfig.enabled) {
        iosCapsuleContainerColor().copy(alpha = 0.72f)
    } else {
        Color.Transparent
    }
    val selectedContent = if (iosConfig.enabled && !darkTheme) {
        MaterialTheme.colorScheme.primary
    } else {
        Color.White
    }
    val unselectedContent = if (iosConfig.enabled) {
        if (darkTheme) Color.White.copy(alpha = 0.65f) else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
    } else {
        pillUnselectedContentColor()
    }
    val colorSpec: androidx.compose.animation.core.AnimationSpec<Color> = if (iosConfig.motionActive) {
        iosMotionTween<Color>(DS.Motion.durationTap)
    } else {
        DS.Motion.fast<Color>()
    }
    val containerColor by animateColorAsState(
        targetValue = if (selected) selectedContainer else unselectedContainer,
        animationSpec = colorSpec,
        label = "pill_tab_container",
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) selectedContent else unselectedContent,
        animationSpec = colorSpec,
        label = "pill_tab_content",
    )
    val borderColor = if (iosConfig.enabled) {
        if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.36f) else iosCapsuleBorderColor()
    } else {
        Color.Transparent
    }
    val touchHeight = if (compact) 44.dp else DS.Size.pickerTouchHeight
    val visualHeight = if (compact) 32.dp else DS.Size.pillTabVisualHeight

    // Outer 48dp touch target; inner 40dp visible capsule keeps the row compact and matches
    // the top bar action buttons.
    Box(
        modifier = Modifier
            .height(touchHeight)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true, color = contentColor),
                role = Role.Tab,
                onClick = {
                    haptics.tap()
                    onClick()
                },
            )
            .semantics {
                role = Role.Tab
                this.selected = selected
                contentDescription = tab.label
            },
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .defaultMinSize(minWidth = if (compact) 0.dp else DS.Size.pillTabMinWidth)
                .height(visualHeight)
                .appearanceSurface(
                    shape = CircleShape,
                    containerColor = if (selected) containerColor else DS.Surface.raised(),
                    accentTint = MaterialTheme.colorScheme.primary,
                    borderColor = if (selected) borderColor.takeIf { iosConfig.enabled } ?: DS.Surface.outline() else DS.Surface.outline(),
                    borderWidth = if (iosConfig.enabled) DS.strokeThin else DS.strokeHairline,
                    shadowElevation = DS.elevationNone,
                    category = tachiyomi.presentation.core.design.AppearanceSurfaceCategory.TOP_BAR,
                )
                .padding(horizontal = if (compact) DS.Spacing.md else DS.Spacing.lg),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(DS.Spacing.inline),
        ) {
            Text(
                text = tab.label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = contentColor,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
            tab.badgeCount?.takeIf { it > 0 }?.let { count ->
                PillCountBadge(
                    count = count,
                    selected = selected,
                )
            }
        }
    }
}
