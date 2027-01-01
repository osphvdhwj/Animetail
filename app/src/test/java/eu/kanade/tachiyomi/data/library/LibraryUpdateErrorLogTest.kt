package eu.kanade.tachiyomi.data.library

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class LibraryUpdateErrorLogTest {

    private fun error(
        id: Long,
        type: LibraryUpdateError.EntryType,
        title: String,
    ) = LibraryUpdateError(
        entryId = id,
        type = type,
        title = title,
        sourceId = 1L,
        sourceName = "Source",
        thumbnailUrl = null,
        coverLastModified = 0L,
        message = "Update failed",
        time = 1L,
    )

    @Test
    fun `replaces checked failures and preserves other media errors`() {
        val oldAnime = error(1L, LibraryUpdateError.EntryType.ANIME, "Old anime")
        val oldManga = error(2L, LibraryUpdateError.EntryType.MANGA, "Manga")
        val newAnime = error(1L, LibraryUpdateError.EntryType.ANIME, "New anime")

        val result = mergeUpdateErrors(
            previous = listOf(oldAnime, oldManga),
            type = LibraryUpdateError.EntryType.ANIME,
            checkedIds = setOf(1L),
            failures = listOf(newAnime),
        )

        assertEquals(listOf("Manga", "New anime"), result.map { it.title })
    }

    @Test
    fun `successful checks remove old errors for checked entries`() {
        val checked = error(1L, LibraryUpdateError.EntryType.ANIME, "Checked")
        val unchecked = error(2L, LibraryUpdateError.EntryType.ANIME, "Unchecked")

        val result = mergeUpdateErrors(
            previous = listOf(checked, unchecked),
            type = LibraryUpdateError.EntryType.ANIME,
            checkedIds = setOf(1L),
            failures = emptyList(),
        )

        assertEquals(listOf(unchecked), result)
    }
}
