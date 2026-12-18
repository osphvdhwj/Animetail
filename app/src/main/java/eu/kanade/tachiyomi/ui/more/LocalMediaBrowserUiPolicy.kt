package eu.kanade.tachiyomi.ui.more

/** Derives which bulk actions are valid for the current selection. */
internal object LocalMediaBrowserUiPolicy {
    data class SelectionActions(
        val canCopy: Boolean,
        val canRename: Boolean,
        val canMove: Boolean,
        val canEditPlaylist: Boolean,
        val canDelete: Boolean,
    )

    fun selectionLabel(selectedCount: Int): String = when (selectedCount) {
        0 -> ""
        1 -> "1 selected"
        else -> "$selectedCount selected"
    }

    fun selectionActions(selectedCount: Int, renameSupported: Boolean): SelectionActions {
        val hasSelection = selectedCount > 0
        return SelectionActions(
            canCopy = hasSelection,
            canRename = selectedCount == 1 && renameSupported,
            canMove = hasSelection,
            canEditPlaylist = hasSelection,
            canDelete = hasSelection,
        )
    }
}
