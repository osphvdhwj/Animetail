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
    /**
     * Returns the MediaStore items in the active folder/search scope. Selection actions
     * must operate on this same visible set rather than unexpectedly selecting the library.
     */
    fun visibleVideoUris(
        videos: Iterable<LocalVideoItem>,
        selectedFolder: String?,
        searchQuery: String,
    ): List<String> = videos.asSequence()
        .filter { selectedFolder == null || selectedFolder == RECENT_FOLDER_FILTER || it.folderName == selectedFolder }
        .filter { it.title.contains(searchQuery, ignoreCase = true) }
        .map { it.uri.toString() }
        .toList()

    /**
     * Resolves the browser app-bar title in the same priority order as the visible
     * navigation state: selection, nested folder, playlist, destination, fallback.
     */
    fun browserTitle(
        page: LocalVideoPage,
        selectedCount: Int,
        selectedFolder: String?,
        selectedPlaylist: String?,
        defaultTitle: String,
    ): String = when {
        selectedCount > 0 -> selectionLabel(selectedCount)
        !selectedFolder.isNullOrBlank() -> selectedFolder
        !selectedPlaylist.isNullOrBlank() -> selectedPlaylist
        page == LocalVideoPage.FOLDERS -> "Home"
        page == LocalVideoPage.PLAYLISTS -> "Playlists"
        page == LocalVideoPage.RECENT -> "Recents"
        page == LocalVideoPage.FILES -> "Files"
        else -> defaultTitle
    }

}
