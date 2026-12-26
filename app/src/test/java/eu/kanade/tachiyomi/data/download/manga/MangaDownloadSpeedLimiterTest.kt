package eu.kanade.tachiyomi.data.download.manga

import okio.Buffer
import okio.buffer
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference
import kotlin.concurrent.thread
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
    fun `concurrent page sources share the aggregate speed limit`() {
        val limiter = MangaDownloadSpeedLimiter().apply { setLimit(128) }
        val payload = ByteArray(256 * 1024)
        val ready = CountDownLatch(2)
        val start = CountDownLatch(1)
        val failure = AtomicReference<Throwable?>()
        val workers = List(2) {
            thread {
                try {
                    ready.countDown()
                    start.await()
                    limiter.source(Buffer().write(payload)).buffer().readByteArray()
                } catch (error: Throwable) {
                    failure.compareAndSet(null, error)
                }
            }
        }

        assertTrue(ready.await(1, TimeUnit.SECONDS))
        val startedAt = System.nanoTime()
        start.countDown()
        workers.forEach { it.join(6_000) }
        val elapsedMillis = (System.nanoTime() - startedAt) / 1_000_000

        assertTrue(workers.none { it.isAlive }, "Expected both page streams to finish")
        failure.get()?.let { throw AssertionError("Page stream failed", it) }
        assertTrue(elapsedMillis >= 3_000, "Expected a shared 128 KiB/s cap, took ${elapsedMillis}ms")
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
