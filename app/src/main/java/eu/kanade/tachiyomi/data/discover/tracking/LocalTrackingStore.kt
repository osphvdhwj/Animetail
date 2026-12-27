package eu.kanade.tachiyomi.data.discover.tracking

import android.content.Context
import android.util.AtomicFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.security.MessageDigest

/**
 * Durable, service-neutral tracking data. Provider-specific values live beside the
 * unified local values so a title can have different progress/status/score on each site.
 */
@Serializable
data class LocalTrackerSnapshot(
    val schemaVersion: Int = 1,
    val entries: List<LocalTrackerEntry> = emptyList(),
    val pendingChanges: List<PendingTrackerChange> = emptyList(),
    /** Bounded local audit trail of completed and failed provider writes. */
    val syncHistory: List<TrackerSyncHistoryItem> = emptyList(),
    /** Remote edits that diverged from an unsent local change after a known successful sync. */
    val syncConflicts: List<TrackerSyncConflict> = emptyList(),
    /** Opaque per-provider cursors for incremental account-library imports. */
    val providerCursors: Map<String, String> = emptyMap(),
    /** IDs observed during an in-progress full provider import, keyed by tracker ID. */
    val providerBootstrapIds: Map<String, List<Long>> = emptyMap(),
    val updatedAt: Long = System.currentTimeMillis(),
)

@Serializable
data class LocalTrackerEntry(
    val id: String,
    val mediaType: String,
    val title: String,
    val alternateTitles: List<String> = emptyList(),
    val coverUrl: String? = null,
    val description: String? = null,
    val totalUnits: Long = 0L,
    val progress: Double = 0.0,
    val status: String = "PLANNING",
    /** Unified score on a 0-10 scale; provider scores are stored separately. */
    val score: Double = 0.0,
    val startedAt: Long = 0L,
    val finishedAt: Long = 0L,
    val notes: String = "",
    val tags: List<String> = emptyList(),
    val providers: List<ProviderTrackingState> = emptyList(),
    val createdAt: Long = System.currentTimeMillis(),
    val modifiedAt: Long = System.currentTimeMillis(),
)

@Serializable
data class ProviderTrackingState(
    val trackerId: Long,
    val providerName: String,
    val remoteId: Long,
    val libraryId: Long? = null,
    val trackingUrl: String = "",
    val status: String = "",
    /** Service-neutral status captured at the last account import or successful write. */
    val normalizedStatus: String = "",
    val progress: Double = 0.0,
    val totalUnits: Long = 0L,
    /** Provider score normalized to 0-10 where possible. */
    val score: Double = 0.0,
    val startedAt: Long = 0L,
    val finishedAt: Long = 0L,
    val isPrivate: Boolean = false,
    val localAnimeId: Long? = null,
    val localMangaId: Long? = null,
    val syncEnabled: Boolean = true,
    val lastSyncedAt: Long = 0L,
)

@Serializable
data class TrackerSyncHistoryItem(
    val id: String,
    val entryId: String,
    val title: String,
    val trackerId: Long,
    val providerName: String,
    val mediaType: String,
    val progress: Double,
    val status: String,
    /** SUCCESS or FAILED. Deferred offline/account work is not recorded as a failure. */
    val outcome: String,
    val error: String? = null,
    val permanentFailure: Boolean = false,
    val occurredAt: Long = System.currentTimeMillis(),
)

@Serializable
data class TrackerSyncConflict(
    /** Stable per entry/provider key so repeated imports update rather than duplicate a conflict. */
    val id: String,
    val entryId: String,
    val trackerId: Long,
    val providerName: String,
    val localProgress: Double,
    val remoteProgress: Double,
    val localScore: Double,
    val remoteScore: Double,
    val localStatus: String = "",
    val remoteStatus: String = "",
    val localStartedAt: Long = 0L,
    val remoteStartedAt: Long = 0L,
    val localFinishedAt: Long = 0L,
    val remoteFinishedAt: Long = 0L,
    val detectedAt: Long = System.currentTimeMillis(),
)

@Serializable
data class PendingTrackerChange(
    /** Stable per entry/provider key. Newer edits replace older unsent edits. */
    val id: String,
    val entryId: String,
    val trackerId: Long,
    val mediaType: String,
    val progress: Double,
    val status: String,
    val score: Double,
    val startedAt: Long,
    val finishedAt: Long,
    val createdAt: Long = System.currentTimeMillis(),
    val attempts: Int = 0,
    val lastError: String? = null,
    val nextAttemptAt: Long = 0L,
    /** Non-retryable provider or data errors stay visible but do not trigger endless worker retries. */
    val permanentFailure: Boolean = false,
)

/**
 * Coalesces local edits for every selected provider, including paused providers.
 * Paused queues are retained by syncPending and must contain the newest local revision
 * when the user re-enables provider sync.
 */
