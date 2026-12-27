package eu.kanade.tachiyomi.data.discover.tracking

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.delay
import kotlinx.coroutines.yield
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test

class TrackerLibraryCoordinatorTest {

    private val queuedChange = PendingTrackerChange(
        id = "entry:1",
        entryId = "entry",
        trackerId = 1L,
        mediaType = "ANIME",
        progress = 8.0,
        status = "CURRENT",
        score = 7.5,
        startedAt = 10L,
        finishedAt = 0L,
        createdAt = 100L,
        attempts = 3,
        lastError = "Temporary API error",
        nextAttemptAt = 5_000L,
    )

    @Test
    fun `provider import fallback rethrows cancellation failures`() {
        val cancellation = kotlinx.coroutines.CancellationException("import cancelled")

        val thrown = assertThrows(kotlinx.coroutines.CancellationException::class.java) {
            Result.failure<List<String>>(cancellation).getOrElseRethrowingTrackerCancellation {
                emptyList()
            }
        }

        assertEquals(cancellation, thrown)
    }

    @Test
    fun `provider import fallback retains ordinary best effort behavior`() {
        val result = Result.failure<List<String>>(IllegalStateException("provider unavailable"))
            .getOrElseRethrowingTrackerCancellation { emptyList() }

        assertTrue(result.isEmpty())
    }

    @Test
    fun `linked tracker detail reads rethrow cancellation`() = runTest {
        val cancellation = kotlinx.coroutines.CancellationException("detail read cancelled")
        val thrown = try {
            fetchTrackerDetailsOrNull<String> { throw cancellation }
            null
        } catch (error: kotlinx.coroutines.CancellationException) {
            error
        }

        assertEquals(cancellation, thrown)
    }

    @Test
    fun `linked tracker detail reads keep ordinary failures best effort`() = runTest {
        val result = fetchTrackerDetailsOrNull<String> {
            throw IllegalStateException("adapter detail unavailable")
        }

        assertNull(result)
    }

    @Test
    fun `linked tracker detail reads keep adapter stub errors best effort`() = runTest {
        val result = fetchTrackerDetailsOrNull<String> {
            throw NotImplementedError("adapter detail is not implemented")
        }

        assertNull(result)
    }

    @Test
    fun `account imports share one process wide critical section`() = runTest {
        var activeImports = 0
        var maximumConcurrentImports = 0

        coroutineScope {
            (1..3).map {
                async {
                    withTrackerImportLock {
                        activeImports++
                        maximumConcurrentImports = maxOf(maximumConcurrentImports, activeImports)
                        delay(10)
                        activeImports--
                    }
                }
            }.awaitAll()
        }

        assertEquals(1, maximumConcurrentImports)
    }

    @Test
    fun `account import and sync batches share one critical section`() = runTest {
        val importEntered = CompletableDeferred<Unit>()
        val releaseImport = CompletableDeferred<Unit>()
        var syncEntered = false

        val importing = async {
            withTrackerImportLock {
                importEntered.complete(Unit)
                releaseImport.await()
            }
        }
        importEntered.await()

        val syncing = async {
            withTrackerSyncLock {
                syncEntered = true
            }
        }
        yield()
        assertFalse(syncEntered)

        releaseImport.complete(Unit)
        importing.await()
        syncing.await()
        assertTrue(syncEntered)
    }

    @Test
    fun `paused provider keeps queued change without scheduling a retry deadline`() {
        val eligibility = trackerSyncEligibility(
            change = queuedChange,
            providerSyncEnabled = false,
            accountConnected = null,
            now = 10_000L,
        )

        assertEquals(TrackerSyncBlockReason.PAUSED, eligibility.reason)
        assertFalse(eligibility.shouldMarkDisconnected)
        assertFalse(eligibility.shouldResumeDeferred)
        assertEquals(5_000L, queuedChange.nextAttemptAt)
    }

