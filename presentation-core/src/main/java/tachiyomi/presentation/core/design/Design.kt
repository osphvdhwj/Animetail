package tachiyomi.presentation.core.design

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Core Animetail design language, shared across `presentation-core` and `:app`.
 *
 * Layered on Material 3 Expressive (M3E) + adaptive translucent Glassmorphism + spring physics.
 */
object DS {

    /** Thumbnails, inline images, avatar frames, and tight cover badges. */
    val radiusSmall = RoundedCornerShape(8.dp)

    /** Pills, badges, inner controls inside a card, and grid selection frames. */
    val radiusMedium = RoundedCornerShape(12.dp)

    /** Standard cards, grouped list cards, menus, and action rows. */
    val radiusCard = RoundedCornerShape(16.dp)

    /** Hero banners, FABs, and full-width highlight surfaces. */
    val radiusHero = RoundedCornerShape(20.dp)

    /** Large bento containers, sheets, section groupings, and modal dialogs. */
    val radiusBento = RoundedCornerShape(24.dp)

    /** Top-only sheet shape so docked mobile sheets meet the navigation bar cleanly. */
    val radiusSheetTop = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)

    /** Pill capsules, floating islands, and active indicators. */
    val radiusPill = RoundedCornerShape(100.dp)

    /** Bottom clearance token matching the floating bottom navigation island height + margin. */
    val navIslandBottomClearance = 96.dp

    /** Border thickness tokens. */
    val strokeHairline = 0.5.dp
    val strokeThin = 1.dp
    val strokeMedium = 1.5.dp
    val strokeThick = 2.dp

    /** Elevation tokens. */
    val elevationNone = 0.dp
    val elevationLow = 2.dp
    val elevationMedium = 6.dp
    val elevationHigh = 10.dp
    val elevationIsland = 8.dp

    /**
     * Motion vocabulary. Expressive spring curves and emphasized easing curves.
     */
    object Motion {
        /** Fast feedback: chips, icon swaps, toggle taps. */
        const val durationFast = 150

        /** Standard transitions: section switches, collapse, tab shifts. */
        const val durationNormal = 250

        /** Emphasized entrances: hero cards, first-in content. */
        const val durationSlow = 350

        /** Paging and full-screen screen transitions. */
        const val durationPaging = 400

        /** Signature easing — accelerate then settle (M3 "emphasized" curve). */
        val easing: Easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)

        fun <T> emphasized() = tween<T>(durationNormal, easing = easing)

        fun <T> emphasizedSlow() = tween<T>(durationSlow, easing = easing)

        /** Deliberate, visible fold/unfold curve for collapsible headers & bars. */
        fun <T> fold() = tween<T>(450, easing = easing)

        fun <T> fast() = tween<T>(durationFast, easing = easing)

        /** Interactive pop: presses, selections, icon swaps, bouncy feedback. */
        fun <T> pop() = spring<T>(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow,
        )

        /** Bouncy spring for vibrant badges and playful UI feedback. */
        fun <T> bouncy() = spring<T>(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow,
        )

        /** Smooth positional movement: collapsing headers, indicator slides. */
        fun <T> slide() = spring<T>(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = 120f,
        )

        /** Gentle settle for background fades and non-jarring state updates. */
        fun <T> gentle() = spring<T>(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium,
        )
    }

    /**
     * Glassmorphism color palette and border tokens.
     */
    object Glass {
        /** Default translucent container color respecting dark, light, and AMOLED modes. */
        @Composable
        fun containerColor(alpha: Float = 0.85f): Color {
            return MaterialTheme.colorScheme.surfaceContainer.copy(alpha = alpha)
        }

        /** High-emphasis translucent container color (e.g. for elevated cards). */
        @Composable
        fun containerColorHigh(alpha: Float = 0.88f): Color {
            return MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = alpha)
        }

        /** Highest-emphasis translucent container color (e.g. for chrome bars & highlights). */
        @Composable
        fun containerColorHighest(alpha: Float = 0.92f): Color {
            return MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = alpha)
        }

        /** High-legibility translucent fill for modals, sheets, dialogs, and menus without blur. */
        @Composable
        fun containerColorOverlay(alpha: Float = 0.96f): Color {
            return MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = alpha)
        }

        /** Subtle translucent border stroke color for glass highlights. */
        @Composable
        fun borderColor(alpha: Float = 0.35f): Color {
            return MaterialTheme.colorScheme.outlineVariant.copy(alpha = alpha)
        }

        /** Primary-tinted border stroke color for active or highlighted elements. */
        @Composable
        fun activeBorderColor(alpha: Float = 0.55f): Color {
            return MaterialTheme.colorScheme.primary.copy(alpha = alpha)
        }
    }
}

/**
 * Applies an M3 Expressive glassmorphic surface treatment:
 * - Translucent container fill.
 * - Soft specular top highlight & gradient border highlight.
 * - Optional tonal elevation shadow with ambient and spot colors.
 * - Shape clipping.
 */
