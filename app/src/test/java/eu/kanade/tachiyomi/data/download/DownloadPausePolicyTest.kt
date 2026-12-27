package eu.kanade.tachiyomi.data.download

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class DownloadPausePolicyTest {

    @Test
    fun `paused downloads are excluded from worker selection`() {
        assertFalse(shouldRunQueuedDownload(status = 1, downloadingStatus = 2, isPaused = true))
        assertTrue(shouldRunQueuedDownload(status = 1, downloadingStatus = 2, isPaused = false))
        assertFalse(shouldRunQueuedDownload(status = 3, downloadingStatus = 2, isPaused = false))
    }

    @Test
    fun `completed failed or already paused downloads cannot be paused again`() {
        assertFalse(canPauseQueuedDownload(isPaused = true, isCompleted = false, isFailed = false))
        assertFalse(canPauseQueuedDownload(isPaused = false, isCompleted = true, isFailed = false))
        assertFalse(canPauseQueuedDownload(isPaused = false, isCompleted = false, isFailed = true))
        assertTrue(canPauseQueuedDownload(isPaused = false, isCompleted = false, isFailed = false))
    }

    @Test
    fun `paused Manga items return to QUEUE only after cancellation`() {
        assertTrue(shouldRestorePausedDownloadToQueue(isPaused = true, isDownloaded = false, isFailed = false, wasCancelled = true))
        assertFalse(shouldRestorePausedDownloadToQueue(isPaused = true, isDownloaded = false, isFailed = false, wasCancelled = false))
        assertFalse(shouldRestorePausedDownloadToQueue(isPaused = false, isDownloaded = false, isFailed = false, wasCancelled = true))
        assertFalse(shouldRestorePausedDownloadToQueue(isPaused = true, isDownloaded = true, isFailed = false, wasCancelled = true))
        assertFalse(shouldRestorePausedDownloadToQueue(isPaused = true, isDownloaded = false, isFailed = true, wasCancelled = true))
    }

    @Test
    fun `only explicitly paused non-failed downloads offer resume`() {
        assertTrue(canResumeQueuedDownload(isPaused = true))
        assertFalse(canResumeQueuedDownload(isPaused = false))
        assertFalse(canResumeQueuedDownload(isPaused = true, isFailed = true))
        assertFalse(canResumeQueuedDownload(isPaused = true, isCompleted = true))
        assertFalse(canResumeQueuedDownload(isPaused = false, isCompleted = true))
    }
}
