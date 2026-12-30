package tachiyomi.presentation.core.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.IconButtonColors
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import tachiyomi.presentation.core.design.AppearanceSurfaceCategory
import tachiyomi.presentation.core.design.DS
import tachiyomi.presentation.core.design.focusRing
import tachiyomi.presentation.core.design.appearanceSurface
import tachiyomi.presentation.core.design.bouncyPress

/**
 * Shared icon-only action button used for back, search, sort, overflow, and other toolbar icons.
 *
 * The visible container uses [DS.radiusIconButton], so changing that one token restyles every
 * icon button. The container is also routed through [appearanceSurface], so future M3 shape and
 * frosted-glass/blur support can be added here once for the whole app.
 */
@Composable
fun AppIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: IconButtonColors? = null,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable () -> Unit,
) {
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val defaultColors = IconButtonDefaults.iconButtonColors(
        contentColor = LocalContentColor.current,
        disabledContentColor = LocalContentColor.current.copy(alpha = DS.Opacity.disabled),
    )
    val effectiveColors = colors ?: defaultColors
    val callerContainer = colors?.let {
        if (enabled) it.containerColor else it.disabledContainerColor
    }
    val containerColor = if (callerContainer == null || callerContainer.alpha == 0f) {
        DS.Surface.raised()
    } else {
        callerContainer
    }
    val contentColor = if (enabled) effectiveColors.contentColor else effectiveColors.disabledContentColor
    val borderColor = if (colors == null) DS.Surface.outline() else Color.Transparent
    val shape = DS.radiusIconButton

    val haptic = rememberHapticFeedback()

    Box(
        modifier = modifier.size(DS.Size.touchTarget).focusRing(),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(DS.Size.controlStandard)
                .bouncyPress(enabled = enabled, interactionSource = source)
                .appearanceSurface(
                    shape = shape,
                    containerColor = containerColor,
                    accentTint = MaterialTheme.colorScheme.primary,
                    borderColor = borderColor,
                    borderWidth = if (colors == null) DS.strokeHairline else DS.strokeNone,
                    shadowElevation = DS.elevationNone,
                    category = AppearanceSurfaceCategory.CONTROL,
                )
                .clickable(
                    enabled = enabled,
                    role = Role.Button,
                    onClick = { haptic.performClick(); onClick() },
                    interactionSource = source,
                    indication = ripple(bounded = true, color = contentColor),
                ),
            contentAlignment = Alignment.Center,
        ) {
            CompositionLocalProvider(LocalContentColor provides contentColor) {
                content()
            }
        }
    }
}
