package eu.kanade.tachiyomi.ui.download.anime

/** Counts shown on the queue summary card. */
data class AnimeDownloadQueueSummary(
    val downloading: Int = 0,
    val queued: Int = 0,
    val failed: Int = 0,
) {
    val isActive: Boolean
        get() = downloading > 0 || queued > 0
}
