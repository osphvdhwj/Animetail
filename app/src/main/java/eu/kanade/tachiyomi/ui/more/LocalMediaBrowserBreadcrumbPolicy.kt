package eu.kanade.tachiyomi.ui.more

/** Keeps long SAF paths readable while preserving direct access to recent ancestors. */
internal object LocalMediaBrowserBreadcrumbPolicy {
    fun visibleIndices(segmentCount: Int, maxVisibleSegments: Int = 5): List<Int?> {
        if (segmentCount <= 0) return emptyList()
        val limit = maxVisibleSegments.coerceAtLeast(4)
        if (segmentCount <= limit) return (0 until segmentCount).map { it }
        val tailCount = limit - 2
        return listOf(0, null) + (segmentCount - tailCount until segmentCount).map { it }
    }

    fun isCurrent(index: Int, lastIndex: Int): Boolean = index == lastIndex

    fun canNavigate(index: Int, lastIndex: Int, enabled: Boolean): Boolean =
        enabled && index in 0 until lastIndex
}
