package eu.kanade.tachiyomi.ui.more

/** Normalizes optional metadata returned inconsistently by SAF document providers. */
internal object LocalMediaBrowserMetadataPolicy {
    private const val MILLISECONDS_THRESHOLD = 100_000_000_000L

    fun normalizeSize(sizeBytes: Long?): Long = sizeBytes?.coerceAtLeast(0L) ?: 0L

    /** Providers may return either epoch seconds or epoch milliseconds for LAST_MODIFIED. */
    fun normalizeModifiedTime(timestamp: Long?): Long {
        val value = timestamp?.takeIf { it > 0L } ?: return 0L
        return if (value >= MILLISECONDS_THRESHOLD) value / 1000L else value
    }
}
