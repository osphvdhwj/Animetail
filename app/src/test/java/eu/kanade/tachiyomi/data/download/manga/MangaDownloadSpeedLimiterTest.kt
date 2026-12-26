package eu.kanade.tachiyomi.data.download.manga

import okio.Buffer
import okio.buffer
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class MangaDownloadSpeedLimiterTest {

    @Test
    fun `configured KiB per second limit slows a deterministic response`() {
        val limiter = MangaDownloadSpeedLimiter()
        limiter.setLimit(128)
        val payload = ByteArray(256 * 1024)

        val startedAt = System.nanoTime()
        limiter.source(Buffer().write(payload)).buffer().readByteArray()
        val elapsedMillis = (System.nanoTime() - startedAt) / 1_000_000

        assertTrue(elapsedMillis >= 1_200, "Expected throttled transfer to take at least 1.2s, took ${elapsedMillis}ms")
    }

    @Test
    fun `zero disables the chapter download speed limit`() {
        val limiter = MangaDownloadSpeedLimiter()
        limiter.setLimit(0)
        val payload = ByteArray(256 * 1024)

        val startedAt = System.nanoTime()
        limiter.source(Buffer().write(payload)).buffer().readByteArray()
        val elapsedMillis = (System.nanoTime() - startedAt) / 1_000_000

        assertTrue(elapsedMillis < 1_200, "Expected unlimited in-memory transfer to finish under 1.2s, took ${elapsedMillis}ms")
    }
}
