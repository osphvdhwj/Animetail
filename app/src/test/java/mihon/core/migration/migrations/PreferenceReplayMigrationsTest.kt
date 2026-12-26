package mihon.core.migration.migrations

import android.content.pm.ActivityInfo
import eu.kanade.tachiyomi.ui.player.PlayerOrientation
import eu.kanade.tachiyomi.ui.reader.setting.ReaderOrientation
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class PreferenceReplayMigrationsTest {

    @Test
    fun `sort direction migration does not append direction again on replay`() {
        val first = mergeSortDirectionValues(
            mangaSort = "LAST_READ",
            animeSort = "LATEST_EPISODE",
            legacyDirection = "DESCENDING",
        )

        assertEquals("LAST_READ,DESCENDING", first.first)
        assertEquals("LATEST_EPISODE,DESCENDING", first.second)
        assertEquals(first, mergeSortDirectionValues(first.first, first.second, null))
    }

    @Test
    fun `sort direction migration preserves a serialized direction when the legacy key is absent`() {
        assertEquals(
            "LAST_READ,DESCENDING" to "LATEST_EPISODE,DESCENDING",
            mergeSortDirectionValues("LAST_READ,DESCENDING", "LATEST_EPISODE", null),
        )
    }

    @Test
    fun `sort direction migration defaults only unconverted values to ascending`() {
        assertEquals(
            "LAST_READ,ASCENDING" to "LATEST_EPISODE,ASCENDING",
            mergeSortDirectionValues("LAST_READ", "LATEST_EPISODE", null),
        )
    }

    @Test
    fun `reader orientation legacy values retain their mapped flags`() {
        assertEquals(ReaderOrientation.FREE.flagValue, legacyReaderOrientationFlag(1))
        assertEquals(ReaderOrientation.PORTRAIT.flagValue, legacyReaderOrientationFlag(2))
        assertEquals(ReaderOrientation.LANDSCAPE.flagValue, legacyReaderOrientationFlag(3))
        assertEquals(ReaderOrientation.LOCKED_PORTRAIT.flagValue, legacyReaderOrientationFlag(4))
        assertEquals(ReaderOrientation.LOCKED_LANDSCAPE.flagValue, legacyReaderOrientationFlag(5))
        assertEquals(ReaderOrientation.FREE.flagValue, legacyReaderOrientationFlag(99))
    }

    @Test
    fun `chapter preference conversion preserves already migrated Long values`() {
        assertEquals(12L, migratedChapterPreferenceValue(12))
        assertEquals(12L, migratedChapterPreferenceValue(12L))
        assertNull(migratedChapterPreferenceValue(null))
        assertNull(migratedChapterPreferenceValue("12"))
    }

    @Test
    fun `player orientation migration maps every supported legacy value`() {
        assertEquals(PlayerOrientation.Free, legacyPlayerOrientation(ActivityInfo.SCREEN_ORIENTATION_FULL_SENSOR))
        assertEquals(PlayerOrientation.Portrait, legacyPlayerOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT))
        assertEquals(PlayerOrientation.ReversePortrait, legacyPlayerOrientation(ActivityInfo.SCREEN_ORIENTATION_REVERSE_PORTRAIT))
        assertEquals(PlayerOrientation.Landscape, legacyPlayerOrientation(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE))
        assertEquals(PlayerOrientation.ReverseLandscape, legacyPlayerOrientation(ActivityInfo.SCREEN_ORIENTATION_REVERSE_LANDSCAPE))
        assertEquals(PlayerOrientation.SensorPortrait, legacyPlayerOrientation(ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT))
        assertEquals(PlayerOrientation.SensorLandscape, legacyPlayerOrientation(ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE))
        assertEquals(PlayerOrientation.Free, legacyPlayerOrientation(-999))
    }
    @Test
    fun `sort direction migration converts Manga when Anime preference is absent`() {
        assertEquals(
            "LAST_READ,DESCENDING" to null,
            mergeSortDirectionValues("LAST_READ", null, "DESCENDING"),
        )
    }

    @Test
    fun `sort direction migration converts Anime when Manga preference is absent`() {
        assertEquals(
            null to "LATEST_EPISODE,ASCENDING",
            mergeSortDirectionValues(null, "LATEST_EPISODE", null),
        )
    }

    @Test
    fun `sort direction migration leaves both absent preferences absent`() {
        assertEquals(null to null, mergeSortDirectionValues(null, null, "DESCENDING"))
    }

    @Test
    fun `sort direction migration ignores an invalid legacy direction`() {
        assertEquals(
            "LAST_READ,ASCENDING" to "LATEST_EPISODE,ASCENDING",
            mergeSortDirectionValues("LAST_READ", "LATEST_EPISODE", "SIDEWAYS"),
        )
    }

    @Test
    fun `sort direction migration repairs an invalid serialized direction suffix`() {
        assertEquals(
            "LAST_READ,ASCENDING" to "LATEST_EPISODE,DESCENDING",
            mergeSortDirectionValues("LAST_READ,SIDEWAYS", "LATEST_EPISODE,DESCENDING", null),
        )
    }

}
