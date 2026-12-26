package eu.kanade.tachiyomi.data.discover.tracking

import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test

class LocalTrackingStoreTest {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        explicitNulls = false
    }

    @Test
    fun `missing snapshot starts with an empty library`() {
        val snapshot = decodeTrackerSnapshot(
            fileExists = false,
            readBytes = { error("A missing snapshot must not be read.") },
            json = json,
        )

        assertEquals(emptyList<LocalTrackerEntry>(), snapshot.entries)
        assertEquals(emptyList<PendingTrackerChange>(), snapshot.pendingChanges)
        assertEquals(emptyList<TrackerSyncHistoryItem>(), snapshot.syncHistory)
    }

    @Test
    fun `corrupt snapshot is surfaced instead of silently replacing user data`() {
        assertThrows(SerializationException::class.java) {
            decodeTrackerSnapshot(
                fileExists = true,
                readBytes = { "{".encodeToByteArray() },
                json = json,
            )
        }
    }

    @Test
    fun `provider entry identity falls back to local IDs when remote IDs are absent`() {
        val first = makeProviderTrackerEntryId("ANIME", trackerId = 1L, remoteId = 0L, localId = 11L)
        val second = makeProviderTrackerEntryId("ANIME", trackerId = 1L, remoteId = 0L, localId = 22L)

        assertNotEquals(first, second)
        assertEquals(
            first,
            makeProviderTrackerEntryId("ANIME", trackerId = 1L, remoteId = 0L, localId = 11L),
        )
    }

    @Test
    fun `provider entry identity uses remote IDs rather than shared titles`() {
        val first = makeProviderTrackerEntryId("ANIME", trackerId = 1L, remoteId = 101L)
        val second = makeProviderTrackerEntryId("ANIME", trackerId = 1L, remoteId = 202L)

        assertNotEquals(first, second)
        assertEquals(first, makeProviderTrackerEntryId("ANIME", trackerId = 1L, remoteId = 101L))
    }
}
