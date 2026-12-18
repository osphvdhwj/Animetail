package eu.kanade.tachiyomi.ui.more

/** Converts a saved playback position into a safe thumbnail progress fraction. */
internal object LocalVideoResumeProgressPolicy {
    fun fraction(positionSeconds: Long, durationMillis: Long): Float? {
        if (positionSeconds <= 0L || durationMillis <= 0L) return null
        val durationSeconds = durationMillis / 1000.0
        if (durationSeconds <= 0.0) return null
        return (positionSeconds / durationSeconds).coerceIn(0.0, 1.0).toFloat()
    }
}
