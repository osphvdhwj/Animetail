package eu.kanade.tachiyomi.ui.more

/** Compact, landscape thumbnail proportions and readable title density for list rows. */
internal object LocalMediaBrowserListRowPolicy {
    data class Style(
        val thumbnailWidthDp: Int,
        val thumbnailHeightDp: Int,
        val titleMaxLines: Int,
    )

    fun style(): Style = Style(
        thumbnailWidthDp = 104,
        thumbnailHeightDp = 64,
        titleMaxLines = 2,
    )
}
