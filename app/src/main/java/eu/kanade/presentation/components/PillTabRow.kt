package eu.kanade.presentation.components

import androidx.compose.animation.animateColorAsState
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.design.DS
import eu.kanade.presentation.design.bouncyPress
import tachiyomi.presentation.core.design.AppearanceSurfaceCategory
import tachiyomi.presentation.core.design.appearanceSurface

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
 * Shared Telegram-style scrollable pill tab row used for every tab/pager strip
 * (Library categories, Browse pager, History, Tracker, Stats, Updates, dialogs, and future screens).
 *
 * All tabs sit inside one rounded track. The selected tab is a tonal primary pill, and
 * optional counts render in a small pill badge, so the whole app has one tab-strip look.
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
    val listState = rememberLazyListState()

    LaunchedEffect(selected, tabs.size) {
        val layout = listState.layoutInfo
        val visible = layout.visibleItemsInfo.firstOrNull { it.index == selected }
        val fullyVisible = visible != null &&
            visible.offset >= layout.viewportStartOffset &&
            visible.offset + visible.size <= layout.viewportEndOffset
        if (!fullyVisible) {
            listState.animateScrollToItem(selected)
        }
    }

    Surface(
        shape = CircleShape,
        color = Color.Transparent,
        tonalElevation = DS.elevationNone,
        modifier = modifier
            .padding(contentPadding)
            .appearanceSurface(
                shape = CircleShape,
                containerColor = DS.Surface.raised(),
                accentTint = MaterialTheme.colorScheme.primary,
                borderColor = DS.Surface.outline(),
                borderWidth = DS.strokeHairline,
                shadowElevation = DS.elevationNone,
                category = AppearanceSurfaceCategory.CONTROL,
            ),
    ) {
        LazyRow(
            state = listState,
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(DS.Spacing.segmentedInset),
            horizontalArrangement = Arrangement.spacedBy(DS.Spacing.tight),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            itemsIndexed(tabs) { index, tab ->
                PillTabItem(
                    tab = tab,
                    selected = index == selected,
                    onClick = { onSelect(index) },
                )
            }
        }
    }
}

@Composable
private fun PillTabItem(
    tab: PillTab,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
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
        onClick = onClick,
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
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                maxLines = 1,
                softWrap = false,
            )
            val badgeCount = tab.badgeCount
            if (badgeCount != null && badgeCount > 0) {
                Surface(
                    shape = CircleShape,
                    color = contentColor.copy(alpha = if (selected) 0.24f else 0.12f),
                    contentColor = contentColor,
                    tonalElevation = DS.elevationNone,
                ) {
                    Text(
                        text = if (badgeCount > 999) "999+" else badgeCount.toString(),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(
                            horizontal = DS.Spacing.compact,
                            vertical = 1.dp,
                        ),
                    )
                }
            }
        }
    }
}
