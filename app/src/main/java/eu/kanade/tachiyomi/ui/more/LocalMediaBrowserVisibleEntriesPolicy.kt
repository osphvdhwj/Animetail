package eu.kanade.tachiyomi.ui.more

/** Pure listing pipeline; Compose callers can memoize its result until inputs change. */
internal object LocalMediaBrowserVisibleEntriesPolicy {
    fun <T> filterAndSort(
        entries: List<T>,
        matchesType: (T) -> Boolean,
        matchesSearch: (T) -> Boolean,
        sortOrder: String,
        isDirectory: (T) -> Boolean,
        name: (T) -> String,
        size: (T) -> Long,
        modifiedSeconds: (T) -> Long,
    ): List<T> {
        val filtered = entries.filter { matchesType(it) && matchesSearch(it) }
        return LocalMediaBrowserSort.sort(filtered, isDirectory, name, size, modifiedSeconds, sortOrder)
    }
}
