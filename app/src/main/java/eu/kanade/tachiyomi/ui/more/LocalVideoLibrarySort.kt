package eu.kanade.tachiyomi.ui.more

/** Stable sort modes for the MediaStore library; unknown metadata always sorts last. */
internal object LocalVideoLibrarySort {
    fun <T> sort(
        items: List<T>,
        order: String,
        title: (T) -> String,
        durationMs: (T) -> Long,
        sizeBytes: (T) -> Long,
        dateAddedSeconds: (T) -> Long,
        folderName: (T) -> String?,
    ): List<T> {
        val byName = compareBy<T, String>(String.CASE_INSENSITIVE_ORDER) { title(it) }
        val comparator = when (order) {
            "oldest" -> compareBy<T> { dateAddedSeconds(it).takeIf { value -> value > 0 } ?: Long.MAX_VALUE }.then(byName)
            "oldest_desc" -> compareBy<T> { dateAddedSeconds(it) <= 0L }
                .thenByDescending { dateAddedSeconds(it).takeIf { value -> value > 0 } ?: Long.MIN_VALUE }
                .then(byName)
            "recent_desc" -> compareBy<T> { dateAddedSeconds(it).takeIf { value -> value > 0 } ?: Long.MAX_VALUE }
                .then(byName)
            "name" -> byName
            "name_desc" -> byName.reversed()
            "folder" -> compareBy<T> { folderName(it).isNullOrBlank() }
                .thenBy(String.CASE_INSENSITIVE_ORDER) { folderName(it).orEmpty() }
                .then(byName)
            "duration" -> compareByDescending<T> { durationMs(it) > 0 }.thenByDescending(durationMs).then(byName)
            "shortest" -> compareBy<T> { durationMs(it).takeIf { value -> value > 0 } ?: Long.MAX_VALUE }.then(byName)
            "size" -> compareByDescending<T> { sizeBytes(it) > 0 }.thenByDescending(sizeBytes).then(byName)
            "smallest" -> compareBy<T> { sizeBytes(it).takeIf { value -> value > 0 } ?: Long.MAX_VALUE }.then(byName)
            else -> compareByDescending<T> { dateAddedSeconds(it) > 0 }
                .thenByDescending(dateAddedSeconds)
                .then(byName)
        }
        return items.sortedWith(comparator)
    }
}
