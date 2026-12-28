package eu.kanade.tachiyomi.data.download

import eu.kanade.tachiyomi.data.download.manga.DownloadWorkerSupervision
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class DownloadWorkerSupervisionTest {
    private val supervision = DownloadWorkerSupervision()
    private var running = false

    @Test
    fun `resume during idle shutdown is adopted by current lease`() {
        val lease = supervision.attach()
        assertTrue(supervision.startSupervised { running = true })
        assertFalse(supervision.detachIfIdle(lease) { running })
    }

    @Test
    fun `resume after lease release requires replacement worker`() {
        val lease = supervision.attach()
        assertTrue(supervision.detachIfIdle(lease) { running })
        assertFalse(supervision.startSupervised { running = true })
        assertFalse(running)
    }

    @Test
    fun `stale worker cannot detach replacement lease`() {
        val oldLease = supervision.attach()
        assertTrue(supervision.detachIfIdle(oldLease) { running })
        val newLease = supervision.attach()
        assertFalse(supervision.detach(oldLease))
        assertTrue(supervision.startSupervised { running = true })
        assertFalse(supervision.detachIfIdle(newLease) { running })
    }

    @Test
    fun `cancelled owner releases lease and later start is not adopted`() {
        val lease = supervision.attach()
        assertTrue(supervision.detach(lease))
        assertFalse(supervision.startSupervised { running = true })
    }
}