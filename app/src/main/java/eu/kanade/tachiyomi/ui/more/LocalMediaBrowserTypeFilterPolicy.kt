package eu.kanade.tachiyomi.ui.more

/** Stable labels and ordering for the SAF browser's visible file-type filters. */
internal object LocalMediaBrowserTypeFilterPolicy {
    data class Filter(val key: String, val label: String)

    val filters = listOf(
        Filter("all", "All"),
        Filter("video", "Video"),
        Filter("audio", "Audio"),
        Filter("image", "Images"),
        Filter("documents", "Documents"),
        Filter("other", "Other"),
    )

    fun isKnown(key: String): Boolean = filters.any { it.key == key }
    fun label(key: String): String = filters.firstOrNull { it.key == key }?.label ?: filters.first().label
}
