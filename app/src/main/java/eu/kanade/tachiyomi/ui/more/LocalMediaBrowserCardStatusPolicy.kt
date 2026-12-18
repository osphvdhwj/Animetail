package eu.kanade.tachiyomi.ui.more

/** Central visual tokens and marker choice for local-media browser card status. */
internal object LocalMediaBrowserCardStatusPolicy {
    enum class Marker { SELECTED, FOLDER, NONE }

    const val selectionScrimAlpha = 0.12f
    const val selectionBorderWidthDp = 2f
    const val markerSizeDp = 26f
    const val markerInsetDp = 8f

    fun marker(selected: Boolean, isFolder: Boolean): Marker = when {
        selected -> Marker.SELECTED
        isFolder -> Marker.FOLDER
        else -> Marker.NONE
    }
}
