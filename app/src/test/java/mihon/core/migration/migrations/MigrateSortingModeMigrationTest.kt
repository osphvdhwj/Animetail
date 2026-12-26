package mihon.core.migration.migrations

import android.content.SharedPreferences
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class MigrateSortingModeMigrationTest {

    @Test
    fun `legacy Manga sort values map to serializer names and preserve direction`() {
        val expected = mapOf(
            0 to "ALPHABETICAL",
            1 to "LAST_READ",
            2 to "LAST_MANGA_UPDATE",
            3 to "UNREAD_COUNT",
            4 to "TOTAL_CHAPTERS",
            6 to "LATEST_CHAPTER",
            8 to "CHAPTER_FETCH_DATE",
            7 to "DATE_ADDED",
        )

        expected.forEach { (legacy, type) ->
            assertEquals("$type,ASCENDING", migratedMangaSortingMode(legacy, true))
            assertEquals("$type,DESCENDING", migratedMangaSortingMode(legacy, false))
        }
    }

    @Test
    fun `legacy Anime sort values map to serializer names and preserve direction`() {
        val expected = mapOf(
            0 to "ALPHABETICAL",
            1 to "LAST_SEEN",
            2 to "LAST_ANIME_UPDATE",
            3 to "UNSEEN_COUNT",
            4 to "TOTAL_EPISODES",
            6 to "LATEST_EPISODE",
            8 to "EPISODE_FETCH_DATE",
            7 to "DATE_ADDED",
        )

        expected.forEach { (legacy, type) ->
            assertEquals("$type,ASCENDING", migratedAnimeSortingMode(legacy, true))
            assertEquals("$type,DESCENDING", migratedAnimeSortingMode(legacy, false))
        }
    }

    @Test
    fun `broken one-field migration values are normalized on repeat invocation`() {
        assertEquals("LAST_MANGA_UPDATE,DESCENDING", migratedMangaSortingMode("LAST_CHECKED", "DESCENDING"))
        assertEquals("UNREAD_COUNT,ASCENDING", migratedMangaSortingMode("UNREAD", "ASCENDING"))
        assertEquals("CHAPTER_FETCH_DATE,DESCENDING", migratedMangaSortingMode("DATE_FETCHED", "DESCENDING"))
        assertEquals("LAST_ANIME_UPDATE,DESCENDING", migratedAnimeSortingMode("LAST_CHECKED", "DESCENDING"))
        assertEquals("UNSEEN_COUNT,ASCENDING", migratedAnimeSortingMode("UNSEEN", "ASCENDING"))
        assertEquals("EPISODE_FETCH_DATE,DESCENDING", migratedAnimeSortingMode("DATE_FETCHED", "DESCENDING"))
    }

    @Test
    fun `already serialized values are idempotent and keep their direction`() {
        assertEquals(
            "LAST_READ,DESCENDING",
            migratedMangaSortingMode("LAST_READ,DESCENDING", true),
        )
        assertEquals(
            "LATEST_EPISODE,ASCENDING",
            migratedAnimeSortingMode("LATEST_EPISODE,ASCENDING", false),
        )
    }

    @Test
    fun `unknown or missing values fall back to the default sort`() {
        assertEquals("ALPHABETICAL,ASCENDING", migratedMangaSortingMode(999, null))
        assertEquals("ALPHABETICAL,DESCENDING", migratedAnimeSortingMode("UNKNOWN", false))
        assertEquals("ALPHABETICAL,ASCENDING", migratedMangaSortingMode(null, null))
    }

    @Test
    fun `both sort modes and legacy direction are written in one durable transaction`() {
        val preferences = mockk<SharedPreferences>()
        val editor = mockk<SharedPreferences.Editor>()
        every { preferences.edit() } returns editor
        every { editor.putString(any(), any()) } returns editor
        every { editor.remove(any()) } returns editor
        every { editor.commit() } returns true

        assertTrue(
            commitSortingModeMigration(
                preferences = preferences,
                mangaKey = "library_sorting_mode",
                mangaSortingMode = "LAST_READ,DESCENDING",
                animeKey = "animelib_sorting_mode",
                animeSortingMode = "LAST_SEEN,DESCENDING",
            ),
        )

        verify(exactly = 1) { preferences.edit() }
        verify { editor.putString("library_sorting_mode", "LAST_READ,DESCENDING") }
        verify { editor.putString("animelib_sorting_mode", "LAST_SEEN,DESCENDING") }
        verify { editor.remove(LEGACY_SORTING_DIRECTION_KEY) }
        verify(exactly = 1) { editor.commit() }
    }

    @Test
    fun `migration reports a failed atomic preference commit`() {
        val preferences = mockk<SharedPreferences>()
        val editor = mockk<SharedPreferences.Editor>()
        every { preferences.edit() } returns editor
        every { editor.putString(any(), any()) } returns editor
        every { editor.remove(any()) } returns editor
        every { editor.commit() } returns false

        assertFalse(
            commitSortingModeMigration(
                preferences = preferences,
                mangaKey = "library_sorting_mode",
                mangaSortingMode = "ALPHABETICAL,ASCENDING",
                animeKey = "animelib_sorting_mode",
                animeSortingMode = "ALPHABETICAL,ASCENDING",
            ),
        )
    }
}
