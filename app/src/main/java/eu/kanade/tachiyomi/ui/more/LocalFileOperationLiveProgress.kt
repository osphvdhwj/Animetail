package eu.kanade.tachiyomi.ui.more

/** Safe presentation model for WorkManager's current-file byte progress. */
internal data class LocalFileOperationLiveProgress(
    val currentBytes: Long,
    val totalBytes: Long?,
    val currentSource: String,
) {
    val fraction: Float
        get() = totalBytes?.let { LocalFileOperationByteProgress.fraction(currentBytes, it) } ?: 0f

    val summary: String
        get() = if (totalBytes != null) {
            "$currentSource • ${formatBytes(currentBytes)} / ${formatBytes(totalBytes)}"
        } else {
            "$currentSource • ${formatBytes(currentBytes)} copied"
        }

    companion object {
        fun create(currentBytes: Long, totalBytes: Long, currentSource: String?): LocalFileOperationLiveProgress? {
            val source = currentSource?.trim()?.takeIf { it.isNotEmpty() } ?: return null
            if (currentBytes < 0L) return null
            return LocalFileOperationLiveProgress(
                currentBytes = currentBytes,
                totalBytes = totalBytes.takeIf { it > 0L },
                currentSource = source,
            )
        }

        private fun formatBytes(bytes: Long): String = when {
            bytes >= 1_000_000_000L -> "${"%.1f".format(bytes / 1_000_000_000.0)} GB"
            bytes >= 1_000_000L -> "${"%.1f".format(bytes / 1_000_000.0)} MB"
            bytes >= 1_000L -> "${"%.1f".format(bytes / 1_000.0)} KB"
            else -> "$bytes B"
        }
    }
}