    @Test
    fun `disconnected provider defers only when the existing deadline is due`() {
        val due = trackerSyncEligibility(
            change = queuedChange.copy(nextAttemptAt = 0L),
            providerSyncEnabled = true,
            accountConnected = false,
            now = 10_000L,
        )
        val alreadyDeferred = trackerSyncEligibility(
            change = queuedChange.copy(nextAttemptAt = 20_000L),
            providerSyncEnabled = true,
            accountConnected = false,
            now = 10_000L,
        )

        assertEquals(TrackerSyncBlockReason.DISCONNECTED, due.reason)
        assertTrue(due.shouldMarkDisconnected)
        assertEquals(TrackerSyncBlockReason.DISCONNECTED, alreadyDeferred.reason)
        assertFalse(alreadyDeferred.shouldMarkDisconnected)
    }

    @Test
    fun `reconnected account resumes its disconnect-deferred change immediately`() {
        val eligibility = trackerSyncEligibility(
            change = queuedChange.copy(
                lastError = "Trakt is disconnected. Reconnect the account to resume sync.",
                nextAttemptAt = 50_000L,
            ),
            providerSyncEnabled = true,
            accountConnected = true,
            now = 10_000L,
        )

        assertEquals(TrackerSyncBlockReason.READY, eligibility.reason)
        assertTrue(eligibility.shouldResumeDeferred)
    }

    @Test
    fun `transient retry deadline blocks sync without changing its timestamp`() {
        val change = queuedChange.copy(nextAttemptAt = 20_000L)
        val eligibility = trackerSyncEligibility(
            change = change,
            providerSyncEnabled = true,
            accountConnected = true,
            now = 10_000L,
        )

        assertEquals(TrackerSyncBlockReason.BACKOFF, eligibility.reason)
        assertFalse(eligibility.shouldResumeDeferred)
        assertEquals(20_000L, change.nextAttemptAt)
    }

    @Test
    fun `worker retries transient failures and backoff but not paused or disconnected queues alone`() {
        assertFalse(shouldRetryTrackerSync(TrackerSyncReport(waiting = 2, paused = 1, disconnected = 1)))
        assertTrue(shouldRetryTrackerSync(TrackerSyncReport(waiting = 2, paused = 1)))
        assertTrue(shouldRetryTrackerSync(TrackerSyncReport(retryableFailed = 1)))
    }

    @Test
    fun `sync queue retains paused and disconnected changes but omits permanent failures`() {
        val paused = queuedChange.copy(id = "paused:1", entryId = "paused", createdAt = 1L)
        val disconnected = queuedChange.copy(id = "disconnected:1", entryId = "disconnected", createdAt = 2L)
        val permanent = queuedChange.copy(
            id = "permanent:1",
            entryId = "permanent",
            permanentFailure = true,
            createdAt = 3L,
        )

        assertEquals(
            listOf(paused, disconnected),
            pendingTrackerChangesForSync(listOf(permanent, disconnected, paused)),
        )
    }

    @Test
    fun `permanent failure requeue resets only the selected failed change`() {
        val permanent = queuedChange.copy(
            attempts = 7,
            lastError = "Unsupported provider operation",
            nextAttemptAt = Long.MAX_VALUE,
            permanentFailure = true,
        )
        val other = queuedChange.copy(id = "other:1", entryId = "other")
        val requeued = requeuePermanentTrackerChange(listOf(permanent, other), permanent.id, now = 99L)

        assertEquals(
            permanent.copy(
                attempts = 0,
                lastError = null,
                nextAttemptAt = 0L,
                permanentFailure = false,
                createdAt = 99L,
            ),
            requeued.first(),
        )
        assertEquals(other, requeued.last())
    }

    @Test
    fun `remote progress divergence from a successful baseline creates a conflict`() {
        val previous = previousProvider()
        val incoming = previous.copy(progress = 7.0)
        val conflict = detectTrackerSyncConflict(
            existingEntryId = "entry",
            remoteStatus = "CURRENT",
            incomingProvider = incoming,
            previousProvider = previous,
            pendingChange = queuedChange.copy(progress = 6.0),
        )

        assertEquals("entry:1", conflict?.id)
        assertEquals(6.0, conflict?.localProgress)
        assertEquals(7.0, conflict?.remoteProgress)
    }

