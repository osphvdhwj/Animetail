package eu.kanade.tachiyomi.data.track.kitsu

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class KitsuDateHelperTest {
    @Test
    fun `parses an ISO timestamp to epoch milliseconds`() {
        assertEquals(1_682_936_130_000L, KitsuDateHelper.parse("2023-05-01T10:15:30Z"))
    }

    @Test
    fun `parses a date-only value at UTC midnight`() {
        assertEquals(1_682_899_200_000L, KitsuDateHelper.parse("2023-05-01"))
    }

    @Test
    fun `returns zero for missing or invalid dates`() {
        assertEquals(0L, KitsuDateHelper.parse(null))
        assertEquals(0L, KitsuDateHelper.parse("not-a-date"))
    }
}
