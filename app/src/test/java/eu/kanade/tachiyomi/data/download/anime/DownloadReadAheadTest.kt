package eu.kanade.tachiyomi.data.download.anime

import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.io.IOException
import java.util.Collections
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference

class DownloadReadAheadTest {

    private val executor = Executors.newFixedThreadPool(4)

    @AfterEach
    fun tearDown() {
        executor.shutdownNow()
    }

    @Test
    fun `parallel ranges are read back in order`() {
        val file = ByteArray(10_000) { (it % 251).toByte() }
        val stream = ParallelRangeStream(100, file.size.toLong(), 1_000, 3, executor) { from, to ->
            file.copyOfRange(from.toInt(), to.toInt() + 1)
        }

        assertArrayEquals(file.copyOfRange(100, file.size), stream.readBytes())
    }

    @Test
    fun `range near the maximum offset does not overflow chunk boundaries`() {
        val start = Long.MAX_VALUE - 2
        val stream = ParallelRangeStream(start, Long.MAX_VALUE, 10, 1, executor) { from, to ->
            assertEquals(start, from)
            assertEquals(Long.MAX_VALUE - 1, to)
            byteArrayOf(1, 2, 3)
        }

        assertArrayEquals(byteArrayOf(1, 2, 3), stream.readBytes())
    }

    @Test
    fun `closing a stream rejects reads from an already buffered chunk`() {
        val stream = ParallelRangeStream(0, 10, 10, 1, executor) { _, _ -> ByteArray(10) }
        stream.read(ByteArray(1))

        stream.close()

        assertThrows<IOException> { stream.read() }
    }

    @Test
    fun `invalid chunk configuration is rejected`() {
        assertThrows<IllegalArgumentException> {
            ParallelRangeStream(0, 10, 0, 1, executor) { _, _ -> ByteArray(0) }
        }
        assertThrows<IllegalArgumentException> {
            ParallelRangeStream(0, 10, 10, 0, executor) { _, _ -> ByteArray(0) }
        }
    }

    @Test
    fun `no more chunks are fetched than allowed ahead`() {
        val requested = Collections.synchronizedList(mutableListOf<Long>())
        val stream = ParallelRangeStream(0, 10_000, 1_000, 2, executor) { from, to ->
            requested += from
            ByteArray((to - from + 1).toInt())
        }

        stream.read(ByteArray(1_000))
        Thread.sleep(100)

        assertEquals(listOf(0L, 1_000L, 2_000L), requested.sorted())
        stream.close()
    }

    @Test
    fun `closing the stream interrupts an in-flight range request`() {
        val started = CountDownLatch(1)
        val interrupted = CountDownLatch(1)
        val failure = AtomicReference<Throwable?>()
        val stream = ParallelRangeStream(0, 1_000, 1_000, 1, executor) { _, _ ->
            started.countDown()
            try {
                CountDownLatch(1).await()
                ByteArray(1_000)
            } catch (error: InterruptedException) {
                interrupted.countDown()
                throw IOException("Range request interrupted", error)
            }
        }
        val reader = Thread {
            try {
                stream.read(ByteArray(1))
            } catch (error: Throwable) {
                failure.set(error)
            }
        }

        reader.start()
        assertEquals(true, started.await(1, TimeUnit.SECONDS))
        stream.close()
        assertEquals(true, interrupted.await(1, TimeUnit.SECONDS))
        reader.join(1_000)
        assertEquals(false, reader.isAlive)
        assertEquals(true, failure.get() is IOException)
    }

    @Test
    fun `interrupting a waiting reader restores its interrupt status`() {
        val started = CountDownLatch(1)
        val stream = ParallelRangeStream(0, 1_000, 1_000, 1, executor) { _, _ ->
            started.countDown()
            CountDownLatch(1).await()
            ByteArray(1_000)
        }
        val failure = AtomicReference<Throwable?>()
        val interrupted = AtomicReference(false)
        val reader = Thread {
            try {
                stream.read()
            } catch (error: Throwable) {
                failure.set(error)
                interrupted.set(Thread.currentThread().isInterrupted)
            }
        }

        reader.start()
        assertEquals(true, started.await(1, TimeUnit.SECONDS))
        reader.interrupt()
        reader.join(1_000)
        stream.close()

        assertEquals(false, reader.isAlive)
        assertEquals(true, failure.get() is IOException)
        assertEquals(true, interrupted.get())
    }

    @Test
    fun `a shut down executor fails range scheduling with IOException`() {
        val stoppedExecutor = Executors.newSingleThreadExecutor().apply { shutdown() }

        assertThrows<IOException> {
            ParallelRangeStream(0, 10, 10, 1, stoppedExecutor) { _, _ -> ByteArray(10) }
        }
    }

    @Test
    fun `a chunk that fails fails the read`() {
        val stream = ParallelRangeStream(0, 3_000, 1_000, 2, executor) { from, to ->
            if (from == 1_000L) throw IOException("HTTP 403")
            ByteArray((to - from + 1).toInt())
        }

        stream.read(ByteArray(1_000))
        assertThrows<IOException> { stream.read(ByteArray(1_000)) }
    }

    @Test
    fun `segments after the one read are downloaded ahead`() {
        val segments = (0..5).map { "https://cdn.example/seg-$it.ts".toHttpUrl() }
        val fetched = Collections.synchronizedList(mutableListOf<HttpUrl>())
        val readAhead = HlsSegmentReadAhead(executor, segmentsAhead = 2) { url ->
            fetched += url
            url.toString().toByteArray()
        }
        readAhead.addPlaylist(segments)

        assertNull(readAhead.take(segments[0]), "the first segment isn't downloaded ahead")
        assertArrayEquals(segments[1].toString().toByteArray(), readAhead.take(segments[1]))
        assertArrayEquals(segments[2].toString().toByteArray(), readAhead.take(segments[2]))
        Thread.sleep(100)

        assertEquals(segments.subList(1, 5), fetched.sortedBy { it.toString() })
        readAhead.clear()
    }

    @Test
    fun `a segment that failed ahead is left to the player's request`() {
        val segments = (0..2).map { "https://cdn.example/seg-$it.ts".toHttpUrl() }
        val readAhead = HlsSegmentReadAhead(executor, segmentsAhead = 2) { throw IOException("timeout") }
        readAhead.addPlaylist(segments)

        readAhead.take(segments[0])

        assertNull(readAhead.take(segments[1]))
    }

    @Test
    fun `media segments are resolved against the playlist`() {
        val playlist = """
            #EXTM3U
            #EXT-X-KEY:METHOD=AES-128,URI="key.bin"
            #EXTINF:10.0,
            seg-1.ts
            #EXTINF:10.0,
            https://other.example/seg-2.png
        """.trimIndent()

        assertEquals(
            listOf("https://cdn.example/hls/seg-1.ts".toHttpUrl(), "https://other.example/seg-2.png".toHttpUrl()),
            DownloadStreamRelay.mediaSegments(playlist, "https://cdn.example/hls/index.m3u8".toHttpUrl()),
        )
    }
}
