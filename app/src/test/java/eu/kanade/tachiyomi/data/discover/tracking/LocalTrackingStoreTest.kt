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
    fun `accepting remote conflict rebases other provider queues and conflicts`() {
        val selectedChange = PendingTrackerChange(
            id = "entry:1",
            entryId = "entry",
            trackerId = 1L,
            mediaType = "ANIME",
            progress = 12.0,
            status = "CURRENT",
            score = 8.0,
            startedAt = 1L,
            finishedAt = 0L,
        )
        val otherChange = selectedChange.copy(id = "entry:2", trackerId = 2L)
        val unrelatedChange = selectedChange.copy(id = "other:2", entryId = "other", trackerId = 2L)
        val selectedConflict = TrackerSyncConflict(
            id = "entry:1",
            entryId = "entry",
            trackerId = 1L,
            providerName = "Provider A",
            localProgress = 12.0,
            remoteProgress = 10.0,
            localScore = 8.0,
            remoteScore = 7.0,
            localStatus = "CURRENT",
            remoteStatus = "COMPLETED",
            localStartedAt = 1L,
            remoteStartedAt = 11L,
            localFinishedAt = 2L,
            remoteFinishedAt = 12L,
        )
        val otherConflict = selectedConflict.copy(
            id = "entry:2",
            trackerId = 2L,
            providerName = "Provider B",
            remoteProgress = 9.0,
        )

        val rebasedChanges = rebasePendingChangesForAcceptedRemote(
            listOf(selectedChange, otherChange, unrelatedChange),
            selectedConflict,
        )
        val rebasedConflicts = rebaseConflictsForAcceptedRemote(
            listOf(selectedConflict, otherConflict),
            selectedConflict,
        )

        assertEquals(
            listOf(
                otherChange.copy(
                    progress = 10.0,
                    status = "COMPLETED",
                    score = 7.0,
                    startedAt = 11L,
                    finishedAt = 12L,
                ),
                unrelatedChange,
            ),
            rebasedChanges,
        )
        assertEquals(
            listOf(
                otherConflict.copy(
                    localProgress = 10.0,
                    localScore = 7.0,
                    localStatus = "COMPLETED",
                    localStartedAt = 11L,
                    localFinishedAt = 12L,
                ),
            ),
            rebasedConflicts,
        )
    }

    @Test
    fun `edits made while provider sync is paused replace the queued revision`() {
        val provider = ProviderTrackingState(
            trackerId = 1L,
            providerName = "Provider",
            remoteId = 101L,
            syncEnabled = false,
        )
        val entry = LocalTrackerEntry(
            id = "entry",
            mediaType = "ANIME",
            title = "Example",
            providers = listOf(provider),
        )
        val updatedEntry = entry.copy(
            progress = 8.0,
            status = "CURRENT",
            score = 7.5,
            startedAt = 10L,
            finishedAt = 0L,
        )
        val staleChange = PendingTrackerChange(
            id = "entry:1",
            entryId = "entry",
            trackerId = 1L,
            mediaType = "ANIME",
            progress = 3.0,
            status = "PLANNING",
            score = 0.0,
            startedAt = 0L,
            finishedAt = 0L,
            createdAt = 1L,
        )

        val queued = coalescePendingTrackerChanges(
            pendingChanges = listOf(staleChange),
            entry = entry,
            updatedEntry = updatedEntry,
            targetTrackerIds = null,
            now = 2L,
        )

        assertEquals(
            listOf(
                staleChange.copy(
                    progress = 8.0,
                    status = "CURRENT",
                    score = 7.5,
                    startedAt = 10L,
                    finishedAt = 0L,
                    createdAt = 2L,
                ),
            ),
            queued,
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
