package eu.kanade.presentation.history.anime

import eu.kanade.presentation.history.anime.components.AnimeHistoryItem
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.int
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import tachiyomi.domain.entries.anime.model.AnimeCover
import tachiyomi.domain.history.anime.model.AnimeHistoryWithRelations
import java.util.Date

class AnimeHistoryExportTest {

    private fun item(title: String, episodeName: String, seenAt: Date? = null) =
        AnimeHistoryUiModel.Item(
            AnimeHistoryWithRelations(
                id = 1L,
                episodeId = 3L,
                animeId = 2L,
                title = title,
                episodeNumber = 4.0,
                seenAt = seenAt,
                coverData = AnimeCover(
                    animeId = 2L,
                    sourceId = 5L,
                    isAnimeFavorite = false,
                    url = null,
                    lastModified = 0L,
                ),
                episodeName = episodeName,
                seen = false,
            ),
        )

    @Test
    fun `JSON export is versioned and preserves Unicode quotes newlines and null timestamps`() {
        val source = item("雪 "Title"
Second line", "Épisode "4"")
        val json = Json.parseToJsonElement(buildAnimeHistoryJson(listOf(source))).jsonObject
        val exported = json["items"]!!.jsonArray.single().jsonObject

        assertEquals(1, json["version"]!!.jsonPrimitive.int)
        assertEquals("anime", json["mediaType"]!!.jsonPrimitive.content)
        assertEquals("雪 "Title"
Second line", exported["title"]!!.jsonPrimitive.content)
        assertEquals("Épisode "4"", exported["episodeName"]!!.jsonPrimitive.content)
        assertEquals(0L, exported["timestamp"]!!.jsonPrimitive.content.toLong())
    }

    @Test
    fun `CSV export escapes quotes and keeps embedded newlines inside quoted fields`() {
        val csv = buildAnimeHistoryCsv(listOf(item("Anime "Title"
Second line", "Episode, 4")))

        assertTrue(csv.contains(""Anime ""Title""
Second line""))
        assertTrue(csv.contains(""Episode, 4""))
    }

    @Test
    fun `empty export contains a valid empty JSON array and CSV header`() {
        val json = Json.parseToJsonElement(buildAnimeHistoryJson(emptyList())).jsonObject
        assertEquals(0, json["items"]!!.jsonArray.size)
        assertEquals(
            "id,animeId,title,episodeId,episodeNumber,episodeName,sourceId,timestamp,completed\n",
            buildAnimeHistoryCsv(emptyList()),
        )
    }
}