    @Test
    fun `remote start and finish date divergence creates a conflict`() {
        val previous = previousProvider().copy(startedAt = 100L, finishedAt = 200L)
        val incoming = previous.copy(startedAt = 150L, finishedAt = 250L)
        val conflict = detectTrackerSyncConflict(
            existingEntryId = "entry",
            remoteStatus = "CURRENT",
            incomingProvider = incoming,
            previousProvider = previous,
            pendingChange = queuedChange.copy(startedAt = 120L, finishedAt = 220L),
        )

        assertEquals(120L, conflict?.localStartedAt)
        assertEquals(150L, conflict?.remoteStartedAt)
        assertEquals(220L, conflict?.localFinishedAt)
        assertEquals(250L, conflict?.remoteFinishedAt)
    }

    @Test
    fun `start and finish dates independently create conflicts`() {
        val previous = previousProvider().copy(startedAt = 100L, finishedAt = 200L)
        val pending = queuedChange.copy(startedAt = 120L, finishedAt = 220L)

        val startOnly = detectTrackerSyncConflict(
            existingEntryId = "entry",
            remoteStatus = "CURRENT",
            incomingProvider = previous.copy(startedAt = 150L),
            previousProvider = previous,
            pendingChange = pending,
        )
        val finishOnly = detectTrackerSyncConflict(
            existingEntryId = "entry",
            remoteStatus = "CURRENT",
            incomingProvider = previous.copy(finishedAt = 250L),
            previousProvider = previous,
            pendingChange = pending,
        )

        assertEquals(150L, startOnly?.remoteStartedAt)
        assertEquals(250L, finishOnly?.remoteFinishedAt)
    }

    @Test
    fun `remote dates matching pending edit or baseline resolve date-only conflict`() {
        val previous = previousProvider().copy(startedAt = 100L, finishedAt = 200L)
        val pending = queuedChange.copy(startedAt = 120L, finishedAt = 220L)

        assertTrue(
            remoteTrackerStateResolvesConflict(
                incomingProvider = previous.copy(startedAt = 120L, finishedAt = 220L),
                previousProvider = previous,
                pendingChange = pending,
                remoteStatus = "CURRENT",
            ),
        )
        assertTrue(
            remoteTrackerStateResolvesConflict(
                incomingProvider = previous,
                previousProvider = previous,
                pendingChange = pending,
                remoteStatus = "CURRENT",
            ),
        )
        assertFalse(
            remoteTrackerStateResolvesConflict(
                incomingProvider = previous.copy(startedAt = 150L, finishedAt = 220L),
                previousProvider = previous,
                pendingChange = pending,
                remoteStatus = "CURRENT",
            ),
        )
        assertFalse(
            remoteTrackerStateResolvesConflict(
                incomingProvider = previous.copy(startedAt = 120L, finishedAt = 250L),
                previousProvider = previous,
                pendingChange = pending,
                remoteStatus = "CURRENT",
            ),
        )
    }

    @Test
    fun `remote state matching the pending edit does not create a conflict`() {
        val previous = previousProvider()
        val conflict = detectTrackerSyncConflict(
            existingEntryId = "entry",
            remoteStatus = "CURRENT",
            incomingProvider = previous.copy(progress = 8.0, score = 7.5),
            previousProvider = previous,
            pendingChange = queuedChange,
        )

        assertNull(conflict)
    }

