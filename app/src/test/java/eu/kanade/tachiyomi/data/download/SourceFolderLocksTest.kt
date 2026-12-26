package eu.kanade.tachiyomi.data.download

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.yield
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.util.concurrent.atomic.AtomicInteger

class SourceFolderLocksTest {

    @Test
    fun `idle source lock entries are removed after the final reader and writer exit`() = runBlocking {
        val locks = SourceFolderLocks()

        locks.withReadLock(100L) { }
        assertEquals(0, locks.entryCount)

        locks.withWriteLock(200L) { }
        assertEquals(0, locks.entryCount)
    }

    @Test
    fun `downloads from the same source can run concurrently`() = runBlocking {
        val locks = SourceFolderLocks()
        val firstEntered = CompletableDeferred<Unit>()
        val secondEntered = CompletableDeferred<Unit>()
        val release = CompletableDeferred<Unit>()

        val first = async {
            locks.withReadLock(10L) {
                firstEntered.complete(Unit)
                release.await()
            }
        }
        firstEntered.await()

        val second = async {
            locks.withReadLock(10L) {
                secondEntered.complete(Unit)
                release.await()
            }
        }

        withTimeout(1_000) { secondEntered.await() }
        release.complete(Unit)
        first.await()
        second.await()
    }

    @Test
    fun `source rename waits for active downloads and blocks new ones`() = runBlocking {
        val locks = SourceFolderLocks()
        val readerEntered = CompletableDeferred<Unit>()
        val releaseReader = CompletableDeferred<Unit>()
        val writerAttempting = CompletableDeferred<Unit>()
        val writerEntered = CompletableDeferred<Unit>()
        val releaseWriter = CompletableDeferred<Unit>()
        val laterReaderEntered = CompletableDeferred<Unit>()

        val reader = async {
            locks.withReadLock(10L) {
                readerEntered.complete(Unit)
                releaseReader.await()
            }
        }
        readerEntered.await()

        val writer = async {
            writerAttempting.complete(Unit)
            locks.withWriteLock(10L) {
                writerEntered.complete(Unit)
                releaseWriter.await()
            }
        }
        writerAttempting.await()
        yield()

        val laterReader = async {
            locks.withReadLock(10L) {
                laterReaderEntered.complete(Unit)
            }
        }
        yield()
        assertFalse(writerEntered.isCompleted)
        assertFalse(laterReaderEntered.isCompleted)

        releaseReader.complete(Unit)
        withTimeout(1_000) { writerEntered.await() }
        assertFalse(laterReaderEntered.isCompleted)

        releaseWriter.complete(Unit)
        reader.await()
        writer.await()
        laterReader.await()
        assertTrue(laterReaderEntered.isCompleted)
    }

    @Test
    fun `cancelled waiting rename releases writer priority`() = runBlocking {
        val locks = SourceFolderLocks()
        val readerEntered = CompletableDeferred<Unit>()
        val releaseReader = CompletableDeferred<Unit>()
        val writerAttempting = CompletableDeferred<Unit>()
        val laterReaderEntered = CompletableDeferred<Unit>()

        val reader = async {
            locks.withReadLock(10L) {
                readerEntered.complete(Unit)
                releaseReader.await()
            }
        }
        readerEntered.await()

        val writer = async {
            writerAttempting.complete(Unit)
            locks.withWriteLock(10L) {}
        }
        writerAttempting.await()
        yield()

        val laterReader = async {
            locks.withReadLock(10L) {
                laterReaderEntered.complete(Unit)
            }
        }
        yield()
        assertFalse(laterReaderEntered.isCompleted)

        writer.cancelAndJoin()
        withTimeout(1_000) { laterReaderEntered.await() }

        releaseReader.complete(Unit)
        reader.await()
        laterReader.await()
        assertTrue(laterReaderEntered.isCompleted)
    }

    @Test
    fun `concurrent readers and queued writers complete without overlapping writes`() = runBlocking {
        val locks = SourceFolderLocks()
        val activeReaders = AtomicInteger()
        val maximumReaders = AtomicInteger()
        val activeWriters = AtomicInteger()
        val completedWrites = AtomicInteger()

        val readers = (0 until 30).map {
            async {
                repeat(5) {
                    locks.withReadLock(42L) {
                        assertTrue(activeWriters.get() == 0)
                        val current = activeReaders.incrementAndGet()
                        maximumReaders.updateAndGet { previous -> maxOf(previous, current) }
                        try {
                            yield()
                        } finally {
                            activeReaders.decrementAndGet()
                        }
                    }
                }
            }
        }
        val writers = (0 until 10).map {
            async {
                repeat(3) {
                    locks.withWriteLock(42L) {
                        assertTrue(activeReaders.get() == 0)
                        assertTrue(activeWriters.incrementAndGet() == 1)
                        try {
                            yield()
                            completedWrites.incrementAndGet()
                        } finally {
                            activeWriters.decrementAndGet()
                        }
                    }
                }
            }
        }

        withTimeout(10_000) { (readers + writers).awaitAll() }
        assertTrue(maximumReaders.get() > 1)
        assertTrue(completedWrites.get() == 30)
        assertTrue(activeReaders.get() == 0)
        assertTrue(activeWriters.get() == 0)
    }

    @Test
    fun `different sources do not block each other`() = runBlocking {
        val locks = SourceFolderLocks()
        val firstEntered = CompletableDeferred<Unit>()
        val releaseFirst = CompletableDeferred<Unit>()
        val secondEntered = CompletableDeferred<Unit>()

        val first = async {
            locks.withReadLock(10L) {
                firstEntered.complete(Unit)
                releaseFirst.await()
            }
        }
        firstEntered.await()

        val second = async {
            locks.withWriteLock(20L) {
                secondEntered.complete(Unit)
            }
        }

        withTimeout(1_000) { secondEntered.await() }
        releaseFirst.complete(Unit)
        first.await()
        second.await()
        assertTrue(secondEntered.isCompleted)
    }
}
