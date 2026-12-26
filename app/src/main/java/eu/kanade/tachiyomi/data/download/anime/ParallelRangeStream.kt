package eu.kanade.tachiyomi.data.download.anime

import java.io.IOException
import java.io.InputStream
import java.util.ArrayDeque
import java.util.concurrent.CancellationException
import java.util.concurrent.ExecutionException
import java.util.concurrent.ExecutorService
import java.util.concurrent.Future
import java.util.concurrent.RejectedExecutionException

/**
 * Reads the bytes [start] until [end] (exclusive) of a resource in order, while fetching the next
 * [parallelism] chunks of [chunkSize] bytes at the same time. Hosts such as MP4Upload limit the speed
 * of each connection, so a single sequential read downloads barely faster than real time.
 *
 * At most [parallelism] chunks are held in memory. Closing the stream cancels the chunks still in
 * flight, e.g. when FFmpeg seeks elsewhere in the file.
 *
 * @param fetchChunk fetches the bytes from its first argument to its second (inclusive).
 */
internal class ParallelRangeStream(
    start: Long,
    private val end: Long,
    private val chunkSize: Long,
    private val parallelism: Int,
    private val executor: ExecutorService,
    private val fetchChunk: (Long, Long) -> ByteArray,
) : InputStream() {

    private val lock = Any()
    private val pending = ArrayDeque<Future<ByteArray>>()
    private var active: Future<ByteArray>? = null
    private var nextChunkStart = start
    private var chunk = ByteArray(0)
    private var chunkPosition = 0

    @Volatile
    private var closed = false

    init {
        require(start >= 0) { "Range start must not be negative" }
        require(end >= start) { "Range end must not be before its start" }
        require(chunkSize > 0) { "Chunk size must be positive" }
        require(parallelism > 0) { "Parallelism must be positive" }
        fillQueue()
    }

    override fun read(): Int {
        val buffer = ByteArray(1)
        return if (read(buffer, 0, 1) == -1) -1 else buffer[0].toInt() and 0xff
    }

    override fun read(b: ByteArray, off: Int, len: Int): Int {
        if (len == 0) return 0
        if (closed) throw IOException("Stream closed")
        if (chunkPosition == chunk.size && !nextChunk()) return -1
        if (closed) throw IOException("Stream closed")
        val n = minOf(len, chunk.size - chunkPosition)
        System.arraycopy(chunk, chunkPosition, b, off, n)
        chunkPosition += n
        return n
    }

    private fun nextChunk(): Boolean {
        val future = synchronized(lock) {
            if (closed) throw IOException("Stream closed")
            pending.pollFirst()?.also { active = it }
        } ?: return false
        chunk = try {
            future.get()
        } catch (e: ExecutionException) {
            throw e.cause as? IOException ?: IOException(e.cause)
        } catch (e: CancellationException) {
            throw IOException("Stream closed", e)
        } catch (e: InterruptedException) {
            Thread.currentThread().interrupt()
            throw IOException("Interrupted while waiting for range", e)
        } finally {
            synchronized(lock) {
                if (active === future) active = null
            }
        }
        chunkPosition = 0
        fillQueue()
        return true
    }

    private fun fillQueue() {
        synchronized(lock) {
            if (closed) return
            while (pending.size < parallelism && nextChunkStart < end) {
                val from = nextChunkStart
                val chunkEnd = from + minOf(chunkSize, end - from)
                val to = chunkEnd - 1
                try {
                    pending.addLast(executor.submit<ByteArray> { fetchChunk(from, to) })
                } catch (error: RejectedExecutionException) {
                    throw IOException("Range executor is shut down", error)
                }
                nextChunkStart = chunkEnd
            }
        }
    }

    override fun close() {
        val toCancel = synchronized(lock) {
            if (closed) return
            closed = true
            buildList {
                active?.let(::add)
                addAll(pending)
            }.also {
                active = null
                pending.clear()
            }
        }
        toCancel.forEach { it.cancel(true) }
    }
}