    @Test
    fun `remote status divergence creates a conflict only against a known normalized baseline`() {
        val previous = previousProvider()
        val conflict = detectTrackerSyncConflict(
            existingEntryId = "entry",
            remoteStatus = "COMPLETED",
            incomingProvider = previous,
            previousProvider = previous,
            pendingChange = queuedChange.copy(status = "CURRENT"),
        )
        val withoutBaseline = detectTrackerSyncConflict(
            existingEntryId = "entry",
            remoteStatus = "COMPLETED",
            incomingProvider = previous,
            previousProvider = previous.copy(lastSyncedAt = 0L),
            pendingChange = queuedChange.copy(status = "CURRENT"),
        )

        assertEquals("COMPLETED", conflict?.remoteStatus)
        assertNull(withoutBaseline)
    }

    @Test
    fun `remote matching pending edit or returning to baseline resolves a conflict`() {
        val previous = previousProvider()
        val pending = queuedChange.copy(progress = 8.0, score = 7.5, status = "CURRENT")

        assertTrue(
            remoteTrackerStateResolvesConflict(
                incomingProvider = previous.copy(progress = 8.0, score = 7.5),
                previousProvider = previous,
                pendingChange = pending,
                remoteStatus = "CURRENT",
            ),
        )
        assertTrue(
            remoteTrackerStateResolvesConflict(
                incomingProvider = previous,
                previousProvider = previous,
                pendingChange = pending,
                remoteStatus = "CURRENT",
            ),
        )
        assertFalse(
            remoteTrackerStateResolvesConflict(
                incomingProvider = previous.copy(progress = 7.0),
                previousProvider = previous,
                pendingChange = pending,
                remoteStatus = "CURRENT",
            ),
        )
    }

    @Test
    fun `linked Anime status resolver maps every supported normalized state`() {
        val supported = listOf(1L, 2L, 3L, 4L, 5L, 6L)
        val cases = listOf(
            "CURRENT" to 2L,
            "WATCHING" to 2L,
            "COMPLETED" to 3L,
            "REPEATING" to 4L,
            "REWATCHING" to 4L,
            "PLANNING" to 1L,
            "PAUSED" to 5L,
            "DROPPED" to 6L,
        )

        cases.forEach { (status, expected) ->
            assertEquals(
                expected,
                linkedTrackerNativeStatus(
                    mediaType = "ANIME",
                    normalizedStatus = status,
                    providerName = "Anime provider",
                    activeStatus = 2L,
                    completionStatus = 3L,
                    repeatingStatus = 4L,
                    planningStatus = 1L,
                    pausedStatus = 5L,
                    droppedStatus = 6L,
                    availableStatuses = supported,
                ),
                status,
            )
        }
    }

    @Test
    fun `linked Manga status resolver maps every supported normalized state`() {
        val supported = listOf(1L, 2L, 3L, 4L, 5L, 6L)
        val cases = listOf(
            "CURRENT" to 2L,
            "READING" to 2L,
            "COMPLETED" to 3L,
            "REPEATING" to 4L,
            "REREADING" to 4L,
            "PLANNING" to 1L,
            "PAUSED" to 5L,
            "DROPPED" to 6L,
        )

        cases.forEach { (status, expected) ->
            assertEquals(
                expected,
                linkedTrackerNativeStatus(
                    mediaType = "MANGA",
                    normalizedStatus = status,
                    providerName = "Manga provider",
                    activeStatus = 2L,
                    completionStatus = 3L,
                    repeatingStatus = 4L,
                    planningStatus = 1L,
                    pausedStatus = 5L,
                    droppedStatus = 6L,
                    availableStatuses = supported,
                ),
                status,
            )
        }
    }

    @Test
    fun `linked tracker rejects unsupported or unlisted normalized statuses permanently`() {
        val supported = listOf(1L, 2L, 3L)

        listOf("PLANNING", "PAUSED", "DROPPED", "REPEATING", "UNKNOWN").forEach { status ->
            assertThrows(UnsupportedOperationException::class.java) {
                linkedTrackerNativeStatus(
                    mediaType = "MANGA",
                    normalizedStatus = status,
                    providerName = "Read-only provider",
                    activeStatus = 2L,
                    completionStatus = 3L,
                    repeatingStatus = -1L,
                    planningStatus = null,
                    pausedStatus = null,
                    droppedStatus = null,
                    availableStatuses = supported,
                )
            }
        }
        assertThrows(UnsupportedOperationException::class.java) {
            linkedTrackerNativeStatus(
                mediaType = "ANIME",
                normalizedStatus = "PLANNING",
                providerName = "Provider with incomplete status list",
                activeStatus = 2L,
                completionStatus = 3L,
                repeatingStatus = -1L,
                planningStatus = 9L,
                pausedStatus = null,
                droppedStatus = null,
                availableStatuses = supported,
            )
        }
    }

