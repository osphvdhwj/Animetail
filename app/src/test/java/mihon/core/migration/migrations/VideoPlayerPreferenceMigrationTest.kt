package mihon.core.migration.migrations

import android.content.SharedPreferences
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.serialization.json.Json
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class VideoPlayerPreferenceMigrationTest {

    @Test
    fun `malformed legacy JSON is observable and leaves the original preference untouched`() {
        val preferences = mockk<SharedPreferences>()
        every { preferences.contains(LEGACY_SUBTITLE_CONFIG_KEY) } returns true
        every { preferences.getString(LEGACY_SUBTITLE_CONFIG_KEY, null) } returns "{malformed"
        var warningCount = 0

        val migrated = migrateSubtitlePreferences(
            preferences = preferences,
            json = Json,
            languageKey = "subtitle_languages",
            whitelistKey = "subtitle_whitelist",
            blacklistKey = "subtitle_blacklist",
        ) {
            warningCount++
        }

        assertFalse(migrated)
        assertEquals(1, warningCount)
        verify(exactly = 0) { preferences.edit() }
    }

    @Test
    fun `missing or empty legacy JSON is a quiet no-op`() {
        val missing = mockk<SharedPreferences>()
        every { missing.contains(LEGACY_SUBTITLE_CONFIG_KEY) } returns false
        var missingWarnings = 0

        assertFalse(
            migrateSubtitlePreferences(
                preferences = missing,
                json = Json,
                languageKey = "subtitle_languages",
                whitelistKey = "subtitle_whitelist",
                blacklistKey = "subtitle_blacklist",
            ) { missingWarnings++ },
        )
        assertEquals(0, missingWarnings)
        verify(exactly = 0) { missing.getString(any(), any()) }
        verify(exactly = 0) { missing.edit() }

        val empty = mockk<SharedPreferences>()
        every { empty.contains(LEGACY_SUBTITLE_CONFIG_KEY) } returns true
        every { empty.getString(LEGACY_SUBTITLE_CONFIG_KEY, null) } returns "  "
        var emptyWarnings = 0

        assertFalse(
            migrateSubtitlePreferences(
                preferences = empty,
                json = Json,
                languageKey = "subtitle_languages",
                whitelistKey = "subtitle_whitelist",
                blacklistKey = "subtitle_blacklist",
            ) { emptyWarnings++ },
        )
        assertEquals(0, emptyWarnings)
        verify(exactly = 0) { empty.edit() }
    }

    @Test
    fun `valid legacy JSON writes all three modern subtitle preferences`() {
        val preferences = mockk<SharedPreferences>()
        val editor = mockk<SharedPreferences.Editor>()
        every { preferences.contains(LEGACY_SUBTITLE_CONFIG_KEY) } returns true
        every { preferences.getString(LEGACY_SUBTITLE_CONFIG_KEY, null) } returns
            """{"lang":["en","ja"],"whitelist":["source-a"],"blacklist":["source-b"]}"""
        every { preferences.edit() } returns editor
        every { editor.putString(any(), any()) } returns editor
        every { editor.apply() } returns Unit
        var warningCount = 0

        assertTrue(
            migrateSubtitlePreferences(
                preferences = preferences,
                json = Json,
                languageKey = "subtitle_languages",
                whitelistKey = "subtitle_whitelist",
                blacklistKey = "subtitle_blacklist",
            ) { warningCount++ },
        )

        assertEquals(0, warningCount)
        verify { editor.putString("subtitle_languages", "en,ja") }
        verify { editor.putString("subtitle_whitelist", "source-a") }
        verify { editor.putString("subtitle_blacklist", "source-b") }
        verify(exactly = 1) { editor.apply() }
    }
}
