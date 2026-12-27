package eu.kanade.domain.track.store

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class DelayedTrackingFailurePolicyTest {

    @Test
    fun `online failure queues progress and schedules retry`() {
        val queued = mutableListOf<Double>()
        var scheduled = 0

        assertThrows(IllegalStateException::class.java) {
            runBlocking {
                withDelayedTrackingRetry(
                    position = 12.5,
                    setupJobOnFailure = true,
                    enqueue = { queued.add(it) },
                    schedule = { scheduled++ },
                ) {
                    error("provider update failed")
                }
            }
        }

        assertEquals(listOf(12.5), queued)
        assertEquals(1, scheduled)
    }

    @Test
    fun `worker retry failure queues progress without scheduling duplicate work`() {
        val queued = mutableListOf<Double>()
        var scheduled = 0

        assertThrows(IllegalArgumentException::class.java) {
            runBlocking {
                withDelayedTrackingRetry(
                    position = 7.0,
                    setupJobOnFailure = false,
                    enqueue = { queued.add(it) },
                    schedule = { scheduled++ },
                ) {
                    throw IllegalArgumentException("retry failed")
                }
            }
        }

        assertEquals(listOf(7.0), queued)
        assertEquals(0, scheduled)
    }

    @Test
    fun `cancellation propagates without queueing or scheduling retry`() {
        val queued = mutableListOf<Double>()
        var scheduled = 0

        assertThrows(CancellationException::class.java) {
            runBlocking {
                withDelayedTrackingRetry(
                    position = 3.0,
                    setupJobOnFailure = true,
                    enqueue = { queued.add(it) },
                    schedule = { scheduled++ },
                ) {
                    throw CancellationException("cancelled")
                }
            }
        }

        assertTrue(queued.isEmpty())
        assertEquals(0, scheduled)
    }

    @Test
    fun `successful update does not create delayed retry`() {
        val queued = mutableListOf<Double>()
        var scheduled = 0

        val result = runBlocking {
            withDelayedTrackingRetry(
                position = 4.0,
                setupJobOnFailure = true,
                enqueue = { queued.add(it) },
                schedule = { scheduled++ },
            ) {
                "synced"
            }
        }

        assertEquals("synced", result)
        assertTrue(queued.isEmpty())
        assertEquals(0, scheduled)
    }
}
