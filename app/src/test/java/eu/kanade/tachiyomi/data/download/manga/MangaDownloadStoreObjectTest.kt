package eu.kanade.tachiyomi.data.download.manga

import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class MangaDownloadStoreObjectTest {
    @Test
    fun `pause state survives serialization round trip`() {
        val original = MangaDownloadObject(mangaId = 1, chapterId = 2, order = 3, status = 1, isPaused = true)
        val restored = Json.decodeFromString<MangaDownloadObject>(Json.encodeToString(original))
        assertEquals(original, restored)
        assertTrue(restored.isPaused)
    }

    @Test
    fun `legacy record without pause field defaults to false`() {
        val restored = Json.decodeFromString<MangaDownloadObject>(
            """{"mangaId":1,"chapterId":2,"order":3,"status":1}""",
        )
        assertFalse(restored.isPaused)
    }
}