    @Test
    fun `linked tracker provider capability matrix accepts only native statuses`() {
        data class ProviderCase(
            val name: String,
            val mediaType: String,
            val active: Long,
            val completed: Long,
            val repeating: Long,
            val planning: Long?,
            val paused: Long?,
            val dropped: Long?,
            val available: List<Long>,
            val expected: Map<String, Long>,
        )

        val providers = listOf(
            ProviderCase(
                name = "Jellyfin",
                mediaType = "ANIME",
                active = eu.kanade.tachiyomi.data.track.jellyfin.Jellyfin.WATCHING,
                completed = eu.kanade.tachiyomi.data.track.jellyfin.Jellyfin.COMPLETED,
                repeating = -1L,
                planning = eu.kanade.tachiyomi.data.track.jellyfin.Jellyfin.UNSEEN,
                paused = null,
                dropped = null,
                available = listOf(
                    eu.kanade.tachiyomi.data.track.jellyfin.Jellyfin.UNSEEN,
                    eu.kanade.tachiyomi.data.track.jellyfin.Jellyfin.WATCHING,
                    eu.kanade.tachiyomi.data.track.jellyfin.Jellyfin.COMPLETED,
                ),
                expected = mapOf(
                    "CURRENT" to eu.kanade.tachiyomi.data.track.jellyfin.Jellyfin.WATCHING,
                    "COMPLETED" to eu.kanade.tachiyomi.data.track.jellyfin.Jellyfin.COMPLETED,
                    "PLANNING" to eu.kanade.tachiyomi.data.track.jellyfin.Jellyfin.UNSEEN,
                ),
            ),
            ProviderCase(
                name = "TMDB",
                mediaType = "ANIME",
                active = eu.kanade.tachiyomi.data.track.tmdb.Tmdb.WATCHING,
                completed = eu.kanade.tachiyomi.data.track.tmdb.Tmdb.COMPLETED,
                repeating = eu.kanade.tachiyomi.data.track.tmdb.Tmdb.REWATCHING,
                planning = eu.kanade.tachiyomi.data.track.tmdb.Tmdb.PLAN_TO_WATCH,
                paused = eu.kanade.tachiyomi.data.track.tmdb.Tmdb.ON_HOLD,
                dropped = eu.kanade.tachiyomi.data.track.tmdb.Tmdb.DROPPED,
                available = listOf(
                    eu.kanade.tachiyomi.data.track.tmdb.Tmdb.WATCHING,
                    eu.kanade.tachiyomi.data.track.tmdb.Tmdb.PLAN_TO_WATCH,
                    eu.kanade.tachiyomi.data.track.tmdb.Tmdb.COMPLETED,
                ),
                expected = mapOf(
                    "CURRENT" to eu.kanade.tachiyomi.data.track.tmdb.Tmdb.WATCHING,
                    "COMPLETED" to eu.kanade.tachiyomi.data.track.tmdb.Tmdb.COMPLETED,
                    "PLANNING" to eu.kanade.tachiyomi.data.track.tmdb.Tmdb.PLAN_TO_WATCH,
                ),
            ),
            ProviderCase(
                name = "Comick Anime",
                mediaType = "ANIME",
                active = eu.kanade.tachiyomi.data.track.comick.Comick.WATCHING,
                completed = eu.kanade.tachiyomi.data.track.comick.Comick.COMPLETED,
                repeating = -1L,
                planning = eu.kanade.tachiyomi.data.track.comick.Comick.PLAN_TO_WATCH,
                paused = eu.kanade.tachiyomi.data.track.comick.Comick.ON_HOLD,
                dropped = eu.kanade.tachiyomi.data.track.comick.Comick.DROPPED,
                available = listOf(
                    eu.kanade.tachiyomi.data.track.comick.Comick.WATCHING,
                    eu.kanade.tachiyomi.data.track.comick.Comick.COMPLETED,
                    eu.kanade.tachiyomi.data.track.comick.Comick.ON_HOLD,
                    eu.kanade.tachiyomi.data.track.comick.Comick.DROPPED,
                    eu.kanade.tachiyomi.data.track.comick.Comick.PLAN_TO_WATCH,
                ),
                expected = mapOf(
                    "CURRENT" to eu.kanade.tachiyomi.data.track.comick.Comick.WATCHING,
                    "COMPLETED" to eu.kanade.tachiyomi.data.track.comick.Comick.COMPLETED,
                    "PLANNING" to eu.kanade.tachiyomi.data.track.comick.Comick.PLAN_TO_WATCH,
                    "PAUSED" to eu.kanade.tachiyomi.data.track.comick.Comick.ON_HOLD,
                    "DROPPED" to eu.kanade.tachiyomi.data.track.comick.Comick.DROPPED,
                ),
            ),
            ProviderCase(
                name = "Kavita",
                mediaType = "MANGA",
                active = eu.kanade.tachiyomi.data.track.kavita.Kavita.READING,
                completed = eu.kanade.tachiyomi.data.track.kavita.Kavita.COMPLETED,
                repeating = -1L,
                planning = eu.kanade.tachiyomi.data.track.kavita.Kavita.UNREAD,
                paused = null,
                dropped = null,
                available = listOf(
                    eu.kanade.tachiyomi.data.track.kavita.Kavita.UNREAD,
                    eu.kanade.tachiyomi.data.track.kavita.Kavita.READING,
                    eu.kanade.tachiyomi.data.track.kavita.Kavita.COMPLETED,
                ),
                expected = mapOf(
                    "CURRENT" to eu.kanade.tachiyomi.data.track.kavita.Kavita.READING,
                    "COMPLETED" to eu.kanade.tachiyomi.data.track.kavita.Kavita.COMPLETED,
                    "PLANNING" to eu.kanade.tachiyomi.data.track.kavita.Kavita.UNREAD,
                ),
            ),
            ProviderCase(
                name = "Komga",
                mediaType = "MANGA",
                active = eu.kanade.tachiyomi.data.track.komga.Komga.READING,
                completed = eu.kanade.tachiyomi.data.track.komga.Komga.COMPLETED,
                repeating = -1L,
                planning = eu.kanade.tachiyomi.data.track.komga.Komga.UNREAD,
                paused = null,
                dropped = null,
                available = listOf(
                    eu.kanade.tachiyomi.data.track.komga.Komga.UNREAD,
                    eu.kanade.tachiyomi.data.track.komga.Komga.READING,
                    eu.kanade.tachiyomi.data.track.komga.Komga.COMPLETED,
                ),
                expected = mapOf(
                    "CURRENT" to eu.kanade.tachiyomi.data.track.komga.Komga.READING,
                    "COMPLETED" to eu.kanade.tachiyomi.data.track.komga.Komga.COMPLETED,
                    "PLANNING" to eu.kanade.tachiyomi.data.track.komga.Komga.UNREAD,
                ),
            ),
            ProviderCase(
                name = "Suwayomi",
                mediaType = "MANGA",
                active = eu.kanade.tachiyomi.data.track.suwayomi.Suwayomi.READING,
                completed = eu.kanade.tachiyomi.data.track.suwayomi.Suwayomi.COMPLETED,
                repeating = -1L,
                planning = eu.kanade.tachiyomi.data.track.suwayomi.Suwayomi.UNREAD,
                paused = null,
                dropped = null,
                available = listOf(
                    eu.kanade.tachiyomi.data.track.suwayomi.Suwayomi.UNREAD,
                    eu.kanade.tachiyomi.data.track.suwayomi.Suwayomi.READING,
                    eu.kanade.tachiyomi.data.track.suwayomi.Suwayomi.COMPLETED,
                ),
                expected = mapOf(
                    "CURRENT" to eu.kanade.tachiyomi.data.track.suwayomi.Suwayomi.READING,
                    "COMPLETED" to eu.kanade.tachiyomi.data.track.suwayomi.Suwayomi.COMPLETED,
                    "PLANNING" to eu.kanade.tachiyomi.data.track.suwayomi.Suwayomi.UNREAD,
                ),
            ),
            ProviderCase(
                name = "MangaUpdates",
                mediaType = "MANGA",
                active = eu.kanade.tachiyomi.data.track.mangaupdates.MangaUpdates.READING_LIST,
                completed = eu.kanade.tachiyomi.data.track.mangaupdates.MangaUpdates.COMPLETE_LIST,
                repeating = -1L,
                planning = eu.kanade.tachiyomi.data.track.mangaupdates.MangaUpdates.WISH_LIST,
                paused = eu.kanade.tachiyomi.data.track.mangaupdates.MangaUpdates.ON_HOLD_LIST,
                dropped = eu.kanade.tachiyomi.data.track.mangaupdates.MangaUpdates.UNFINISHED_LIST,
                available = listOf(
                    eu.kanade.tachiyomi.data.track.mangaupdates.MangaUpdates.READING_LIST,
                    eu.kanade.tachiyomi.data.track.mangaupdates.MangaUpdates.COMPLETE_LIST,
                    eu.kanade.tachiyomi.data.track.mangaupdates.MangaUpdates.ON_HOLD_LIST,
                    eu.kanade.tachiyomi.data.track.mangaupdates.MangaUpdates.UNFINISHED_LIST,
                    eu.kanade.tachiyomi.data.track.mangaupdates.MangaUpdates.WISH_LIST,
                ),
                expected = mapOf(
                    "CURRENT" to eu.kanade.tachiyomi.data.track.mangaupdates.MangaUpdates.READING_LIST,
                    "COMPLETED" to eu.kanade.tachiyomi.data.track.mangaupdates.MangaUpdates.COMPLETE_LIST,
                    "PLANNING" to eu.kanade.tachiyomi.data.track.mangaupdates.MangaUpdates.WISH_LIST,
                    "PAUSED" to eu.kanade.tachiyomi.data.track.mangaupdates.MangaUpdates.ON_HOLD_LIST,
                    "DROPPED" to eu.kanade.tachiyomi.data.track.mangaupdates.MangaUpdates.UNFINISHED_LIST,
                ),
            ),
            ProviderCase(
                name = "Comick Manga",
                mediaType = "MANGA",
                active = eu.kanade.tachiyomi.data.track.comick.Comick.READING,
                completed = eu.kanade.tachiyomi.data.track.comick.Comick.COMPLETED,
                repeating = -1L,
                planning = eu.kanade.tachiyomi.data.track.comick.Comick.PLAN_TO_READ,
                paused = eu.kanade.tachiyomi.data.track.comick.Comick.ON_HOLD,
                dropped = eu.kanade.tachiyomi.data.track.comick.Comick.DROPPED,
                available = listOf(
                    eu.kanade.tachiyomi.data.track.comick.Comick.READING,
                    eu.kanade.tachiyomi.data.track.comick.Comick.COMPLETED,
                    eu.kanade.tachiyomi.data.track.comick.Comick.ON_HOLD,
                    eu.kanade.tachiyomi.data.track.comick.Comick.DROPPED,
                    eu.kanade.tachiyomi.data.track.comick.Comick.PLAN_TO_READ,
                ),
                expected = mapOf(
                    "CURRENT" to eu.kanade.tachiyomi.data.track.comick.Comick.READING,
                    "COMPLETED" to eu.kanade.tachiyomi.data.track.comick.Comick.COMPLETED,
                    "PLANNING" to eu.kanade.tachiyomi.data.track.comick.Comick.PLAN_TO_READ,
                    "PAUSED" to eu.kanade.tachiyomi.data.track.comick.Comick.ON_HOLD,
                    "DROPPED" to eu.kanade.tachiyomi.data.track.comick.Comick.DROPPED,
                ),
            ),
        )

        providers.forEach { provider ->
            val statuses = listOf(
                "CURRENT",
                if (provider.mediaType == "ANIME") "WATCHING" else "READING",
                "COMPLETED",
                if (provider.mediaType == "ANIME") "REPEATING" else "REREADING",
                "PLANNING",
                "PAUSED",
                "DROPPED",
                "UNKNOWN",
            )
            statuses.forEach { normalized ->
                val expected = when (normalized) {
                    "WATCHING", "READING" -> provider.expected["CURRENT"]
                    else -> provider.expected[normalized]
                }
                if (expected == null) {
                    assertThrows(UnsupportedOperationException::class.java) {
                        linkedTrackerNativeStatus(
                            mediaType = provider.mediaType,
                            normalizedStatus = normalized,
                            providerName = provider.name,
                            activeStatus = provider.active,
                            completionStatus = provider.completed,
                            repeatingStatus = provider.repeating,
                            planningStatus = provider.planning,
                            pausedStatus = provider.paused,
                            droppedStatus = provider.dropped,
                            availableStatuses = provider.available,
                        )
                    }
                } else {
                    assertEquals(
                        expected,
                        linkedTrackerNativeStatus(
                            mediaType = provider.mediaType,
                            normalizedStatus = normalized,
                            providerName = provider.name,
                            activeStatus = provider.active,
                            completionStatus = provider.completed,
                            repeatingStatus = provider.repeating,
                            planningStatus = provider.planning,
                            pausedStatus = provider.paused,
                            droppedStatus = provider.dropped,
                            availableStatuses = provider.available,
                        ),
                        "${provider.name}: $normalized",
                    )
                }
            }
        }
    }

