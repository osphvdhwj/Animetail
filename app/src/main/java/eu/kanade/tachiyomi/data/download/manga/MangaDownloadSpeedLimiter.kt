package eu.kanade.tachiyomi.data.download.manga

import okio.Source
import okio.Throttler

internal class MangaDownloadSpeedLimiter {
    private val throttler = Throttler()

    fun setLimit(kibibytesPerSecond: Int) {
        throttler.bytesPerSecond(kibibytesPerSecond.coerceAtLeast(0).toLong() * 1024)
    }

    fun source(source: Source): Source = throttler.source(source)
}
