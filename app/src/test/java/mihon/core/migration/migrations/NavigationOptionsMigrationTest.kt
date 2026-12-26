package mihon.core.migration.migrations

import android.content.SharedPreferences
import eu.kanade.domain.ui.model.NavStyle
import eu.kanade.domain.ui.model.StartScreen
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.runBlocking
import mihon.core.migration.Migration
import mihon.core.migration.MigrationContext
import mihon.core.migration.MigrationJobFactory
import mihon.core.migration.MigrationStrategyFactory
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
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

    @Test
    fun `modern and legacy navigation keys share one durable preference transaction`() {
        val preferences = mockk<SharedPreferences>()
        val editor = mockk<SharedPreferences.Editor>()
        every { preferences.edit() } returns editor
        every { editor.putString(any(), any()) } returns editor
        every { editor.remove(any()) } returns editor
        every { editor.commit() } returns true

        assertTrue(
            commitNavigationOptionsMigration(
                preferences = preferences,
                startScreen = StartScreen.MANGA,
                navStyle = NavStyle.MOVE_UPDATES_TO_MORE,
            ),
        )

        verify(exactly = 1) { preferences.edit() }
        verify { editor.putString("start_screen", "MANGA") }
        verify { editor.putString("bottom_rail_nav_style", "MOVE_UPDATES_TO_MORE") }
        verify { editor.remove("bottom_nav_style") }
        verify { editor.remove("default_home_tab_library") }
        verify { editor.commit() }
    }

    @Test
    fun `migration reports a failed preference commit`() {
        val preferences = mockk<SharedPreferences>()
        val editor = mockk<SharedPreferences.Editor>()
        every { preferences.edit() } returns editor
        every { editor.putString(any(), any()) } returns editor
        every { editor.remove(any()) } returns editor
        every { editor.commit() } returns false

        assertFalse(
            commitNavigationOptionsMigration(
                preferences = preferences,
                startScreen = StartScreen.ANIME,
                navStyle = NavStyle.MOVE_HISTORY_TO_MORE,
            ),
        )
    }

    @Test
    fun `version 120 migration runs only when the upgrade range crosses version 120`() = runBlocking {
        val executedFromVersions = mutableListOf<Int>()
        val migrationVersion = NavigationOptionsMigration(
            context = mockk(relaxed = true),
            preferenceStore = mockk(),
        ).version
        val migration = Migration.of(migrationVersion) {
            executedFromVersions += it.previousVersion
            true
        }

        suspend fun executeFrom(oldVersion: Int) {
            val scope = CoroutineScope(Dispatchers.Unconfined + Job())
            val factory = MigrationJobFactory(MigrationContext(false, oldVersion), scope)
            MigrationStrategyFactory(factory, {}).create(oldVersion, 143)
                .invoke(listOf(migration))
                .await()
        }

        executeFrom(119)
        assertEquals(listOf(119), executedFromVersions)

        executedFromVersions.clear()
        executeFrom(120)
        assertEquals(emptyList<Int>(), executedFromVersions)

        executedFromVersions.clear()
        executeFrom(0)
        assertEquals(emptyList<Int>(), executedFromVersions)
    }

    @Test
    fun `current start screen and legacy nav style migrate independently`() {
        assertNull(migratedStartScreen(true, hasCurrentPreference = true))
        assertEquals(
            NavStyle.MOVE_UPDATES_TO_MORE,
            migratedNavStyle(1, hasCurrentPreference = false),
        )
    }
}
