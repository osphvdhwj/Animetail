package eu.kanade.tachiyomi.data.download.manga

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class MangaDownloadSchedulingPolicyTest {

    @Test
    fun `network resume requires online and wifi when configured`() {
        assertTrue(shouldResumeMangaDownloads(true, true, true, false, false, true))
        assertFalse(shouldResumeMangaDownloads(true, false, true, false, false, true))
        assertTrue(shouldResumeMangaDownloads(true, false, false, false, false, true))
        assertFalse(shouldResumeMangaDownloads(false, true, false, false, false, true))
    }

    @Test
    fun `manual pause running worker and empty queue prevent automatic resume`() {
        assertFalse(shouldResumeMangaDownloads(true, true, false, true, false, true))
        assertFalse(shouldResumeMangaDownloads(true, true, false, false, true, true))
        assertFalse(shouldResumeMangaDownloads(true, true, false, false, false, false))
    }

    @Test
    fun `page limit changes restart per-source workers`() {
        assertTrue(shouldRestartMangaSourceJobs(2, 4))
        assertFalse(shouldRestartMangaSourceJobs(4, 4))
    }
}
