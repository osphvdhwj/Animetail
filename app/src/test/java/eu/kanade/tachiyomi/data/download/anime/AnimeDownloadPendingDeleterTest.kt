package eu.kanade.tachiyomi.data.download.anime

import android.content.Context
import eu.kanade.tachiyomi.data.download.FakeSharedPreferences
import io.mockk.every
import io.mockk.mockk
import kotlinx.serialization.json.Json
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import tachiyomi.domain.entries.anime.model.Anime
import tachiyomi.domain.items.episode.model.Episode

class AnimeDownloadPendingDeleterTest {

    private val preferences = FakeSharedPreferences()
    private val context = mockk<Context> {
        every { getSharedPreferences("episodes_to_delete", any()) } returns preferences
    }
    private val json = Json { ignoreUnknownKeys = true }
    private val anime = Anime.create().copy(id = 12L, ogTitle = "Test anime")

    private fun episode(id: Long) = Episode.create().copy(
        id = id,
        animeId = anime.id,
        name = "Episode $id",
        url = "episode-$id",
    )

    private fun deleter() = AnimeDownloadPendingDeleter(context, json)

    @Test
    fun `reading pending entries does not consume them`() {
        val pendingDeleter = deleter()
        pendingDeleter.addEpisodes(listOf(episode(1), episode(2)), anime)

        val firstRead = pendingDeleter.getPendingEpisodes()
        val secondRead = deleter().getPendingEpisodes()

        assertEquals(setOf(1L, 2L), firstRead.values.single().map { it.id }.toSet())
        assertEquals(firstRead, secondRead)
        assertEquals(1, preferences.all.size)
    }

    @Test
    fun `acknowledging a partial deletion retains the failed ids`() {
        val deleter = deleter()
        pendingDeleter.addEpisodes(listOf(episode(1), episode(2), episode(3)), anime)

        pendingDeleter.acknowledgeDeleted(anime.id, setOf(1L, 3L))

        assertEquals(setOf(2L), pendingDeleter.getPendingEpisodes().values.single().map { it.id }.toSet())
    }

    @Test
    fun `items added during cleanup survive acknowledgement of the snapshot`() {
        val deleter = deleter()
        deleter.addEpisodes(listOf(episode(1)), anime)
        val snapshot = pendingDeleter.getPendingEpisodes().values.single()

        deleter.addEpisodes(listOf(episode(2)), anime)
        pendingDeleter.acknowledgeDeleted(anime.id, snapshot.map { it.id }.toSet())

        assertEquals(setOf(2L), deleter.getPendingEpisodes().values.single().map { it.id }.toSet())
    }
}
