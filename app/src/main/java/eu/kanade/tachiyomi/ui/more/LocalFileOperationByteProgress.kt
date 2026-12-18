package eu.kanade.tachiyomi.ui.more

/** Throttles byte-level progress updates during long single-file SAF copies. */
internal object LocalFileOperationByteProgress {
    const val REPORT_INTERVAL_BYTES = 256L * 1024L

    fun shouldReport(currentBytes: Long, lastReportedBytes: Long): Boolean {
        if (currentBytes < 0L || lastReportedBytes < 0L) return false
        return currentBytes >= lastReportedBytes && currentBytes - lastReportedBytes >= REPORT_INTERVAL_BYTES
    }

    fun fraction(currentBytes: Long, totalBytes: Long): Float {
        if (totalBytes <= 0L) return 0f
        return (currentBytes.coerceAtLeast(0L).toDouble() / totalBytes.toDouble()).coerceIn(0.0, 1.0).toFloat()
    }
}
