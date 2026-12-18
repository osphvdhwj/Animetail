package eu.kanade.tachiyomi.ui.more

/** Stable folder-first comparators for SAF document listings. Missing metadata sorts last. */
internal object LocalMediaBrowserSort {
    fun <T> sort(
        entries: List<T>,
        isDirectory: (T) -> Boolean,
        name: (T) -> String,
        size: (T) -> Long,
        modifiedSeconds: (T) -> Long,
        order: String,
    ): List<T> {
        val byName = compareBy<T>(String.CASE_INSENSITIVE_ORDER, name)
        val folders = entries.filter(isDirectory).sortedWith(byName)
        val files = entries.filterNot(isDirectory)
        val sortedFiles = when (order) {
            "size" -> files.sortedWith(
                compareBy<T> { size(it) <= 0L }
                    .thenByDescending(size)
                    .thenBy(String.CASE_INSENSITIVE_ORDER, name),
            )
            "smallest" -> files.sortedWith(
                compareBy<T> { size(it) <= 0L }
                    .thenBy { size(it).takeIf { value -> value > 0L } ?: Long.MAX_VALUE }
                    .thenBy(String.CASE_INSENSITIVE_ORDER, name),
            )
            "oldest" -> files.sortedWith(
                compareBy<T> { modifiedSeconds(it) <= 0L }
                    .thenBy { modifiedSeconds(it).takeIf { value -> value > 0L } ?: Long.MAX_VALUE }
                    .thenBy(String.CASE_INSENSITIVE_ORDER, name),
            )
            "recent" -> files.sortedWith(
                compareBy<T> { modifiedSeconds(it) <= 0L }
                    .thenByDescending(modifiedSeconds)
                    .thenBy(String.CASE_INSENSITIVE_ORDER, name),
            )
            else -> files.sortedWith(byName)
        }
        return folders + sortedFiles
    }
}
