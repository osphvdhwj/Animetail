package eu.kanade.tachiyomi.ui.more

import eu.kanade.presentation.design.DS

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.PlaylistPlay
import androidx.compose.material3.Icon
import androidx.compose.material3.DropdownMenu
import tachiyomi.presentation.core.components.AppIconButton
import androidx.compose.material3.MaterialTheme
import tachiyomi.presentation.core.components.material.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** Compact playlist row with a clear open target and separate playback/overflow actions. */
@Composable
internal fun LocalMediaBrowserPlaylistRow(
    name: String,
    itemCount: Int,
    availableItemCount: Int,
    canPlay: Boolean,
    onOpen: () -> Unit,
    onPlay: () -> Unit,
    onMore: () -> Unit,
    menuExpanded: Boolean,
    onDismissMenu: () -> Unit,
    menuContent: @Composable ColumnScope.() -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = DS.Spacing.md, vertical = DS.Spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(DS.Spacing.md),
    ) {
        Surface(
            modifier = Modifier.size(48.dp).clickable(onClick = onOpen),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.secondaryContainer,
        ) {
            Icon(
                imageVector = Icons.Outlined.PlaylistPlay,
                contentDescription = null,
                modifier = Modifier.padding(11.dp),
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
            )
        }
        Column(
            modifier = Modifier.weight(1f).clickable(onClick = onOpen).padding(vertical = DS.Spacing.sm),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(name, style = MaterialTheme.typography.titleSmall, maxLines = 1)
            val availability = if (availableItemCount == itemCount) {
                "$itemCount items"
            } else {
                "$availableItemCount of $itemCount available"
            }
            Text(
                availability,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        AppIconButton(onClick = onPlay, enabled = canPlay) {
            Icon(Icons.Outlined.PlayArrow, contentDescription = "Play playlist")
        }
        androidx.compose.foundation.layout.Box {
            AppIconButton(onClick = onMore) {
                Icon(Icons.Rounded.MoreVert, contentDescription = "Playlist options")
            }
            DropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = onDismissMenu,
                content = menuContent,
            )
        }
    }
}
