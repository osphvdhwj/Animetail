package eu.kanade.tachiyomi.data.discover.tracking

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class TrackerSyncLockTest {

    @Test
    fun `concurrent coordinator instances cannot sync provider updates at the same time`() = runBlocking {
        val firstEntered = CompletableDeferred<Unit>()
        val releaseFirst = CompletableDeferred<Unit>()
        val secondEntered = CompletableDeferred<Unit>()

        val firstSync = launch {
            withTrackerSyncLock {
                firstEntered.complete(Unit)
                releaseFirst.await()
            }
        }
        firstEntered.await()

        val secondSync = launch {
            withTrackerSyncLock {
                secondEntered.complete(Unit)
            }
        }

        yield()
        assertFalse(secondEntered.isCompleted)

        releaseFirst.complete(Unit)
        firstSync.join()
        secondSync.join()

        assertTrue(secondEntered.isCompleted)
    }
}
