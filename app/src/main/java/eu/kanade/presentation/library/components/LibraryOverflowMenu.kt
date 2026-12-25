package eu.kanade.presentation.library.components

import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Label
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.Shuffle
import eu.kanade.presentation.components.DropdownMenu
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource

@Composable
internal fun LibraryOverflowMenu(
    categoryName: String?,
    onUpdateLibrary: () -> Unit,
    onUpdateCategory: () -> Unit,
    onSyncLibrary: (() -> Unit)?,
    onSecretUnlock: (() -> Unit)?,
    onOpenRandomEntry: () -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    fun close(action: () -> Unit): () -> Unit = {
        expanded = false
        action()
    }

    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(
                imageVector = Icons.Outlined.MoreVert,
                contentDescription = stringResource(MR.strings.action_menu_overflow_description),
            )
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            LibraryOverflowMenuItem(
                icon = Icons.Outlined.Refresh,
                title = stringResource(MR.strings.action_update_library),
                summary = "Refresh every title in your library.",
                onClick = close(onUpdateLibrary),
            )
            if (categoryName != null) {
                LibraryOverflowMenuItem(
                    icon = Icons.AutoMirrored.Filled.Label,
                    title = stringResource(MR.strings.action_update_category),
                    summary = "Refresh titles in $categoryName.",
                    onClick = close(onUpdateCategory),
                )
            }
            if (onSecretUnlock != null) {
                HorizontalDivider()
                LibraryOverflowMenuItem(
                    icon = Icons.Outlined.LockOpen,
                    title = "Unlock secret categories",
                    summary = "Show hidden categories in your library.",
                    onClick = close(onSecretUnlock),
                )
            }
            if (onSyncLibrary != null) {
                HorizontalDivider()
                LibraryOverflowMenuItem(
                    icon = Icons.Outlined.Sync,
                    title = stringResource(TLMR.strings.sync_library),
                    summary = "Synchronize your library and tracking data.",
                    onClick = close(onSyncLibrary),
                )
            }
            LibraryOverflowMenuItem(
                icon = Icons.Outlined.Shuffle,
                title = stringResource(MR.strings.action_open_random_manga),
                summary = "Open a random title from this category.",
                onClick = close(onOpenRandomEntry),
            )
        }
    }
}
