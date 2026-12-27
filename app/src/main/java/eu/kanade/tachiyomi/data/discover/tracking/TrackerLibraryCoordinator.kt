package eu.kanade.tachiyomi.data.discover.tracking

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import eu.kanade.tachiyomi.data.database.models.anime.AnimeTrack as DbAnimeTrack
import eu.kanade.tachiyomi.data.database.models.manga.MangaTrack as DbMangaTrack
import eu.kanade.domain.track.anime.model.toDbTrack as toAnimeDbTrack
import eu.kanade.domain.track.anime.model.toDomainTrack as toAnimeDomainTrack
import eu.kanade.domain.track.manga.model.toDbTrack as toMangaDbTrack
import eu.kanade.domain.track.manga.model.toDomainTrack as toMangaDomainTrack
import eu.kanade.tachiyomi.data.track.AnimeTracker
import eu.kanade.tachiyomi.data.track.MangaTracker
import eu.kanade.tachiyomi.data.track.TrackerManager
import eu.kanade.tachiyomi.data.track.comick.Comick
import eu.kanade.tachiyomi.data.track.jellyfin.Jellyfin
import eu.kanade.tachiyomi.data.track.kavita.Kavita
import eu.kanade.tachiyomi.data.track.komga.Komga
import eu.kanade.tachiyomi.data.track.mangaupdates.MangaUpdates
import eu.kanade.tachiyomi.data.track.suwayomi.Suwayomi
import eu.kanade.tachiyomi.data.track.tmdb.Tmdb
import eu.kanade.tachiyomi.data.track.anilist.AnilistApi
import eu.kanade.tachiyomi.data.track.hikka.Hikka
import eu.kanade.tachiyomi.data.track.hikka.stringToNumber
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import mihon.app.di.appGraph
import tachiyomi.domain.track.anime.interactor.GetAnimeTracks
import tachiyomi.domain.track.manga.interactor.GetMangaTracks
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get
import kotlin.math.abs
import kotlin.math.roundToInt

/** Describes what the current backend can actually read and write for a provider. */
data class TrackerProviderCapabilities(
    val trackerId: Long,
    val name: String,
    val supportsAnime: Boolean,
    val supportsManga: Boolean,
    val importsFullAccountLibrary: Boolean,
    val importsExistingAnimetailLinks: Boolean,
    val supportsQueuedUpdates: Boolean,
    val loggedIn: Boolean,
    val limitation: String? = null,
    val supportsCatalogSearch: Boolean = false,
    val supportsCatalogAdd: Boolean = false,
)

/** Catalogue operations are enabled only for adapters with real search/add implementations. */
internal data class TrackerCatalogSupport(
    val supportsSearch: Boolean,
    val supportsAdd: Boolean,
)

internal enum class TrackerCatalogAddBlockReason {
    UNSUPPORTED,
    LOGIN_REQUIRED,
}

internal fun trackerCatalogAddBlockReason(
    support: TrackerCatalogSupport,
    loggedIn: Boolean,
): TrackerCatalogAddBlockReason? = when {
    !support.supportsAdd -> TrackerCatalogAddBlockReason.UNSUPPORTED
    !loggedIn -> TrackerCatalogAddBlockReason.LOGIN_REQUIRED
    else -> null
}

internal data class TrackerCatalogUiPolicy(
    val showSearch: Boolean,
    val showAddUnavailable: Boolean,
    val showConnectAccount: Boolean,
    val canAdd: Boolean,
)

internal fun trackerCatalogUiPolicy(
    capability: TrackerProviderCapabilities,
    alreadyLinked: Boolean,
    isManga: Boolean? = null,
): TrackerCatalogUiPolicy {
    val supportsMediaType = when (isManga) {
        true -> capability.supportsManga
        false -> capability.supportsAnime
        null -> true
    }
    val supportsSearch = capability.supportsCatalogSearch && supportsMediaType
    val supportsAdd = capability.supportsCatalogAdd && supportsMediaType
    return TrackerCatalogUiPolicy(
        showSearch = supportsSearch,
        showAddUnavailable = supportsSearch && !supportsAdd && !alreadyLinked,
        showConnectAccount = supportsAdd && !capability.loggedIn && !alreadyLinked,
        canAdd = supportsAdd && capability.loggedIn && !alreadyLinked,
    )
}

/** Provider APIs may encode cancellation in Result.failure; imports must not treat it as an empty library. */
internal inline fun <T> Result<T>.getOrElseRethrowingTrackerCancellation(
    onFailure: (Throwable) -> T,
): T = getOrElse { error ->
    if (error is CancellationException) throw error
    onFailure(error)
}

internal suspend fun <T> bindThenMerge(
    bind: suspend () -> T,
    merge: suspend (T) -> Unit,
): T {
    val confirmed = bind()
    merge(confirmed)
    return confirmed
}

internal fun trackerCatalogSupport(trackerId: Long): TrackerCatalogSupport = when (trackerId) {
    1L,
    TrackerManager.ANILIST,
    TrackerManager.KITSU,
    4L,
    5L,
    7L, // MangaUpdates
    10L, // Hikka
    TrackerManager.MANGABAKA,
    TrackerManager.SIMKL,
    200L // TMDB
        -> TrackerCatalogSupport(supportsSearch = true, supportsAdd = true)

    TrackerManager.TRAKT ->
        TrackerCatalogSupport(supportsSearch = true, supportsAdd = false)

    else -> TrackerCatalogSupport(supportsSearch = false, supportsAdd = false)
}

/** Metadata returned by a provider's own catalogue search endpoint. */
data class TrackerCatalogItem(
    val remoteId: Long,
    val title: String,
    val coverUrl: String? = null,
    val summary: String = "",
    val authors: List<String> = emptyList(),
    val artists: List<String> = emptyList(),
    val totalUnits: Long = 0L,
    val publishingStatus: String = "",
    val publishingType: String = "",
    val startDate: String = "",
    val trackingUrl: String = "",
)

data class TrackerSyncReport(
    val importedEntries: Int = 0,
    val synced: Int = 0,
    val failed: Int = 0,
    val waiting: Int = 0,
    /** Failures eligible for another automatic WorkManager attempt. */
    val retryableFailed: Int = 0,
    /** Queued writes deferred because their provider account is disconnected. */
    val disconnected: Int = 0,
    /** Queued writes intentionally held because provider sync is disabled. */
    val paused: Int = 0,
    /** Provider-specific import errors; a partial import must never look like a full success. */
    val providerErrors: Map<Long, String> = emptyMap(),
)

internal enum class TrackerSyncBlockReason {
    READY,
    PAUSED,
    DISCONNECTED,
    BACKOFF,
}

internal data class TrackerSyncEligibility(
    val reason: TrackerSyncBlockReason,
    val shouldMarkDisconnected: Boolean = false,
    val shouldResumeDeferred: Boolean = false,
)

internal fun trackerSyncEligibility(
    change: PendingTrackerChange,
    providerSyncEnabled: Boolean,
    accountConnected: Boolean?,
    now: Long,
): TrackerSyncEligibility {
    if (!providerSyncEnabled) {
        return TrackerSyncEligibility(TrackerSyncBlockReason.PAUSED)
    }
    if (accountConnected == false) {
        return TrackerSyncEligibility(
            reason = TrackerSyncBlockReason.DISCONNECTED,
            shouldMarkDisconnected = change.nextAttemptAt <= now,
        )
    }
    if (change.lastError?.contains("Reconnect the account to resume sync.") == true) {
        return TrackerSyncEligibility(
            reason = TrackerSyncBlockReason.READY,
            shouldResumeDeferred = true,
        )
    }
    if (change.nextAttemptAt > now) {
        return TrackerSyncEligibility(TrackerSyncBlockReason.BACKOFF)
    }
    return TrackerSyncEligibility(TrackerSyncBlockReason.READY)
}

internal fun linkedTrackerNativeStatus(
    mediaType: String,
    normalizedStatus: String,
    providerName: String,
    activeStatus: Long,
    completionStatus: Long,
    repeatingStatus: Long,
    planningStatus: Long?,
    pausedStatus: Long?,
    droppedStatus: Long?,
    availableStatuses: List<Long>,
): Long {
    val media = mediaType.uppercase()
    val status = normalizedStatus.uppercase()
    val nativeStatus = when {
        media == "ANIME" && status in setOf("CURRENT", "WATCHING") -> activeStatus
        media == "MANGA" && status in setOf("CURRENT", "READING") -> activeStatus
        status == "COMPLETED" -> completionStatus
        media == "ANIME" && status in setOf("REPEATING", "REWATCHING") -> repeatingStatus
        media == "MANGA" && status in setOf("REPEATING", "REREADING") -> repeatingStatus
        status == "PLANNING" -> planningStatus
        status == "PAUSED" -> pausedStatus
        status == "DROPPED" -> droppedStatus
        else -> null
    } ?: throw UnsupportedOperationException(
        "$providerName does not support the $normalizedStatus status for $media.",
    )

    if (nativeStatus !in availableStatuses) {
        throw UnsupportedOperationException(
            "$providerName does not expose a native status for $normalizedStatus ($media).",
        )
    }
    return nativeStatus
}

internal fun shouldRetryTrackerSync(report: TrackerSyncReport): Boolean {
    val waitingForBackoff = report.waiting > report.disconnected + report.paused
    return report.retryableFailed > 0 || waitingForBackoff
}

internal fun <T> filterUnwatchedTraktItems(
    watchlist: List<T>,
    watchedIds: Set<Long>,
    remoteId: (T) -> Long,
): List<T> = watchlist.filterNot { remoteId(it) in watchedIds }

/** Best-effort provider detail reads must not turn cancellation into an empty result. */
internal suspend fun <T> fetchTrackerDetailsOrNull(fetch: suspend () -> T): T? =
    try {
        fetch()
    } catch (error: kotlinx.coroutines.CancellationException) {
        throw error
    } catch (_: Throwable) {
        // Preserve runCatching's best-effort behavior for adapter stubs that throw Errors.
        null
    }

private val processTrackerOperationsMutex = Mutex()

/** Shared across imports and sync batches to protect provider snapshots and cursor reconciliation. */
internal suspend fun <T> withTrackerImportLock(block: suspend () -> T): T =
    processTrackerOperationsMutex.withLock { block() }

