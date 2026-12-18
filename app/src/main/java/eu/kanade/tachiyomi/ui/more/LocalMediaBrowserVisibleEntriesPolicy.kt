package eu.kanade.tachiyomi.ui.more

/** Pure listing pipeline; Compose callers can memoize its result until inputs change. */
internal object LocalMediaBrowserVisibleEntriesPolicy {
    fun <T> filterAndSort(
        entries: List<T>,
        typeFilter: String,
        matchesSearch: (T) -> Boolean,
        sortOrder: String,
        isDirectory: (T) -> Boolean,
        name: (T) -> String,
        size: (T) -> Long,
        modifiedSeconds: (T) -> Long,
    ): List<T> {
        val filtered = entries.filter { entry ->
            LocalMediaBrowserFilter.matches(typeFilter, mimeType(entry), isDirectory(entry)) &&
                matchesSearch(entry)
        }
        return LocalMediaBrowserSort.sort(filtered, isDirectory, name, size, modifiedSeconds, sortOrder)
    }

    private fun <T> mimeType(entry: T): String = when (entry) {
        is MimeTyped -> entry.mimeType
        else -> "application/octet-stream"
    }

    internal interface MimeTyped {
        val mimeType: String
    }
}
