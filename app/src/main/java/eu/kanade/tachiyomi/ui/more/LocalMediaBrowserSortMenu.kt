package eu.kanade.tachiyomi.ui.more

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Sort
import eu.kanade.presentation.components.DropdownMenu
import eu.kanade.presentation.components.RadioMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
                RadioMenuItem(
                    text = { Text(order.label) },
                    isChecked = selected,
                    onClick = { onSelect(order) },
                )
            }
        }
    }
}
