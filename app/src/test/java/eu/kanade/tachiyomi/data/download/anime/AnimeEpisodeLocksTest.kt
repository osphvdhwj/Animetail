package eu.kanade.tachiyomi.data.download.anime

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import kotlinx.coroutines.withTimeout
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class AnimeEpisodeLocksTest {

    @Test
    fun `deletion waits until episode filesystem work finishes`() = runBlocking {
        val locks = AnimeEpisodeLocks()
        val downloadEntered = CompletableDeferred<Unit>()
        val finishDownload = CompletableDeferred<Unit>()
        val deletionEntered = CompletableDeferred<Unit>()

        val download = async {
            locks.withLock(42L) {
                downloadEntered.complete(Unit)
                finishDownload.await()
            }
        }
        downloadEntered.await()

        val deletion = async {
            locks.withLock(42L) {
                deletionEntered.complete(Unit)
            }
        }
        yield()

        assertFalse(deletionEntered.isCompleted)
        finishDownload.complete(Unit)
        download.await()
        deletion.await()
        assertTrue(deletionEntered.isCompleted)
        assertEquals(0, locks.retainedLockCount)
    }

    @Test
    fun `completed episode locks are removed from the registry`() = runBlocking {
        val locks = AnimeEpisodeLocks()

        repeat(1_000) { episodeId ->
            locks.withLock(episodeId.toLong()) {}
        }

        assertEquals(0, locks.retainedLockCount)
    }

    @Test
    fun `cancelled episode lock waiters release their registry references`() = runBlocking {
        val locks = AnimeEpisodeLocks()
        val entered = CompletableDeferred<Unit>()
        val finish = CompletableDeferred<Unit>()

        val holder = async {
            locks.withLock(7L) {
                entered.complete(Unit)
                finish.await()
            }
        }
        entered.await()

        val waiter = async { locks.withLock(7L) {} }
        withTimeout(1_000) {
            while (locks.retainedLockCount < 2) yield()
        }
        waiter.cancel()
        waiter.join()

        finish.complete(Unit)
        holder.await()
        assertEquals(0, locks.retainedLockCount)
    }
}