internal fun coalescePendingTrackerChanges(
    pendingChanges: List<PendingTrackerChange>,
    entry: LocalTrackerEntry,
    updatedEntry: LocalTrackerEntry,
    targetTrackerIds: Set<Long>?,
    now: Long,
): List<PendingTrackerChange> {
    var queue = pendingChanges
    entry.providers
        .filter { targetTrackerIds == null || it.trackerId in targetTrackerIds }
        .forEach { provider ->
            val queueId = "${entry.id}:${provider.trackerId}"
            val next = PendingTrackerChange(
                id = queueId,
                entryId = entry.id,
                trackerId = provider.trackerId,
                mediaType = entry.mediaType,
                progress = updatedEntry.progress,
                status = updatedEntry.status,
                score = updatedEntry.score,
                startedAt = updatedEntry.startedAt,
                finishedAt = updatedEntry.finishedAt,
                createdAt = now,
            )
            queue = queue.filterNot { it.id == queueId } + next
        }
    return queue
}

internal fun detectTrackerSyncConflict(
    existingEntryId: String,
    remoteStatus: String,
    incomingProvider: ProviderTrackingState?,
    previousProvider: ProviderTrackingState?,
    pendingChange: PendingTrackerChange?,
): TrackerSyncConflict? {
    if (incomingProvider == null || previousProvider == null || previousProvider.lastSyncedAt <= 0L || pendingChange == null) {
        return null
    }
    val remoteProgressChanged =
        kotlin.math.abs(incomingProvider.progress - previousProvider.progress) > 0.0001
    val remoteScoreChanged =
        kotlin.math.abs(incomingProvider.score - previousProvider.score) > 0.0001
    val progressConflict = remoteProgressChanged &&
        kotlin.math.abs(incomingProvider.progress - pendingChange.progress) > 0.0001
    val scoreConflict = remoteScoreChanged &&
        kotlin.math.abs(incomingProvider.score - pendingChange.score) > 0.0001
    // Compare normalized snapshots only; provider-native status codes are deliberately not compared.
    val remoteStatusChanged = previousProvider.normalizedStatus.isNotBlank() &&
        remoteStatus.isNotBlank() &&
        remoteStatus != previousProvider.normalizedStatus
    val statusConflict = remoteStatusChanged && remoteStatus != pendingChange.status
    val startedAtConflict = incomingProvider.startedAt != previousProvider.startedAt &&
        incomingProvider.startedAt != pendingChange.startedAt
    val finishedAtConflict = incomingProvider.finishedAt != previousProvider.finishedAt &&
        incomingProvider.finishedAt != pendingChange.finishedAt
    if (!progressConflict && !scoreConflict && !statusConflict && !startedAtConflict && !finishedAtConflict) return null

    return TrackerSyncConflict(
        id = "$existingEntryId:${incomingProvider.trackerId}",
        entryId = existingEntryId,
        trackerId = incomingProvider.trackerId,
        providerName = incomingProvider.providerName,
        localProgress = pendingChange.progress,
        remoteProgress = incomingProvider.progress,
        localScore = pendingChange.score,
        remoteScore = incomingProvider.score,
        localStatus = pendingChange.status,
        remoteStatus = remoteStatus,
        localStartedAt = pendingChange.startedAt,
        remoteStartedAt = incomingProvider.startedAt,
        localFinishedAt = pendingChange.finishedAt,
        remoteFinishedAt = incomingProvider.finishedAt,
    )
}

internal fun remoteTrackerStateResolvesConflict(
    incomingProvider: ProviderTrackingState,
    previousProvider: ProviderTrackingState,
    pendingChange: PendingTrackerChange,
    remoteStatus: String,
): Boolean {
    val remoteMatchesPending =
        kotlin.math.abs(incomingProvider.progress - pendingChange.progress) <= 0.0001 &&
            kotlin.math.abs(incomingProvider.score - pendingChange.score) <= 0.0001 &&
            incomingProvider.startedAt == pendingChange.startedAt &&
            incomingProvider.finishedAt == pendingChange.finishedAt &&
            (remoteStatus.isBlank() || remoteStatus == pendingChange.status)
    val remoteReturnedToBaseline =
        kotlin.math.abs(incomingProvider.progress - previousProvider.progress) <= 0.0001 &&
            kotlin.math.abs(incomingProvider.score - previousProvider.score) <= 0.0001 &&
            incomingProvider.startedAt == previousProvider.startedAt &&
            incomingProvider.finishedAt == previousProvider.finishedAt &&
            (previousProvider.normalizedStatus.isBlank() || remoteStatus == previousProvider.normalizedStatus)
    return remoteMatchesPending || remoteReturnedToBaseline
}

internal fun requeuePermanentTrackerChange(
    pendingChanges: List<PendingTrackerChange>,
    changeId: String,
    now: Long,
): List<PendingTrackerChange> = pendingChanges.map { change ->
    if (change.id == changeId && change.permanentFailure) {
        change.copy(
            attempts = 0,
            lastError = null,
            nextAttemptAt = 0L,
            permanentFailure = false,
            createdAt = now,
        )
    } else {
        change
    }
}

internal fun pendingTrackerChangesForSync(
    pendingChanges: List<PendingTrackerChange>,
): List<PendingTrackerChange> = pendingChanges.filterNot { it.permanentFailure }.sortedBy { it.createdAt }

