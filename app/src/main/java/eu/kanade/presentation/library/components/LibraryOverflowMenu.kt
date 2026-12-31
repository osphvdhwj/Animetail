package eu.kanade.presentation.library.components

import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Shuffle
import androidx.compose.material.icons.rounded.Label
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.TravelExplore
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.Icon
import tachiyomi.presentation.core.components.AppIconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
    // The update options expand inline inside the same dropdown. A nested submenu needs its own
    // anchor and can be dismissed by the outer dropdown, so the menu swaps its rows instead.
    var updateExpanded by remember { mutableStateOf(false) }
    fun close(action: () -> Unit): () -> Unit = {
        expanded = false
        updateExpanded = false
        action()
    }
    fun dismiss() {
        expanded = false
        updateExpanded = false
    }

    Box {
        AppIconButton(onClick = { expanded = true }) {
            Icon(
                imageVector = Icons.Rounded.MoreVert,
                contentDescription = stringResource(MR.strings.action_menu_overflow_description),
            )
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { dismiss() }) {
            if (updateExpanded) {
                LibraryOverflowMenuItem(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    title = stringResource(TLMR.strings.library_menu_update),
                    summary = null,
                    onClick = { updateExpanded = false },
                )
                LibraryOverflowMenuItem(
                    icon = Icons.Rounded.Refresh,
                    title = stringResource(MR.strings.action_update_library),
                    summary = null,
                    onClick = close(onUpdateLibrary),
                )
                if (categoryName != null) {
                    LibraryOverflowMenuItem(
                        icon = Icons.Rounded.Label,
                        title = stringResource(TLMR.strings.library_menu_update_category, categoryName),
                        summary = null,
                        onClick = close(onUpdateCategory),
                    )
                }
                if (onCheckEveryEntry != null) {
                    LibraryOverflowMenuItem(
                        icon = Icons.Rounded.TravelExplore,
                        title = stringResource(TLMR.strings.library_menu_check_every_entry),
                        summary = null,
                        onClick = close(onCheckEveryEntry),
                    )
                }
            } else {
                LibraryOverflowMenuItem(
                    icon = Icons.Rounded.Refresh,
                    title = stringResource(TLMR.strings.library_menu_update),
                    summary = null,
                    onClick = { updateExpanded = true },
                )
                if (onSyncLibrary != null) {
                    LibraryOverflowMenuItem(
                        icon = Icons.Rounded.Sync,
                        title = stringResource(TLMR.strings.sync_library),
                        summary = null,
                        onClick = close(onSyncLibrary),
                    )
                }
                LibraryOverflowMenuItem(
                    icon = Icons.Outlined.FolderOpen,
                    title = stringResource(MR.strings.pref_invalidate_download_cache),
                    summary = null,
                    onClick = close(onReindexDownloads),
                )
                LibraryOverflowMenuItem(
                    icon = Icons.Outlined.Shuffle,
                    title = stringResource(MR.strings.action_open_random_manga),
                    summary = null,
                    onClick = close(onOpenRandomEntry),
                )
            }
        }
    }
}
