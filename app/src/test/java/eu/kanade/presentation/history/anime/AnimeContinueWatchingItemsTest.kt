package eu.kanade.presentation.history.anime

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import tachiyomi.domain.entries.anime.model.AnimeCover
import tachiyomi.domain.history.anime.model.AnimeHistoryWithRelations
import java.util.Date

class AnimeContinueWatchingItemsTest {

    private fun item(
        id: Long,
        animeId: Long,
        timestamp: Long,
        seen: Boolean = false,
        lastSecond: Long = 25L,
        totalSeconds: Long = 100L,
    ) = AnimeHistoryUiModel.Item(
        AnimeHistoryWithRelations(
            id = id,
            episodeId = id,
            animeId = animeId,
            title = "Anime $animeId",
            episodeNumber = id.toDouble(),
            seenAt = Date(timestamp),
            coverData = AnimeCover(animeId, 5L, false, null, 0L),
            episodeName = "Episode $id",
            seen = seen,
            lastSecondSeen = lastSecond,
            totalSeconds = totalSeconds,
        ),
    )

    @Test
    fun `selects the five most recent in-progress entries and deduplicates by anime`() {
        val history = listOf(
            item(1, 1, 100),
            item(2, 1, 50),
            item(3, 2, 500, seen = true),
            item(4, 3, 400),
            item(5, 4, 300),
            item(6, 5, 200),
            item(7, 6, 150),
            item(8, 7, 125),
        )

        val result = buildAnimeContinueWatchingItems(history) {}

        assertEquals(listOf("3", "4", "5", "6", "7"), result.map { it.key })
        assertEquals(0.25f, result.first().progress)
    }

    @Test
    fun `unknown runtime has no progress and resume callback receives selected episode`() {
        var resumedEpisodeId = -1L
        val result = buildAnimeContinueWatchingItems(
            listOf(item(9, 9, 900, lastSecond = 0L, totalSeconds = 0L)),
        ) { resumedEpisodeId = it.episodeId }

        assertNull(result.single().progress)
        result.single().onClick()
        assertEquals(9L, resumedEpisodeId)
    }

    @Test
    fun `completed and empty histories produce no continue items`() {
        assertTrue(buildAnimeContinueWatchingItems(emptyList()) {}.isEmpty())
        assertTrue(buildAnimeContinueWatchingItems(listOf(item(1, 1, 1, seen = true))) {}.isEmpty())
    }
}