class LocalTrackingStore(context: Context) {
    private val atomicFile = AtomicFile(File(context.applicationContext.filesDir, "tracker_library_v1.json"))
    // ScreenModel and WorkManager create separate store objects; serialize all file access
    // through one process-wide lock to prevent concurrent AtomicFile writes.
    private val mutex = processMutex
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        explicitNulls = false
    }
    // Shared in-process so a WorkManager instance and the visible ScreenModel observe the same state.
    private val mutableSnapshot = processSnapshot
    val snapshot: StateFlow<LocalTrackerSnapshot> = mutableSnapshot.asStateFlow()

    // AtomicFile operations must never inherit Main from a ViewModel caller. Keep the
    // process-wide lock inside IO so every read-modify-write transaction stays serialized.
    private suspend fun <T> withIoLock(block: () -> T): T =
        withContext(Dispatchers.IO) {
            mutex.withLock { block() }
        }

    suspend fun refresh(): LocalTrackerSnapshot = withIoLock {
        readUnlocked().also { mutableSnapshot.value = it }
    }

    suspend fun mergeProviderEntries(incoming: List<LocalTrackerEntry>): LocalTrackerSnapshot =
        mutate { current ->
            var entries = current.entries
            var conflicts = current.syncConflicts
            incoming.forEach { remote ->
                val remoteProvider = remote.providers.firstOrNull()
                val normalized = normalizeTitle(remote.title)
                // A provider's remote ID is its authoritative identity. Never collapse two
                // different records from the same provider merely because their titles match.
                val localAnimeId = remoteProvider?.localAnimeId?.takeIf { it > 0L }
                val localMangaId = remoteProvider?.localMangaId?.takeIf { it > 0L }
                val exactProviderMatch = when {
                    remoteProvider == null -> -1
                    remoteProvider.remoteId > 0L -> entries.indexOfFirst { existing ->
                        existing.mediaType == remote.mediaType &&
                            existing.providers.any {
                                it.trackerId == remoteProvider.trackerId &&
                                    it.remoteId == remoteProvider.remoteId
                            }
                    }
                    remoteProvider != null && localAnimeId != null -> entries.indexOfFirst { existing ->
                        existing.mediaType == remote.mediaType &&
                            existing.providers.any {
                                it.trackerId == remoteProvider.trackerId &&
                                    it.localAnimeId == localAnimeId
                            }
                    }
                    remoteProvider != null && localMangaId != null -> entries.indexOfFirst { existing ->
                        existing.mediaType == remote.mediaType &&
                            existing.providers.any {
                                it.trackerId == remoteProvider.trackerId &&
                                    it.localMangaId == localMangaId
                            }
                    }
                    else -> -1
                }
                val titleMatches = if (exactProviderMatch >= 0 || normalized.isEmpty()) {
                    emptyList()
                } else {
                    entries.indices.filter { index ->
                        val existing = entries[index]
                        existing.mediaType == remote.mediaType &&
                            (normalizeTitle(existing.title) == normalized ||
                                existing.alternateTitles.any { normalizeTitle(it) == normalized }) &&
                            (remoteProvider == null ||
                                existing.providers.none { it.trackerId == remoteProvider.trackerId })
                    }
                }
                // Cross-provider title matching is useful for joining accounts, but only
                // when the title identifies exactly one candidate. Ambiguous matches remain
                // separate until a stronger media-ID mapping is available.
                val matchIndex = when {
                    exactProviderMatch >= 0 -> exactProviderMatch
                    titleMatches.size == 1 -> titleMatches.single()
                    else -> -1
                }

                if (matchIndex < 0) {
                    entries = entries + remote.copy(
                        id = remote.id.ifBlank { makeEntryId(remote.mediaType, remote.title, remoteProvider) },
                    )
                } else {
                    val existing = entries[matchIndex]
                    val incomingProvider = remoteProvider
                    val previousProvider = incomingProvider?.let { incoming ->
                        existing.providers.firstOrNull { it.trackerId == incoming.trackerId }
                    }
                    // A remote refresh owns provider data, but it must not reset local
                    // sync preferences or erase the last successful sync marker. Those
                    // fields describe Animetail's relationship with the account, not the
                    // provider's remote library record.
                    val pendingChange = incomingProvider?.let { incoming ->
                        current.pendingChanges.firstOrNull {
                            it.entryId == existing.id && it.trackerId == incoming.trackerId
                        }
                    }
                    val detectedConflict = detectTrackerSyncConflict(
                        existingEntryId = existing.id,
                        remoteStatus = remote.status,
                        incomingProvider = incomingProvider,
                        previousProvider = previousProvider,
                        pendingChange = pendingChange,
                    )
                    if (detectedConflict != null) {
                        conflicts = (conflicts.filterNot { it.id == detectedConflict.id } + detectedConflict)
                            .takeLast(MAX_SYNC_CONFLICTS)
                    } else if (
                        incomingProvider != null &&
                        previousProvider != null &&
                        pendingChange != null &&
                        remoteTrackerStateResolvesConflict(
                            incomingProvider = incomingProvider,
                            previousProvider = previousProvider,
                            pendingChange = pendingChange,
                            remoteStatus = remote.status,
                        )
                    ) {
                        conflicts = conflicts.filterNot {
                            it.entryId == existing.id && it.trackerId == incomingProvider.trackerId
                        }
                    }
                    val refreshedProvider = incomingProvider?.copy(
                        normalizedStatus = remote.status,
                        syncEnabled = previousProvider?.syncEnabled ?: incomingProvider.syncEnabled,
                        lastSyncedAt = previousProvider?.lastSyncedAt ?: incomingProvider.lastSyncedAt,
                    )
                    val mergedProviders = if (refreshedProvider == null) {
                        existing.providers
                    } else {
                        existing.providers.filterNot {
                            // One authenticated account is configured per tracker ID in TrackerManager.
                            // Replace that provider's link when its remote media ID changes instead of
                            // accumulating stale duplicate links for the same service.
                            it.trackerId == refreshedProvider.trackerId
                        } + refreshedProvider
                    }
                    val merged = existing.copy(
                        title = existing.title.ifBlank { remote.title },
                        alternateTitles = (existing.alternateTitles + remote.alternateTitles).distinct(),
                        coverUrl = remote.coverUrl ?: existing.coverUrl,
                        description = remote.description ?: existing.description,
                        totalUnits = maxOf(existing.totalUnits, remote.totalUnits),
                        providers = mergedProviders,
                        modifiedAt = System.currentTimeMillis(),
                    )
                    entries = entries.toMutableList().also { it[matchIndex] = merged }
                }
            }
            current.copy(
                entries = entries,
                syncConflicts = conflicts,
                updatedAt = System.currentTimeMillis(),
            )
        }

    /** Creates a standalone local entry. It works without a tracker account or internet. */
    suspend fun addLocalEntry(entry: LocalTrackerEntry): LocalTrackerSnapshot = mutate { current ->
        val id = entry.id.ifBlank {
            "local_${java.util.UUID.randomUUID()}"
        }
        val now = System.currentTimeMillis()
        val normalized = normalizeTitle(entry.title)
        val duplicateCandidates = if (normalized.isEmpty()) {
            emptyList()
        } else {
            current.entries.filter { existing ->
                existing.mediaType == entry.mediaType &&
                    (normalizeTitle(existing.title) == normalized ||
                        existing.alternateTitles.any { normalizeTitle(it) == normalized })
            }
        }
        // Alternate titles can identify an existing local title too. Merge only when
        // the match is unique; an ambiguous alias must never merge unrelated entries.
        val duplicate = duplicateCandidates.singleOrNull()
        if (duplicate != null) {
            current.copy(
                entries = current.entries.map {
                    if (it.id == duplicate.id) it.copy(
                        totalUnits = maxOf(it.totalUnits, entry.totalUnits),
                        coverUrl = entry.coverUrl ?: it.coverUrl,
                        description = entry.description ?: it.description,
                        alternateTitles = (it.alternateTitles + entry.alternateTitles).distinct(),
                        notes = entry.notes.ifBlank { it.notes },
                        tags = (it.tags + entry.tags).map { tag -> tag.trim() }.filter { tag -> tag.isNotEmpty() }.distinct(),
                        modifiedAt = now,
                    ) else it
                },
                updatedAt = now,
            )
        } else {
            current.copy(
                entries = current.entries + entry.copy(
                    id = id,
                    progress = entry.progress.takeIf { it.isFinite() }?.coerceAtLeast(0.0) ?: 0.0,
                    score = entry.score.takeIf { it.isFinite() }?.coerceIn(0.0, 10.0) ?: 0.0,
                    createdAt = now,
                    modifiedAt = now,
                ),
                updatedAt = now,
            )
        }
    }

    /** Saves the Tracker edit dialog as one atomic local-only update. */
    suspend fun updateLocalEntry(
        entryId: String,
        status: String,
        score: Double,
        notes: String,
        tags: List<String>,
    ): LocalTrackerSnapshot = mutate { current ->
        val now = System.currentTimeMillis()
        val safeScore = score.takeIf { it.isFinite() }?.coerceIn(0.0, 10.0)
        current.copy(
            entries = current.entries.map { entry ->
                if (entry.id != entryId) entry else entry.copy(
                    status = status.ifBlank { entry.status },
                    score = safeScore ?: entry.score,
                    notes = notes,
                    tags = tags.map { it.trim() }.filter { it.isNotEmpty() }.distinct(),
                    modifiedAt = now,
                )
            },
            updatedAt = now,
        )
    }

    /** Updates private local-only fields; notes and tags are never sent to providers. */
    suspend fun updateLocalDetails(
        entryId: String,
        notes: String,
        tags: List<String>,
    ): LocalTrackerSnapshot = mutate { current ->
        val now = System.currentTimeMillis()
        current.copy(
            entries = current.entries.map { entry ->
                if (entry.id == entryId) entry.copy(
                    notes = notes,
                    tags = tags.map { it.trim() }.filter { it.isNotEmpty() }.distinct(),
                    modifiedAt = now,
                ) else entry
            },
            updatedAt = now,
        )
    }

    /**
     * Applies a local edit immediately and coalesces one pending write per connected
     * provider. Nothing in this method requires network access.
     */
    suspend fun updateOffline(
        entryId: String,
        progress: Double,
        status: String,
        score: Double,
        startedAt: Long? = null,
        finishedAt: Long? = null,
        targetTrackerIds: Set<Long>? = null,
    ): LocalTrackerSnapshot = mutate { current ->
        val now = System.currentTimeMillis()
        val target = current.entries.firstOrNull { it.id == entryId }
            ?: return@mutate current
        val safeProgress = progress.takeIf { it.isFinite() }?.coerceAtLeast(0.0) ?: target.progress
        val boundedProgress = if (target.totalUnits > 0L) {
            safeProgress.coerceAtMost(target.totalUnits.toDouble())
        } else {
            safeProgress
        }
        val safeScore = score.takeIf { it.isFinite() }?.coerceIn(0.0, 10.0) ?: target.score
        val updatedEntry = target.copy(
            progress = boundedProgress,
            status = status.ifBlank { target.status },
            score = safeScore,
            startedAt = startedAt ?: target.startedAt,
            finishedAt = finishedAt ?: target.finishedAt,
            modifiedAt = now,
        )

        val queue = coalescePendingTrackerChanges(
            pendingChanges = current.pendingChanges,
            entry = target,
            updatedEntry = updatedEntry,
            targetTrackerIds = targetTrackerIds,
            now = now,
        )

        current.copy(
            entries = current.entries.map { if (it.id == entryId) updatedEntry else it },
            pendingChanges = queue,
            updatedAt = now,
        )
    }

    /**
     * Dismisses a remote divergence while keeping the local queued edit. The observed
     * remote values become the comparison baseline, so the same import is not reported
     * as a fresh conflict again.
     */
    suspend fun keepLocalConflict(conflictId: String): LocalTrackerSnapshot = mutate { current ->
        val conflict = current.syncConflicts.firstOrNull { it.id == conflictId }
            ?: return@mutate current
        val now = System.currentTimeMillis()
        current.copy(
            entries = current.entries.map { entry ->
                if (entry.id != conflict.entryId) entry else entry.copy(
                    providers = entry.providers.map { provider ->
                        if (provider.trackerId != conflict.trackerId) provider else provider.copy(
                            progress = conflict.remoteProgress,
                            score = conflict.remoteScore,
                            startedAt = conflict.remoteStartedAt,
                            finishedAt = conflict.remoteFinishedAt,
                            normalizedStatus = conflict.remoteStatus,
                        )
                    },
                    modifiedAt = now,
                )
            },
            syncConflicts = current.syncConflicts.filterNot { it.id == conflictId },
            updatedAt = now,
        )
    }

    /**
     * Accepts the provider's values as the local values, removes that provider's queued
     * revision, and rebases other provider queues/conflicts so stale values are not synced
     * after the local entry has adopted the accepted remote state.
     */
    suspend fun acceptRemoteConflict(conflictId: String): LocalTrackerSnapshot = mutate { current ->
        val conflict = current.syncConflicts.firstOrNull { it.id == conflictId }
            ?: return@mutate current
        val now = System.currentTimeMillis()
        current.copy(
            entries = current.entries.map { entry ->
                if (entry.id != conflict.entryId) entry else entry.copy(
                    progress = conflict.remoteProgress,
                    status = conflict.remoteStatus.ifBlank { entry.status },
                    score = conflict.remoteScore,
                    startedAt = conflict.remoteStartedAt,
                    finishedAt = conflict.remoteFinishedAt,
                    providers = entry.providers.map { provider ->
                        if (provider.trackerId != conflict.trackerId) provider else provider.copy(
                            progress = conflict.remoteProgress,
                            score = conflict.remoteScore,
                            startedAt = conflict.remoteStartedAt,
                            finishedAt = conflict.remoteFinishedAt,
                            normalizedStatus = conflict.remoteStatus,
                        )
                    },
                    modifiedAt = now,
                )
            },
            pendingChanges = rebasePendingChangesForAcceptedRemote(current.pendingChanges, conflict),
            syncConflicts = rebaseConflictsForAcceptedRemote(current.syncConflicts, conflict),
            updatedAt = now,
        )
    }

    suspend fun providerCursor(trackerId: Long): String? =
        withIoLock { readUnlocked().providerCursors[trackerId.toString()] }

    suspend fun isProviderBootstrapInProgress(trackerId: Long): Boolean =
        withIoLock { readUnlocked().providerBootstrapIds.containsKey(trackerId.toString()) }

    suspend fun beginProviderBootstrap(trackerId: Long): LocalTrackerSnapshot =
        mutate { current ->
            current.copy(
                providerBootstrapIds = current.providerBootstrapIds + (trackerId.toString() to emptyList()),
                updatedAt = System.currentTimeMillis(),
            )
        }

    suspend fun recordProviderBootstrapIds(trackerId: Long, remoteIds: Set<Long>): LocalTrackerSnapshot =
        mutate { current ->
            val key = trackerId.toString()
            current.copy(
                providerBootstrapIds = current.providerBootstrapIds +
                    (key to ((current.providerBootstrapIds[key].orEmpty() + remoteIds).distinct())),
                updatedAt = System.currentTimeMillis(),
            )
        }

    /** Reconciles stale links only after every page of the initial snapshot was applied. */
    suspend fun completeProviderBootstrap(trackerId: Long): LocalTrackerSnapshot = mutate { current ->
        val key = trackerId.toString()
        val seenIds = current.providerBootstrapIds[key] ?: return@mutate current
        val staleIds = current.entries.flatMap { entry ->
            entry.providers.filter { it.trackerId == trackerId && it.remoteId !in seenIds }.map { it.remoteId }
        }.toSet()
        val affectedEntryIds = current.entries
            .filter { entry -> entry.providers.any { it.trackerId == trackerId && it.remoteId in staleIds } }
            .mapTo(mutableSetOf()) { it.id }
        val entries = current.entries.mapNotNull { entry ->
            if (entry.id !in affectedEntryIds) entry else {
                val providers = entry.providers.filterNot { it.trackerId == trackerId && it.remoteId in staleIds }
                // A provider unlink removes the remote association, not the user's
                // local library record. Keep progress, score, dates and annotations intact.
                entry.copy(providers = providers, modifiedAt = System.currentTimeMillis())
            }
        }
        current.copy(
            entries = entries,
            pendingChanges = current.pendingChanges.filterNot {
                it.trackerId == trackerId && it.entryId in affectedEntryIds
            },
            syncConflicts = current.syncConflicts.filterNot {
                it.trackerId == trackerId && it.entryId in affectedEntryIds
            },
            providerBootstrapIds = current.providerBootstrapIds - key,
            updatedAt = System.currentTimeMillis(),
        )
    }

    suspend fun clearProviderCursor(trackerId: Long): LocalTrackerSnapshot =
        mutate { current ->
            current.copy(
                providerCursors = current.providerCursors - trackerId.toString(),
                updatedAt = System.currentTimeMillis(),
            )
        }

    suspend fun saveProviderCursor(trackerId: Long, cursor: String): LocalTrackerSnapshot =
        mutate { current ->
            current.copy(
                providerCursors = current.providerCursors + (trackerId.toString() to cursor),
                updatedAt = System.currentTimeMillis(),
            )
        }

    /** Removes only the selected provider links; locally annotated entries and other links survive. */
    suspend fun removeProviderEntries(trackerId: Long, remoteIds: Set<Long>): LocalTrackerSnapshot =
        mutate { current ->
            val now = System.currentTimeMillis()
            val affectedEntryIds = current.entries
                .filter { entry -> entry.providers.any { it.trackerId == trackerId && it.remoteId in remoteIds } }
                .mapTo(mutableSetOf()) { it.id }
            val updated = current.entries.mapNotNull { entry ->
                if (entry.id !in affectedEntryIds) {
                    entry
                } else {
                    val providers = entry.providers.filterNot {
                        it.trackerId == trackerId && it.remoteId in remoteIds
                    }
                    // Keep the local entry even when its last provider is removed;
                    // local progress and score are user data just like notes and tags.
                    entry.copy(providers = providers, modifiedAt = now)
                }
            }
            current.copy(
                entries = updated,
                pendingChanges = current.pendingChanges.filterNot {
                    it.trackerId == trackerId && it.entryId in affectedEntryIds
                },
                syncConflicts = current.syncConflicts.filterNot {
                    it.trackerId == trackerId && it.entryId in affectedEntryIds
                },
                updatedAt = now,
            )
        }

    suspend fun pendingChanges(): List<PendingTrackerChange> =
        withIoLock { pendingTrackerChangesForSync(readUnlocked().pendingChanges) }

    /** Explicitly reactivates one permanent failure after the user has corrected its cause. */
    suspend fun retryPermanentFailure(changeId: String): LocalTrackerSnapshot = mutate { current ->
        val now = System.currentTimeMillis()
        current.copy(
            pendingChanges = requeuePermanentTrackerChange(current.pendingChanges, changeId, now),
            updatedAt = now,
        )
    }

    /** Explicitly retries one failed change without disturbing other queued updates. */
    suspend fun retryFailedChange(changeId: String): LocalTrackerSnapshot = mutate { current ->
        val now = System.currentTimeMillis()
        current.copy(
            pendingChanges = current.pendingChanges.map { change ->
                if (change.id == changeId && change.lastError != null) {
                    change.copy(
                        attempts = 0,
                        lastError = null,
                        nextAttemptAt = 0L,
                        permanentFailure = false,
                        createdAt = now,
                    )
                } else change
            },
            updatedAt = now,
        )
    }

    /** Clear only a disconnect deferral once the provider account is authenticated again. */
    suspend fun resumeDeferredChange(change: PendingTrackerChange): LocalTrackerSnapshot = mutate { current ->
        val now = System.currentTimeMillis()
        current.copy(
            pendingChanges = current.pendingChanges.map {
                if (it.id == change.id && it == change && it.lastError?.contains("Reconnect the account to resume sync.") == true) {
                    it.copy(lastError = null, nextAttemptAt = 0L)
                } else it
            },
            updatedAt = now,
        )
    }

    /** Defer a disconnected account without consuming retry attempts or treating it as an API failure. */
    suspend fun markDeferred(change: PendingTrackerChange, reason: String): LocalTrackerSnapshot = mutate { current ->
        val now = System.currentTimeMillis()
        current.copy(
            pendingChanges = current.pendingChanges.map {
                if (it.id == change.id && it == change) {
                    it.copy(lastError = reason.take(500), nextAttemptAt = now + 15 * 60_000L)
                } else it
            },
            updatedAt = now,
        )
    }

    suspend fun findEntry(mediaType: String, trackerId: Long, remoteId: Long): LocalTrackerEntry? =
        withIoLock {
            readUnlocked().entries.firstOrNull { entry ->
                entry.mediaType.equals(mediaType, ignoreCase = true) &&
                    entry.providers.any { it.trackerId == trackerId && it.remoteId == remoteId }
            }
        }

    /**
     * Records completion for the exact queue revision that was sent. If the user edited
     * the same entry while the request was in flight, the newer queued revision survives.
     */
    suspend fun markSynced(
        completedChange: PendingTrackerChange,
        providerStatus: String? = null,
    ): LocalTrackerSnapshot = mutate { current ->
        val currentChange = current.pendingChanges.firstOrNull { it.id == completedChange.id }
        val isLatestRevision = currentChange == completedChange
        val now = System.currentTimeMillis()
        val syncedEntry = current.entries.firstOrNull { it.id == completedChange.entryId }
        val providerName = syncedEntry?.providers?.firstOrNull { it.trackerId == completedChange.trackerId }?.providerName
            ?: "Service ${completedChange.trackerId}"
        val historyItem = TrackerSyncHistoryItem(
            id = java.util.UUID.randomUUID().toString(),
            entryId = completedChange.entryId,
            title = syncedEntry?.title ?: "Unknown title",
            trackerId = completedChange.trackerId,
            providerName = providerName,
            mediaType = completedChange.mediaType,
            progress = completedChange.progress,
            status = completedChange.status,
            outcome = "SUCCESS",
            occurredAt = now,
        )
        current.copy(
            syncHistory = (listOf(historyItem) + current.syncHistory).take(MAX_SYNC_HISTORY),
            entries = current.entries.map { entry ->
                if (entry.id != completedChange.entryId) entry else entry.copy(
                    providers = entry.providers.map { provider ->
                        if (provider.trackerId != completedChange.trackerId) provider else provider.copy(
                            progress = completedChange.progress,
                            // Keep numeric provider-native status codes intact. Textual statuses
                            // (such as AniList's enums) can be replaced with the synced state.
                            status = providerStatus ?: if (provider.status.toLongOrNull() == null) {
                                completedChange.status
                            } else {
                                provider.status
                            },
                            score = completedChange.score,
                            normalizedStatus = completedChange.status,
                            startedAt = completedChange.startedAt,
                            finishedAt = completedChange.finishedAt,
                            lastSyncedAt = now,
                        )
                    },
                    modifiedAt = now,
                )
            },
            pendingChanges = if (isLatestRevision) {
                current.pendingChanges.filterNot { it.id == completedChange.id }
            } else {
                current.pendingChanges
            },
            syncConflicts = if (isLatestRevision) {
                current.syncConflicts.filterNot {
                    it.entryId == completedChange.entryId && it.trackerId == completedChange.trackerId
                }
            } else {
                current.syncConflicts
            },
            updatedAt = now,
        )
    }

    /** A failed stale request must not delay or overwrite a newer local edit. */
    suspend fun markFailed(failedChange: PendingTrackerChange, error: String, permanent: Boolean = false): LocalTrackerSnapshot = mutate { current ->
        val now = System.currentTimeMillis()
        val failedEntry = current.entries.firstOrNull { it.id == failedChange.entryId }
        val historyItem = TrackerSyncHistoryItem(
            id = java.util.UUID.randomUUID().toString(),
            entryId = failedChange.entryId,
            title = failedEntry?.title ?: "Unknown title",
            trackerId = failedChange.trackerId,
            providerName = failedEntry?.providers?.firstOrNull { it.trackerId == failedChange.trackerId }?.providerName
                ?: "Service ${failedChange.trackerId}",
            mediaType = failedChange.mediaType,
            progress = failedChange.progress,
            status = failedChange.status,
            outcome = "FAILED",
            error = error.take(500),
            permanentFailure = permanent,
            occurredAt = now,
        )
        current.copy(
            syncHistory = (listOf(historyItem) + current.syncHistory).take(MAX_SYNC_HISTORY),
            pendingChanges = current.pendingChanges.map { change ->
                if (change != failedChange) change else {
                    val attempts = change.attempts + 1
                    val backoffMs = (30_000L * (1L shl attempts.coerceAtMost(7))).coerceAtMost(3_600_000L)
                    change.copy(
                        attempts = attempts,
                        lastError = error.take(500),
                        nextAttemptAt = if (permanent) Long.MAX_VALUE else now + backoffMs,
                        permanentFailure = permanent,
                    )
                }
            },
            updatedAt = now,
        )
    }

    /** Persist a provider-wide sync preference without discarding queued local edits. */
    suspend fun setProviderSyncEnabled(trackerId: Long, enabled: Boolean): LocalTrackerSnapshot =
        mutate { current ->
            val now = System.currentTimeMillis()
            current.copy(
                entries = current.entries.map { entry ->
                    entry.copy(
                        providers = entry.providers.map { provider ->
                            if (provider.trackerId == trackerId) provider.copy(syncEnabled = enabled) else provider
                        },
                        modifiedAt = if (entry.providers.any { it.trackerId == trackerId }) now else entry.modifiedAt,
                    )
                },
                updatedAt = now,
            )
        }

    suspend fun removeEntry(entryId: String): LocalTrackerSnapshot = mutate { current ->
        current.copy(
            entries = current.entries.filterNot { it.id == entryId },
            pendingChanges = current.pendingChanges.filterNot { it.entryId == entryId },
            syncConflicts = current.syncConflicts.filterNot { it.entryId == entryId },
            updatedAt = System.currentTimeMillis(),
        )
    }

    private suspend fun mutate(transform: (LocalTrackerSnapshot) -> LocalTrackerSnapshot): LocalTrackerSnapshot =
        withIoLock {
            val updated = transform(readUnlocked())
            if (updated != mutableSnapshot.value || updated.updatedAt != mutableSnapshot.value.updatedAt) {
                writeUnlocked(updated)
                mutableSnapshot.value = updated
            }
            updated
        }

    private fun readUnlocked(): LocalTrackerSnapshot = decodeTrackerSnapshot(
        // AtomicFile may have a recoverable .bak after an interrupted write. Include it
        // in the existence check so openRead() can restore it before decoding.
        fileExists = atomicFile.baseFile.exists() || File("${atomicFile.baseFile.path}.bak").exists(),
        readBytes = { atomicFile.openRead().use { it.readBytes() } },
        json = json,
    )

    private fun writeUnlocked(value: LocalTrackerSnapshot) {
        val output = atomicFile.startWrite()
        try {
            output.write(json.encodeToString(value).encodeToByteArray())
            output.fd.sync()
            atomicFile.finishWrite(output)
        } catch (error: Exception) {
            atomicFile.failWrite(output)
            throw error
        }
    }

    private fun makeEntryId(mediaType: String, title: String, provider: ProviderTrackingState?): String {
        if (provider != null) {
            val localId = provider.localAnimeId?.takeIf { it > 0L }
                ?: provider.localMangaId?.takeIf { it > 0L }
            if (provider.remoteId > 0L || localId != null) {
                return makeProviderTrackerEntryId(mediaType, provider.trackerId, provider.remoteId, localId)
            }
        }
        val identity = if (provider != null) {
            "provider:${provider.trackerId}:unresolved-id:${java.util.UUID.randomUUID()}"
        } else {
            normalizeTitle(title).ifEmpty { "local:${java.util.UUID.randomUUID()}" }
        }
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(identity.encodeToByteArray())
            .take(12)
            .joinToString("") { "%02x".format(it) }
        return "${mediaType.lowercase()}_$digest"
    }

    companion object {
        private const val MAX_SYNC_HISTORY = 200
        private const val MAX_SYNC_CONFLICTS = 100
        private val processMutex = Mutex()
        private val processSnapshot = MutableStateFlow(LocalTrackerSnapshot())
    }

    private fun normalizeTitle(title: String): String {
        val normalized = title.trim().lowercase().filter { it.isLetterOrDigit() }
        return normalized.takeUnless { it.isEmpty() || it == "unknown" }
            .orEmpty()
    }
}


