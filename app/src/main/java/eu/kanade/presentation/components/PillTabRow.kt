package eu.kanade.presentation.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import eu.kanade.presentation.design.DS
import eu.kanade.presentation.design.bouncyPress
import kotlinx.coroutines.flow.first
import tachiyomi.presentation.core.design.LocalIosMode
import tachiyomi.presentation.core.design.iosThumbSpec
import tachiyomi.presentation.core.design.rememberIosHaptics
import kotlin.math.abs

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
 * The row has no full-width capsule track. Each tab is a wide, thin pill, optional counts use the
 * shared [PillCountBadge]. Padding is applied as LazyRow content padding so the first and last
 * pills keep their edge gap, and the selected pill scrolls toward the viewport center with the
 * scroll delta clamped to 0..maxScroll by the lazy list itself.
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
) {
    if (tabs.isEmpty()) return
    val selected = selectedIndex.coerceIn(0, tabs.lastIndex)
    val iosConfig = LocalIosMode.current
    val stretch = remember { Animatable(0f) }
    val stretchSpec = iosThumbSpec<Float>()
    var previousSelected by remember { mutableStateOf(selected) }
    LaunchedEffect(selected, iosConfig.motionActive) {
        if (iosConfig.motionActive && selected != previousSelected) {
            val direction = if (selected > previousSelected) 1f else -1f
            stretch.snapTo(0.07f * direction)
            stretch.animateTo(0f, stretchSpec)
        }
        previousSelected = selected
    }
    val selectedStretch = stretch.value
    val listState = rememberLazyListState()
    // Center the selected pill only with a scroll delta that the lazy list clamps to
    // [0, maxScroll]. Negative and oversized targets can therefore never push the first pill
    // off the start edge or cut the last pill at the end edge.
    LaunchedEffect(selected, tabs.size, contentPadding) {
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
            listState.animateScrollBy(delta)
        }
    }

    LazyRow(
        state = listState,
        modifier = modifier.fillMaxWidth(),
        contentPadding = contentPadding,
        horizontalArrangement = Arrangement.spacedBy(DS.Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        itemsIndexed(tabs) { index, tab ->
            PillTabItem(
                tab = tab,
                selected = index == selected,
                stretch = if (index == selected) selectedStretch else 0f,
                onClick = { onSelect(index) },
            )
        }
    }
}

@Composable
private fun PillTabItem(
    tab: PillTab,
    selected: Boolean,
    stretch: Float = 0f,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val haptics = rememberIosHaptics()
    val selectedContainer = pillSelectedContainerColor()
    val unselectedContent = pillUnselectedContentColor()
    val containerColor by animateColorAsState(
        targetValue = if (selected) selectedContainer else Color.Transparent,
        animationSpec = DS.Motion.fast(),
        label = "pill_tab_container",
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) Color.White else unselectedContent,
        animationSpec = DS.Motion.fast(),
        label = "pill_tab_content",
    )

    Surface(
        onClick = {
            haptics.tap()
            onClick()
        },
        shape = CircleShape,
        color = containerColor,
        contentColor = contentColor,
        interactionSource = interactionSource,
        tonalElevation = DS.elevationNone,
        modifier = Modifier
            .graphicsLayer {
                scaleX = 1f + stretch
                scaleY = 1f - stretch * 0.6f
            }
            .bouncyPress(interactionSource = interactionSource)
            .semantics {
                role = Role.Tab
                this.selected = selected
            },
    ) {
        Row(
            modifier = Modifier
                .defaultMinSize(minWidth = DS.Size.pillTabMinWidth)
                .padding(
                    horizontal = DS.Spacing.lg,
                    vertical = DS.Spacing.segmentedVertical,
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Text(
                text = tab.label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Visible,
            )
            tab.badgeCount?.takeIf { it > 0 }?.let { count ->
                PillCountBadge(
                    count = count,
                    selected = selected,
                    contentColor = contentColor,
                )
            }
        }
    }
}
