package tachiyomi.presentation.core.components.material

import androidx.compose.foundation.BorderStroke
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.material3.CardColors
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CardElevation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import tachiyomi.presentation.core.design.AppearanceSurfaceCategory
import tachiyomi.presentation.core.design.DS

/**
 * Shared, appearance-aware replacement for [androidx.compose.material3.Card].
 *
 * The container is routed through [Surface], so frosted glass and the shared Haze
 * treatment apply consistently. The public parameter shape stays close to Material 3.
 */
@Composable
fun Card(
    modifier: Modifier = Modifier,
    shape: Shape = CardDefaults.shape,
    colors: CardColors = CardDefaults.cardColors(),
    elevation: CardElevation = CardDefaults.cardElevation(),
    border: BorderStroke? = null,
    category: AppearanceSurfaceCategory = AppearanceSurfaceCategory.CARD,
    content: @Composable ColumnScope.() -> Unit,
) {
    val containerColor = colors.containerColor
    val contentColor = colors.contentColor
    Surface(
        modifier = modifier,
        shape = shape,
        color = containerColor,
        contentColor = contentColor,
        tonalElevation = elevation.elevationValue("defaultElevation"),
        shadowElevation = elevation.elevationValue("defaultElevation"),
        border = border,
        category = category,
        content = { Column { content() } },
    )
}

@Composable
fun Card(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = CardDefaults.shape,
    colors: CardColors = CardDefaults.cardColors(),
    elevation: CardElevation = CardDefaults.cardElevation(),
    border: BorderStroke? = null,
    interactionSource: MutableInteractionSource? = null,
    category: AppearanceSurfaceCategory = AppearanceSurfaceCategory.CARD,
    content: @Composable ColumnScope.() -> Unit,
) {
    val containerColor = if (enabled) colors.containerColor else colors.disabledContainerColor
    val contentColor = if (enabled) colors.contentColor else colors.disabledContentColor
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val isPressed by source.collectIsPressedAsState()
    val isHovered by source.collectIsHoveredAsState()
    val isFocused by source.collectIsFocusedAsState()
    val isDragged by source.collectIsDraggedAsState()
    val targetElevation = when {
        !enabled -> elevation.elevationValue("disabledElevation")
        isDragged -> elevation.elevationValue("draggedElevation")
        isPressed -> elevation.elevationValue("pressedElevation")
        isHovered -> elevation.elevationValue("hoveredElevation")
        isFocused -> elevation.elevationValue("focusedElevation")
        else -> elevation.elevationValue("defaultElevation")
    }
    val animatedElevation by animateDpAsState(
        targetValue = targetElevation,
        animationSpec = DS.Motion.fast(),
        label = "cardElevation",
    )
    Surface(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        shape = shape,
        color = containerColor,
        contentColor = contentColor,
        tonalElevation = animatedElevation,
        shadowElevation = animatedElevation,
        border = border,
        interactionSource = source,
        category = category,
        content = { Column { content() } },
    )
}

@Composable
fun ElevatedCard(
    modifier: Modifier = Modifier,
    shape: Shape = CardDefaults.shape,
    colors: CardColors = CardDefaults.elevatedCardColors(),
    elevation: CardElevation = CardDefaults.elevatedCardElevation(),
    border: BorderStroke? = null,
    category: AppearanceSurfaceCategory = AppearanceSurfaceCategory.CARD,
    content: @Composable ColumnScope.() -> Unit,
) = Card(
    modifier = modifier,
    shape = shape,
    colors = colors,
    elevation = elevation,
    border = border,
    category = category,
    content = content,
)

@Composable
fun ElevatedCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = CardDefaults.shape,
    colors: CardColors = CardDefaults.elevatedCardColors(),
    elevation: CardElevation = CardDefaults.elevatedCardElevation(),
    border: BorderStroke? = null,
    interactionSource: MutableInteractionSource? = null,
    category: AppearanceSurfaceCategory = AppearanceSurfaceCategory.CARD,
    content: @Composable ColumnScope.() -> Unit,
) = Card(
    onClick = onClick,
    modifier = modifier,
    enabled = enabled,
    shape = shape,
    colors = colors,
    elevation = elevation,
    border = border,
    interactionSource = interactionSource,
    category = category,
    content = content,
)

@Composable
fun OutlinedCard(
    modifier: Modifier = Modifier,
    shape: Shape = CardDefaults.shape,
    colors: CardColors = CardDefaults.outlinedCardColors(),
    elevation: CardElevation = CardDefaults.outlinedCardElevation(),
    border: BorderStroke? = CardDefaults.outlinedCardBorder(),
    category: AppearanceSurfaceCategory = AppearanceSurfaceCategory.CARD,
    content: @Composable ColumnScope.() -> Unit,
) = Card(
    modifier = modifier,
    shape = shape,
    colors = colors,
    elevation = elevation,
    border = border,
    category = category,
    content = content,
)

@Composable
fun OutlinedCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = CardDefaults.shape,
    colors: CardColors = CardDefaults.outlinedCardColors(),
    elevation: CardElevation = CardDefaults.outlinedCardElevation(),
    border: BorderStroke? = CardDefaults.outlinedCardBorder(),
    interactionSource: MutableInteractionSource? = null,
    category: AppearanceSurfaceCategory = AppearanceSurfaceCategory.CARD,
    content: @Composable ColumnScope.() -> Unit,
) = Card(
    onClick = onClick,
    modifier = modifier,
    enabled = enabled,
    shape = shape,
    colors = colors,
    elevation = elevation,
    border = border,
    interactionSource = interactionSource,
    category = category,
    content = content,
)

@Suppress("UNCHECKED_CAST")
private fun CardElevation.elevationValue(name: String): Dp {
    val field = CardElevation::class.java.getDeclaredField(name)
    field.isAccessible = true
    return field.get(this) as Dp
}
