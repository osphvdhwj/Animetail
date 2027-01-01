package eu.kanade.presentation.library.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Shuffle
import androidx.compose.material.icons.rounded.Label
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.TravelExplore
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import tachiyomi.presentation.core.components.AppIconButton
import eu.kanade.presentation.design.DS
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource

/**
 * The library's overflow menu. Every action says what it covers, since updating the library and
 * updating a category only differ in how much they check.
 *
 * @param categoryName the open tab, or null when there is only one: updating it would then be the
 * same as updating the library.
 * @param onCheckEveryEntry updates the library without skipping the entries not predicted to
 * release today; null when updates don't skip them.
 * @param onSyncLibrary null when no sync service is set up, as syncing would do nothing.
 */
@Composable
internal fun LibraryOverflowMenu(
    categoryName: String?,
    onUpdateLibrary: () -> Unit,
    onUpdateCategory: () -> Unit,
    onCheckEveryEntry: (() -> Unit)?,
    onSyncLibrary: (() -> Unit)?,
    onReindexDownloads: () -> Unit,
    onOpenRandomEntry: () -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val iconRotation by animateFloatAsState(
        targetValue = if (expanded) 90f else 0f,
        animationSpec = DS.Motion.pop(),
        label = "library_overflow_rotation",
    )
    fun close(action: () -> Unit): () -> Unit = {
        expanded = false
        action()
    }

    Box(modifier = Modifier.wrapContentSize()) {
        AppIconButton(onClick = { expanded = !expanded }) {
            Icon(
                imageVector = Icons.Rounded.MoreVert,
                contentDescription = stringResource(MR.strings.action_menu_overflow_description),
                modifier = Modifier.rotate(iconRotation),
            )
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            LibraryOverflowMenuItem(
                icon = Icons.Rounded.Refresh,
                title = stringResource(MR.strings.action_update_library),
                summary = stringResource(TLMR.strings.library_menu_update_library_summary),
                onClick = close(onUpdateLibrary),
            )
            if (categoryName != null) {
                LibraryOverflowMenuItem(
                    icon = Icons.Rounded.Label,
                    title = stringResource(TLMR.strings.library_menu_update_category, categoryName),
                    summary = stringResource(TLMR.strings.library_menu_update_category_summary),
                    onClick = close(onUpdateCategory),
                )
            }
            if (onCheckEveryEntry != null) {
                LibraryOverflowMenuItem(
                    icon = Icons.Rounded.TravelExplore,
                    title = stringResource(TLMR.strings.library_menu_check_every_entry),
                    summary = stringResource(TLMR.strings.library_menu_check_every_entry_summary),
                    onClick = close(onCheckEveryEntry),
                )
            }
            HorizontalDivider()
            if (onSyncLibrary != null) {
                LibraryOverflowMenuItem(
                    icon = Icons.Rounded.Sync,
                    title = stringResource(TLMR.strings.sync_library),
                    summary = stringResource(TLMR.strings.library_menu_sync_summary),
                    onClick = close(onSyncLibrary),
                )
            }
            LibraryOverflowMenuItem(
                icon = Icons.Outlined.FolderOpen,
                title = stringResource(MR.strings.pref_invalidate_download_cache),
                summary = stringResource(TLMR.strings.library_menu_reindex_downloads_summary),
                onClick = close(onReindexDownloads),
            )
            LibraryOverflowMenuItem(
                icon = Icons.Outlined.Shuffle,
                title = stringResource(MR.strings.action_open_random_manga),
                summary = stringResource(TLMR.strings.library_menu_random_summary),
                onClick = close(onOpenRandomEntry),
            )
        }
    }
}
