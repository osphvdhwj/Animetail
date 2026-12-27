package eu.kanade.tachiyomi.ui.discover

import eu.kanade.tachiyomi.data.discover.tracking.LocalTrackerEntry
import eu.kanade.tachiyomi.data.discover.tracking.ProviderTrackingState
import eu.kanade.tachiyomi.data.track.TrackerManager
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Test

class TrackerHomeFeedTest {
    @Test
    fun `in progress remains alphabetical regardless of sync time`() {
        val feed = buildProviderHomeFeed(
            TrackerManager.ANILIST,
            listOf(
                linked("Zulu", "CURRENT", modifiedAt = 10L, lastSyncedAt = 900L),
                linked("Alpha", "CURRENT", modifiedAt = 20L, lastSyncedAt = 1L),
            ),
        )

        assertEquals(listOf("Alpha", "Zulu"), feed.inProgress.map { it.first.title })
    }

    @Test
    fun `recently changed follows local modification time not provider sync time`() {
        val feed = buildProviderHomeFeed(
            TrackerManager.ANILIST,
            listOf(
                linked("Old local edit", "CURRENT", modifiedAt = 10L, lastSyncedAt = 900L),
                linked("New local edit", "CURRENT", modifiedAt = 20L, lastSyncedAt = 1L),
            ),
        )

        assertEquals(
            listOf("New local edit", "Old local edit"),
            feed.recentlyChanged.map { it.first.title },
        )
    }

    @Test
    fun `recently completed excludes entries without completed provider status`() {
        val feed = buildProviderHomeFeed(
            TrackerManager.ANILIST,
            listOf(
                linked("Finished", "COMPLETED", modifiedAt = 1L, lastSyncedAt = 1L, finishedAt = 500L),
                linked("Still watching", "CURRENT", modifiedAt = 2L, lastSyncedAt = 2L, finishedAt = 900L),
            ),
        )

        assertEquals(listOf("Finished"), feed.recentlyCompleted.map { it.first.title })
    }

    @Test
    fun `top rated uses provider score and alphabetical tie break`() {
        val feed = buildProviderHomeFeed(
            TrackerManager.ANILIST,
            listOf(
                linked("Zulu", "COMPLETED", modifiedAt = 1L, lastSyncedAt = 1L, score = 9.0),
                linked("Alpha", "COMPLETED", modifiedAt = 1L, lastSyncedAt = 1L, score = 9.0),
                linked("Middle", "COMPLETED", modifiedAt = 1L, lastSyncedAt = 1L, score = 8.0),
            ),
        )

        assertEquals(
            listOf("Alpha", "Zulu", "Middle"),
            feed.topRated.map { it.first.title },
        )
    }

    @Test
    fun `top rated excludes zero and negative scores`() {
        val feed = buildProviderHomeFeed(
            TrackerManager.ANILIST,
            listOf(
                linked("Positive", "COMPLETED", modifiedAt = 1L, lastSyncedAt = 1L, score = 7.0),
                linked("Unscored", "COMPLETED", modifiedAt = 2L, lastSyncedAt = 2L, score = 0.0),
                linked("Invalid", "COMPLETED", modifiedAt = 3L, lastSyncedAt = 3L, score = -1.0),
            ),
        )

        assertEquals(listOf("Positive"), feed.topRated.map { it.first.title })
    }

    @Test
    fun `recently completed orders by finish time and ignores missing finish dates`() {
        val feed = buildProviderHomeFeed(
            TrackerManager.ANILIST,
            listOf(
                linked("Older finish", "COMPLETED", modifiedAt = 10L, lastSyncedAt = 10L, finishedAt = 100L),
                linked("Newest finish", "COMPLETED", modifiedAt = 1L, lastSyncedAt = 1L, finishedAt = 300L),
                linked("No finish date", "COMPLETED", modifiedAt = 20L, lastSyncedAt = 20L, finishedAt = 0L),
            ),
        )

        assertEquals(
            listOf("Newest finish", "Older finish"),
            feed.recentlyCompleted.map { it.first.title },
        )
    }

    private fun linked(
        title: String,
        status: String,
        modifiedAt: Long,
        lastSyncedAt: Long,
        score: Double = 0.0,
        finishedAt: Long = 0L,
    ): Pair<LocalTrackerEntry, ProviderTrackingState> {
        val trackerId = TrackerManager.ANILIST
        return LocalTrackerEntry(
            id = title,
            mediaType = "ANIME",
            title = title,
            modifiedAt = modifiedAt,
        ) to ProviderTrackingState(
            trackerId = trackerId,
            providerName = "AniList",
            remoteId = title.hashCode().toLong(),
            status = status,
            score = score,
            finishedAt = finishedAt,
            lastSyncedAt = lastSyncedAt,
        )
    }
}

    @Test
    fun `best effort tracker calls rethrow coroutine cancellation`() {
        val cancellation = CancellationException("superseded search")
        assertThrows(CancellationException::class.java) {
            runBlocking {
                runCatchingTrackerCall<List<String>> { throw cancellation }
            }
        }
    }

    @Test
    fun `best effort tracker calls return ordinary provider failures`() {
        val result = runBlocking {
            runCatchingTrackerCall<List<String>> { throw IllegalStateException("offline") }
        }
        assertTrue(result.isFailure)
    }

    @Test
    fun `tracker Result fallback rethrows cancellation failures`() {
        val cancellation = CancellationException("superseded request")
        val result = Result.failure<List<String>>(cancellation)
        assertThrows(CancellationException::class.java) {
            result.getOrElseRethrowingCancellation { emptyList() }
        }
    }

