package tachiyomi.presentation.core.components.material

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRailDefaults
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import tachiyomi.presentation.core.design.AppearanceSurfaceCategory
import tachiyomi.presentation.core.design.DS
import tachiyomi.presentation.core.design.appearanceSurface

/**
 * Center-aligned M3 Navigation rail
 *
 * @see [androidx.compose.material3.NavigationRail]
 */
@Composable
fun NavigationRail(
    modifier: Modifier = Modifier,
    containerColor: Color = NavigationRailDefaults.ContainerColor,
    contentColor: Color = contentColorFor(containerColor),
    header: @Composable (ColumnScope.() -> Unit)? = null,
    windowInsets: WindowInsets = NavigationRailDefaults.windowInsets,
    content: @Composable ColumnScope.() -> Unit,
) {
    androidx.compose.material3.Surface(
        color = Color.Transparent,
        contentColor = contentColor,
        modifier = modifier.appearanceSurface(
            shape = RectangleShape,
            containerColor = containerColor,
            accentTint = MaterialTheme.colorScheme.primary,
            borderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.34f),
            borderWidth = DS.strokeNone,
            shadowElevation = DS.elevationNavigation,
            category = AppearanceSurfaceCategory.NAVIGATION,
        ),
        tonalElevation = DS.Spacing.none,
    ) {
        Column(
            Modifier
                .fillMaxHeight()
                .windowInsetsPadding(windowInsets)
                .widthIn(min = DS.Size.navigationRailMinWidth)
                .padding(vertical = DS.Spacing.xs)
                .selectableGroup(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(
                DS.Spacing.xs,
                alignment = Alignment.CenterVertically,
            ),
        ) {
            if (header != null) {
                header()
                Spacer(Modifier.height(DS.Spacing.sm))
            }
            content()
        }
    }
}