/** All coordinator instances share the same import/sync critical section. */
internal suspend fun <T> withTrackerSyncLock(block: suspend () -> T): T =
    processTrackerOperationsMutex.withLock { block() }

class TrackerLibraryCoordinator(
    context: Context,
    private val trackerManager: TrackerManager,
    private val getAnimeTracks: GetAnimeTracks,
    private val getMangaTracks: GetMangaTracks,
) {
    private val appContext = context.applicationContext
    val store = LocalTrackingStore(appContext)

    suspend fun snapshot(): LocalTrackerSnapshot = store.refresh()

    /** Re-enqueues durable pending writes after process restarts or app relaunch. */
    fun schedulePendingSync() = enqueueSync()

    fun providerCapabilities(): List<TrackerProviderCapabilities> =
        trackerManager.trackers.map { tracker ->
            val supportsAnime = tracker is AnimeTracker
            val supportsManga = tracker is MangaTracker
            val fullImport = tracker.id in setOf(
                TrackerManager.MYANIMELIST,
                TrackerManager.KITSU,
                TrackerManager.SHIKIMORI,
                TrackerManager.BANGUMI,
                TrackerManager.SIMKL,
                TrackerManager.MANGABAKA,
                trackerManager.hikka.id,
            )
            val catalogSupport = trackerCatalogSupport(tracker.id)
            val limitation = when {
                fullImport -> null
                tracker.id == TrackerManager.TRAKT ->
                    "Imports watched history and watchlists. Trakt collection import is not included."
                else ->
                    "Imports existing Animetail-linked entries. A complete remote account-library importer is not implemented for this provider yet."
            }
            TrackerProviderCapabilities(
                trackerId = tracker.id,
                name = tracker.name,
                supportsAnime = supportsAnime,
                supportsManga = supportsManga,
                importsFullAccountLibrary = fullImport,
                importsExistingAnimetailLinks = supportsAnime || supportsManga,
                supportsQueuedUpdates = fullImport || supportsAnime || supportsManga,
                loggedIn = tracker.isLoggedIn,
                limitation = limitation,
                supportsCatalogSearch = catalogSupport.supportsSearch,
                supportsCatalogAdd = catalogSupport.supportsAdd,
            )
        }

    /**
     * Imports every provider link already stored in Animetail's existing database, plus
     * full remote account libraries for MyAnimeList, Kitsu, Shikimori, Bangumi, Simkl, MangaBaka and Hikka when connected.
     * AniList currently has no full account-library listing API; its existing linked entries can still sync.
     * The local tracking store remains usable regardless of network availability.
     */
    suspend fun importConnectedServices(importRemoteAccounts: Boolean = true): TrackerSyncReport =
        withContext(Dispatchers.IO) {
            withTrackerImportLock {
                importConnectedServicesOnIo(importRemoteAccounts)
            }
        }

    private suspend fun importConnectedServicesOnIo(importRemoteAccounts: Boolean): TrackerSyncReport {
        val imported = ArrayList<LocalTrackerEntry>()
        val providerErrors = linkedMapOf<Long, String>()
        val animeTracks = getAnimeTracks.await()
        val mangaTracks = getMangaTracks.await()

        animeTracks.forEach { track ->
            val service = trackerManager.get(track.trackerId)
            val score = (fetchTrackerDetailsOrNull {
                service?.animeService?.get10PointScore(track)
            } ?: track.score / 10.0).coerceIn(0.0, 10.0)
            val status = fetchTrackerDetailsOrNull {
                val adapter = service?.animeService
                when {
                    adapter == null -> "UNKNOWN"
                    track.status == adapter.getCompletionStatus() -> "COMPLETED"
                    track.status == adapter.getWatchingStatus() -> "CURRENT"
                    track.status == adapter.getRewatchingStatus() -> "REPEATING"
                    else -> "PLANNING"
                }
            } ?: "UNKNOWN"
            imported += LocalTrackerEntry(
                id = "",
                mediaType = "ANIME",
                title = track.title,
                totalUnits = track.totalEpisodes,
                progress = track.lastEpisodeSeen,
                status = status,
                score = score,
                startedAt = track.startDate,
                finishedAt = track.finishDate,
                providers = listOf(
                    ProviderTrackingState(
                        trackerId = track.trackerId,
                        providerName = service?.name ?: "Tracker ${track.trackerId}",
                        remoteId = track.remoteId,
                        libraryId = track.libraryId,
                        trackingUrl = track.remoteUrl,
                        status = track.status.toString(),
                        progress = track.lastEpisodeSeen,
                        totalUnits = track.totalEpisodes,
                        score = score,
                        startedAt = track.startDate,
                        finishedAt = track.finishDate,
                        isPrivate = track.private,
                        localAnimeId = track.animeId,
                    ),
                ),
            )
        }

        mangaTracks.forEach { track ->
            val service = trackerManager.get(track.trackerId)
            val score = (fetchTrackerDetailsOrNull {
                service?.mangaService?.get10PointScore(track)
            } ?: track.score / 10.0).coerceIn(0.0, 10.0)
            val status = fetchTrackerDetailsOrNull {
                val adapter = service?.mangaService
                when {
                    adapter == null -> "UNKNOWN"
                    track.status == adapter.getCompletionStatus() -> "COMPLETED"
                    track.status == adapter.getReadingStatus() -> "CURRENT"
                    track.status == adapter.getRereadingStatus() -> "REPEATING"
                    else -> "PLANNING"
                }
            } ?: "UNKNOWN"
            imported += LocalTrackerEntry(
                id = "",
                mediaType = "MANGA",
                title = track.title,
                totalUnits = track.totalChapters,
                progress = track.lastChapterRead,
                status = status,
                score = score,
                startedAt = track.startDate,
                finishedAt = track.finishDate,
                providers = listOf(
                    ProviderTrackingState(
                        trackerId = track.trackerId,
                        providerName = service?.name ?: "Tracker ${track.trackerId}",
                        remoteId = track.remoteId,
                        libraryId = track.libraryId,
                        trackingUrl = track.remoteUrl,
                        status = track.status.toString(),
                        progress = track.lastChapterRead,
                        totalUnits = track.totalChapters,
                        score = score,
                        startedAt = track.startDate,
                        finishedAt = track.finishDate,
                        isPrivate = track.private,
                        localMangaId = track.mangaId,
                    ),
                ),
            )
        }

        // The current upstream AniList adapter exposes search and single-entry operations,
        // but not a full remote-library listing API. Keep account import honest until that
        // endpoint is implemented rather than calling unavailable methods.
        if (importRemoteAccounts && trackerManager.aniList.isLoggedIn) {
            providerErrors[TrackerManager.ANILIST] =
                "Full AniList account-library import is not available in the current adapter."
        }

        val myAnimeList = trackerManager.myAnimeList
        if (importRemoteAccounts && myAnimeList.isLoggedIn) {
            for (isManga in listOf(false, true)) {
                val entries = myAnimeList.getUserLibraryEntries(isManga).getOrElseRethrowingTrackerCancellation { error ->
                    providerErrors[1L] = error.message ?: "MyAnimeList library import failed."
                    emptyList()
                }
                entries.forEach { entry ->
                    imported += LocalTrackerEntry(
                        id = "",
                        mediaType = if (entry.isManga) "MANGA" else "ANIME",
                        title = entry.title,
                        coverUrl = entry.coverUrl,
                        totalUnits = entry.totalEpisodes.toLong(),
                        progress = entry.progress.toDouble(),
                        status = entry.status,
                        score = (entry.scoreRaw / 10.0).coerceIn(0.0, 10.0),
                        providers = listOf(
                            ProviderTrackingState(
                                trackerId = 1L,
                                providerName = "MyAnimeList",
                                remoteId = entry.mediaId,
                                trackingUrl = entry.trackingUrl.orEmpty(),
                                status = entry.status,
                                progress = entry.progress.toDouble(),
                                totalUnits = entry.totalEpisodes.toLong(),
                                score = (entry.scoreRaw / 10.0).coerceIn(0.0, 10.0),
                            ),
                        ),
                    )
                }
            }
        }

        val kitsu = trackerManager.kitsu
        if (importRemoteAccounts && kitsu.isLoggedIn) {
            for (isManga in listOf(false, true)) {
                val entries = kitsu.getUserLibraryEntries(isManga).getOrElseRethrowingTrackerCancellation { error ->
                    providerErrors[TrackerManager.KITSU] = error.message ?: "Kitsu library import failed."
                    emptyList()
                }
                entries.forEach { entry ->
                    imported += LocalTrackerEntry(
                        id = "",
                        mediaType = if (entry.isManga) "MANGA" else "ANIME",
                        title = entry.title,
                        coverUrl = entry.coverUrl,
                        totalUnits = entry.totalEpisodes.toLong(),
                        progress = entry.progress.toDouble(),
                        status = entry.status,
                        score = (entry.scoreRaw / 10.0).coerceIn(0.0, 10.0),
                        startedAt = entry.startedAt,
                        finishedAt = entry.finishedAt,
                        providers = listOf(
                            ProviderTrackingState(
                                trackerId = TrackerManager.KITSU,
                                providerName = "Kitsu",
                                remoteId = entry.mediaId,
                                trackingUrl = entry.trackingUrl.orEmpty(),
                                status = entry.status,
                                progress = entry.progress.toDouble(),
                                totalUnits = entry.totalEpisodes.toLong(),
                                score = (entry.scoreRaw / 10.0).coerceIn(0.0, 10.0),
                                startedAt = entry.startedAt,
                                finishedAt = entry.finishedAt,
                                isPrivate = entry.isPrivate,
                            ),
                        ),
                    )
                }
            }
        }

        val shikimori = trackerManager.shikimori
        if (importRemoteAccounts && shikimori.isLoggedIn) {
            for (isManga in listOf(false, true)) {
                val entries = shikimori.getUserLibraryEntries(isManga).getOrElseRethrowingTrackerCancellation { error ->
                    providerErrors[4L] = error.message ?: "Shikimori library import failed."
                    emptyList()
                }
                entries.forEach { entry ->
                    imported += LocalTrackerEntry(
                        id = "",
                        mediaType = if (entry.isManga) "MANGA" else "ANIME",
                        title = entry.title,
                        coverUrl = entry.coverUrl,
                        totalUnits = entry.totalEpisodes.toLong(),
                        progress = entry.progress.toDouble(),
                        status = entry.status,
                        score = (entry.scoreRaw / 10.0).coerceIn(0.0, 10.0),
                        providers = listOf(
                            ProviderTrackingState(
                                trackerId = 4L,
                                providerName = "Shikimori",
                                remoteId = entry.mediaId,
                                libraryId = entry.entryId.takeIf { it > 0L },
                                trackingUrl = entry.trackingUrl.orEmpty(),
                                status = entry.providerStatusCode ?: "5",
                                progress = entry.progress.toDouble(),
                                totalUnits = entry.totalEpisodes.toLong(),
                                score = (entry.scoreRaw / 10.0).coerceIn(0.0, 10.0),
                            ),
                        ),
                    )
                }
            }
        }

        val bangumi = trackerManager.bangumi
        if (importRemoteAccounts && bangumi.isLoggedIn) {
            for (isManga in listOf(false, true)) {
                val entries = bangumi.getUserLibraryEntries(isManga).getOrElseRethrowingTrackerCancellation { error ->
                    providerErrors[5L] = error.message ?: "Bangumi library import failed."
                    emptyList()
                }
                entries.forEach { entry ->
                    imported += LocalTrackerEntry(
                        id = "",
                        mediaType = entry.mediaType ?: if (entry.isManga) "MANGA" else "ANIME",
                        title = entry.title,
                        coverUrl = entry.coverUrl,
                        totalUnits = entry.totalEpisodes.toLong(),
                        progress = entry.progress.toDouble(),
                        status = entry.status,
                        score = (entry.scoreRaw / 10.0).coerceIn(0.0, 10.0),
                        providers = listOf(
                            ProviderTrackingState(
                                trackerId = 5L,
                                providerName = bangumi.name,
                                remoteId = entry.mediaId,
                                trackingUrl = entry.trackingUrl.orEmpty(),
                                status = when (entry.status) {
                                    "PLANNING" -> "1"
                                    "COMPLETED" -> "2"
                                    "CURRENT" -> "3"
                                    "PAUSED" -> "4"
                                    "DROPPED" -> "5"
                                    else -> "1"
                                },
                                progress = entry.progress.toDouble(),
                                totalUnits = entry.totalEpisodes.toLong(),
                                score = (entry.scoreRaw / 10.0).coerceIn(0.0, 10.0),
                                isPrivate = entry.isPrivate,
                            ),
                        ),
                    )
                }
            }
        }


        val hikka = trackerManager.hikka
        var hikkaSnapshotComplete = false
        if (importRemoteAccounts && hikka.isLoggedIn) {
            try {
                if (!store.isProviderBootstrapInProgress(hikka.id)) {
                    store.beginProviderBootstrap(hikka.id)
                }
                val hikkaImported = ArrayList<LocalTrackerEntry>()
                hikka.getUserAnimeLibraryEntries().forEach { item ->
                    val anime = item.anime
                    val slug = anime.slug
                    val status = when (item.status) {
                        "reading", "watching" -> "CURRENT"
                        "completed" -> "COMPLETED"
                        "on_hold" -> "PAUSED"
                        "dropped" -> "DROPPED"
                        "planned" -> "PLANNING"
                        else -> "UNKNOWN"
                    }
                    val startedAt = item.startDate?.takeIf { it > 0L }?.times(1000) ?: 0L
                    val finishedAt = item.endDate?.takeIf { it > 0L }?.times(1000) ?: 0L
                    hikkaImported += LocalTrackerEntry(
                        id = "",
                        mediaType = "ANIME",
                        title = anime.titleUa ?: anime.titleEn ?: anime.titleJa ?: slug,
                        coverUrl = anime.image,
                        totalUnits = (anime.episodesTotal ?: anime.episodesReleased ?: 0).toLong(),
                        progress = item.episodes.toDouble(),
                        status = status,
                        score = (item.score / 10.0).coerceIn(0.0, 10.0),
                        notes = item.note.orEmpty(),
                        startedAt = startedAt,
                        finishedAt = finishedAt,
                        providers = listOf(
                            ProviderTrackingState(
                                trackerId = hikka.id,
                                providerName = hikka.name,
                                remoteId = stringToNumber(slug),
                                libraryId = stringToNumber(item.reference),
                                trackingUrl = "${eu.kanade.tachiyomi.data.track.hikka.HikkaApi.BASE_URL}/anime/$slug",
                                status = item.status,
                                progress = item.episodes.toDouble(),
                                totalUnits = (anime.episodesTotal ?: anime.episodesReleased ?: 0).toLong(),
                                score = (item.score / 10.0).coerceIn(0.0, 10.0),
                                startedAt = startedAt,
                                finishedAt = finishedAt,
                            ),
                        ),
                    )
                }
                hikka.getUserMangaLibraryEntries().forEach { item ->
                    val manga = item.content ?: return@forEach
                    val slug = manga.slug
                    val status = when (item.status) {
                        "reading", "watching" -> "CURRENT"
                        "completed" -> "COMPLETED"
                        "on_hold" -> "PAUSED"
                        "dropped" -> "DROPPED"
                        "planned" -> "PLANNING"
                        else -> "UNKNOWN"
                    }
                    val startedAt = item.startDate?.takeIf { it > 0L }?.times(1000) ?: 0L
                    val finishedAt = item.endDate?.takeIf { it > 0L }?.times(1000) ?: 0L
                    hikkaImported += LocalTrackerEntry(
                        id = "",
                        mediaType = "MANGA",
                        title = manga.titleUa ?: manga.titleEn ?: manga.titleOriginal ?: slug,
                        coverUrl = manga.image,
                        totalUnits = manga.chapters?.toLong() ?: 0L,
                        progress = item.chapters.toDouble(),
                        status = status,
                        score = (item.score / 10.0).coerceIn(0.0, 10.0),
                        notes = item.note.orEmpty(),
                        startedAt = startedAt,
                        finishedAt = finishedAt,
                        providers = listOf(
                            ProviderTrackingState(
                                trackerId = hikka.id,
                                providerName = hikka.name,
                                remoteId = stringToNumber(slug),
                                libraryId = stringToNumber(item.reference),
                                trackingUrl = "${eu.kanade.tachiyomi.data.track.hikka.HikkaApi.BASE_URL}/manga/$slug",
                                status = item.status,
                                progress = item.chapters.toDouble(),
                                totalUnits = manga.chapters?.toLong() ?: 0L,
                                score = (item.score / 10.0).coerceIn(0.0, 10.0),
                                startedAt = startedAt,
                                finishedAt = finishedAt,
                            ),
                        ),
                    )
                }
                imported += hikkaImported
                hikkaSnapshotComplete = true
            } catch (error: Exception) {
                if (error is kotlinx.coroutines.CancellationException) throw error
                providerErrors[hikka.id] = error.message ?: "Hikka library import failed."
            }
        }

        val mangaBaka = trackerManager.mangaBaka
        if (importRemoteAccounts && mangaBaka.isLoggedIn) {
            try {
                var cursor = store.providerCursor(TrackerManager.MANGABAKA)
                var bootstrap = store.isProviderBootstrapInProgress(TrackerManager.MANGABAKA)
                if (cursor == null && !bootstrap) {
                    store.beginProviderBootstrap(TrackerManager.MANGABAKA)
                    bootstrap = true
                }
                var more: Boolean
                do {
                    val page = try {
                        mangaBaka.getLibraryChanges(cursor)
                    } catch (error: eu.kanade.tachiyomi.network.HttpException) {
                        // MangaBaka expires old cursors periodically and rejects cursors
                        // belonging to a different account. Rebuild only for that explicit case.
                        if (cursor != null && error.code == 400 &&
                            error.message.orEmpty().contains("invalid cursor", ignoreCase = true)
                        ) {
                            store.clearProviderCursor(TrackerManager.MANGABAKA)
                            store.beginProviderBootstrap(TrackerManager.MANGABAKA)
                            bootstrap = true
                            cursor = null
                            mangaBaka.getLibraryChanges(null)
                        } else {
                            throw error
                        }
                    }
                    val deletedIds = linkedSetOf<Long>()
                    val pageEntries = ArrayList<LocalTrackerEntry>()
                    val upsertIds = page.data
                        .asSequence()
                        .filter { it.type == "entry" && it.action == "upsert" }
                        .mapNotNull { it.current.seriesId }
                        .distinct()
                        .toList()
                    // The changes feed has no title or cover. Resolve metadata in batches of at
                    // most 100 IDs instead of making one HTTP request per changed title.
                    val detailsById = mutableMapOf<Long, eu.kanade.tachiyomi.data.track.model.MangaTrackSearch>()
                    upsertIds.chunked(100).forEach { ids ->
                        val details = fetchTrackerDetailsOrNull { mangaBaka.getMangaDetails(ids) }.orEmpty()
                        detailsById.putAll(details)
                    }
                    for (change in page.data) {
                        if (change.type != "entry") continue
                        val seriesId = change.current.seriesId ?: continue
                        if (change.action == "delete") {
                            deletedIds += seriesId
                            continue
                        }
                        if (change.action != "upsert") continue
                        val details = detailsById[seriesId]
                        val title = details?.title?.takeIf { it.isNotBlank() } ?: "MangaBaka #$seriesId"
                        val state = change.current.state.orEmpty()
                        val status = when (state) {
                            "reading", "watching" -> "CURRENT"
                            "completed" -> "COMPLETED"
                            "paused" -> "PAUSED"
                            "dropped" -> "DROPPED"
                            "rereading" -> "REPEATING"
                            else -> "PLANNING"
                        }
                        val score = ((change.current.rating ?: 0) / 10.0).coerceIn(0.0, 10.0)
                        val progress = change.current.progressChapter ?: 0.0
                        val startedAt = change.current.startDate?.let { date ->
                            runCatching {
                                LocalDate.parse(date.substringBefore("T"))
                                    .atStartOfDayIn(TimeZone.currentSystemDefault())
                                    .toEpochMilliseconds()
                            }.getOrNull()
                        } ?: 0L
                        val finishedAt = change.current.finishDate?.let { date ->
                            runCatching {
                                LocalDate.parse(date.substringBefore("T"))
                                    .atStartOfDayIn(TimeZone.currentSystemDefault())
                                    .toEpochMilliseconds()
                            }.getOrNull()
                        } ?: 0L
                        pageEntries += LocalTrackerEntry(
                            id = "",
                            mediaType = "MANGA",
                            title = title,
                            coverUrl = details?.cover_url?.takeIf { it.isNotBlank() },
                            progress = progress,
                            status = status,
                            score = score,
                            startedAt = startedAt,
                            finishedAt = finishedAt,
                            providers = listOf(
                                ProviderTrackingState(
                                    trackerId = TrackerManager.MANGABAKA,
                                    providerName = mangaBaka.name,
                                    remoteId = seriesId,
                                    trackingUrl = "https://mangabaka.org/$seriesId",
                                    status = state,
                                    progress = progress,
                                    score = score,
                                    startedAt = startedAt,
                                    finishedAt = finishedAt,
                                    isPrivate = change.current.isPrivate ?: false,
                                ),
                            ),
                        )
                    }
                    if (pageEntries.isNotEmpty()) store.mergeProviderEntries(pageEntries)
                    if (bootstrap) {
                        store.recordProviderBootstrapIds(
                            TrackerManager.MANGABAKA,
                            pageEntries.mapNotNull { it.providers.firstOrNull()?.remoteId }.toSet(),
                        )
                    }
                    if (deletedIds.isNotEmpty()) {
                        store.removeProviderEntries(TrackerManager.MANGABAKA, deletedIds)
                    }
                    cursor = page.pagination.cursor
                    store.saveProviderCursor(TrackerManager.MANGABAKA, cursor)
                    more = page.pagination.more
                } while (more)
                if (bootstrap) store.completeProviderBootstrap(TrackerManager.MANGABAKA)
            } catch (error: Exception) {
                if (error is kotlinx.coroutines.CancellationException) throw error
                providerErrors[TrackerManager.MANGABAKA] = error.message ?: "MangaBaka library import failed."
            }
        }

        val simkl = trackerManager.simkl
        if (importRemoteAccounts && simkl.isLoggedIn) {
            for (type in listOf("anime", "shows", "movies")) {
                val entries = simkl.getUserLibraryEntries(type).getOrElseRethrowingTrackerCancellation { error ->
                    providerErrors[TrackerManager.SIMKL] = error.message ?: "Simkl $type library import failed."
                    emptyList()
                }
                entries.forEach { entry ->
                    imported += LocalTrackerEntry(
                        id = "",
                        mediaType = entry.mediaType ?: "ANIME",
                        title = entry.title,
                        coverUrl = entry.coverUrl,
                        totalUnits = entry.totalEpisodes.toLong(),
                        progress = entry.progress.toDouble(),
                        status = entry.status,
                        score = (entry.scoreRaw / 10.0).coerceIn(0.0, 10.0),
                        providers = listOf(
                            ProviderTrackingState(
                                trackerId = TrackerManager.SIMKL,
                                providerName = "Simkl",
                                remoteId = entry.mediaId,
                                trackingUrl = entry.trackingUrl.orEmpty(),
                                status = when (entry.status) {
                                    "CURRENT" -> "1"
                                    "COMPLETED" -> "2"
                                    "PAUSED" -> "3"
                                    "DROPPED" -> "4"
                                    else -> "5"
                                },
                                progress = entry.progress.toDouble(),
                                totalUnits = entry.totalEpisodes.toLong(),
                                score = (entry.scoreRaw / 10.0).coerceIn(0.0, 10.0),
                            ),
                        ),
                    )
                }
            }
        }

        val trakt = trackerManager.trakt
        if (importRemoteAccounts && trakt.isLoggedIn) {
            try {
                val watchedShows = trakt.getWatchedShows()
                val watchedShowIds = watchedShows.mapTo(mutableSetOf()) { it.traktId }
                val watchedMovies = trakt.getWatchedMovies()
                val watchedMovieIds = watchedMovies.mapTo(mutableSetOf()) { it.traktId }
                watchedShows.forEach { item ->
                    val title = item.title?.takeIf { it.isNotBlank() } ?: return@forEach
                    imported += LocalTrackerEntry(
                        id = "",
                        mediaType = "ANIME",
                        title = title,
                        progress = item.progress.toDouble(),
                        status = if (item.progress > 0) "CURRENT" else "UNKNOWN",
                        providers = listOf(
                            ProviderTrackingState(
                                trackerId = TrackerManager.TRAKT,
                                providerName = "Trakt",
                                remoteId = item.traktId,
                                libraryId = item.traktId,
                                trackingUrl = "https://trakt.tv/shows/${item.traktId}",
                                status = if (item.progress > 0) {
                                    eu.kanade.tachiyomi.data.track.trakt.Trakt.WATCHING.toString()
                                } else {
                                    "0"
                                },
                                progress = item.progress.toDouble(),
                            ),
                        ),
                    )
                }
                watchedMovies.forEach { item ->
                    val title = item.title?.takeIf { it.isNotBlank() } ?: return@forEach
                    imported += LocalTrackerEntry(
                        id = "",
                        mediaType = "ANIME",
                        title = title,
                        totalUnits = 1L,
                        progress = 1.0,
                        status = "COMPLETED",
                        providers = listOf(
                            ProviderTrackingState(
                                trackerId = TrackerManager.TRAKT,
                                providerName = "Trakt",
                                remoteId = item.traktId,
                                libraryId = item.traktId,
                                trackingUrl = "https://trakt.tv/movies/${item.traktId}",
                                status = eu.kanade.tachiyomi.data.track.trakt.Trakt.COMPLETED.toString(),
                                progress = 1.0,
                                totalUnits = 1L,
                            ),
                        ),
                    )
                }

                // Keep watchlist entries separate from watched history. A title already
                // present in history keeps its watched progress/status instead of being
                // overwritten as "plan to watch".
                val watchlistShows = trakt.getWatchlistShows()
                filterUnwatchedTraktItems(watchlistShows, watchedShowIds) { it.traktId }.forEach { item ->
                    val title = item.title?.takeIf { it.isNotBlank() } ?: return@forEach
                    imported += LocalTrackerEntry(
                        id = "",
                        mediaType = "ANIME",
                        title = title,
                        status = "PLANNING",
                        providers = listOf(
                            ProviderTrackingState(
                                trackerId = TrackerManager.TRAKT,
                                providerName = "Trakt",
                                remoteId = item.traktId,
                                libraryId = item.traktId,
                                trackingUrl = "https://trakt.tv/shows/${item.traktId}",
                                status = eu.kanade.tachiyomi.data.track.trakt.Trakt.PLAN_TO_WATCH.toString(),
                            ),
                        ),
                    )
                }
                val watchlistMovies = trakt.getWatchlistMovies()
                filterUnwatchedTraktItems(watchlistMovies, watchedMovieIds) { it.traktId }.forEach { item ->
                    val title = item.title?.takeIf { it.isNotBlank() } ?: return@forEach
                    imported += LocalTrackerEntry(
                        id = "",
                        mediaType = "ANIME",
                        title = title,
                        totalUnits = 1L,
                        status = "PLANNING",
                        providers = listOf(
                            ProviderTrackingState(
                                trackerId = TrackerManager.TRAKT,
                                providerName = "Trakt",
                                remoteId = item.traktId,
                                libraryId = item.traktId,
                                trackingUrl = "https://trakt.tv/movies/${item.traktId}",
                                status = eu.kanade.tachiyomi.data.track.trakt.Trakt.PLAN_TO_WATCH.toString(),
                                totalUnits = 1L,
                            ),
                        ),
                    )
                }
            } catch (error: Exception) {
                if (error is kotlinx.coroutines.CancellationException) throw error
                providerErrors[TrackerManager.TRAKT] = error.message ?: "Trakt account-list import failed."
            }
        }

        store.mergeProviderEntries(imported)
        if (hikkaSnapshotComplete) {
            store.recordProviderBootstrapIds(
                hikka.id,
                imported.asSequence()
                    .flatMap { it.providers.asSequence() }
                    .filter { it.trackerId == hikka.id }
                    .map { it.remoteId }
                    .toSet(),
            )
            store.completeProviderBootstrap(hikka.id)
        }
        return TrackerSyncReport(
            importedEntries = imported.size,
            waiting = store.pendingChanges().size,
            failed = providerErrors.size,
            providerErrors = providerErrors,
        )
    }

    /**
     * Adds a catalogue result to the selected provider first, then merges the confirmed
     * provider response into the offline-first aggregate. A failed remote bind never appears
     * as a successful local provider link.
     */
    suspend fun addCatalogEntry(
        trackerId: Long,
        item: TrackerCatalogItem,
        isManga: Boolean,
    ): LocalTrackerSnapshot = withContext(Dispatchers.IO) {
        addCatalogEntryOnIo(trackerId, item, isManga)
    }

    private suspend fun addCatalogEntryOnIo(
        trackerId: Long,
        item: TrackerCatalogItem,
        isManga: Boolean,
    ): LocalTrackerSnapshot {
        require(item.remoteId > 0L) { "This catalogue result has no valid provider ID." }
        require(item.title.isNotBlank()) { "This catalogue result has no title." }
        val tracker = trackerManager.get(trackerId)
            ?: throw IllegalArgumentException("The selected tracking provider is unavailable.")
        when (trackerCatalogAddBlockReason(trackerCatalogSupport(trackerId), tracker.isLoggedIn)) {
            TrackerCatalogAddBlockReason.UNSUPPORTED ->
                error("Adding catalogue titles is not supported by this provider adapter.")
            TrackerCatalogAddBlockReason.LOGIN_REQUIRED ->
                error("Connect ${tracker.name} before adding titles to its account.")
            null -> Unit
        }

        bindThenMerge(
            bind = {
                if (isManga) {
            val adapter = tracker as? MangaTracker
                ?: throw UnsupportedOperationException("${tracker.name} does not support manga.")
            val candidate = DbMangaTrack.create(trackerId).apply {
                remote_id = item.remoteId
                title = item.title
                total_chapters = item.totalUnits.coerceAtLeast(0L)
                tracking_url = item.trackingUrl
                score = 0.0
                status = adapter.getReadingStatus()
            }
            val confirmed = adapter.bind(candidate, hasReadChapters = false)
            val normalizedStatus = when (confirmed.status) {
                adapter.getCompletionStatus() -> "COMPLETED"
                adapter.getReadingStatus() -> "CURRENT"
                adapter.getRereadingStatus() -> "REPEATING"
                else -> "PLANNING"
            }
            val score = (fetchTrackerDetailsOrNull {
                confirmed.toMangaDomainTrack(idRequired = false)?.let(adapter::get10PointScore)
            } ?: 0.0).takeIf { it.isFinite() }?.coerceIn(0.0, 10.0) ?: 0.0
            val total = maxOf(item.totalUnits, confirmed.total_chapters).coerceAtLeast(0L)
            val progress = confirmed.last_chapter_read.takeIf { it.isFinite() }?.coerceAtLeast(0.0) ?: 0.0
            val now = System.currentTimeMillis()
            LocalTrackerEntry(
                id = "",
                mediaType = "MANGA",
                title = item.title,
                coverUrl = item.coverUrl,
                description = item.summary.takeIf { it.isNotBlank() },
                totalUnits = total,
                progress = progress,
                status = normalizedStatus,
                score = score,
                startedAt = confirmed.started_reading_date,
                finishedAt = confirmed.finished_reading_date,
                providers = listOf(
                    ProviderTrackingState(
                        trackerId = trackerId,
                        providerName = tracker.name,
                        remoteId = confirmed.remote_id.takeIf { it > 0L } ?: item.remoteId,
                        libraryId = confirmed.library_id,
                        trackingUrl = confirmed.tracking_url.ifBlank { item.trackingUrl },
                        status = confirmed.status.toString(),
                        normalizedStatus = normalizedStatus,
                        progress = progress,
                        totalUnits = total,
                        score = score,
                        startedAt = confirmed.started_reading_date,
                        finishedAt = confirmed.finished_reading_date,
                        isPrivate = confirmed.private,
                        syncEnabled = true,
                        lastSyncedAt = now,
                    ),
                ),
            )
        } else {
            val adapter = tracker as? AnimeTracker
                ?: throw UnsupportedOperationException("${tracker.name} does not support anime.")
            val candidate = DbAnimeTrack.create(trackerId).apply {
                remote_id = item.remoteId
                title = item.title
                total_episodes = item.totalUnits.coerceAtLeast(0L)
                tracking_url = item.trackingUrl
                score = 0.0
                status = adapter.getWatchingStatus()
            }
            val confirmed = adapter.bind(candidate, hasSeenEpisodes = false)
            val normalizedStatus = when (confirmed.status) {
                adapter.getCompletionStatus() -> "COMPLETED"
                adapter.getWatchingStatus() -> "CURRENT"
                adapter.getRewatchingStatus() -> "REPEATING"
                else -> "PLANNING"
            }
            val rawScore = try {
                confirmed.toAnimeDomainTrack(idRequired = false)?.let(adapter::get10PointScore) ?: 0.0
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                0.0
            }
            val score = rawScore.takeIf { it.isFinite() }?.coerceIn(0.0, 10.0) ?: 0.0
            val total = maxOf(item.totalUnits, confirmed.total_episodes).coerceAtLeast(0L)
            val progress = confirmed.last_episode_seen.takeIf { it.isFinite() }?.coerceAtLeast(0.0) ?: 0.0
            val now = System.currentTimeMillis()
            LocalTrackerEntry(
                id = "",
                mediaType = "ANIME",
                title = item.title,
                coverUrl = item.coverUrl,
                description = item.summary.takeIf { it.isNotBlank() },
                totalUnits = total,
                progress = progress,
                status = normalizedStatus,
                score = score,
                startedAt = confirmed.started_watching_date,
                finishedAt = confirmed.finished_watching_date,
                providers = listOf(
                    ProviderTrackingState(
                        trackerId = trackerId,
                        providerName = tracker.name,
                        remoteId = confirmed.remote_id.takeIf { it > 0L } ?: item.remoteId,
                        libraryId = confirmed.library_id,
                        trackingUrl = confirmed.tracking_url.ifBlank { item.trackingUrl },
                        status = confirmed.status.toString(),
                        normalizedStatus = normalizedStatus,
                        progress = progress,
                        totalUnits = total,
                        score = score,
                        startedAt = confirmed.started_watching_date,
                        finishedAt = confirmed.finished_watching_date,
                        isPrivate = confirmed.private,
                        syncEnabled = true,
                        lastSyncedAt = now,
                    ),
                ),
            )
                }
            },
            merge = { confirmedEntry -> store.mergeProviderEntries(listOf(confirmedEntry)) },
        )
        return store.refresh()
    }

    suspend fun addLocalEntry(entry: LocalTrackerEntry): LocalTrackerSnapshot =
        store.addLocalEntry(entry)

    /** Removes only the local aggregate and its queued writes; remote account entries are untouched. */
    suspend fun removeLocalEntry(entryId: String): LocalTrackerSnapshot =
        store.removeEntry(entryId)

    suspend fun updateLocalDetails(
        entryId: String,
        notes: String,
        tags: List<String>,
    ): LocalTrackerSnapshot = store.updateLocalDetails(entryId, notes, tags)

    suspend fun updateLocalEntry(
        entryId: String,
        status: String,
        score: Double,
        notes: String,
        tags: List<String>,
    ): LocalTrackerSnapshot = store.updateLocalEntry(entryId, status, score, notes, tags)

    /** Applies local edits immediately and schedules network sync only when connected. */
    suspend fun updateOffline(
        entryId: String,
        progress: Double,
        status: String,
        score: Double,
        startedAt: Long? = null,
        finishedAt: Long? = null,
        targetTrackerIds: Set<Long>? = null,
    ): LocalTrackerSnapshot {
        val updated = store.updateOffline(
            entryId = entryId,
            progress = progress,
            status = status,
            score = score,
            startedAt = startedAt,
            finishedAt = finishedAt,
            targetTrackerIds = targetTrackerIds,
        )
        enqueueSync()
        return updated
    }

    /** Re-queues a permanent failure after account/provider details have been fixed. */
    suspend fun retryPermanentFailure(changeId: String) {
        store.retryPermanentFailure(changeId)
        enqueueSync()
    }

    /** Re-queues an individual failed update, whether it failed permanently or is in backoff. */
    suspend fun retryFailedChange(changeId: String) {
        store.retryFailedChange(changeId)
        enqueueSync()
    }

    suspend fun syncPending(): TrackerSyncReport =
        withContext(Dispatchers.IO) {
            withTrackerSyncLock {
                syncPendingOnIo()
            }
        }

    private suspend fun syncPendingOnIo(): TrackerSyncReport {
        var synced = 0
        var failed = 0
        var waiting = 0
        var retryableFailed = 0
        var disconnected = 0
        var paused = 0
        val now = System.currentTimeMillis()
        val snapshot = store.refresh()
        val changes = store.pendingChanges()

        for (queuedChange in changes) {
            var change = queuedChange
            val entry = snapshot.entries.firstOrNull { it.id == change.entryId }
            val provider = entry?.providers?.firstOrNull { it.trackerId == change.trackerId }
            if (entry == null || provider == null) {
                store.markFailed(change, "The local entry or provider link no longer exists.", permanent = true)
                failed++
                continue
            }
            val connectedTracker = if (provider.syncEnabled) trackerManager.get(change.trackerId) else null
            val eligibility = trackerSyncEligibility(
                change = change,
                providerSyncEnabled = provider.syncEnabled,
                accountConnected = connectedTracker?.isLoggedIn,
                now = now,
            )
            when (eligibility.reason) {
                TrackerSyncBlockReason.PAUSED -> {
                    // Keep the change queued while this provider is paused. Re-enabling sync
                    // schedules the queue again from the screen model, regardless of backoff.
                    waiting++
                    paused++
                    continue
                }
                TrackerSyncBlockReason.DISCONNECTED -> {
                    // Preserve an existing retry deadline instead of extending it on every run.
                    if (eligibility.shouldMarkDisconnected) {
                        store.markDeferred(
                            change,
                            "${connectedTracker?.name ?: provider.providerName} is disconnected. Reconnect the account to resume sync.",
                        )
                    }
                    waiting++
                    disconnected++
                    continue
                }
                TrackerSyncBlockReason.BACKOFF -> {
                    waiting++
                    continue
                }
                TrackerSyncBlockReason.READY -> {
                    if (eligibility.shouldResumeDeferred) {
                        // Authentication may have been restored outside this screen model.
                        // Resume this exact queued revision immediately instead of waiting for its old deadline.
                        store.resumeDeferredChange(change)
                        change = change.copy(lastError = null, nextAttemptAt = 0L)
                    }
                }
            }

            try {
                val providerStatus = when {
                    change.trackerId == TrackerManager.ANILIST -> {
                        syncAniList(change)
                        change.status
                    }
                    change.trackerId == 1L -> syncMyAnimeList(change, provider, entry)
                    change.trackerId == TrackerManager.KITSU -> syncKitsu(change, provider, entry)
                    change.trackerId == 4L -> syncShikimori(change, provider, entry)
                    change.trackerId == 5L -> syncBangumi(change, provider, entry)
                    change.trackerId == TrackerManager.SIMKL -> syncSimkl(change, provider, entry)
                    change.trackerId == TrackerManager.TRAKT -> syncTrakt(change, provider, entry)
                    change.trackerId == TrackerManager.MANGABAKA -> syncMangaBaka(change, provider, entry)
                    change.trackerId == trackerManager.hikka.id -> syncHikka(change, provider, entry)
                    entry.mediaType == "ANIME" && provider.localAnimeId != null -> {
                        syncLinkedAnime(change, provider).toString()
                    }
                    entry.mediaType == "MANGA" && provider.localMangaId != null -> {
                        syncLinkedManga(change, provider).toString()
                    }
                    else -> throw UnsupportedOperationException(
                        "This provider has no write adapter for this imported account entry.",
                    )
                }
                store.markSynced(change, providerStatus)
                synced++
            } catch (error: Exception) {
                if (error is kotlinx.coroutines.CancellationException) throw error
                val permanent = error is UnsupportedOperationException || error is IllegalArgumentException
                store.markFailed(change, error.message ?: error.javaClass.simpleName, permanent = permanent)
                failed++
                if (!permanent) retryableFailed++
            }
        }

        TrackerSyncReport(
            synced = synced,
            failed = failed,
            waiting = waiting,
            retryableFailed = retryableFailed,
            disconnected = disconnected,
            paused = paused,
        )
    }

    /** Hikka account entries can be updated by their stable content slug. */
    private suspend fun syncHikka(
        change: PendingTrackerChange,
        provider: ProviderTrackingState,
        entry: LocalTrackerEntry,
    ): String {
        val tracker = trackerManager.hikka
        check(tracker.isLoggedIn) { "Hikka is not connected." }
        return if (change.mediaType == "ANIME") {
            val track = DbAnimeTrack.create(tracker.id).apply {
                anime_id = provider.localAnimeId ?: 0L
                remote_id = provider.remoteId
                library_id = provider.libraryId
                title = entry.title
                tracking_url = provider.trackingUrl
                total_episodes = provider.totalUnits
                last_episode_seen = change.progress.coerceAtLeast(0.0)
                score = change.score.coerceIn(0.0, 10.0)
                status = when (change.status.uppercase()) {
                    "CURRENT", "WATCHING" -> Hikka.WATCHING
                    "COMPLETED" -> Hikka.COMPLETED
                    "PAUSED", "ON_HOLD" -> Hikka.ON_HOLD
                    "DROPPED" -> Hikka.DROPPED
                    "REPEATING", "REWATCHING" -> Hikka.REWATCHING
                    else -> Hikka.PLAN_TO_WATCH
                }
                started_watching_date = change.startedAt
                finished_watching_date = change.finishedAt
            }
            tracker.update(track, didWatchEpisode = false).status.toString()
        } else {
            val track = DbMangaTrack.create(tracker.id).apply {
                manga_id = provider.localMangaId ?: 0L
                remote_id = provider.remoteId
                library_id = provider.libraryId
                title = entry.title
                tracking_url = provider.trackingUrl
                total_chapters = provider.totalUnits
                last_chapter_read = change.progress.coerceAtLeast(0.0)
                score = change.score.coerceIn(0.0, 10.0)
                status = when (change.status.uppercase()) {
                    "CURRENT", "READING" -> Hikka.READING
                    "COMPLETED" -> Hikka.COMPLETED
                    "PAUSED", "ON_HOLD" -> Hikka.ON_HOLD
                    "DROPPED" -> Hikka.DROPPED
                    "REPEATING", "REREADING" -> Hikka.REREADING
                    else -> Hikka.PLAN_TO_READ
                }
                started_reading_date = change.startedAt
                finished_reading_date = change.finishedAt
            }
            tracker.update(track, didReadChapter = false).status.toString()
        }
    }

    /** Trakt entries imported from watched history can be updated by their remote ID. */
    private suspend fun syncTrakt(
        change: PendingTrackerChange,
        provider: ProviderTrackingState,
        entry: LocalTrackerEntry,
    ): String {
        val tracker = trackerManager.trakt
        check(tracker.isLoggedIn) { "Trakt is not connected." }
        val isMovie = provider.trackingUrl.contains("/movies/", ignoreCase = true)
        val track = DbAnimeTrack.create(TrackerManager.TRAKT).apply {
            anime_id = provider.localAnimeId ?: 0L
            remote_id = provider.remoteId
            library_id = provider.libraryId
            title = entry.title
            tracking_url = provider.trackingUrl
            total_episodes = if (isMovie) 1L else provider.totalUnits
            last_episode_seen = if (isMovie) {
                if (change.status.equals("COMPLETED", true)) 1.0 else 0.0
            } else {
                change.progress.coerceAtLeast(0.0)
            }
            score = change.score.coerceIn(0.0, 10.0)
            status = when (change.status.uppercase()) {
                "CURRENT", "WATCHING" -> eu.kanade.tachiyomi.data.track.trakt.Trakt.WATCHING
                "COMPLETED" -> eu.kanade.tachiyomi.data.track.trakt.Trakt.COMPLETED
                "PAUSED", "ON_HOLD" -> eu.kanade.tachiyomi.data.track.trakt.Trakt.ON_HOLD
                "DROPPED" -> eu.kanade.tachiyomi.data.track.trakt.Trakt.DROPPED
                else -> eu.kanade.tachiyomi.data.track.trakt.Trakt.PLAN_TO_WATCH
            }
        }
        return tracker.update(track, didWatchEpisode = false).status.toString()
    }

    /** Shikimori account entries are updated using their user-rate IDs. */
    private suspend fun syncShikimori(
        change: PendingTrackerChange,
        provider: ProviderTrackingState,
        entry: LocalTrackerEntry,
    ): String {
        val tracker = trackerManager.shikimori
        check(tracker.isLoggedIn) { "Shikimori is not connected." }
        return if (change.mediaType == "MANGA") {
            val service = tracker.mangaService
            val track = DbMangaTrack.create(4L).apply {
                manga_id = provider.localMangaId ?: 0L
                remote_id = provider.remoteId
                library_id = provider.libraryId
                title = entry.title
                tracking_url = provider.trackingUrl
                total_chapters = provider.totalUnits
                last_chapter_read = change.progress.coerceAtLeast(0.0)
                score = change.score.coerceIn(0.0, 10.0)
                status = when (change.status.uppercase()) {
                    "CURRENT", "READING" -> eu.kanade.tachiyomi.data.track.shikimori.Shikimori.READING
                    "COMPLETED" -> eu.kanade.tachiyomi.data.track.shikimori.Shikimori.COMPLETED
                    "PAUSED", "ON_HOLD" -> eu.kanade.tachiyomi.data.track.shikimori.Shikimori.ON_HOLD
                    "DROPPED" -> eu.kanade.tachiyomi.data.track.shikimori.Shikimori.DROPPED
                    "REPEATING", "REREADING" -> eu.kanade.tachiyomi.data.track.shikimori.Shikimori.REREADING
                    else -> eu.kanade.tachiyomi.data.track.shikimori.Shikimori.PLAN_TO_READ
                }
            }
            val updated = service.update(track, didReadChapter = false)
            provider.localMangaId?.let {
                updated.toMangaDomainTrack(idRequired = false)?.let { domain ->
                    Injekt.get<android.app.Application>().appGraph.insertMangaTrack.await(domain)
                }
            }
            updated.status.toString()
        } else {
            val service = tracker.animeService
            val track = DbAnimeTrack.create(4L).apply {
                anime_id = provider.localAnimeId ?: 0L
                remote_id = provider.remoteId
                library_id = provider.libraryId
                title = entry.title
                tracking_url = provider.trackingUrl
                total_episodes = provider.totalUnits
                last_episode_seen = change.progress.coerceAtLeast(0.0)
                score = change.score.coerceIn(0.0, 10.0)
                status = when (change.status.uppercase()) {
                    "CURRENT", "WATCHING" -> eu.kanade.tachiyomi.data.track.shikimori.Shikimori.READING
                    "COMPLETED" -> eu.kanade.tachiyomi.data.track.shikimori.Shikimori.COMPLETED
                    "PAUSED", "ON_HOLD" -> eu.kanade.tachiyomi.data.track.shikimori.Shikimori.ON_HOLD
                    "DROPPED" -> eu.kanade.tachiyomi.data.track.shikimori.Shikimori.DROPPED
                    "REPEATING", "REWATCHING" -> eu.kanade.tachiyomi.data.track.shikimori.Shikimori.REREADING
                    else -> eu.kanade.tachiyomi.data.track.shikimori.Shikimori.PLAN_TO_READ
                }
            }
            val updated = service.update(track, didWatchEpisode = false)
            provider.localAnimeId?.let {
                updated.toAnimeDomainTrack(idRequired = false)?.let { domain ->
                    Injekt.get<android.app.Application>().appGraph.insertAnimeTrack.await(domain)
                }
            }
            updated.status.toString()
        }
    }

    /** MangaBaka account entries can be updated directly by their series IDs. */
    private suspend fun syncMangaBaka(
        change: PendingTrackerChange,
        provider: ProviderTrackingState,
        entry: LocalTrackerEntry,
    ): String {
        val tracker = trackerManager.mangaBaka
        check(tracker.isLoggedIn) { "MangaBaka is not connected." }
        val service = tracker.mangaService
        val track = DbMangaTrack.create(TrackerManager.MANGABAKA).apply {
            manga_id = provider.localMangaId ?: 0L
            remote_id = provider.remoteId
            title = entry.title
            tracking_url = provider.trackingUrl
            total_chapters = provider.totalUnits
            last_chapter_read = change.progress.coerceAtLeast(0.0)
            score = (change.score * 10.0).coerceIn(0.0, 100.0)
            status = when (change.status.uppercase()) {
                "CURRENT", "READING" -> eu.kanade.tachiyomi.data.track.mangabaka.MangaBaka.READING
                "COMPLETED" -> eu.kanade.tachiyomi.data.track.mangabaka.MangaBaka.COMPLETED
                "PAUSED", "ON_HOLD" -> eu.kanade.tachiyomi.data.track.mangabaka.MangaBaka.PAUSED
                "DROPPED" -> eu.kanade.tachiyomi.data.track.mangabaka.MangaBaka.DROPPED
                "REPEATING", "REREADING" -> eu.kanade.tachiyomi.data.track.mangabaka.MangaBaka.REREADING
                else -> eu.kanade.tachiyomi.data.track.mangabaka.MangaBaka.PLAN_TO_READ
            }
            private = provider.isPrivate
            if (change.startedAt > 0L) started_reading_date = change.startedAt
            if (change.finishedAt > 0L) finished_reading_date = change.finishedAt
        }
        val updated = service.update(track, didReadChapter = false)
        provider.localMangaId?.let {
            updated.toMangaDomainTrack(idRequired = false)?.let { domain ->
                Injekt.get<android.app.Application>().appGraph.insertMangaTrack.await(domain)
            }
        }
        return updated.status.toString()
    }

    /** Simkl account entries can be updated directly by their remote IDs. */
    private suspend fun syncSimkl(
        change: PendingTrackerChange,
        provider: ProviderTrackingState,
        entry: LocalTrackerEntry,
    ): String {
        val tracker = trackerManager.simkl
        check(tracker.isLoggedIn) { "Simkl is not connected." }
        val urlType = when (change.mediaType) {
            "MOVIE" -> "movies"
            "ANIME" -> "anime"
            else -> "shows"
        }
        val track = DbAnimeTrack.create(TrackerManager.SIMKL).apply {
            anime_id = provider.localAnimeId ?: 0L
            remote_id = provider.remoteId
            library_id = provider.libraryId
            title = entry.title
            tracking_url = "/$urlType/" + provider.remoteId
            total_episodes = if (change.mediaType == "MOVIE") 1L else provider.totalUnits
            last_episode_seen = if (change.mediaType == "MOVIE") {
                if (change.status == "COMPLETED") 1.0 else 0.0
            } else {
                change.progress.coerceAtLeast(0.0)
            }
            score = change.score.coerceIn(0.0, 10.0)
            status = when (change.status.uppercase()) {
                "CURRENT", "WATCHING" -> eu.kanade.tachiyomi.data.track.simkl.Simkl.WATCHING
                "COMPLETED" -> eu.kanade.tachiyomi.data.track.simkl.Simkl.COMPLETED
                "PAUSED", "ON_HOLD" -> eu.kanade.tachiyomi.data.track.simkl.Simkl.ON_HOLD
                "DROPPED" -> eu.kanade.tachiyomi.data.track.simkl.Simkl.NOT_INTERESTING
                else -> eu.kanade.tachiyomi.data.track.simkl.Simkl.PLAN_TO_WATCH
            }
        }
        val updated = tracker.update(track, didWatchEpisode = false)
        provider.localAnimeId?.let {
            updated.toAnimeDomainTrack(idRequired = false)?.let { domain ->
                Injekt.get<android.app.Application>().appGraph.insertAnimeTrack.await(domain)
            }
        }
        return updated.status.toString()
    }

    /** Bangumi collection entries can be updated directly by subject ID. */
    private suspend fun syncBangumi(
        change: PendingTrackerChange,
        provider: ProviderTrackingState,
        entry: LocalTrackerEntry,
    ): String {
        val tracker = trackerManager.bangumi
        check(tracker.isLoggedIn) { "Bangumi is not connected." }
        return if (change.mediaType == "MANGA") {
            val service = tracker.mangaService
            val track = DbMangaTrack.create(5L).apply {
                manga_id = provider.localMangaId ?: 0L
                remote_id = provider.remoteId
                library_id = provider.libraryId
                title = entry.title
                tracking_url = provider.trackingUrl
                total_chapters = provider.totalUnits
                last_chapter_read = change.progress.coerceAtLeast(0.0)
                score = change.score.coerceIn(0.0, 10.0)
                status = when (change.status.uppercase()) {
                    "CURRENT", "READING" -> eu.kanade.tachiyomi.data.track.bangumi.Bangumi.READING
                    "COMPLETED" -> eu.kanade.tachiyomi.data.track.bangumi.Bangumi.COMPLETED
                    "PAUSED", "ON_HOLD" -> eu.kanade.tachiyomi.data.track.bangumi.Bangumi.ON_HOLD
                    "DROPPED" -> eu.kanade.tachiyomi.data.track.bangumi.Bangumi.DROPPED
                    else -> eu.kanade.tachiyomi.data.track.bangumi.Bangumi.PLAN_TO_READ
                }
                private = provider.isPrivate
            }
            val updated = service.update(track, didReadChapter = false)
            provider.localMangaId?.let {
                updated.toMangaDomainTrack(idRequired = false)?.let { domain ->
                    Injekt.get<android.app.Application>().appGraph.insertMangaTrack.await(domain)
                }
            }
            updated.status.toString()
        } else {
            val service = tracker.animeService
            val track = DbAnimeTrack.create(5L).apply {
                anime_id = provider.localAnimeId ?: 0L
                remote_id = provider.remoteId
                library_id = provider.libraryId
                title = entry.title
                tracking_url = provider.trackingUrl
                total_episodes = provider.totalUnits
                last_episode_seen = change.progress.coerceAtLeast(0.0)
                score = change.score.coerceIn(0.0, 10.0)
                status = when (change.status.uppercase()) {
                    "CURRENT", "WATCHING" -> eu.kanade.tachiyomi.data.track.bangumi.Bangumi.READING
                    "COMPLETED" -> eu.kanade.tachiyomi.data.track.bangumi.Bangumi.COMPLETED
                    "PAUSED", "ON_HOLD" -> eu.kanade.tachiyomi.data.track.bangumi.Bangumi.ON_HOLD
                    "DROPPED" -> eu.kanade.tachiyomi.data.track.bangumi.Bangumi.DROPPED
                    else -> eu.kanade.tachiyomi.data.track.bangumi.Bangumi.PLAN_TO_READ
                }
                private = provider.isPrivate
            }
            val updated = service.update(track, didWatchEpisode = false)
            provider.localAnimeId?.let {
                updated.toAnimeDomainTrack(idRequired = false)?.let { domain ->
                    Injekt.get<android.app.Application>().appGraph.insertAnimeTrack.await(domain)
                }
            }
            updated.status.toString()
        }
    }

    /** Kitsu account-library records are directly writable by their library-entry IDs. */
    private suspend fun syncKitsu(
        change: PendingTrackerChange,
        provider: ProviderTrackingState,
        entry: LocalTrackerEntry,
    ): String {
        val tracker = trackerManager.kitsu
        check(tracker.isLoggedIn) { "Kitsu is not connected." }
        return if (change.mediaType == "ANIME") {
            val service = tracker.animeService
            val track = DbAnimeTrack.create(TrackerManager.KITSU).apply {
                anime_id = provider.localAnimeId ?: 0L
                remote_id = provider.remoteId
                library_id = provider.libraryId
                title = entry.title
                tracking_url = provider.trackingUrl
                total_episodes = provider.totalUnits
                last_episode_seen = change.progress.coerceAtLeast(0.0)
                score = localScoreToRemote(change.score, service.getScoreList(), service::indexToScore) { it / 2.0 }
                status = when (change.status.uppercase()) {
                    "CURRENT", "WATCHING" -> eu.kanade.tachiyomi.data.track.kitsu.Kitsu.WATCHING
                    "PLANNING", "PLAN_TO_WATCH" -> eu.kanade.tachiyomi.data.track.kitsu.Kitsu.PLAN_TO_WATCH
                    "COMPLETED" -> eu.kanade.tachiyomi.data.track.kitsu.Kitsu.COMPLETED
                    "PAUSED", "ON_HOLD" -> eu.kanade.tachiyomi.data.track.kitsu.Kitsu.ON_HOLD
                    "DROPPED" -> eu.kanade.tachiyomi.data.track.kitsu.Kitsu.DROPPED
                    else -> status
                }
                started_watching_date = change.startedAt
                finished_watching_date = change.finishedAt
                private = provider.isPrivate
            }
            val updated = service.update(track, didWatchEpisode = false)
            provider.localAnimeId?.let {
                updated.toAnimeDomainTrack(idRequired = false)?.let { domain ->
                    Injekt.get<android.app.Application>().appGraph.insertAnimeTrack.await(domain)
                }
            }
            updated.status.toString()
        } else {
            val service = tracker.mangaService
            val track = DbMangaTrack.create(TrackerManager.KITSU).apply {
                manga_id = provider.localMangaId ?: 0L
                remote_id = provider.remoteId
                library_id = provider.libraryId
                title = entry.title
                tracking_url = provider.trackingUrl
                total_chapters = provider.totalUnits
                last_chapter_read = change.progress.coerceAtLeast(0.0)
                score = localScoreToRemote(change.score, service.getScoreList(), service::indexToScore) { it / 2.0 }
                status = when (change.status.uppercase()) {
                    "CURRENT", "READING" -> eu.kanade.tachiyomi.data.track.kitsu.Kitsu.READING
                    "PLANNING", "PLAN_TO_READ" -> eu.kanade.tachiyomi.data.track.kitsu.Kitsu.PLAN_TO_READ
                    "COMPLETED" -> eu.kanade.tachiyomi.data.track.kitsu.Kitsu.COMPLETED
                    "PAUSED", "ON_HOLD" -> eu.kanade.tachiyomi.data.track.kitsu.Kitsu.ON_HOLD
                    "DROPPED" -> eu.kanade.tachiyomi.data.track.kitsu.Kitsu.DROPPED
                    else -> status
                }
                started_reading_date = change.startedAt
                finished_reading_date = change.finishedAt
                private = provider.isPrivate
            }
            val updated = service.update(track, didReadChapter = false)
            provider.localMangaId?.let {
                updated.toMangaDomainTrack(idRequired = false)?.let { domain ->
                    Injekt.get<android.app.Application>().appGraph.insertMangaTrack.await(domain)
                }
            }
            updated.status.toString()
        }
    }

    /**
     * MyAnimeList exposes authenticated account-library writes directly by remote media ID,
     * so imported account entries can sync even when they are not tied to Animetail's reader.
     */
    private suspend fun syncMyAnimeList(
        change: PendingTrackerChange,
        provider: ProviderTrackingState,
        entry: LocalTrackerEntry,
    ): String {
        val tracker = trackerManager.myAnimeList
        check(tracker.isLoggedIn) { "MyAnimeList is not connected." }
        return if (change.mediaType == "ANIME") {
            val service = tracker.animeService
            val track = DbAnimeTrack.create(1L).apply {
                anime_id = provider.localAnimeId ?: 0L
                remote_id = provider.remoteId
                library_id = provider.libraryId
                title = entry.title
                total_episodes = provider.totalUnits
                last_episode_seen = change.progress.coerceAtLeast(0.0)
                score = localScoreToRemote(change.score, service.getScoreList(), service::indexToScore) { it }
                status = when (change.status.uppercase()) {
                    "CURRENT", "WATCHING" -> eu.kanade.tachiyomi.data.track.myanimelist.MyAnimeList.WATCHING
                    "PLANNING", "PLAN_TO_WATCH" -> eu.kanade.tachiyomi.data.track.myanimelist.MyAnimeList.PLAN_TO_WATCH
                    "COMPLETED" -> eu.kanade.tachiyomi.data.track.myanimelist.MyAnimeList.COMPLETED
                    "PAUSED", "ON_HOLD" -> eu.kanade.tachiyomi.data.track.myanimelist.MyAnimeList.ON_HOLD
                    "DROPPED" -> eu.kanade.tachiyomi.data.track.myanimelist.MyAnimeList.DROPPED
                    "REPEATING", "REWATCHING" -> eu.kanade.tachiyomi.data.track.myanimelist.MyAnimeList.REWATCHING
                    else -> eu.kanade.tachiyomi.data.track.myanimelist.MyAnimeList.PLAN_TO_WATCH
                }
                tracking_url = provider.trackingUrl
                started_watching_date = change.startedAt
                finished_watching_date = change.finishedAt
            }
            val updated = service.update(track, didWatchEpisode = false)
            provider.localAnimeId?.let {
                updated.toAnimeDomainTrack(idRequired = false)?.let { domain ->
                    Injekt.get<android.app.Application>().appGraph.insertAnimeTrack.await(domain)
                }
            }
            updated.status.toString()
        } else {
            val service = tracker.mangaService
            val track = DbMangaTrack.create(1L).apply {
                manga_id = provider.localMangaId ?: 0L
                remote_id = provider.remoteId
                library_id = provider.libraryId
                title = entry.title
                total_chapters = provider.totalUnits
                last_chapter_read = change.progress.coerceAtLeast(0.0)
                score = localScoreToRemote(change.score, service.getScoreList(), service::indexToScore) { it }
                status = when (change.status.uppercase()) {
                    "CURRENT", "READING" -> eu.kanade.tachiyomi.data.track.myanimelist.MyAnimeList.READING
                    "PLANNING", "PLAN_TO_READ" -> eu.kanade.tachiyomi.data.track.myanimelist.MyAnimeList.PLAN_TO_READ
                    "COMPLETED" -> eu.kanade.tachiyomi.data.track.myanimelist.MyAnimeList.COMPLETED
                    "PAUSED", "ON_HOLD" -> eu.kanade.tachiyomi.data.track.myanimelist.MyAnimeList.ON_HOLD
                    "DROPPED" -> eu.kanade.tachiyomi.data.track.myanimelist.MyAnimeList.DROPPED
                    "REPEATING", "REREADING" -> eu.kanade.tachiyomi.data.track.myanimelist.MyAnimeList.REREADING
                    else -> eu.kanade.tachiyomi.data.track.myanimelist.MyAnimeList.PLAN_TO_READ
                }
                tracking_url = provider.trackingUrl
                started_reading_date = change.startedAt
                finished_reading_date = change.finishedAt
            }
            val updated = service.update(track, didReadChapter = false)
            provider.localMangaId?.let {
                updated.toMangaDomainTrack(idRequired = false)?.let { domain ->
                    Injekt.get<android.app.Application>().appGraph.insertMangaTrack.await(domain)
                }
            }
            updated.status.toString()
        }
    }

    private suspend fun syncAniList(change: PendingTrackerChange) {
        val aniList = trackerManager.aniList
        check(aniList.isLoggedIn) { "AniList is not connected." }
        val remoteStatus = when (change.status.uppercase()) {
            "CURRENT", "WATCHING", "READING" -> "CURRENT"
            "PLANNING", "PLAN_TO_WATCH", "PLAN_TO_READ" -> "PLANNING"
            "COMPLETED" -> "COMPLETED"
            "PAUSED", "ON_HOLD" -> "PAUSED"
            "DROPPED" -> "DROPPED"
            "REPEATING", "REWATCHING", "REREADING" -> "REPEATING"
            else -> null
        }
        val result = aniList.api.updateMediaProgress(
            mediaId = changeEntryRemoteId(change),
            progress = change.progress.roundToInt().coerceAtLeast(0),
            status = remoteStatus,
            score = (change.score * 10.0).roundToInt().coerceIn(0, 100),
        )
        result.getOrThrow()
    }

    private suspend fun syncLinkedAnime(change: PendingTrackerChange, provider: ProviderTrackingState): Long {
        val tracker = trackerManager.get(change.trackerId) ?: error("Tracker is no longer available.")
        val service = tracker.animeService
        val localAnimeId = provider.localAnimeId ?: error("This tracker change is missing its local anime link.")
        val existing = getAnimeTracks.await(localAnimeId)
            .firstOrNull { it.trackerId == change.trackerId }
            ?: error("This title is no longer linked to ${tracker.name}.")
        val dbTrack = existing.toAnimeDbTrack().apply {
            last_episode_seen = change.progress.coerceAtLeast(0.0)
            total_episodes = maxOf(total_episodes, provider.totalUnits)
            score = localScoreToRemote(change.score, service.getScoreList(), service::indexToScore) { nativeScore ->
                service.get10PointScore(existing.copy(score = nativeScore))
            }
            status = linkedTrackerNativeStatus(
                mediaType = "ANIME",
                normalizedStatus = change.status,
                providerName = tracker.name,
                activeStatus = service.getWatchingStatus(),
                completionStatus = service.getCompletionStatus(),
                repeatingStatus = service.getRewatchingStatus(),
                planningStatus = when (tracker.id) {
                    trackerManager.jellyfin.id -> Jellyfin.UNSEEN
                    trackerManager.tmdb.id -> Tmdb.PLAN_TO_WATCH
                    trackerManager.comick.id -> Comick.PLAN_TO_WATCH
                    else -> null
                },
                pausedStatus = when (tracker.id) {
                    trackerManager.tmdb.id -> Tmdb.ON_HOLD
                    trackerManager.comick.id -> Comick.ON_HOLD
                    else -> null
                },
                droppedStatus = when (tracker.id) {
                    trackerManager.tmdb.id -> Tmdb.DROPPED
                    trackerManager.comick.id -> Comick.DROPPED
                    else -> null
                },
                availableStatuses = service.getStatusListAnime(),
            )
            if (change.startedAt > 0L) started_watching_date = change.startedAt
            if (change.finishedAt > 0L) finished_watching_date = change.finishedAt
        }
        val updated = service.update(dbTrack, didWatchEpisode = false)
        val domain = updated.toAnimeDomainTrack(idRequired = false) ?: error("Provider update returned an invalid track.")
        Injekt.get<android.app.Application>().appGraph.insertAnimeTrack.await(domain)
        return updated.status
    }

    private suspend fun syncLinkedManga(change: PendingTrackerChange, provider: ProviderTrackingState): Long {
        val tracker = trackerManager.get(change.trackerId) ?: error("Tracker is no longer available.")
        val service = tracker.mangaService
        val localMangaId = provider.localMangaId ?: error("This tracker change is missing its local manga link.")
        val existing = getMangaTracks.await(localMangaId)
            .firstOrNull { it.trackerId == change.trackerId }
            ?: error("This title is no longer linked to ${tracker.name}.")
        val dbTrack = existing.toMangaDbTrack().apply {
            last_chapter_read = change.progress.coerceAtLeast(0.0)
            total_chapters = maxOf(total_chapters, provider.totalUnits)
            score = localScoreToRemote(change.score, service.getScoreList(), service::indexToScore) { nativeScore ->
                service.get10PointScore(existing.copy(score = nativeScore))
            }
            status = linkedTrackerNativeStatus(
                mediaType = "MANGA",
                normalizedStatus = change.status,
                providerName = tracker.name,
                activeStatus = service.getReadingStatus(),
                completionStatus = service.getCompletionStatus(),
                repeatingStatus = service.getRereadingStatus(),
                planningStatus = when (tracker.id) {
                    trackerManager.komga.id -> Komga.UNREAD
                    trackerManager.mangaUpdates.id -> MangaUpdates.WISH_LIST
                    trackerManager.kavita.id -> Kavita.UNREAD
                    trackerManager.suwayomi.id -> Suwayomi.UNREAD
                    trackerManager.comick.id -> Comick.PLAN_TO_READ
                    else -> null
                },
                pausedStatus = when (tracker.id) {
                    trackerManager.mangaUpdates.id -> MangaUpdates.ON_HOLD_LIST
                    trackerManager.comick.id -> Comick.ON_HOLD
                    else -> null
                },
                droppedStatus = when (tracker.id) {
                    trackerManager.mangaUpdates.id -> MangaUpdates.UNFINISHED_LIST
                    trackerManager.comick.id -> Comick.DROPPED
                    else -> null
                },
                availableStatuses = service.getStatusListManga(),
            )
            if (change.startedAt > 0L) started_reading_date = change.startedAt
            if (change.finishedAt > 0L) finished_reading_date = change.finishedAt
        }
        val updated = service.update(dbTrack, didReadChapter = false)
        val domain = updated.toMangaDomainTrack(idRequired = false) ?: error("Provider update returned an invalid track.")
        Injekt.get<android.app.Application>().appGraph.insertMangaTrack.await(domain)
        return updated.status
    }

    private fun localScoreToRemote(
        score: Double,
        values: List<String>,
        mapper: (Int) -> Double,
        normalizeProviderScore: (Double) -> Double,
    ): Double {
        if (values.isEmpty() || score <= 0.0) return 0.0
        val bestIndex = values.indices.minByOrNull { index ->
            abs(normalizeProviderScore(mapper(index)) - score)
        } ?: return 0.0
        return mapper(bestIndex)
    }

    private fun changeEntryRemoteId(change: PendingTrackerChange): Long {
        val entry = store.snapshot.value.entries.firstOrNull { it.id == change.entryId }
        return entry?.providers?.firstOrNull { it.trackerId == change.trackerId }?.remoteId
            ?: error("AniList media ID is missing.")
    }

    private fun enqueueSync() = scheduleTrackerSync(appContext)
}

/** Enqueues the shared durable tracker queue after account credentials change. */
fun scheduleTrackerSync(context: Context) {
    val constraints = Constraints.Builder()
        .setRequiredNetworkType(NetworkType.CONNECTED)
        .build()
    val request = OneTimeWorkRequestBuilder<TrackerSyncWorker>()
        .setConstraints(constraints)
        .build()
    WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
        TrackerSyncWorker.UNIQUE_WORK_NAME,
        ExistingWorkPolicy.REPLACE,
        request,
    )
}
