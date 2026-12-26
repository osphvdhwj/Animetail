package eu.kanade.tachiyomi.data.download.manga

import android.content.Context
import eu.kanade.tachiyomi.data.download.FakeSharedPreferences
import io.mockk.every
import io.mockk.mockk
import kotlinx.serialization.json.Json
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import tachiyomi.domain.entries.manga.model.Manga
import tachiyomi.domain.items.chapter.model.Chapter

class MangaDownloadPendingDeleterTest {

    private val preferences = FakeSharedPreferences()
    private val context = mockk<Context> {
        every { getSharedPreferences("chapters_to_delete", any()) } returns preferences
    }
    private val json = Json { ignoreUnknownKeys = true }
    private val manga = Manga.create().copy(id = 24L, ogTitle = "Test manga")

    private fun chapter(id: Long) = Chapter.create().copy(
        id = id,
        mangaId = manga.id,
        name = "Chapter $id",
        url = "chapter-$id",
    )

    private fun deleter() = MangaDownloadPendingDeleter(context, json)

    @Test
    fun `reading pending entries does not consume them`() {
        val pendingDeleter = deleter()
        pendingDeleter.addChapters(listOf(chapter(1), chapter(2)), manga)

        val firstRead = pendingDeleter.getPendingChapters()
        val secondRead = deleter().getPendingChapters()

        assertEquals(setOf(1L, 2L), firstRead.values.single().map { it.id }.toSet())
        assertEquals(firstRead, secondRead)
        assertEquals(1, preferences.all.size)
    }

    @Test
    fun `acknowledging a partial deletion retains the failed ids`() {
        val deleter = deleter()
        pendingDeleter.addChapters(listOf(chapter(1), chapter(2), chapter(3)), manga)

        pendingDeleter.acknowledgeDeleted(manga.id, setOf(1L, 3L))

        assertEquals(setOf(2L), pendingDeleter.getPendingChapters().values.single().map { it.id }.toSet())
    }

    @Test
    fun `items added during cleanup survive acknowledgement of the snapshot`() {
        val deleter = deleter()
        deleter.addChapters(listOf(chapter(1)), manga)
        val snapshot = pendingDeleter.getPendingChapters().values.single()

        deleter.addChapters(listOf(chapter(2)), manga)
        pendingDeleter.acknowledgeDeleted(manga.id, snapshot.map { it.id }.toSet())

        assertEquals(setOf(2L), deleter.getPendingChapters().values.single().map { it.id }.toSet())
    }
}