/** Decodes persisted data without masking corruption as an empty user library. */
internal fun decodeTrackerSnapshot(
    fileExists: Boolean,
    readBytes: () -> ByteArray,
    json: Json,
): LocalTrackerSnapshot {
    if (!fileExists) return LocalTrackerSnapshot()
    return json.decodeFromString(readBytes().decodeToString())
}

/** Stable identity for a provider-owned record, independent of display-title collisions. */
internal fun makeProviderTrackerEntryId(
    mediaType: String,
    trackerId: Long,
    remoteId: Long,
    localId: Long? = null,
): String {
    val identity = when {
        remoteId > 0L -> "provider:${trackerId}:remote:${remoteId}"
        localId != null && localId > 0L -> "provider:${trackerId}:local:${localId}"
        else -> "provider:${trackerId}:unresolved:${java.util.UUID.randomUUID()}"
    }
    val digest = MessageDigest.getInstance("SHA-256")
        .digest(identity.encodeToByteArray())
        .take(12)
        .joinToString("") { "%02x".format(it) }
    return "${mediaType.lowercase()}_$digest"
}


/** Removes the accepted provider revision and rebases every other queued provider to the new local value. */
internal fun rebasePendingChangesForAcceptedRemote(
    pendingChanges: List<PendingTrackerChange>,
    acceptedConflict: TrackerSyncConflict,
): List<PendingTrackerChange> = pendingChanges.mapNotNull { change ->
    when {
        change.entryId != acceptedConflict.entryId -> change
        change.trackerId == acceptedConflict.trackerId -> null
        else -> change.copy(
            progress = acceptedConflict.remoteProgress,
            status = acceptedConflict.remoteStatus.ifBlank { change.status },
            score = acceptedConflict.remoteScore,
            startedAt = acceptedConflict.remoteStartedAt,
            finishedAt = acceptedConflict.remoteFinishedAt,
        )
    }
}

/** Keeps unresolved conflicts for other providers, but updates their local-side comparison values. */
internal fun rebaseConflictsForAcceptedRemote(
    conflicts: List<TrackerSyncConflict>,
    acceptedConflict: TrackerSyncConflict,
): List<TrackerSyncConflict> = conflicts.mapNotNull { conflict ->
    when {
        conflict.id == acceptedConflict.id -> null
        conflict.entryId != acceptedConflict.entryId -> conflict
        else -> conflict.copy(
            localProgress = acceptedConflict.remoteProgress,
            localScore = acceptedConflict.remoteScore,
            localStatus = acceptedConflict.remoteStatus.ifBlank { conflict.localStatus },
            localStartedAt = acceptedConflict.remoteStartedAt,
            localFinishedAt = acceptedConflict.remoteFinishedAt,
        )
    }
}
