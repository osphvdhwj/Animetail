package eu.kanade.tachiyomi.ui.more

/** Stable folder-first comparators for SAF document listings. */
internal object LocalMediaBrowserSort {
    fun <T> sort(
        entries: List<T>,
        isDirectory: (T) -> Boolean,
        name: (T) -> String,
        size: (T) -> Long,
        modifiedSeconds: (T) -> Long,
        order: String,
    ): List<T> = entries.sortedWith(
        compareBy<T> { !isDirectory(it) }.let { foldersFirst ->
            when (order) {
                "name" -> foldersFirst.thenBy(String.CASE_INSENSITIVE_ORDER, name)
                "size" -> foldersFirst.thenByDescending(size).thenBy(String.CASE_INSENSITIVE_ORDER, name)
                "duration" -> foldersFirst.thenBy(String.CASE_INSENSITIVE_ORDER, name)
                else -> foldersFirst.thenByDescending(modifiedSeconds).thenBy(String.CASE_INSENSITIVE_ORDER, name)
            }
        },
    )
}
