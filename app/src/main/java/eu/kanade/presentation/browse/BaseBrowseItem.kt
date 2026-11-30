package eu.kanade.presentation.browse

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.design.DS
import eu.kanade.presentation.design.bouncyCombinedClickable
import eu.kanade.presentation.design.glassSurface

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
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .glassSurface(
                shape = DS.radiusCard,
                containerColor = DS.Glass.containerColorHigh(0.78f),
                borderColor = DS.Glass.borderColor(0.28f),
                borderWidth = DS.strokeHairline,
                shadowElevation = DS.elevationNone,
            )
            .bouncyCombinedClickable(
                pressedScale = 0.97f,
                shape = DS.radiusCard,
                onClick = onClickItem,
                onLongClick = onLongClickItem,
            )
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        icon()
        content()
        action()
    }
}
