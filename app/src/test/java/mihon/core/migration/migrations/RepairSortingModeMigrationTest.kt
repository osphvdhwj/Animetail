package mihon.core.migration.migrations

import android.content.SharedPreferences
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import tachiyomi.domain.library.anime.model.AnimeLibrarySort
import tachiyomi.domain.library.manga.model.MangaLibrarySort

class RepairSortingModeMigrationTest {

    @Test
    fun `legacy Anime aliases including old Manga names are repaired`() {
        assertEquals("LAST_ANIME_UPDATE,DESCENDING", migratedAnimeSortingMode("LAST_MANGA_UPDATE,DESCENDING", null))
        assertEquals("UNSEEN_COUNT,ASCENDING", migratedAnimeSortingMode("UNREAD_COUNT,ASCENDING", null))
        assertEquals("EPISODE_FETCH_DATE,DESCENDING", migratedAnimeSortingMode("CHAPTER_FETCH_DATE,DESCENDING", null))
        assertEquals("LAST_ANIME_UPDATE,DESCENDING", migratedAnimeSortingMode("LAST_CHECKED", "DESCENDING"))
        assertEquals("UNSEEN_COUNT,ASCENDING", migratedAnimeSortingMode("UNSEEN", "ASCENDING"))
        assertEquals("EPISODE_FETCH_DATE,DESCENDING", migratedAnimeSortingMode("DATE_FETCHED", "DESCENDING"))
    }

    @Test
    fun `Manga aliases and both sort directions remain correct`() {
        assertEquals("LAST_MANGA_UPDATE,DESCENDING", migratedMangaSortingMode("LAST_CHECKED", "DESCENDING"))
        assertEquals("UNREAD_COUNT,ASCENDING", migratedMangaSortingMode("UNREAD", "ASCENDING"))
        assertEquals("CHAPTER_FETCH_DATE,DESCENDING", migratedMangaSortingMode("DATE_FETCHED", "DESCENDING"))
    }

    @Test
    fun `repaired values round trip through current serializers`() {
        val manga = MangaLibrarySort.Serializer.deserialize("LAST_MANGA_UPDATE,DESCENDING")
        val anime = AnimeLibrarySort.Serializer.deserialize("LAST_ANIME_UPDATE,DESCENDING")

        assertEquals("LAST_MANGA_UPDATE,DESCENDING", MangaLibrarySort.Serializer.serialize(manga))
        assertEquals("LAST_ANIME_UPDATE,DESCENDING", AnimeLibrarySort.Serializer.serialize(anime))
    }

    @Test
    fun `repair writes only changed preferences and removes legacy direction atomically`() {
        val preferences = mockk<SharedPreferences>()
        val editor = mockk<SharedPreferences.Editor>()
        every { preferences.all } returns mapOf(
            "library_sorting_mode" to "LAST_CHECKED",
            "animelib_sorting_mode" to "LAST_MANGA_UPDATE,DESCENDING",
            LEGACY_SORTING_DIRECTION_KEY to "DESCENDING",
        )
        every { preferences.edit() } returns editor
        every { editor.putString(any(), any()) } returns editor
        every { editor.remove(any()) } returns editor
        every { editor.commit() } returns true

        assertTrue(repairSortingModePreferences(preferences, "library_sorting_mode", "animelib_sorting_mode"))

        verify { editor.putString("library_sorting_mode", "LAST_MANGA_UPDATE,DESCENDING") }
        verify { editor.putString("animelib_sorting_mode", "LAST_ANIME_UPDATE,DESCENDING") }
        verify { editor.remove(LEGACY_SORTING_DIRECTION_KEY) }
        verify(exactly = 1) { editor.commit() }
    }

    @Test
    fun `already valid preferences make repair idempotent`() {
        val preferences = mockk<SharedPreferences>()
        every { preferences.all } returns mapOf(
            "library_sorting_mode" to "LAST_READ,DESCENDING",
            "animelib_sorting_mode" to "LAST_SEEN,ASCENDING",
        )

        assertFalse(repairSortingModePreferences(preferences, "library_sorting_mode", "animelib_sorting_mode"))
        verify(exactly = 0) { preferences.edit() }
    }

    @Test
    fun `repair reports commit failure`() {
        val preferences = mockk<SharedPreferences>()
        val editor = mockk<SharedPreferences.Editor>()
        every { preferences.all } returns mapOf(
            "library_sorting_mode" to "LAST_CHECKED",
            "animelib_sorting_mode" to "LAST_CHECKED",
        )
        every { preferences.edit() } returns editor
        every { editor.putString(any(), any()) } returns editor
        every { editor.commit() } returns false

        assertThrows(IllegalStateException::class.java) {
            repairSortingModePreferences(preferences, "library_sorting_mode", "animelib_sorting_mode")
        }
    }
}
