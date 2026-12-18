package eu.kanade.tachiyomi.ui.more

/** Back-stack decisions for the local browser's primary tabs and nested destinations. */
internal object LocalMediaBrowserNavigationPolicy {
    enum class BackAction {
        CLEAR_VIDEO_SELECTION,
        CLEAR_FILE_SELECTION,
        UP_FOLDER,
        UP_FILE_PATH,
        RETURN_TO_FOLDERS,
        RETURN_TO_PLAYLISTS,
        EXIT_SCREEN,
    }

    fun backAction(
        hasVideoSelection: Boolean,
        hasFileSelection: Boolean,
        page: LocalVideoPage,
        hasFolder: Boolean,
        hasPlaylist: Boolean,
        fileDepth: Int,
    ): BackAction = when {
        hasVideoSelection -> BackAction.CLEAR_VIDEO_SELECTION
        hasFileSelection -> BackAction.CLEAR_FILE_SELECTION
        page == LocalVideoPage.LIBRARY && hasFolder -> BackAction.UP_FOLDER
        page == LocalVideoPage.LIBRARY && hasPlaylist -> BackAction.RETURN_TO_PLAYLISTS
        page == LocalVideoPage.FILES && fileDepth > 1 -> BackAction.UP_FILE_PATH
        page == LocalVideoPage.FILES -> BackAction.RETURN_TO_FOLDERS
        else -> BackAction.EXIT_SCREEN
    }
}
