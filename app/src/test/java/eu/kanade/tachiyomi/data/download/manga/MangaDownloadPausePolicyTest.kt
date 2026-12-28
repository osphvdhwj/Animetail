package eu.kanade.tachiyomi.data.download.manga

import eu.kanade.tachiyomi.data.download.manga.model.MangaDownload
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class MangaDownloadPausePolicyTest {
    @Test
    fun `paused entries are projected out of scheduler selection only`() {
        val actualStatus = MangaDownload.State.QUEUE
        assertEquals(
            MangaDownload.State.ERROR.value,
            mangaDownloadSelectionStatus(actualStatus.value, true),
        )
        assertEquals(MangaDownload.State.QUEUE, actualStatus)
    }

    @Test
    fun `resumed entry is eligible with its original queued status`() {
        assertEquals(
            MangaDownload.State.QUEUE.value,
            mangaDownloadSelectionStatus(MangaDownload.State.QUEUE.value, false),
        )
    }

    @Test
    fun `active pause cancellation returns to queue without converting errors`() {
        assertEquals(
            MangaDownload.State.QUEUE,
            mangaDownloadStatusAfterCancellation(MangaDownload.State.DOWNLOADING, true),
        )
        assertEquals(
            MangaDownload.State.ERROR,
            mangaDownloadStatusAfterCancellation(MangaDownload.State.ERROR, true),
        )
    }

    @Test
    fun `stale deleted completed and failed items reject pause and resume`() {
        assertFalse(canPauseMangaDownload(false, MangaDownload.State.QUEUE))
        assertFalse(canPauseMangaDownload(true, MangaDownload.State.DOWNLOADED))
        assertFalse(canPauseMangaDownload(true, MangaDownload.State.ERROR))
        assertFalse(canResumeMangaDownload(false, true, MangaDownload.State.QUEUE))
        assertFalse(canResumeMangaDownload(true, false, MangaDownload.State.QUEUE))
        assertFalse(canResumeMangaDownload(true, true, MangaDownload.State.DOWNLOADED))
        assertFalse(canResumeMangaDownload(true, true, MangaDownload.State.ERROR))
        assertTrue(canPauseMangaDownload(true, MangaDownload.State.QUEUE))
        assertTrue(canResumeMangaDownload(true, true, MangaDownload.State.QUEUE))
    }

    @Test
    fun `pausing the final runnable item lets the worker wind down`() {
        assertTrue(shouldWindDownMangaWorker(hasRunnableDownloads = false))
        assertFalse(shouldWindDownMangaWorker(hasRunnableDownloads = true))
    }

    @Test
    fun `completed page images are reused and tmp files are not`() {
        assertTrue(isReusableMangaPageFile("001.jpg", "001"))
        assertTrue(isReusableMangaPageFile("001__001.jpg", "001"))
        assertFalse(isReusableMangaPageFile("001.tmp", "001"))
        assertTrue(isTemporaryMangaPageFile("001.tmp"))
        assertFalse(isTemporaryMangaPageFile("001.jpg"))
    }
}