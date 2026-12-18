package eu.kanade.tachiyomi.ui.more

/** Adapts video tile proportions and title density to the selected grid column count. */
internal object LocalMediaBrowserGridTilePolicy {
    data class Style(val columns: Int, val thumbnailAspectRatio: Float, val titleMaxLines: Int)

    fun forColumns(requestedColumns: Int): Style {
        val columns = requestedColumns.coerceIn(1, 5)
        return Style(
            columns = columns,
            thumbnailAspectRatio = if (columns <= 2) 16f / 9f else 4f / 3f,
            titleMaxLines = if (columns <= 2) 2 else 1,
        )
    }
}
