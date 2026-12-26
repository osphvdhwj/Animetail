package eu.kanade.presentation.history.manga

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import tachiyomi.domain.entries.manga.model.MangaCover
import tachiyomi.domain.history.manga.model.MangaHistoryWithRelations
import java.util.Date

class MangaContinueReadingItemsTest {

    private fun item(
        id: Long,
        mangaId: Long,
        timestamp: Long,
        isRead: Boolean = false,
    ) = MangaHistoryUiModel.Item(
        MangaHistoryWithRelations(
            id = id,
            chapterId = id,
            mangaId = mangaId,
            title = "Manga $mangaId",
            chapterNumber = id.toDouble(),
            lastPageRead = 0L,
            readAt = Date(timestamp),
            readDuration = 0L,
            coverData = MangaCover(mangaId, 5L, false, null, 0L),
            chapterName = "Chapter $id",
            isRead = isRead,
        ),
    )

    @Test
    fun `selects the five most recent unread entries and deduplicates by manga`() {
        val history = listOf(
            item(1, 1, 100),
            item(2, 1, 50),
            item(3, 2, 500, isRead = true),
            item(4, 3, 400),
            item(5, 4, 300),
            item(6, 5, 200),
            item(7, 6, 150),
            item(8, 7, 125),
        )

        val result = buildMangaContinueReadingItems(history) {}

        assertEquals(listOf("1", "3", "4", "5", "6"), result.map { it.key })
        assertTrue(result.all { it.progress == null })
    }

    @Test
    fun `resume callback receives selected chapter and completed histories are excluded`() {
        var resumedChapterId = -1L
        val result = buildMangaContinueReadingItems(
            listOf(item(9, 9, 900)),
        ) { resumedChapterId = it.chapterId }

        result.single().onClick()
        assertEquals(9L, resumedChapterId)
        assertTrue(buildMangaContinueReadingItems(listOf(item(1, 1, 1, isRead = true))) {}.isEmpty())
        assertTrue(buildMangaContinueReadingItems(emptyList()) {}.isEmpty())
    }
}