    @Test
    fun `Trakt watchlist import excludes items already present in watched history`() {
        data class TraktItem(val traktId: Long)

        val shows = listOf(TraktItem(10L), TraktItem(20L), TraktItem(30L))
        val movies = listOf(TraktItem(40L), TraktItem(50L))

        assertEquals(
            listOf(TraktItem(20L), TraktItem(30L)),
            filterUnwatchedTraktItems(shows, setOf(10L)) { it.traktId },
        )
        assertEquals(
            listOf(TraktItem(50L)),
            filterUnwatchedTraktItems(movies, setOf(40L)) { it.traktId },
        )
    }

    @Test
    fun `catalogue result is merged only after remote bind succeeds`() = runTest {
        val events = mutableListOf<String>()

        val result = bindThenMerge(
            bind = {
                events += "bind"
                "confirmed-provider-entry"
            },
            merge = { confirmed ->
                events += "merge:$confirmed"
            },
        )

        assertEquals("confirmed-provider-entry", result)
        assertEquals(listOf("bind", "merge:confirmed-provider-entry"), events)
    }

    @Test
    fun `failed remote bind never invokes local merge`() = runTest {
        var merged = false

        try {
            bindThenMerge<String>(
                bind = { throw IllegalStateException("provider rejected bind") },
                merge = { merged = true },
            )
        } catch (_: IllegalStateException) {
            // Expected: failed provider writes must not create a local success.
        }

        assertFalse(merged)
    }

    private fun previousProvider() = ProviderTrackingState(
        trackerId = 1L,
        providerName = "Provider",
        remoteId = 101L,
        progress = 5.0,
        score = 6.0,
        normalizedStatus = "CURRENT",
        lastSyncedAt = 1_000L,
    )
}
