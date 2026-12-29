package eu.kanade.tachiyomi.ui.more

import eu.kanade.presentation.design.DS

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DriveFileMove
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.PlaylistAdd
import androidx.compose.material.icons.outlined.SelectAll
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import tachiyomi.presentation.core.components.material.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.stringResource

/** Compact, labelled selection actions that remain reachable on narrow phone screens. */
@Composable
internal fun LocalMediaBrowserSelectionBar(
    selectedCount: Int,
    totalCount: Int,
    allSelected: Boolean,
    onPlay: (() -> Unit)? = null,
    onSelectAll: () -> Unit,
    onInvertSelection: () -> Unit,
    actions: LocalMediaBrowserUiPolicy.SelectionActions,
    onCopy: () -> Unit,
    onRename: () -> Unit,
    onMove: () -> Unit,
    onPlaylist: () -> Unit,
    onInfo: (() -> Unit)? = null,
    onShare: (() -> Unit)? = null,
    onBlacklist: (() -> Unit)? = null,
    onDelete: () -> Unit,
    onClearSelection: () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(28.dp),
        tonalElevation = 3.dp,
        shadowElevation = 6.dp,
        modifier = Modifier.padding(horizontal = DS.Spacing.md, vertical = DS.Spacing.sm),
    ) {
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = DS.Spacing.sm, vertical = DS.Spacing.xs),
            horizontalArrangement = Arrangement.spacedBy(DS.Spacing.xxs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = selectedCount.toString(),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = DS.Spacing.sm),
            )
            if (onPlay != null) Action(Icons.Outlined.PlayArrow, stringResource(MR.strings.action_play), onPlay)
            Action(Icons.Outlined.SelectAll, "All", onSelectAll, enabled = !allSelected && totalCount > 0)
            Action(Icons.Outlined.SwapHoriz, "Invert", onInvertSelection, enabled = totalCount > 0)
            if (actions.canCopy) Action(Icons.Outlined.ContentCopy, "Copy", onCopy)
            if (actions.canRename) Action(Icons.Outlined.Edit, "Rename", onRename)
            if (actions.canMove) Action(Icons.Outlined.DriveFileMove, "Move", onMove)
            if (actions.canEditPlaylist) Action(Icons.Outlined.PlaylistAdd, "Playlist", onPlaylist)
            if (onInfo != null) Action(Icons.Outlined.Info, stringResource(MR.strings.action_info), onInfo)
            if (onShare != null) Action(Icons.Outlined.Share, stringResource(MR.strings.action_share), onShare)
            if (onBlacklist != null) Action(Icons.Outlined.Block, stringResource(MR.strings.action_blacklist), onBlacklist)
            if (actions.canDelete) Action(Icons.Outlined.Delete, "Delete", onDelete)
            Action(Icons.Outlined.Close, "Clear", onClearSelection)
        }
    }
}

@Composable
private fun Action(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
) {
    TextButton(onClick = onClick, enabled = enabled) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Text(label, style = MaterialTheme.typography.labelMedium)
        }
    }
}
