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
        sizeAvailable: (T) -> Boolean = { size(it) > 0L },
    ): List<T> {
        val descendingNames = order == "name_desc"
        val byName = compareBy<T, String>(String.CASE_INSENSITIVE_ORDER) { name(it) }
        val folderComparator = if (descendingNames) byName.reversed() else byName
        val folders = entries.filter(isDirectory).sortedWith(folderComparator)
        val files = entries.filterNot(isDirectory)
        val sortedFiles = when (order) {
            "size" -> files.sortedWith(
                compareBy<T> { !sizeAvailable(it) }
                    .thenByDescending(size)
                    .thenBy(String.CASE_INSENSITIVE_ORDER, name),
            )
            "smallest" -> files.sortedWith(
                compareBy<T> { !sizeAvailable(it) }
                    .thenBy(size)
                    .thenBy(String.CASE_INSENSITIVE_ORDER, name),
            )
            "oldest" -> files.sortedWith(
                compareBy<T> { modifiedSeconds(it) <= 0L }
                    .thenBy { modifiedSeconds(it).takeIf { value -> value > 0L } ?: Long.MAX_VALUE }
                    .thenBy(String.CASE_INSENSITIVE_ORDER, name),
            )
            "oldest_desc" -> files.sortedWith(
                compareBy<T> { modifiedSeconds(it) <= 0L }
                    .thenByDescending { modifiedSeconds(it).takeIf { value -> value > 0L } ?: Long.MIN_VALUE }
                    .thenBy(String.CASE_INSENSITIVE_ORDER, name),
            )
            "recent" -> files.sortedWith(
                compareBy<T> { modifiedSeconds(it) <= 0L }
                    .thenByDescending(modifiedSeconds)
                    .thenBy(String.CASE_INSENSITIVE_ORDER, name),
            )
            "recent_desc" -> files.sortedWith(
                compareBy<T> { modifiedSeconds(it) <= 0L }
                    .thenBy { modifiedSeconds(it).takeIf { value -> value > 0L } ?: Long.MAX_VALUE }
                    .thenBy(String.CASE_INSENSITIVE_ORDER, name),
            )
            "name_desc" -> files.sortedWith(byName.reversed())
            else -> files.sortedWith(byName)
        }
        return folders + sortedFiles
    }
}
