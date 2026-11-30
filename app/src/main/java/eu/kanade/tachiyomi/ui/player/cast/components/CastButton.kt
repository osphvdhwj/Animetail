package eu.kanade.tachiyomi.ui.player.cast.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.CastConnected
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import eu.kanade.tachiyomi.ui.player.CastManager
import eu.kanade.tachiyomi.ui.player.controls.components.ControlsButton

@Composable
fun CastButton(
    castState: CastManager.CastState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ControlsButton(
        icon = if (castState == CastManager.CastState.CONNECTED) {
            Icons.Default.CastConnected
        } else {
            Icons.Default.Cast
        },
        title = "Cast",
        onClick = onClick,
        color = LocalContentColor.current,
        modifier = modifier,
    )
}
