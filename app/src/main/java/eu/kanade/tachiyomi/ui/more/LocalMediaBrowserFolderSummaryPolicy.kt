package eu.kanade.tachiyomi.ui.more

/** Aggregated metadata shown on folder tiles and rows. Unknown values do not reduce known totals. */
internal object LocalMediaBrowserFolderSummaryPolicy {
    data class Summary(
        val videoCount: Int,
        val totalSizeBytes: Long,
        val totalDurationMs: Long,
        val latestAddedSeconds: Long,
    )

    fun summarize(items: List<LocalVideoItem>): Summary = Summary(
        videoCount = items.size,
        totalSizeBytes = items.fold(0L) { total, item -> saturatingAdd(total, item.sizeBytes.coerceAtLeast(0L)) },
        totalDurationMs = items.fold(0L) { total, item -> saturatingAdd(total, item.durationMs.coerceAtLeast(0L)) },
        latestAddedSeconds = items.maxOfOrNull { it.dateAddedSeconds.coerceAtLeast(0L) } ?: 0L,
    )

    private fun saturatingAdd(left: Long, right: Long): Long =
        if (Long.MAX_VALUE - left < right) Long.MAX_VALUE else left + right
}
