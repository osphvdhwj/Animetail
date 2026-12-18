package eu.kanade.tachiyomi.ui.more

/** User-facing notification copy shared by copy and move background work. */
internal object LocalFileOperationNotification {
    fun title(operation: String): String = LocalFileOperationPolicy.title(operation)

    fun preparing(operation: String): String =
        if (operation == LocalVideoCopyWorker.OPERATION_MOVE) "Preparing move" else "Preparing copy"

    fun progress(done: Int, total: Int, current: String, currentBytes: Long? = null, totalBytes: Long? = null): String {
        val safeTotal = total.coerceAtLeast(0)
        val safeDone = done.coerceIn(0, safeTotal)
        val prefix = "$safeDone of $safeTotal • $current"
        val copied = currentBytes?.takeIf { it >= 0L } ?: return prefix
        val expected = totalBytes?.takeIf { it > 0L } ?: return "$prefix • ${formatBytes(copied)} copied"
        return "$prefix • ${formatBytes(copied)} / ${formatBytes(expected)}"
    }

    fun progressMaximum(done: Int, total: Int, totalBytes: Long?): Int =
        if (totalBytes != null && totalBytes > 0L) 1000 else total.coerceAtLeast(0)

    fun progressValue(done: Int, total: Int, currentBytes: Long?, totalBytes: Long?): Int {
        val expected = totalBytes?.takeIf { it > 0L }
        if (expected == null) return done.coerceIn(0, total.coerceAtLeast(0))
        val copied = currentBytes?.coerceAtLeast(0L) ?: 0L
        return ((copied.coerceAtMost(expected).toDouble() / expected.toDouble()) * 1000.0).toInt().coerceIn(0, 1000)
    }

    fun isIndeterminate(totalBytes: Long?): Boolean = totalBytes == null || totalBytes <= 0L

    private fun formatBytes(bytes: Long): String = when {
        bytes >= 1_000_000_000L -> "${"%.1f".format(bytes / 1_000_000_000.0)} GB"
        bytes >= 1_000_000L -> "${"%.1f".format(bytes / 1_000_000.0)} MB"
        bytes >= 1_000L -> "${"%.1f".format(bytes / 1_000.0)} KB"
        else -> "$bytes B"
    }
}
