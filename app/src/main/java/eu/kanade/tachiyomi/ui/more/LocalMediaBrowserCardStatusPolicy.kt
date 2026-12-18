package eu.kanade.tachiyomi.ui.more

/** Selects the single status marker shown in the top-right of a browser card. */
internal object LocalMediaBrowserCardStatusPolicy {
    enum class Marker { SELECTED, FOLDER, NONE }

    fun marker(selected: Boolean, isFolder: Boolean): Marker = when {
        selected -> Marker.SELECTED
        isFolder -> Marker.FOLDER
        else -> Marker.NONE
    }
}
