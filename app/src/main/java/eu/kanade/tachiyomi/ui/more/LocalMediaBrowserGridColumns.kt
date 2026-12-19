package eu.kanade.tachiyomi.ui.more

/** Shared one-to-ten column density policy for local-media grid destinations. */
internal object LocalMediaBrowserGridColumns {
    const val MIN_COLUMNS = 1
    const val MAX_COLUMNS = 10

    fun normalize(requested: Int): Int = requested.coerceIn(MIN_COLUMNS, MAX_COLUMNS)

    fun next(current: Int): Int = if (normalize(current) == MAX_COLUMNS) MIN_COLUMNS else normalize(current) + 1
}