@Composable
fun Modifier.glassSurface(
    shape: Shape = DS.radiusCard,
    containerColor: Color = DS.Glass.containerColorHigh(),
    borderColor: Color = DS.Glass.borderColor(),
    borderWidth: Dp = DS.strokeThin,
    shadowElevation: Dp = 0.dp,
): Modifier {
    val isLight = MaterialTheme.colorScheme.surface.luminance() > 0.5f
    val highlightBrush = remember(isLight) {
        Brush.verticalGradient(
            colors = if (isLight) {
                listOf(
                    Color.White.copy(alpha = 0.18f),
                    Color.White.copy(alpha = 0.04f),
                    Color.Transparent,
                )
            } else {
                listOf(
                    Color.White.copy(alpha = 0.08f),
                    Color.White.copy(alpha = 0.02f),
                    Color.Transparent,
                )
            },
        )
    }
    val borderBrush = remember(isLight, borderColor) {
        Brush.verticalGradient(
            colors = listOf(
                borderColor.copy(
                    alpha = if (isLight) {
                        (borderColor.alpha * 1.35f).coerceIn(0.28f, 0.72f)
                    } else {
                        (borderColor.alpha * 1.4f).coerceAtMost(0.75f)
                    },
                ),
                borderColor.copy(alpha = (borderColor.alpha * 0.55f).coerceAtLeast(0.12f)),
            ),
        )
    }
    return this
        .then(
            if (shadowElevation > 0.dp) {
                Modifier.shadow(
                    elevation = shadowElevation,
                    shape = shape,
                    ambientColor = MaterialTheme.colorScheme.scrim.copy(alpha = 0.14f),
                    spotColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f),
                )
            } else {
                Modifier
            },
        )
        .clip(shape)
        .background(containerColor, shape)
        .background(highlightBrush, shape)
        .border(borderWidth, borderBrush, shape)
}

/**
 * Floating glass island modifier tuned for floating navigation bars, pills, and reader/player overlays.
 */
@Composable
fun Modifier.glassIsland(
    shape: Shape = DS.radiusPill,
    containerColor: Color = DS.Glass.containerColor(0.88f),
    borderColor: Color = DS.Glass.borderColor(0.42f),
    elevation: Dp = DS.elevationIsland,
): Modifier = glassSurface(
    shape = shape,
    containerColor = containerColor,
    borderColor = borderColor,
    borderWidth = DS.strokeHairline,
    shadowElevation = elevation,
)

/**
 * Dark-scrim frosted glass pill tuned for video player HUD controls overlaid on bright video frames.
 */
@Composable
fun Modifier.playerFrostedGlass(
    shape: Shape = DS.radiusPill,
    alpha: Float = 0.54f,
): Modifier {
    val highlight = remember {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.12f),
                Color.White.copy(alpha = 0.03f),
                Color.Transparent,
            ),
        )
    }
    val border = remember {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.28f),
                Color.White.copy(alpha = 0.08f),
            ),
        )
    }
    return this
        .clip(shape)
        .background(Color.Black.copy(alpha = alpha), shape)
        .background(highlight, shape)
        .border(DS.strokeHairline, border, shape)
}

/**
 * Bouncy spring press scale feedback matching the nav bar spring feel across interactive surfaces.
 */
fun Modifier.bouncyPress(
    enabled: Boolean = true,
    pressedScale: Float = 0.95f,
    interactionSource: MutableInteractionSource? = null,
): Modifier = composed {
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (enabled && pressed) pressedScale else 1f,
        animationSpec = DS.Motion.pop(),
        label = "bouncy_press_scale",
    )
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * Convenience clickable with ripple + spring scale bounce sharing one [MutableInteractionSource].
 */
fun Modifier.bouncyClickable(
    enabled: Boolean = true,
    pressedScale: Float = 0.96f,
    shape: Shape = DS.radiusCard,
    onClick: () -> Unit,
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    this
        .bouncyPress(enabled = enabled, pressedScale = pressedScale, interactionSource = interactionSource)
        .clip(shape)
        .clickable(
            enabled = enabled,
            interactionSource = interactionSource,
            indication = ripple(bounded = true),
            onClick = onClick,
        )
}

/**
 * Convenience combinedClickable with ripple + spring scale bounce sharing one [MutableInteractionSource].
 */
fun Modifier.bouncyCombinedClickable(
    enabled: Boolean = true,
    pressedScale: Float = 0.97f,
    shape: Shape = DS.radiusCard,
    onLongClick: (() -> Unit)? = null,
    onClick: () -> Unit,
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    this
        .bouncyPress(enabled = enabled, pressedScale = pressedScale, interactionSource = interactionSource)
        .clip(shape)
        .combinedClickable(
            enabled = enabled,
            interactionSource = interactionSource,
            indication = ripple(bounded = true),
            onLongClick = onLongClick,
            onClick = onClick,
        )
}

/**
 * Bento card modifier for 16-24dp rounded cards with subtle glass borders.
 */
@Composable
fun Modifier.glassBento(
    shape: Shape = DS.radiusBento,
    containerColor: Color = DS.Glass.containerColorHigh(),
    borderColor: Color = DS.Glass.borderColor(),
    elevation: Dp = DS.elevationLow,
): Modifier {
    return this.glassSurface(
        shape = shape,
        containerColor = containerColor,
        borderColor = borderColor,
        shadowElevation = elevation,
    )
}

/**
 * Pill badge / capsule modifier for small glass chips, pills, and filter buttons.
 */
@Composable
fun Modifier.glassPill(
    containerColor: Color = DS.Glass.containerColorHigh(0.80f),
    borderColor: Color = DS.Glass.borderColor(0.30f),
): Modifier {
    return this.glassSurface(
        shape = DS.radiusPill,
        containerColor = containerColor,
        borderColor = borderColor,
        borderWidth = DS.strokeHairline,
        shadowElevation = 0.dp,
    )
}
