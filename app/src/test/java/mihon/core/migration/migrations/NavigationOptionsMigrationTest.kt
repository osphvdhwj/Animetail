package mihon.core.migration.migrations

import eu.kanade.domain.ui.model.NavStyle
import eu.kanade.domain.ui.model.StartScreen
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class NavigationOptionsMigrationTest {

    @Test
    fun `missing legacy values leave current preferences untouched`() {
        assertNull(migratedStartScreen(null))
        assertNull(migratedNavStyle(null))
    }

    @Test
    fun `legacy home tab selection maps to anime or manga`() {
        assertEquals(StartScreen.ANIME, migratedStartScreen(false))
        assertEquals(StartScreen.MANGA, migratedStartScreen(true))
    }

    @Test
    fun `legacy bottom navigation styles retain their previous destinations`() {
        assertEquals(NavStyle.MOVE_HISTORY_TO_MORE, migratedNavStyle(0))
        assertEquals(NavStyle.MOVE_UPDATES_TO_MORE, migratedNavStyle(1))
        assertEquals(NavStyle.MOVE_MANGA_TO_MORE, migratedNavStyle(2))
    }
}
