package eu.kanade.tachiyomi.ui.more

/** Compact duration label shown on folder preview thumbnails, matching the video-card treatment. */
internal object LocalMediaBrowserFolderBadgePolicy {
    fun durationLabel(durationMillis: Long): String? {
        if (durationMillis <= 0L) return null
        val totalSeconds = durationMillis / 1000L
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return when {
            hours > 0L -> "${hours}h ${minutes}m"
            minutes > 0L -> "${minutes}m"
            else -> "${seconds}s"
        }
    }
}
