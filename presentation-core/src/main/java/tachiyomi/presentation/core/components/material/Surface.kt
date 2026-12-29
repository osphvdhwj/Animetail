package tachiyomi.presentation.core.components.material

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalAbsoluteTonalElevation
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.contentColorFor
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.NonRestartableComposable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import tachiyomi.presentation.core.design.AppearanceStyle
import tachiyomi.presentation.core.design.AppearanceSurfaceCategory
import tachiyomi.presentation.core.design.DS
import tachiyomi.presentation.core.design.LocalAppearanceStyle
import tachiyomi.presentation.core.design.appearanceSurface
import tachiyomi.presentation.core.design.bouncyPress
import kotlin.math.ln

/**
 * Shared, appearance-aware Material 3 [androidx.compose.material3.Surface] replacement.
 *
 * Non-interactive surfaces use this overload. It keeps the familiar Material 3 parameter
 * shape while routing the visible container through [appearanceSurface], so frosted glass
 * and the shared Haze treatment apply consistently.
 */
@Composable
@NonRestartableComposable
fun Surface(
    modifier: Modifier = Modifier,
    shape: Shape = RectangleShape,
    color: Color = MaterialTheme.colorScheme.surface,
    contentColor: Color? = null,
    tonalElevation: Dp = 0.dp,
    shadowElevation: Dp = 0.dp,
    border: BorderStroke? = null,
    category: AppearanceSurfaceCategory = AppearanceSurfaceCategory.CARD,
    content: @Composable () -> Unit,
) {
    val absoluteElevation = LocalAbsoluteTonalElevation.current + tonalElevation
    val backgroundColor = surfaceColorAtElevation(
        color = color,
        elevation = absoluteElevation,
    )
    val resolvedContentColor = contentColor ?: contentColorFor(color)
    val frosted = LocalAppearanceStyle.current == AppearanceStyle.FROSTED_GLASS
    val glassModifier = if (backgroundColor.alpha > 0f) {
        Modifier.appearanceSurface(
            shape = shape,
            containerColor = backgroundColor,
            accentTint = if (color != MaterialTheme.colorScheme.surface) color else MaterialTheme.colorScheme.primary,
            borderColor = (border?.brush as? SolidColor)?.value ?: DS.Surface.outline(alpha = 0.34f),
            borderWidth = border?.width ?: if (frosted) DS.strokeGlass else 0.dp,
            shadowElevation = shadowElevation,
            category = category,
        )
    } else {
        Modifier.surface(
            shape = shape,
            backgroundColor = backgroundColor,
            border = border,
            shadowElevation = shadowElevation,
        )
    }
    CompositionLocalProvider(
        LocalContentColor provides resolvedContentColor,
        LocalAbsoluteTonalElevation provides absoluteElevation,
    ) {
        Box(
            modifier = modifier.then(glassModifier),
            propagateMinConstraints = true,
        ) {
            content()
        }
    }
}

/**
 * Surface with additional onLongClick functionality.
 *
 * @see androidx.compose.material3.Surface
 */
@Composable
@NonRestartableComposable
fun Surface(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    shape: Shape = RectangleShape,
    color: Color = MaterialTheme.colorScheme.surface,
    contentColor: Color? = null,
    tonalElevation: Dp = 0.dp,
    shadowElevation: Dp = 0.dp,
    border: BorderStroke? = null,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    category: AppearanceSurfaceCategory = AppearanceSurfaceCategory.CONTROL,
    content: @Composable () -> Unit,
) {
    val absoluteElevation = LocalAbsoluteTonalElevation.current + tonalElevation
    val backgroundColor = surfaceColorAtElevation(
        color = color,
        elevation = absoluteElevation,
    )
    val resolvedContentColor = contentColor ?: contentColorFor(color)
    val glassModifier = if (backgroundColor.alpha > 0f) {
        val frosted = LocalAppearanceStyle.current == AppearanceStyle.FROSTED_GLASS
        Modifier.appearanceSurface(
            shape = shape,
            containerColor = backgroundColor,
            accentTint = if (color != MaterialTheme.colorScheme.surface) color else MaterialTheme.colorScheme.primary,
            borderColor = (border?.brush as? SolidColor)?.value ?: DS.Surface.outline(alpha = 0.34f),
            borderWidth = border?.width ?: if (frosted) DS.strokeGlass else DS.strokeNone,
            shadowElevation = shadowElevation,
            category = category,
        )
    } else {
        Modifier.surface(
            shape = shape,
            backgroundColor = backgroundColor,
            border = border,
            shadowElevation = shadowElevation,
        )
    }
    CompositionLocalProvider(
        LocalContentColor provides resolvedContentColor,
        LocalAbsoluteTonalElevation provides absoluteElevation,
    ) {
        Box(
            modifier = modifier
                .bouncyPress(enabled = enabled, interactionSource = interactionSource)
                .minimumInteractiveComponentSize()
                .then(glassModifier)
                .combinedClickable(
                    interactionSource = interactionSource,
                    indication = ripple(),
                    enabled = enabled,
                    role = Role.Button,
                    onLongClick = onLongClick,
                    onClick = onClick,
                ),
            propagateMinConstraints = true,
        ) {
            content()
        }
    }
}

private fun Modifier.surface(
    shape: Shape,
    backgroundColor: Color,
    border: BorderStroke?,
    shadowElevation: Dp,
) = this
    .shadow(shadowElevation, shape, clip = false)
    .then(if (border != null) Modifier.border(border, shape) else Modifier)
    .background(color = backgroundColor, shape = shape)
    .clip(shape)

@Composable
@ReadOnlyComposable
private fun surfaceColorAtElevation(color: Color, elevation: Dp): Color {
    return if (color == MaterialTheme.colorScheme.surface) {
        MaterialTheme.colorScheme.surfaceColorAtElevation(elevation)
    } else {
        color
    }
}

private fun ColorScheme.surfaceColorAtElevation(
    elevation: Dp,
): Color {
    if (elevation == DS.elevationNone) return surface
    val alpha = ((4.5f * ln(elevation.value + 1)) + 2f) / 100f
    return surfaceTint.copy(alpha = alpha).compositeOver(surface)
}
