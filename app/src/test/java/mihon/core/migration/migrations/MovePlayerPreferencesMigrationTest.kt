package mihon.core.migration.migrations

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class MovePlayerPreferencesMigrationTest {

    @Test
    fun `legacy numeric player preferences convert only valid String values`() {
        assertEquals(12, legacyPlayerPreferenceInteger("12"))
        assertEquals(-1, legacyPlayerPreferenceInteger("-1"))
        assertNull(legacyPlayerPreferenceInteger("not-a-number"))
        assertNull(legacyPlayerPreferenceInteger(12))
        assertNull(legacyPlayerPreferenceInteger(null))
    }

    @Test
    fun `tracking queue conversion extracts the second colon-delimited field`() {
        assertEquals(12.5f, migratedTrackingQueuePosition("anime-id:12.5"))
        assertEquals(12.5f, migratedTrackingQueuePosition("anime-id:12.5:extra"))
    }

    @Test
    fun `tracking queue conversion rejects negative and non-finite positions`() {
        assertNull(migratedTrackingQueuePosition("anime-id:-1.0"))
        assertNull(migratedTrackingQueuePosition("anime-id:NaN"))
        assertNull(migratedTrackingQueuePosition("anime-id:Infinity"))
        assertNull(migratedTrackingQueuePosition("anime-id:-Infinity"))
    }

    @Test
    fun `tracking queue conversion skips malformed and already converted values`() {
        assertNull(migratedTrackingQueuePosition("anime-id"))
        assertNull(migratedTrackingQueuePosition("anime-id:not-a-number"))
        assertNull(migratedTrackingQueuePosition("anime-id:"))
        assertNull(migratedTrackingQueuePosition(12.5f))
        assertNull(migratedTrackingQueuePosition(12.5))
        assertNull(migratedTrackingQueuePosition(null))
    }
}
