package mihon.core.migration.migrations

import eu.kanade.domain.ui.model.NavStyle
import eu.kanade.domain.ui.model.StartScreen
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class NavigationOptionsMigrationTest {

    @Test
    fun `missing legacy values leave current preferences untouched`() {
        assertNull(migratedStartScreen(null, hasCurrentPreference = false))
        assertNull(migratedNavStyle(null, hasCurrentPreference = false))
    }

    @Test
    fun `legacy home tab selection maps to anime or manga when no current value exists`() {
        assertEquals(StartScreen.ANIME, migratedStartScreen(false, hasCurrentPreference = false))
        assertEquals(StartScreen.MANGA, migratedStartScreen(true, hasCurrentPreference = false))
    }

    @Test
    fun `existing start screen takes precedence over the legacy home tab`() {
        assertNull(migratedStartScreen(false, hasCurrentPreference = true))
        assertNull(migratedStartScreen(true, hasCurrentPreference = true))
    }

    @Test
    fun `legacy bottom navigation styles retain their previous destinations`() {
        assertEquals(NavStyle.MOVE_HISTORY_TO_MORE, migratedNavStyle(0, hasCurrentPreference = false))
        assertEquals(NavStyle.MOVE_UPDATES_TO_MORE, migratedNavStyle(1, hasCurrentPreference = false))
        assertEquals(NavStyle.MOVE_MANGA_TO_MORE, migratedNavStyle(2, hasCurrentPreference = false))
    }

    @Test
    fun `existing navigation style takes precedence over the legacy style`() {
        assertNull(migratedNavStyle(0, hasCurrentPreference = true))
        assertNull(migratedNavStyle(1, hasCurrentPreference = true))
    }
}
