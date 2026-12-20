package eu.kanade.tachiyomi.ui.more

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Sort
import eu.kanade.presentation.components.DropdownMenu
import eu.kanade.presentation.components.AppDropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource

/**
 * MPV Extended-inspired sort control: keep the active ordering visible in the menu
 * instead of making users infer it from the resulting list.
 */
@Composable
internal fun LocalMediaBrowserSortMenu(
    expanded: Boolean,
    selectedOrder: LocalVideoSortOrder,
    onOpen: () -> Unit,
    onDismiss: () -> Unit,
    onSelect: (LocalVideoSortOrder) -> Unit,
    modifier: Modifier = Modifier,
) {
    androidx.compose.foundation.layout.Box(modifier) {
        IconButton(onClick = onOpen) {
            Icon(Icons.Outlined.Sort, contentDescription = stringResource(TLMR.strings.local_video_sort))
        }
        DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
            LocalVideoSortOrder.entries.forEach { order ->
                val selected = LocalMediaBrowserSortPolicy.isSelectedOrder(order.key, selectedOrder.key)
                AppDropdownMenuItem(
                    text = {
                        Text(
                            text = order.label,
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    },
                    trailingIcon = if (selected) {
                        { Icon(Icons.Outlined.CheckCircle, contentDescription = "Current sort order", tint = MaterialTheme.colorScheme.primary) }
                    } else null,
                    onClick = { onSelect(order) },
                )
            }
        }
    }
}
