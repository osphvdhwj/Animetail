package eu.kanade.presentation.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import eu.kanade.presentation.design.DS
import eu.kanade.presentation.design.bouncyPress

/**
 * Compact frosted-glass floating pill navigation bar shell.
 */
@Composable
fun FloatingIslandGlassPill(
    modifier: Modifier = Modifier,
    containerColor: Color = DS.Glass.containerColor(0.88f),
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    elevation: Dp = DS.elevationIsland,
    content: @Composable () -> Unit,
) {
    val isLightTheme = MaterialTheme.colorScheme.surface.luminance() > 0.5f
    val outlineVariant = MaterialTheme.colorScheme.outlineVariant
    val highlightBrush = remember(isLightTheme) {
        Brush.verticalGradient(
            colors = if (isLightTheme) {
                listOf(
                    Color.White.copy(alpha = 0.45f),
                    Color.White.copy(alpha = 0.12f),
                    Color.Transparent,
                )
            } else {
                listOf(
                    Color.White.copy(alpha = 0.09f),
                    Color.White.copy(alpha = 0.02f),
                    Color.Transparent,
                )
            },
        )
    }
    val borderBrush = remember(isLightTheme, outlineVariant) {
        Brush.verticalGradient(
            colors = if (isLightTheme) {
                listOf(
                    Color.White.copy(alpha = 0.85f),
                    outlineVariant.copy(alpha = 0.32f),
                )
            } else {
                listOf(
                    outlineVariant.copy(alpha = 0.55f),
                    outlineVariant.copy(alpha = 0.18f),
                )
            },
        )
    }

    Surface(
        modifier = modifier
            .shadow(
                elevation = elevation,
                shape = DS.radiusPill,
                ambientColor = MaterialTheme.colorScheme.scrim.copy(alpha = 0.18f),
                spotColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
            )
            .clip(DS.radiusPill)
            .background(containerColor, DS.radiusPill)
            .background(highlightBrush, DS.radiusPill)
            .border(DS.strokeHairline, borderBrush, DS.radiusPill),
        color = Color.Transparent,
        contentColor = contentColor,
        content = content,
    )
}

@Composable
fun FloatingIslandNavigationBar(
    modifier: Modifier = Modifier,
    containerColor: Color = DS.Glass.containerColor(0.88f),
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    elevation: Dp = DS.elevationIsland,
    content: @Composable RowScope.() -> Unit,
) {
    Box(
        modifier = modifier
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        FloatingIslandGlassPill(
            containerColor = containerColor,
            contentColor = contentColor,
            elevation = elevation,
        ) {
            Row(
                modifier = Modifier
                    .height(54.dp)
                    .padding(horizontal = 6.dp, vertical = 5.dp)
                    .selectableGroup(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                content = content,
            )
        }
    }
}

/**
 * Pill navigation item: inactive tabs display clean icons, while the active tab
 * expands smoothly horizontally into an inline pill showing icon + label.
 */
@Composable
fun RowScope.FloatingIslandNavItem(
    selected: Boolean,
    onClick: () -> Unit,
    icon: @Composable () -> Unit,
    label: String,
    @Suppress("UNUSED_PARAMETER")
    alwaysShowLabel: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }

    val capsuleColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
        } else {
            Color.Transparent
        },
        animationSpec = DS.Motion.emphasized(),
        label = "island_capsule_color",
    )

    val contentColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.76f)
        },
        animationSpec = DS.Motion.emphasized(),
        label = "island_item_content",
    )

    Box(
        modifier = modifier
            .height(44.dp)
            .bouncyPress(pressedScale = 0.92f, interactionSource = interactionSource)
            .clip(DS.radiusPill)
            .background(capsuleColor, DS.radiusPill)
            .then(
                if (selected) {
                    Modifier.border(
                        width = DS.strokeHairline,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
                        shape = DS.radiusPill,
                    )
                } else {
                    Modifier
                },
            )
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true),
                onClick = onClick,
            )
            .padding(horizontal = if (selected) 14.dp else 11.dp),
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(LocalContentColor provides contentColor) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                icon()

                AnimatedVisibility(
                    visible = selected,
                    enter = expandHorizontally(
                        animationSpec = DS.Motion.emphasized(),
                        expandFrom = Alignment.Start,
                    ) + fadeIn(animationSpec = DS.Motion.fast()),
                    exit = shrinkHorizontally(
                        animationSpec = DS.Motion.emphasized(),
                        shrinkTowards = Alignment.Start,
                    ) + fadeOut(animationSpec = DS.Motion.fast()),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = contentColor,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}
