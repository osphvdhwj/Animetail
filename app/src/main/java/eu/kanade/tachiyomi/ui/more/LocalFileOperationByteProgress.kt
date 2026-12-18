package eu.kanade.tachiyomi.ui.more

/** Throttles byte-level progress updates during long single-file SAF copies. */
internal object LocalFileOperationByteProgress {
    const val REPORT_INTERVAL_BYTES = 256L * 1024L
    const val REPORT_INTERVAL_MILLIS = 500L
    const val SLOW_PROGRESS_INTERVAL_MILLIS = 2_000L

    fun shouldReport(currentBytes: Long, lastReportedBytes: Long): Boolean {
        if (currentBytes < 0L || lastReportedBytes < 0L) return false
        return currentBytes >= lastReportedBytes &&
            currentBytes - lastReportedBytes >= REPORT_INTERVAL_BYTES
    }

    /**
     * Caps progress/notification churn while still surfacing slow streams.
     * Fast streams need both a meaningful byte delta and the normal time interval;
     * slow streams are refreshed less often once any new bytes arrive.
     */
    fun shouldReport(
        currentBytes: Long,
        lastReportedBytes: Long,
        nowMillis: Long,
        lastReportedAtMillis: Long,
    ): Boolean {
        if (currentBytes <= lastReportedBytes || currentBytes < 0L || lastReportedBytes < 0L) return false
        if (nowMillis < 0L || lastReportedAtMillis < 0L || nowMillis < lastReportedAtMillis) return false
        val elapsed = nowMillis - lastReportedAtMillis
        val advanced = currentBytes - lastReportedBytes
        return (advanced >= REPORT_INTERVAL_BYTES && elapsed >= REPORT_INTERVAL_MILLIS) ||
            elapsed >= SLOW_PROGRESS_INTERVAL_MILLIS
    }

    fun fraction(currentBytes: Long, totalBytes: Long): Float {
        if (totalBytes <= 0L) return 0f
        return (currentBytes.coerceAtLeast(0L).toDouble() / totalBytes.toDouble()).coerceIn(0.0, 1.0).toFloat()
    }
}
