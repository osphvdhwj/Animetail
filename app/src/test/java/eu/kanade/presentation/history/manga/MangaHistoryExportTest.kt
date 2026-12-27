package eu.kanade.presentation.history.manga

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.int
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import tachiyomi.domain.entries.manga.model.MangaCover
import tachiyomi.domain.history.manga.model.MangaHistoryWithRelations
import java.util.Date

class MangaHistoryExportTest {

    private fun item(title: String, chapterName: String, readAt: Date? = null) =
        MangaHistoryUiModel.Item(
            MangaHistoryWithRelations(
                id = 1L,
                chapterId = 3L,
                mangaId = 2L,
                title = title,
                chapterNumber = 4.0,
                lastPageRead = 0L,
                readAt = readAt,
                readDuration = 0L,
                coverData = MangaCover(
                    mangaId = 2L,
                    sourceId = 5L,
                    isMangaFavorite = false,
                    url = null,
                    lastModified = 0L,
                ),
                chapterName = chapterName,
                isRead = false,
            ),
        )

    @Test
    fun `JSON export is versioned and preserves Unicode quotes newlines and null timestamps`() {
        val source = item("漫画 "Title"
Second line", "第4章 "Finale"")
        val json = Json.parseToJsonElement(buildMangaHistoryJson(listOf(source))).jsonObject
        val exported = json["items"]!!.jsonArray.single().jsonObject

        assertEquals(1, json["version"]!!.jsonPrimitive.int)
        assertEquals("manga", json["mediaType"]!!.jsonPrimitive.content)
        assertEquals("漫画 "Title"
Second line", exported["title"]!!.jsonPrimitive.content)
        assertEquals("第4章 "Finale"", exported["chapterName"]!!.jsonPrimitive.content)
        assertEquals(0L, exported["timestamp"]!!.jsonPrimitive.content.toLong())
    }

    @Test
    fun `CSV export escapes quotes and keeps embedded newlines inside quoted fields`() {
        val csv = buildMangaHistoryCsv(listOf(item("Manga "Title"
Second line", "Chapter, 4")))

        assertTrue(csv.contains(""Manga ""Title""
Second line""))
        assertTrue(csv.contains(""Chapter, 4""))
    }

    @Test
    fun `empty export contains a valid empty JSON array and CSV header`() {
        val json = Json.parseToJsonElement(buildMangaHistoryJson(emptyList())).jsonObject
        assertEquals(0, json["items"]!!.jsonArray.size)
        assertEquals(
            "id,mangaId,title,chapterId,chapterNumber,chapterName,sourceId,timestamp,completed\n",
            buildMangaHistoryCsv(emptyList()),
        )
    }
}
