package eu.kanade.presentation.browse

import eu.kanade.presentation.design.appearanceSurface
import eu.kanade.presentation.design.bouncyCombinedClickable
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import eu.kanade.presentation.design.DS

@Composable
fun BaseBrowseItem(
    modifier: Modifier = Modifier,
    onClickItem: () -> Unit = {},
    onLongClickItem: () -> Unit = {},
    icon: @Composable RowScope.() -> Unit = {},
    action: @Composable RowScope.() -> Unit = {},
    content: @Composable RowScope.() -> Unit = {},
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .appearanceSurface(
                shape = DS.radiusCard,
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            accentTint = MaterialTheme.colorScheme.primary,
            borderColor = DS.Surface.outline(),
            borderWidth = DS.Spacing.none,
            shadowElevation = DS.elevationNone,
            )
            .bouncyCombinedClickable(
                onClick = onClickItem,
                onLongClick = onLongClickItem,
            )
            .padding(horizontal = DS.Spacing.screenHorizontal, vertical = DS.Spacing.listItemVertical),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        icon()
        content()
        action()
    }
}
