package tachiyomi.data

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class DatabaseBindingsTest {

    @Test
    fun `existing columns and views skip redundant recreation on open`() {
        assertFalse(
            shouldRecreateAnimeLibraryViews(
                force = false,
                columnsChanged = false,
                libraryViewExists = true,
                seasonsViewExists = true,
            ),
        )
    }

    @Test
    fun `schema migration forces view definitions to refresh`() {
        assertTrue(
            shouldRecreateAnimeLibraryViews(
                force = true,
                columnsChanged = false,
                libraryViewExists = true,
                seasonsViewExists = true,
            ),
        )
    }

    @Test
    fun `new memo columns require view recreation`() {
        assertTrue(
            shouldRecreateAnimeLibraryViews(
                force = false,
                columnsChanged = true,
                libraryViewExists = true,
                seasonsViewExists = true,
            ),
        )
    }

    @Test
    fun `missing library view is repaired on open`() {
        assertTrue(
            shouldRecreateAnimeLibraryViews(
                force = false,
                columnsChanged = false,
                libraryViewExists = false,
                seasonsViewExists = true,
            ),
        )
    }

    @Test
    fun `both missing views are repaired on open`() {
        assertTrue(
            shouldRecreateAnimeLibraryViews(
                force = false,
                columnsChanged = false,
                libraryViewExists = false,
                seasonsViewExists = false,
            ),
        )
    }

    @Test
    fun `missing view is repaired on open`() {
        assertTrue(
            shouldRecreateAnimeLibraryViews(
                force = false,
                columnsChanged = false,
                libraryViewExists = true,
                seasonsViewExists = false,
            ),
        )
    }
}
