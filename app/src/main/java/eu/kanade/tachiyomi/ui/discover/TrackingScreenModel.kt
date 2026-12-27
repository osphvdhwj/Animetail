package eu.kanade.tachiyomi.ui.discover

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.binding
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import eu.kanade.domain.discover.DiscoverPreferences
import eu.kanade.tachiyomi.data.discover.cache.CachedAnimeEntry
import eu.kanade.tachiyomi.data.discover.cache.CachedMangaEntry
import eu.kanade.tachiyomi.data.discover.cache.DiscoverCacheStore
import eu.kanade.tachiyomi.data.discover.cache.TrackerCacheData
import eu.kanade.tachiyomi.data.discover.tracking.LocalTrackerEntry
import eu.kanade.tachiyomi.data.discover.tracking.LocalTrackerSnapshot
import eu.kanade.tachiyomi.data.discover.tracking.ProviderTrackingState
import eu.kanade.tachiyomi.data.discover.tracking.TrackerLibraryCoordinator
import eu.kanade.tachiyomi.data.discover.tracking.TrackerProviderCapabilities
import eu.kanade.tachiyomi.data.discover.tracking.TrackerSyncReport
import eu.kanade.tachiyomi.data.discover.tracking.TrackerCatalogItem
import eu.kanade.tachiyomi.data.discover.tracking.trackerCatalogSupport
import eu.kanade.tachiyomi.data.track.TrackerManager
import eu.kanade.tachiyomi.data.track.AnimeTracker
import eu.kanade.tachiyomi.data.track.MangaTracker
import eu.kanade.tachiyomi.data.track.anilist.Anilist
import tachiyomi.domain.track.anime.interactor.GetAnimeTracks
import tachiyomi.domain.track.manga.interactor.GetMangaTracks
import eu.kanade.tachiyomi.data.track.anilist.dto.ALAnime
import eu.kanade.tachiyomi.data.track.model.AiringEpisode
import eu.kanade.tachiyomi.data.track.model.AnimeTrackSearch
import eu.kanade.tachiyomi.data.track.model.MangaTrackSearch
import eu.kanade.tachiyomi.ui.discover.components.AiringDay
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get
import java.util.Calendar
import java.util.TimeZone

/** Minimum delay between a keystroke and issuing a tracker search. */
private const val SEARCH_DEBOUNCE_MS = 350L

/** Airing schedule cache is only trusted for 3 hours before refreshing. */
private const val AIRING_CACHE_TTL_MS = 3 * 3600 * 1000L

/** Prevents cancelled, superseded screen operations from publishing stale completion state. */
internal class TrackingRequestGeneration {
    private var current = 0L

    @Synchronized
    fun next(): Long = ++current

    @Synchronized
    fun isCurrent(generation: Long): Boolean = current == generation
}

/**
 * Enumeration of all supported tracking services and catalog providers for the Discover module.
 *
 * @property id The numeric tracker ID matching TrackerManager constants.
 * @property displayName Human-readable label for UI rendering.
 * @property supportsAnime Indicates whether this tracker can provide anime listings.
 * @property supportsManga Indicates whether this tracker can provide manga listings.
 */
enum class TrackerSource(
    val id: Long,
    val displayName: String,
    val supportsAnime: Boolean,
    val supportsManga: Boolean
) {
    ANILIST(TrackerManager.ANILIST, "AniList", true, true),
    MYANIMELIST(TrackerManager.MYANIMELIST, "MyAnimeList", true, true),
    KITSU(TrackerManager.KITSU, "Kitsu", true, true),
    SHIKIMORI(TrackerManager.SHIKIMORI, "Shikimori", true, true),
    BANGUMI(TrackerManager.BANGUMI, "Bangumi", true, true),
    SIMKL(TrackerManager.SIMKL, "Simkl", true, false),
    MANGAUPDATES(7L, "MangaUpdates", false, true),
    TRAKT(TrackerManager.TRAKT, "Trakt", true, false),
    SUWAYOMI(9L, "Suwayomi", true, true),
    KOMGA(6L, "Komga", false, true),
    KAVITA(TrackerManager.KAVITA, "Kavita", false, true),
    JELLYFIN(TrackerManager.JELLYFIN, "Jellyfin", true, false),
    TMDB(200L, "TMDB", true, false),
    HIKKA(10L, "Hikka", true, true),
    MANGABAKA(TrackerManager.MANGABAKA, "MangaBaka", false, true);

    fun isTrackerLoggedIn(trackerManager: TrackerManager): Boolean {
        return trackerManager.get(id)?.isLoggedIn ?: false
    }
}

/**
 * ScreenModel coordinating state and asynchronous operations for the Discover tab.
 *
 * Responsibilities:
 * - Manages discovery feed state [TrackingState] with automatic fallback to persistent local cache.
 * - Handles live search queries with coroutine debounce/cancellation of stale network requests.
 * - Fetches 7-day UTC airing schedules via AniList GraphQL API.
 * - Manages modal bottom sheets for anime/manga details preview.
 */
@Inject
@ViewModelKey
@ContributesIntoMap(AppScope::class, binding = binding<ViewModel>())
class TrackingScreenModel(
    private val context: Context,
    private val trackerManager: TrackerManager,
    private val cacheStore: DiscoverCacheStore,
    private val getAnimeTracks: GetAnimeTracks,
    private val getMangaTracks: GetMangaTracks,
    private val discoverPreferences: DiscoverPreferences,
) : ViewModel() {

    private val trackerLibrary by lazy {
        TrackerLibraryCoordinator(
            context = context.applicationContext,
            trackerManager = trackerManager,
            getAnimeTracks = getAnimeTracks,
            getMangaTracks = getMangaTracks,
        )
    }

    val trackerLibraryState: StateFlow<LocalTrackerSnapshot> by lazy { trackerLibrary.store.snapshot }

    private val _aniListScoreFormat = MutableStateFlow("POINT_100")
    val aniListScoreFormat: StateFlow<String> = _aniListScoreFormat.asStateFlow()

    private val _aniListRefreshing = MutableStateFlow(false)
    val aniListRefreshing: StateFlow<Boolean> = _aniListRefreshing.asStateFlow()
    private val _aniListLastSyncAt = MutableStateFlow<Long?>(null)
    val aniListLastSyncAt: StateFlow<Long?> = _aniListLastSyncAt.asStateFlow()
    private val _aniListSyncError = MutableStateFlow<String?>(null)
    val aniListSyncError: StateFlow<String?> = _aniListSyncError.asStateFlow()

    private val _trackerProviderCapabilities = MutableStateFlow<List<TrackerProviderCapabilities>>(emptyList())
    val trackerProviderCapabilities: StateFlow<List<TrackerProviderCapabilities>> = _trackerProviderCapabilities.asStateFlow()

    private val _trackerSyncReport = MutableStateFlow(TrackerSyncReport())
    val trackerSyncReport: StateFlow<TrackerSyncReport> = _trackerSyncReport.asStateFlow()

    private val _isImportingTrackerAccounts = MutableStateFlow(false)
    val isImportingTrackerAccounts: StateFlow<Boolean> = _isImportingTrackerAccounts.asStateFlow()

    private val _state = MutableStateFlow<TrackingState>(TrackingState.Loading)
    val state: StateFlow<TrackingState> = _state.asStateFlow()

    private val _selectedTracker = MutableStateFlow(TrackerSource.ANILIST)
    val selectedTracker: StateFlow<TrackerSource> = _selectedTracker.asStateFlow()

    private val _searchQuery = MutableStateFlow<String?>(null)
    val searchQuery: StateFlow<String?> = _searchQuery.asStateFlow()

    private val _selectedAnimeDetails = MutableStateFlow<AnimeTrackSearch?>(null)
    val selectedAnimeDetails: StateFlow<AnimeTrackSearch?> = _selectedAnimeDetails.asStateFlow()

    private val _selectedMangaDetails = MutableStateFlow<MangaTrackSearch?>(null)
    val selectedMangaDetails: StateFlow<MangaTrackSearch?> = _selectedMangaDetails.asStateFlow()

    private val _selectedAiringDay = MutableStateFlow(AiringDay.TODAY)
    val selectedAiringDay: StateFlow<AiringDay> = _selectedAiringDay.asStateFlow()

    private val _airingSchedule = MutableStateFlow<List<AiringEpisode>>(emptyList())
    val airingSchedule: StateFlow<List<AiringEpisode>> = _airingSchedule.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private val _isSwipeMode = MutableStateFlow(false)
    val isSwipeMode: StateFlow<Boolean> = _isSwipeMode.asStateFlow()

    private var currentJob: Job? = null
    private val trackingGeneration = TrackingRequestGeneration()
    private var airingJob: Job? = null
    private val airingGeneration = TrackingRequestGeneration()
    private var searchDebounceJob: Job? = null
    private var refreshJob: Job? = null
    private val refreshGeneration = TrackingRequestGeneration()
    private val filterGeneration = TrackingRequestGeneration()

    init {
        loadInitialData()
        loadTrackerLibrary()
    }

    private fun loadInitialData() {
        viewModelScope.launch {
            val trackerGeneration = trackingGeneration.next()
            val airingRequestGeneration = airingGeneration.next()
            val tracker = _selectedTracker.value
            val cached = cacheStore.loadTrackerCache(tracker)
            if (trackingGeneration.isCurrent(trackerGeneration)) {
                if (cached != null && (cached.trendingAnime.isNotEmpty() || cached.trendingManga.isNotEmpty())) {
                    _state.update {
                        TrackingState.Success(
                            trendingAnime = cached.trendingAnime.map { it.toAnimeTrackSearch(tracker.id) },
                            popularAnime = cached.popularAnime.map { it.toAnimeTrackSearch(tracker.id) },
                            trendingManga = cached.trendingManga.map { it.toMangaTrackSearch(tracker.id) },
                            popularManga = cached.popularManga.map { it.toMangaTrackSearch(tracker.id) },
                            trackerSource = tracker,
                            isCached = true,
                        )
                    }
                } else {
                    loadTracking()
                }
            }

            val cachedAiring = cacheStore.loadAiringCache(maxAgeMs = AIRING_CACHE_TTL_MS, key = "week")
            if (airingGeneration.isCurrent(airingRequestGeneration)) {
                if (!cachedAiring.isNullOrEmpty()) {
                    _airingSchedule.value = cachedAiring
                } else {
                    loadAiringSchedule(AiringDay.WEEK)
                }
            }

            maybeAutoRefreshCaches()
        }
    }

    /**
     * Preloads tracker caches in the background when the last preload is older than the
     * user's configured [DiscoverPreferences.autoRefreshIntervalHours] interval.
     */
    private suspend fun maybeAutoRefreshCaches() {
        val intervalHours = discoverPreferences.autoRefreshIntervalHours().get()
        if (intervalHours <= 0) return
        val lastPreload = discoverPreferences.lastPreloadTimestamp().get()
        val now = System.currentTimeMillis()
        if (now - lastPreload < intervalHours * 3_600_000L) return

        try {
            cacheStore.preloadAllTrackers(force = false)
            // Advance the cooldown only after a successful preload. Otherwise a transient
            // network or storage failure would suppress retries for the full user interval.
            discoverPreferences.lastPreloadTimestamp().set(now)
        } catch (error: Throwable) {
            if (error is kotlinx.coroutines.CancellationException) throw error
            // Background preload is best-effort; leave the timestamp unchanged so a later
            // screen visit can retry instead of treating this failed attempt as fresh data.
        }
    }

    /**
     * Loads Animetail-linked tracking rows into the persistent cross-provider library.
     * Full account imports are currently implemented for MyAnimeList, Kitsu, Shikimori,
     * Bangumi, Simkl, MangaBaka, and Hikka. AniList currently supports existing linked
     * entries but does not yet expose a full account-library import in its adapter.
     */
    fun loadTrackerLibrary(importRemoteAccounts: Boolean = false) {
        trackerLibrary.schedulePendingSync()
        viewModelScope.launch {
            try {
                _trackerProviderCapabilities.value = trackerLibrary.providerCapabilities()
                _trackerSyncReport.value = trackerLibrary.importConnectedServices(importRemoteAccounts)
                trackerLibrary.snapshot()
            } catch (error: Exception) {
                if (error is kotlinx.coroutines.CancellationException) throw error
                _trackerSyncReport.value = TrackerSyncReport(
                    failed = 1,
                    providerErrors = mapOf(
                        0L to (error.message ?: "The local tracker library could not be read."),
                    ),
                )
            }
        }
    }

    fun importAllTrackerAccounts() {
        if (_isImportingTrackerAccounts.value) return
        viewModelScope.launch {
            _isImportingTrackerAccounts.value = true
            try {
                _trackerProviderCapabilities.value = trackerLibrary.providerCapabilities()
                _trackerSyncReport.value = trackerLibrary.importConnectedServices(importRemoteAccounts = true)
                trackerLibrary.snapshot()
            } catch (error: Exception) {
                if (error is kotlinx.coroutines.CancellationException) throw error
                _trackerSyncReport.value = TrackerSyncReport(
                    failed = 1,
                    providerErrors = mapOf(0L to (error.message ?: "Account import failed.")),
                )
            } finally {
                _isImportingTrackerAccounts.value = false
            }
        }
    }

    /** Local-first edit. It remains saved even when the device has no connection. */
    fun updateOfflineTrackerEntry(
        entryId: String,
        progress: Double,
        status: String,
        score: Double,
        startedAt: Long? = null,
        finishedAt: Long? = null,
        targetTrackerIds: Set<Long>? = null,
    ) {
        viewModelScope.launch {
            trackerLibrary.updateOffline(
                entryId = entryId,
                progress = progress,
                status = status,
                score = score,
                startedAt = startedAt,
                finishedAt = finishedAt,
                targetTrackerIds = targetTrackerIds,
            )
        }
    }

    fun refreshAniListWorkspace() {
        if (_aniListRefreshing.value) return
        viewModelScope.launch {
            _aniListRefreshing.value = true
            _aniListSyncError.value = null
            try {
                _aniListScoreFormat.value = trackerManager.aniList.api.getCurrentUser().scoreFormat
                _trackerProviderCapabilities.value = trackerLibrary.providerCapabilities()
                val report = trackerLibrary.importConnectedServices(importRemoteAccounts = true)
                _trackerSyncReport.value = report
                trackerLibrary.snapshot()
                report.providerErrors[TrackerManager.ANILIST]?.let { throw IllegalStateException(it) }
                _aniListLastSyncAt.value = System.currentTimeMillis()
            } catch (error: Throwable) {
                if (error is kotlinx.coroutines.CancellationException) throw error
                _aniListSyncError.value = error.message?.takeIf { it.isNotBlank() } ?: "Sync failed. Please retry."
            } finally {
                _aniListRefreshing.value = false
            }
        }
    }

    fun updateAniListEntry(mediaId: Int, isAnime: Boolean, status: String?, progress: Int?, score: Float?, startDate: String?, endDate: String?, isPrivate: Boolean?) {
        viewModelScope.launch {
            val rawScore = score?.let { value -> when (_aniListScoreFormat.value) {
                "POINT_10", "POINT_10_DECIMAL" -> (value * 10f).toInt()
                "POINT_5" -> (value * 20f).toInt()
                "POINT_3" -> listOf(0, 33, 67, 100)[value.toInt().coerceIn(0, 3)]
                else -> value.toInt()
            } }
            trackerManager.aniList.api.updateMediaProgress(mediaId.toLong(), progress ?: 0, status, rawScore, startDate, endDate, isPrivate).getOrThrow()
            refreshAniListWorkspace()
        }
    }

    fun deleteAniListEntry(mediaId: Int, isAnime: Boolean) {
        viewModelScope.launch {
            val provider = trackerLibraryState.value.entries.firstOrNull { e -> e.providers.any { it.trackerId == TrackerManager.ANILIST && it.remoteId == mediaId.toLong() } }?.providers?.firstOrNull { it.trackerId == TrackerManager.ANILIST } ?: return@launch
            trackerManager.aniList.api.deleteMediaListEntry(provider.libraryId ?: return@launch).getOrThrow()
            refreshAniListWorkspace()
        }
    }

    suspend fun searchAniListRemote(query: String, isAnime: Boolean): List<AniListSearchResult> {
        if (query.isBlank()) return emptyList()
        return if (isAnime) {
            trackerManager.aniList.api.searchAnime(query).map { item ->
                AniListSearchResult(item.remote_id.toInt(), item.title, null, item.cover_url, item.publishing_type, item.total_episodes.takeIf { it > 0 }?.toInt(), null, item.start_date.substringBefore('-').toIntOrNull(), item.publishing_status)
            }
        } else {
            trackerManager.aniList.api.search(query).map { item ->
                AniListSearchResult(item.remote_id.toInt(), item.title, null, item.cover_url, item.publishing_type, null, item.total_chapters.takeIf { it > 0 }?.toInt(), item.start_date.substringBefore('-').toIntOrNull(), item.publishing_status)
            }
        }
    }

    suspend fun searchProviderCatalog(
        trackerId: Long,
        query: String,
        isManga: Boolean,
    ): List<TrackerCatalogItem> {
        val normalizedQuery = query.trim()
        if (normalizedQuery.isBlank()) return emptyList()
        check(trackerCatalogSupport(trackerId).supportsSearch) {
            "Catalogue search is not exposed by this provider adapter."
        }
        val tracker = trackerManager.get(trackerId)
            ?: throw IllegalArgumentException("The selected tracking provider is unavailable.")

        val results = if (isManga) {
            val adapter = tracker as? MangaTracker
                ?: throw UnsupportedOperationException("${tracker.name} does not support manga.")
            adapter.searchManga(normalizedQuery).map { result ->
                TrackerCatalogItem(
                    remoteId = result.remote_id,
                    title = result.title,
                    coverUrl = result.cover_url.takeIf { it.isNotBlank() },
                    summary = result.summary,
                    authors = result.authors,
                    artists = result.artists,
                    totalUnits = result.total_chapters,
                    publishingStatus = result.publishing_status,
                    publishingType = result.publishing_type,
                    startDate = result.start_date,
                    trackingUrl = result.tracking_url,
                )
            }
        } else {
            val adapter = tracker as? AnimeTracker
                ?: throw UnsupportedOperationException("${tracker.name} does not support anime.")
            adapter.searchAnime(normalizedQuery).map { result ->
                TrackerCatalogItem(
                    remoteId = result.remote_id,
                    title = result.title,
                    coverUrl = result.cover_url.takeIf { it.isNotBlank() },
                    summary = result.summary,
                    authors = result.authors,
                    artists = result.artists,
                    totalUnits = result.total_episodes,
                    publishingStatus = result.publishing_status,
                    publishingType = result.publishing_type,
                    startDate = result.start_date,
                    trackingUrl = result.tracking_url,
                )
            }
        }
        return results.filter { it.remoteId > 0L && it.title.isNotBlank() }.distinctBy { it.remoteId }
    }

    suspend fun addProviderCatalogEntry(
        trackerId: Long,
        item: TrackerCatalogItem,
        isManga: Boolean,
    ) {
        trackerLibrary.addCatalogEntry(trackerId, item, isManga)
        trackerLibrary.snapshot()
    }

    fun addAniListEntry(mediaId: Int, isAnime: Boolean, status: String) {
        viewModelScope.launch {
            val normalized = status.uppercase()
            if (isAnime) {
                val track = eu.kanade.tachiyomi.data.database.models.anime.AnimeTrack.create(TrackerManager.ANILIST).apply {
                    remote_id = mediaId.toLong()
                    this.status = when (normalized) {
                        "CURRENT" -> Anilist.WATCHING
                        "COMPLETED" -> Anilist.COMPLETED
                        "PAUSED" -> Anilist.ON_HOLD
                        "DROPPED" -> Anilist.DROPPED
                        else -> Anilist.PLAN_TO_WATCH
                    }
                    last_episode_seen = 0.0
                    private = false
                }
                trackerManager.aniList.api.addLibAnime(track)
            } else {
                val track = eu.kanade.tachiyomi.data.database.models.manga.MangaTrack.create(TrackerManager.ANILIST).apply {
                    remote_id = mediaId.toLong()
                    this.status = when (normalized) {
                        "CURRENT" -> Anilist.READING
                        "COMPLETED" -> Anilist.COMPLETED
                        "PAUSED" -> Anilist.ON_HOLD
                        "DROPPED" -> Anilist.DROPPED
                        else -> Anilist.PLAN_TO_READ
                    }
                    last_chapter_read = 0.0
                    private = false
                }
                trackerManager.aniList.api.addLibManga(track)
            }
            refreshAniListWorkspace()
        }
    }

    /** Add a standalone entry to the local library without requiring a provider account. */
    fun addOfflineTrackerEntry(
        title: String,
        mediaType: String,
        totalUnits: Long = 0L,
        coverUrl: String? = null,
        description: String? = null,
        tags: List<String> = emptyList(),
        notes: String = "",
    ) {
        viewModelScope.launch {
            trackerLibrary.addLocalEntry(
                LocalTrackerEntry(
                    id = "",
                    mediaType = mediaType.uppercase(),
                    title = title.trim(),
                    totalUnits = totalUnits.coerceAtLeast(0L),
                    coverUrl = coverUrl,
                    description = description,
                    tags = tags,
                    notes = notes,
                ),
            )
        }
    }

    fun saveOfflineTrackerEntry(entryId: String, status: String, score: Double, notes: String, tags: List<String>) {
        viewModelScope.launch {
            trackerLibrary.updateLocalEntry(entryId, status, score, notes, tags)
        }
    }

    fun updateOfflineTrackerDetails(entryId: String, notes: String, tags: List<String>) {
        viewModelScope.launch {
            trackerLibrary.updateLocalDetails(entryId, notes, tags)
        }
    }

    fun removeOfflineTrackerEntry(entryId: String) {
        viewModelScope.launch {
            trackerLibrary.removeLocalEntry(entryId)
        }
    }

    fun setTrackerProviderSyncEnabled(trackerId: Long, enabled: Boolean) {
        viewModelScope.launch {
            trackerLibrary.store.setProviderSyncEnabled(trackerId, enabled)
            trackerLibrary.snapshot()
            if (enabled) trackerLibrary.schedulePendingSync()
        }
    }

    fun syncPendingTrackerChanges() {
        viewModelScope.launch {
            _trackerSyncReport.value = trackerLibrary.syncPending()
            trackerLibrary.snapshot()
        }
    }

    fun keepLocalTrackerConflict(conflictId: String) {
        viewModelScope.launch {
            trackerLibrary.store.keepLocalConflict(conflictId)
            trackerLibrary.snapshot()
        }
    }

    fun acceptRemoteTrackerConflict(conflictId: String) {
        viewModelScope.launch {
            trackerLibrary.store.acceptRemoteConflict(conflictId)
            trackerLibrary.snapshot()
        }
    }

    fun retryPermanentTrackerFailure(changeId: String) {
        viewModelScope.launch {
            trackerLibrary.retryPermanentFailure(changeId)
            trackerLibrary.snapshot()
        }
    }

    fun retryTrackerFailure(changeId: String) {
        viewModelScope.launch {
            trackerLibrary.retryFailedChange(changeId)
            trackerLibrary.snapshot()
        }
    }

    fun toggleSwipeMode() {
        _isSwipeMode.value = !_isSwipeMode.value
    }

    fun isTrackerLoggedIn(source: TrackerSource): Boolean {
        return source.isTrackerLoggedIn(trackerManager)
    }

    fun selectTracker(tracker: TrackerSource) {
        _selectedTracker.value = tracker
        loadTracking()
    }

    fun updateSearchQuery(query: String?) {
        _searchQuery.value = query
        searchDebounceJob?.cancel()
        searchDebounceJob = viewModelScope.launch {
            delay(SEARCH_DEBOUNCE_MS)
            loadTracking(query.orEmpty())
        }
    }

    fun selectAiringDay(day: AiringDay) {
        _selectedAiringDay.value = day
        if (_airingSchedule.value.isEmpty()) {
            loadAiringSchedule(AiringDay.WEEK)
        }
    }

    fun openAnimeDetails(anime: AnimeTrackSearch) {
        _selectedAnimeDetails.value = anime
    }

    fun openMangaDetails(manga: MangaTrackSearch) {
        _selectedMangaDetails.value = manga
    }

    fun closeDetails() {
        _selectedAnimeDetails.value = null
        _selectedMangaDetails.value = null
    }

    fun loadAiringSchedule(day: AiringDay = AiringDay.WEEK, forceRefresh: Boolean = false): Job {
        val generation = airingGeneration.next()
        airingJob?.cancel()
        val job = viewModelScope.launch {
            refreshAiringSchedule(day, forceRefresh, generation)
        }
        airingJob = job
        return job
    }

    private suspend fun refreshAiringSchedule(
        @Suppress("UNUSED_PARAMETER") day: AiringDay = AiringDay.WEEK,
        forceRefresh: Boolean = false,
        generation: Long = airingGeneration.next(),
    ) {
        val cacheKey = "week"
        try {
            if (!forceRefresh) {
                val cached = cacheStore.loadAiringCache(maxAgeMs = AIRING_CACHE_TTL_MS, key = cacheKey)
                if (!cached.isNullOrEmpty()) {
                    if (airingGeneration.isCurrent(generation)) _airingSchedule.value = cached
                    return
                }
            }

            // Always fetch the full 7-day window starting today so Today rail & all Mon-Sun weekday tabs populate accurately.
            val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
            cal.set(Calendar.HOUR_OF_DAY, 0)
            cal.set(Calendar.MINUTE, 0)
            cal.set(Calendar.SECOND, 0)
            cal.set(Calendar.MILLISECOND, 0)

            val startTime = cal.timeInMillis / 1000L
            val endTime = startTime + (7L * 86400L)

            val page1 = trackerManager.aniList.getAiringSchedule(startTime, endTime, page = 1)
            val page2 = if (page1.size >= 40) {
                try {
                    trackerManager.aniList.getAiringSchedule(startTime, endTime, page = 2)
                } catch (error: Throwable) {
                    if (error is kotlinx.coroutines.CancellationException) throw error
                    emptyList()
                }
            } else {
                emptyList()
            }
            val episodes = (page1 + page2).distinctBy { it.id }
            if (!airingGeneration.isCurrent(generation)) return
            _airingSchedule.value = episodes
            if (episodes.isNotEmpty()) {
                cacheStore.saveAiringCache(episodes, key = cacheKey)
            }
        } catch (e: Throwable) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            if (!airingGeneration.isCurrent(generation)) return
            val staleCached = cacheStore.loadAiringCache(maxAgeMs = null, key = cacheKey)
            if (!airingGeneration.isCurrent(generation)) return
            if (!staleCached.isNullOrEmpty()) {
                _airingSchedule.value = staleCached
            } else {
                _airingSchedule.value = emptyList()
            }
        }
    }

    fun loadTracking(query: String = _searchQuery.value.orEmpty(), forceRefresh: Boolean = false): Job {
        val generation = trackingGeneration.next()
        currentJob?.cancel()
        val job = viewModelScope.launch {
            refreshTracking(query, forceRefresh, generation)
        }
        currentJob = job
        return job
    }

    private suspend fun refreshTracking(query: String, forceRefresh: Boolean, generation: Long) {
        val tracker = _selectedTracker.value
        if (!forceRefresh && query.isBlank()) {
            val cached = cacheStore.loadTrackerCache(tracker)
            if (cached != null && (cached.trendingAnime.isNotEmpty() || cached.trendingManga.isNotEmpty())) {
                if (trackingGeneration.isCurrent(generation)) {
                    _state.update {
                        TrackingState.Success(
                            trendingAnime = cached.trendingAnime.map { it.toAnimeTrackSearch(tracker.id) },
                            popularAnime = cached.popularAnime.map { it.toAnimeTrackSearch(tracker.id) },
                            trendingManga = cached.trendingManga.map { it.toMangaTrackSearch(tracker.id) },
                            popularManga = cached.popularManga.map { it.toMangaTrackSearch(tracker.id) },
                            trackerSource = tracker,
                            isCached = true,
                        )
                    }
                }
                return
            }
        }

        if (!trackingGeneration.isCurrent(generation)) return
        _state.update { TrackingState.Loading }
        try {
            var trendingAnime: List<AnimeTrackSearch> = emptyList()
            var popularAnime: List<AnimeTrackSearch> = emptyList()
            var trendingManga: List<MangaTrackSearch> = emptyList()
            var popularManga: List<MangaTrackSearch> = emptyList()

            when (tracker) {
                TrackerSource.ANILIST -> {
                    val anilist = trackerManager.aniList
                    if (query.isNotBlank()) {
                        kotlinx.coroutines.supervisorScope {
                            val anime = async { runCatchingTrackerCall { anilist.searchAnime(query) }.getOrDefault(emptyList()) }
                            val manga = async { runCatchingTrackerCall { anilist.searchManga(query) }.getOrDefault(emptyList()) }
                            trendingAnime = anime.await()
                            trendingManga = manga.await()
                        }
                    } else {
                        kotlinx.coroutines.supervisorScope {
                            val trendingAnimeJob = async { runCatchingTrackerCall { anilist.getTrendingAnime(1) }.getOrDefault(emptyList()) }
                            val popularAnimeJob = async { runCatchingTrackerCall { anilist.getTrendingAnime(2) }.getOrDefault(emptyList()) }
                            val trendingMangaJob = async { runCatchingTrackerCall { anilist.getTrendingManga(1) }.getOrDefault(emptyList()) }
                            val popularMangaJob = async { runCatchingTrackerCall { anilist.getTrendingManga(2) }.getOrDefault(emptyList()) }
                            trendingAnime = trendingAnimeJob.await()
                            popularAnime = popularAnimeJob.await()
                            trendingManga = trendingMangaJob.await()
                            popularManga = popularMangaJob.await()
                        }
                    }
                }
                TrackerSource.MYANIMELIST -> {
                    val mal = trackerManager.myAnimeList
                    kotlinx.coroutines.supervisorScope {
                        val animeJob = async {
                            runCatchingTrackerCall {
                                if (query.isNotBlank()) mal.searchAnime(query) else mal.getPopularAnime()
                            }.getOrDefault(emptyList())
                        }
                        val mangaJob = async {
                            runCatchingTrackerCall {
                                if (query.isNotBlank()) mal.searchManga(query) else mal.getPopularManga()
                            }.getOrDefault(emptyList())
                        }
                        trendingAnime = animeJob.await()
                        trendingManga = mangaJob.await()
                    }
                }
                TrackerSource.KITSU -> {
                    val kitsu = trackerManager.kitsu
                    val q = query.ifBlank { "a" }
                    kotlinx.coroutines.supervisorScope {
                        val animeJob = async { runCatchingTrackerCall { kitsu.searchAnime(q) }.getOrDefault(emptyList()) }
                        val mangaJob = async { runCatchingTrackerCall { kitsu.searchManga(q) }.getOrDefault(emptyList()) }
                        trendingAnime = animeJob.await()
                        trendingManga = mangaJob.await()
                    }
                }
                TrackerSource.SHIKIMORI -> {
                    val shikimori = trackerManager.shikimori
                    val q = query.ifBlank { "" }
                    kotlinx.coroutines.supervisorScope {
                        val animeJob = async { runCatchingTrackerCall { shikimori.searchAnime(q) }.getOrDefault(emptyList()) }
                        val mangaJob = async { runCatchingTrackerCall { shikimori.searchManga(q) }.getOrDefault(emptyList()) }
                        trendingAnime = animeJob.await()
                        trendingManga = mangaJob.await()
                    }
                }
                TrackerSource.BANGUMI -> {
                    val bangumi = trackerManager.bangumi
                    val q = query.ifBlank { "2024" }
                    kotlinx.coroutines.supervisorScope {
                        val animeJob = async { runCatchingTrackerCall { bangumi.searchAnime(q) }.getOrDefault(emptyList()) }
                        val mangaJob = async { runCatchingTrackerCall { bangumi.searchManga(q) }.getOrDefault(emptyList()) }
                        trendingAnime = animeJob.await()
                        trendingManga = mangaJob.await()
                    }
                }
                TrackerSource.SIMKL -> {
                    val simkl = trackerManager.simkl
                    val q = query.ifBlank { "a" }
                    trendingAnime = runCatchingTrackerCall { simkl.searchAnime(q) }.getOrDefault(emptyList())
                }
                TrackerSource.MANGAUPDATES -> {
                    val mu = trackerManager.mangaUpdates
                    val q = query.ifBlank { "a" }
                    trendingManga = runCatchingTrackerCall { mu.searchManga(q) }.getOrDefault(emptyList())
                }
                else -> {
                    val anilist = trackerManager.aniList
                    kotlinx.coroutines.supervisorScope {
                        if (query.isNotBlank()) {
                            val a = async { runCatchingTrackerCall { anilist.searchAnime(query) }.getOrDefault(emptyList()) }
                            val m = async { runCatchingTrackerCall { anilist.searchManga(query) }.getOrDefault(emptyList()) }
                            trendingAnime = a.await()
                            trendingManga = m.await()
                        } else {
                            val ta = async { runCatchingTrackerCall { anilist.getTrendingAnime(1) }.getOrDefault(emptyList()) }
                            val pa = async { runCatchingTrackerCall { anilist.getTrendingAnime(2) }.getOrDefault(emptyList()) }
                            val tm = async { runCatchingTrackerCall { anilist.getTrendingManga(1) }.getOrDefault(emptyList()) }
                            val pm = async { runCatchingTrackerCall { anilist.getTrendingManga(2) }.getOrDefault(emptyList()) }
                            trendingAnime = ta.await()
                            popularAnime = pa.await()
                            trendingManga = tm.await()
                            popularManga = pm.await()
                        }
                    }
                }
            }

            if (trendingAnime.isEmpty() && trendingManga.isEmpty() && popularAnime.isEmpty() && popularManga.isEmpty()) {
                val cachedFallback = if (query.isBlank()) cacheStore.loadTrackerCache(tracker) else null
                if (cachedFallback != null && (cachedFallback.trendingAnime.isNotEmpty() || cachedFallback.trendingManga.isNotEmpty())) {
                    if (trackingGeneration.isCurrent(generation)) {
                        _state.update {
                            TrackingState.Success(
                                trendingAnime = cachedFallback.trendingAnime.map { it.toAnimeTrackSearch(tracker.id) },
                                popularAnime = cachedFallback.popularAnime.map { it.toAnimeTrackSearch(tracker.id) },
                                trendingManga = cachedFallback.trendingManga.map { it.toMangaTrackSearch(tracker.id) },
                                popularManga = cachedFallback.popularManga.map { it.toMangaTrackSearch(tracker.id) },
                                trackerSource = tracker,
                                isCached = true,
                            )
                        }
                    }
                    return
                }
            }

            if (!trackingGeneration.isCurrent(generation)) return

            if (query.isBlank()) {
                cacheStore.saveTrackerCache(
                    TrackerCacheData(
                        trackerId = tracker.id,
                        trackerName = tracker.name,
                        timestamp = System.currentTimeMillis(),
                        trendingAnime = trendingAnime.map { it.toCached() },
                        popularAnime = popularAnime.map { it.toCached() },
                        trendingManga = trendingManga.map { it.toCached() },
                        popularManga = popularManga.map { it.toCached() },
                    )
                )
            }

            val rankedTrendingAnime = eu.kanade.tachiyomi.rust.RustCoreEngine.dedupeAndRankRemoteResults(
                query = query,
                items = trendingAnime,
                remoteIdSelector = { it.remote_id },
                titleSelector = { it.title },
            )
            val rankedTrendingManga = eu.kanade.tachiyomi.rust.RustCoreEngine.dedupeAndRankRemoteResults(
                query = query,
                items = trendingManga,
                remoteIdSelector = { it.remote_id },
                titleSelector = { it.title },
            )

            if (trackingGeneration.isCurrent(generation)) _state.update {
                TrackingState.Success(
                    trendingAnime = rankedTrendingAnime,
                    popularAnime = popularAnime,
                    trendingManga = rankedTrendingManga,
                    popularManga = popularManga,
                    trackerSource = tracker,
                    isCached = false,
                )
            }
        } catch (e: Throwable) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            if (!trackingGeneration.isCurrent(generation)) return
            // Trackers may also throw fatal stub errors (TODO/NotImplementedError), so
            // best-effort loads must catch Throwable, not just Exception.
            if (tracker != TrackerSource.ANILIST) {
                try {
                    val fallbackAnime = trackerManager.aniList.getTrendingAnime(1)
                    val fallbackManga = trackerManager.aniList.getTrendingManga(1)
                    if (!trackingGeneration.isCurrent(generation)) return
                    _state.update {
                        TrackingState.Success(
                            trendingAnime = fallbackAnime,
                            popularAnime = emptyList(),
                            trendingManga = fallbackManga,
                            popularManga = emptyList(),
                            trackerSource = TrackerSource.ANILIST,
                            isCached = false,
                        )
                    }
                    return
                } catch (fallbackError: Throwable) {
                    if (fallbackError is kotlinx.coroutines.CancellationException) throw fallbackError
                }
            }
            if (trackingGeneration.isCurrent(generation)) {
                _state.update { TrackingState.Error(e.message ?: "Failed to load tracking data") }
            }
        }
    }

    /**
     * Force-refreshes every tracker cache plus the current feed and airing schedule.
     * [TrackingState.isRefreshing][isRefreshing] stays true until all loads finish.
     */
    fun forceRefreshAllTrackers() {
        val generation = refreshGeneration.next()
        refreshJob?.cancel()
        // The full refresh owns fresh feed/schedule requests. Stop the screen-entry jobs
        // before starting it instead of leaving stale network calls running in parallel.
        currentJob?.cancel()
        airingJob?.cancel()
        refreshJob = viewModelScope.launch {
            _isRefreshing.value = true
            try {
                cacheStore.preloadAllTrackers(force = true)
                // A screen request may have started while the cache preload was suspended.
                // Supersede that request now, after preload, so this full refresh still runs.
                currentJob?.cancel()
                airingJob?.cancel()
                val trackingRequest = trackingGeneration.next()
                val airingRequest = airingGeneration.next()
                coroutineScope {
                    currentJob = launch {
                        refreshTracking(
                            query = _searchQuery.value.orEmpty(),
                            forceRefresh = true,
                            generation = trackingRequest,
                        )
                    }
                    airingJob = launch {
                        refreshAiringSchedule(
                            forceRefresh = true,
                            generation = airingRequest,
                        )
                    }
                }
            } finally {
                if (refreshGeneration.isCurrent(generation)) {
                    _isRefreshing.value = false
                }
            }
        }
    }

    // ── Deep media details (M4) ──────────────────────────────────────────────

    private val _deepDetailsState = MutableStateFlow<DeepDetailsState>(DeepDetailsState.Idle)
    val deepDetailsState: StateFlow<DeepDetailsState> = _deepDetailsState.asStateFlow()

    private var deepDetailsJob: Job? = null
    private val deepDetailsGeneration = TrackingRequestGeneration()

    /**
     * Loads rich media details (characters, staff, relations, reviews) for a media
     * entry, preferring the persistent cache and falling back to the GraphQL API.
     */
    fun loadDeepDetails(mediaId: Long, isAnime: Boolean, fallbackTitle: String? = null, sourceTracker: TrackerSource = _selectedTracker.value) {
        val generation = deepDetailsGeneration.next()
        deepDetailsJob?.cancel()
        deepDetailsJob = viewModelScope.launch {
            if (deepDetailsGeneration.isCurrent(generation)) {
                _deepDetailsState.value = DeepDetailsState.Loading
            }
            try {
                val resolvedAnilistId = if (sourceTracker == TrackerSource.ANILIST) {
                    mediaId
                } else {
                    val queryTitle = fallbackTitle?.trim().orEmpty()
                    if (queryTitle.isBlank()) {
                        if (deepDetailsGeneration.isCurrent(generation)) {
                            _deepDetailsState.value = DeepDetailsState.Idle
                        }
                        return@launch
                    }
                    if (isAnime) {
                        runCatchingTrackerCall { trackerManager.aniList.searchAnime(queryTitle).firstOrNull()?.remote_id }.getOrNull()
                    } else {
                        runCatchingTrackerCall { trackerManager.aniList.searchManga(queryTitle).firstOrNull()?.remote_id }.getOrNull()
                    } ?: run {
                        if (deepDetailsGeneration.isCurrent(generation)) {
                            _deepDetailsState.value = DeepDetailsState.Idle
                        }
                        return@launch
                    }
                }

                val cached = cacheStore.getDeepMediaDetails(resolvedAnilistId)
                if (cached != null) {
                    if (deepDetailsGeneration.isCurrent(generation)) {
                        _deepDetailsState.value = DeepDetailsState.Success(cached)
                    }
                    return@launch
                }

                val fresh = trackerManager.aniList.api.getDeepMediaDetails(resolvedAnilistId, isAnime)
                    .getOrElseRethrowingCancellation { e ->
                        if (deepDetailsGeneration.isCurrent(generation)) {
                            _deepDetailsState.value = DeepDetailsState.Error(e.message ?: "Failed to load details")
                        }
                        return@launch
                    }
                if (!deepDetailsGeneration.isCurrent(generation)) return@launch
                cacheStore.saveDeepMediaDetails(resolvedAnilistId, fresh, fresh.isReleasing)
                if (deepDetailsGeneration.isCurrent(generation)) {
                    _deepDetailsState.value = DeepDetailsState.Success(fresh)
                }
            } catch (e: Throwable) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                if (deepDetailsGeneration.isCurrent(generation)) {
                    _deepDetailsState.value = DeepDetailsState.Error("Failed to load details")
                }
            }
        }
    }

    fun clearDeepDetails() {
        deepDetailsGeneration.next()
        deepDetailsJob?.cancel()
        _deepDetailsState.value = DeepDetailsState.Idle
    }

    // ── Advanced filtering (M4) ──────────────────────────────────────────────

    private val _advancedFilter = MutableStateFlow<DailyALFilterState?>(null)
    val advancedFilter: StateFlow<DailyALFilterState?> = _advancedFilter.asStateFlow()

    private val _advancedFilterResults = MutableStateFlow<List<AnimeTrackSearch>>(emptyList())
    val advancedFilterResults: StateFlow<List<AnimeTrackSearch>> = _advancedFilterResults.asStateFlow()

    private val _isLoadingFilterResults = MutableStateFlow(false)
    val isLoadingFilterResults: StateFlow<Boolean> = _isLoadingFilterResults.asStateFlow()

    private var filterJob: Job? = null

    /**
     * Applies a [DailyALFilterState]: results come from the filter cache when fresh,
     * otherwise from the advanced-search GraphQL query, and are exposed as
     * [AnimeTrackSearch] items so the standard Discover result cards render them.
     */
    fun applyAdvancedFilter(filter: DailyALFilterState) {
        _advancedFilter.value = filter
        val generation = filterGeneration.next()
        filterJob?.cancel()
        filterJob = viewModelScope.launch {
            _isLoadingFilterResults.value = true
            try {
                val cacheKey = filter.toCacheKey()
                val cached = cacheStore.getAdvancedFilterCache(cacheKey)
                val results: List<AnimeTrackSearch>
                if (cached != null) {
                    results = cached.map { it.toAnimeTrackSearch() }
                } else {
                    val fresh = trackerManager.aniList.api.searchAdvanced(filter)
                        .getOrElseRethrowingCancellation {
                            _advancedFilterResults.value = emptyList()
                            return@launch
                        }
                    cacheStore.saveAdvancedFilterCache(cacheKey, fresh)
                    results = fresh.map { it.toAnimeTrackSearch() }
                }
                if (filterGeneration.isCurrent(generation)) {
                    _advancedFilterResults.value = results
                }
            } catch (error: Throwable) {
                if (error is kotlinx.coroutines.CancellationException) throw error
                if (filterGeneration.isCurrent(generation)) {
                    _advancedFilterResults.value = emptyList()
                }
            } finally {
                if (filterGeneration.isCurrent(generation)) {
                    _isLoadingFilterResults.value = false
                }
            }
        }
    }

    fun clearAdvancedFilter() {
        filterGeneration.next()
        filterJob?.cancel()
        _advancedFilter.value = null
        _advancedFilterResults.value = emptyList()
        _isLoadingFilterResults.value = false
    }

    // ── AniList profile & activity sync (M5) ─────────────────────────────────

    private val _profileState = MutableStateFlow<ProfileState>(ProfileState.Idle)
    val profileState: StateFlow<ProfileState> = _profileState.asStateFlow()

    private var profileJob: Job? = null
    private val profileGeneration = TrackingRequestGeneration()

    /**
     * Loads the logged-in AniList user's profile stats (streak-adjacent counts,
     * status and score distributions). No-ops into [ProfileState.NotLoggedIn]
     * when AniList isn't authenticated.
     */
    fun loadProfileStats() {
        val generation = profileGeneration.next()
        profileJob?.cancel()
        profileJob = viewModelScope.launch {
            val aniList = trackerManager.aniList
            if (!aniList.isLoggedIn) {
                if (profileGeneration.isCurrent(generation)) {
                    _profileState.value = ProfileState.NotLoggedIn
                }
                return@launch
            }
            if (profileGeneration.isCurrent(generation)) {
                _profileState.value = ProfileState.Loading
            }
            try {
                val stats = aniList.api.getUserProfileStats()
                    .getOrElseRethrowingCancellation { e ->
                        if (profileGeneration.isCurrent(generation)) {
                            _profileState.value = ProfileState.Error(e.message ?: "Failed to load profile")
                        }
                        return@launch
                    }
                if (profileGeneration.isCurrent(generation)) {
                    _profileState.value = ProfileState.Success(stats)
                }
            } catch (error: Throwable) {
                if (error is kotlinx.coroutines.CancellationException) throw error
                if (profileGeneration.isCurrent(generation)) {
                    _profileState.value = ProfileState.Error("Failed to load profile")
                }
            }
        }
    }

    /**
     * Upserts watch progress (and optionally status and a 0-100 raw score) for a
     * media entry on AniList, then refreshes the profile so counts stay in sync.
     */
    fun updateMediaProgress(mediaId: Long, progress: Int, status: String? = null, score: Int? = null) {
        viewModelScope.launch {
            try {
                trackerManager.aniList.api.updateMediaProgress(mediaId, progress, status, score)
                    .onSuccess { loadProfileStats() }
            } catch (error: Throwable) {
                if (error is kotlinx.coroutines.CancellationException) throw error
                // Best-effort remote edit; profile refresh surfaces any persistent failure
            }
        }
    }

    // ── AniList user lists (M7) ──────────────────────────────────────────────

    private val _userListState = MutableStateFlow<UserListState>(UserListState.Idle)
    val userListState: StateFlow<UserListState> = _userListState.asStateFlow()

    /** In-memory per-type+status cache of the user's list entries. */
    private val userListCache = mutableMapOf<String, List<DailyALUserListEntry>>()

    private var userListJob: Job? = null
    private val userListGeneration = TrackingRequestGeneration()

    /**
     * Loads the user's anime or manga list for a status (CURRENT / PLANNING /
     * COMPLETED / PAUSED / DROPPED), serving from the in-memory cache when available.
     */
    fun loadUserList(status: String, isManga: Boolean = false, forceRefresh: Boolean = false) {
        val cacheKey = userListCacheKey(status, isManga)
        val generation = userListGeneration.next()
        userListJob?.cancel()
        userListJob = viewModelScope.launch {
            val aniList = trackerManager.aniList
            if (!forceRefresh) {
                userListCache[cacheKey]?.let {
                    if (userListGeneration.isCurrent(generation)) {
                        _userListState.value = UserListState.Success(status, it)
                    }
                    return@launch
                }
                val localSnapshot = trackerLibrary.snapshot()
                val mediaType = if (isManga) "MANGA" else "ANIME"
                val cachedEntries = localSnapshot.entries
                    .filter { it.mediaType == mediaType }
                    .mapNotNull { it.toAniListUserListEntry() }
                    .filter { it.status == status }
                if (!userListGeneration.isCurrent(generation)) return@launch
                if (cachedEntries.isNotEmpty()) {
                    userListCache[cacheKey] = cachedEntries
                    _userListState.value = UserListState.Success(status, cachedEntries)
                    return@launch
                }
            }
            if (!userListGeneration.isCurrent(generation)) return@launch
            if (!aniList.isLoggedIn) {
                _userListState.value = UserListState.NotLoggedIn
                return@launch
            }
            _userListState.value = UserListState.Loading
            try {
                val result = if (isManga) {
                    aniList.api.getUserMangaList(status)
                } else {
                    aniList.api.getUserAnimeList(status)
                }
                val entries = result
                    .getOrElseRethrowingCancellation { e ->
                        if (userListGeneration.isCurrent(generation)) {
                            _userListState.value = UserListState.Error(e.message ?: "Failed to load list")
                        }
                        return@launch
                    }
                if (!userListGeneration.isCurrent(generation)) return@launch
                userListCache[cacheKey] = entries
                trackerLibrary.store.mergeProviderEntries(entries.map { it.toLocalTrackerEntry() })
                trackerLibrary.snapshot()
                if (userListGeneration.isCurrent(generation)) {
                    _userListState.value = UserListState.Success(status, entries)
                }
            } catch (error: Throwable) {
                if (error is kotlinx.coroutines.CancellationException) throw error
                if (userListGeneration.isCurrent(generation)) {
                    _userListState.value = UserListState.Error("Failed to load list")
                }
            }
        }
    }

    private fun userListCacheKey(status: String, isManga: Boolean) = "${if (isManga) "MANGA" else "ANIME"}_$status"

    // ── Airing schedule library filter ───────────────────────────────────────

    private val _airingTrackedIds = MutableStateFlow<Set<Long>>(emptySet())
    val airingTrackedIds: StateFlow<Set<Long>> = _airingTrackedIds.asStateFlow()

    private var airingTrackedIdsLoaded = false
    private var airingTrackedIdsJob: Job? = null
    private var airingTrackedIdsGeneration = 0L

    /**
     * Loads the AniList remote IDs used by the Airing schedule's "My library" filter.
     * Failed loads remain retryable when the screen requests the data again.
     */
    fun loadAiringTrackedIds() {
        if (airingTrackedIdsLoaded || airingTrackedIdsJob?.isActive == true) return
        val generation = ++airingTrackedIdsGeneration
        val job = viewModelScope.launch {
            try {
                val trackedIds = getAnimeTracks.await()
                    .asSequence()
                    .filter { it.trackerId == TrackerSource.ANILIST.id }
                    .map { it.remoteId }
                    .toSet()
                if (airingTrackedIdsGeneration == generation) {
                    _airingTrackedIds.value = trackedIds
                    airingTrackedIdsLoaded = true
                }
            } catch (error: Throwable) {
                if (error is kotlinx.coroutines.CancellationException) throw error
                // Keep the one-shot guard open so a later screen request can retry.
                if (airingTrackedIdsGeneration == generation) {
                    airingTrackedIdsLoaded = false
                }
            } finally {
                if (airingTrackedIdsGeneration == generation) {
                    airingTrackedIdsJob = null
                }
            }
        }
        airingTrackedIdsJob = job
    }

    /**
     * Applies a progress/score edit to the local library immediately and queues
     * its AniList update for connectivity-constrained background synchronization.
     */
    fun updateUserListEntry(entry: DailyALUserListEntry, newProgress: Int, newScoreRaw: Int) {
        // Optimistic local update
        val current = _userListState.value as? UserListState.Success ?: return
        val updated = current.entries.map {
            if (it.mediaId == entry.mediaId) {
                it.copy(
                    progress = newProgress,
                    scoreRaw = newScoreRaw,
                    status = if (
                        entry.totalEpisodes > 0 &&
                        newProgress >= entry.totalEpisodes &&
                        entry.status == "CURRENT"
                    ) "COMPLETED" else it.status,
                )
            } else {
                it
            }
        }
        userListCache[userListCacheKey(current.status, entry.isManga)] = updated
        _userListState.value = UserListState.Success(current.status, updated)

        val remoteStatus = if (
            entry.totalEpisodes > 0 &&
            newProgress >= entry.totalEpisodes &&
            entry.status == "CURRENT"
        ) {
            "COMPLETED"
        } else {
            null
        }
        viewModelScope.launch {
            val mediaType = if (entry.isManga) "MANGA" else "ANIME"
            val localEntry = trackerLibrary.store.findEntry(
                mediaType = mediaType,
                trackerId = TrackerManager.ANILIST,
                remoteId = entry.mediaId,
            )
            val resolvedEntry = localEntry ?: run {
                trackerLibrary.store.mergeProviderEntries(listOf(entry.toLocalTrackerEntry()))
                trackerLibrary.store.findEntry(mediaType, TrackerManager.ANILIST, entry.mediaId)
            }
            if (resolvedEntry != null) {
                trackerLibrary.updateOffline(
                    entryId = resolvedEntry.id,
                    progress = newProgress.toDouble(),
                    status = remoteStatus ?: entry.status,
                    score = (newScoreRaw / 10.0).coerceIn(0.0, 10.0),
                    targetTrackerIds = setOf(TrackerManager.ANILIST),
                )
                trackerLibrary.snapshot()
            }
        }
    }

    private val _activityState = MutableStateFlow<ActivityState>(ActivityState.Idle)
    val activityState: StateFlow<ActivityState> = _activityState.asStateFlow()

    // ── Tracked continue rail (Discover home) ────────────────────────────────

    private val _trackedRailState = MutableStateFlow<TrackedRailState>(TrackedRailState.Idle)
    val trackedRailState: StateFlow<TrackedRailState> = _trackedRailState.asStateFlow()

    private var trackedRailLoaded = false
    private var trackedRailJob: Job? = null
    private var trackedRailGeneration = 0L

    /**
     * Builds "continue from your AniList" rail items from the user's CURRENT
     * list, matching each entry against library tracks (AniList remote_id →
     * library anime) so in-library entries resume directly.
     */
    fun loadTrackedRail(forceRefresh: Boolean = false) {
        if (trackedRailLoaded && !forceRefresh) return
        if (trackedRailJob?.isActive == true) {
            if (!forceRefresh) return
            trackedRailJob?.cancel()
        }
        val generation = ++trackedRailGeneration
        trackedRailJob = viewModelScope.launch {
            val aniList = trackerManager.aniList
            if (!aniList.isLoggedIn) {
                if (trackedRailGeneration == generation) {
                    trackedRailLoaded = false
                    _trackedRailState.value = TrackedRailState.Idle
                }
                return@launch
            }
            if (trackedRailGeneration == generation) {
                _trackedRailState.value = TrackedRailState.Loading
            }
            try {
                val entries = aniList.api.getUserAnimeList("CURRENT")
                    .getOrElseRethrowingCancellation {
                        if (trackedRailGeneration == generation) {
                            trackedRailLoaded = false
                            _trackedRailState.value = TrackedRailState.Idle
                        }
                        return@launch
                    }

                val anilistRemoteIds = entries.map { it.mediaId }.toSet()
                val libraryIdsByRemoteId = getAnimeTracks.await()
                    .filter { it.trackerId == TrackerSource.ANILIST.id && it.remoteId in anilistRemoteIds }
                    .associateBy { it.remoteId }
                    .mapValues { it.value.animeId }

                val items = entries.map { entry ->
                    TrackedRailItem(
                        mediaId = entry.mediaId,
                        title = entry.title,
                        coverUrl = entry.coverUrl,
                        progress = entry.progress,
                        total = entry.totalEpisodes,
                        libraryAnimeId = libraryIdsByRemoteId[entry.mediaId],
                    )
                }
                if (trackedRailGeneration == generation) {
                    _trackedRailState.value = TrackedRailState.Success(items)
                    trackedRailLoaded = true
                }
            } catch (error: Throwable) {
                if (error is kotlinx.coroutines.CancellationException) throw error
                if (trackedRailGeneration == generation) {
                    trackedRailLoaded = false
                    _trackedRailState.value = TrackedRailState.Idle
                }
            } finally {
                if (trackedRailGeneration == generation) trackedRailJob = null
            }
        }
    }

    private var activityLoaded = false
    private var activityJob: Job? = null
    private var activityGeneration = 0L

    /**
     * Loads the user's recent AniList activity feed once per successful session load.
     * Failed or unauthenticated attempts remain retryable.
     */
    fun loadActivityFeed(forceRefresh: Boolean = false) {
        if (activityLoaded && !forceRefresh) return
        if (activityJob?.isActive == true) {
            if (!forceRefresh) return
            activityJob?.cancel()
        }
        val generation = ++activityGeneration
        activityJob = viewModelScope.launch {
            val aniList = trackerManager.aniList
            if (!aniList.isLoggedIn) {
                if (activityGeneration == generation) {
                    activityLoaded = false
                    _activityState.value = ActivityState.NotLoggedIn
                }
                return@launch
            }
            if (activityGeneration == generation) {
                _activityState.value = ActivityState.Loading
            }
            try {
                val entries = aniList.api.getUserActivityFeed()
                    .getOrElseRethrowingCancellation { e ->
                        if (activityGeneration == generation) {
                            activityLoaded = false
                            _activityState.value = ActivityState.Error(e.message ?: "Failed to load activity")
                        }
                        return@launch
                    }
                if (activityGeneration == generation) {
                    _activityState.value = ActivityState.Success(entries)
                    activityLoaded = true
                }
            } catch (error: Throwable) {
                if (error is kotlinx.coroutines.CancellationException) throw error
                if (activityGeneration == generation) {
                    activityLoaded = false
                    _activityState.value = ActivityState.Error("Failed to load activity")
                }
            } finally {
                if (activityGeneration == generation) activityJob = null
            }
        }
    }

    private fun DailyALUserListEntry.toLocalTrackerEntry(): LocalTrackerEntry {
        val mediaType = if (isManga) "MANGA" else "ANIME"
        val providerScore = (scoreRaw / 10.0).coerceIn(0.0, 10.0)
        return LocalTrackerEntry(
            id = "",
            mediaType = mediaType,
            title = title,
            coverUrl = coverUrl,
            totalUnits = totalEpisodes.toLong(),
            progress = progress.toDouble(),
            status = status,
            score = providerScore,
            startedAt = startedAt,
            finishedAt = finishedAt,
            providers = listOf(
                ProviderTrackingState(
                    trackerId = TrackerManager.ANILIST,
                    providerName = "AniList",
                    remoteId = mediaId,
                    libraryId = entryId.takeIf { it > 0L },
                    trackingUrl = trackingUrl ?: if (isManga) {
                        eu.kanade.tachiyomi.data.track.anilist.AnilistApi.mangaUrl(mediaId)
                    } else {
                        eu.kanade.tachiyomi.data.track.anilist.AnilistApi.animeUrl(mediaId)
                    },
                    status = status,
                    progress = progress.toDouble(),
                    totalUnits = totalEpisodes.toLong(),
                    score = providerScore,
                    startedAt = startedAt,
                    finishedAt = finishedAt,
                    isPrivate = isPrivate,
                ),
            ),
        )
    }

    private fun LocalTrackerEntry.toAniListUserListEntry(): DailyALUserListEntry? {
        val provider = providers.firstOrNull { it.trackerId == TrackerManager.ANILIST } ?: return null
        return DailyALUserListEntry(
            entryId = provider.libraryId ?: 0L,
            mediaId = provider.remoteId,
            title = title,
            coverUrl = coverUrl,
            scoreRaw = (score * 10.0).toInt().coerceIn(0, 100),
            progress = progress.toInt(),
            status = provider.status.ifBlank { status },
            totalEpisodes = totalUnits.toInt(),
            isManga = mediaType == "MANGA",
        )
    }

    private fun ALAnime.toAnimeTrackSearch(): AnimeTrackSearch = AnimeTrackSearch.create(
        TrackerSource.ANILIST.id,
    ).apply {
        remote_id = remoteId
        title = this@toAnimeTrackSearch.title
        cover_url = imageUrl
        summary = description.orEmpty()
        publishing_type = format
        publishing_status = publishingStatus
        total_episodes = totalEpisodes
        score = if (averageScore > 0) averageScore.toDouble() else -1.0
    }

    private fun CachedAnimeEntry.toAnimeTrackSearch(trackerId: Long) = AnimeTrackSearch.create(trackerId).apply {
        remote_id = media_id
        this.title = this@toAnimeTrackSearch.title
        cover_url = this@toAnimeTrackSearch.cover_url
        score = this@toAnimeTrackSearch.score
        publishing_type = this@toAnimeTrackSearch.publishing_type
        publishing_status = this@toAnimeTrackSearch.publishing_status
        summary = this@toAnimeTrackSearch.summary
        total_episodes = this@toAnimeTrackSearch.total_episodes
        tracking_url = this@toAnimeTrackSearch.tracking_url
    }

    private fun CachedMangaEntry.toMangaTrackSearch(trackerId: Long) = MangaTrackSearch.create(trackerId).apply {
        remote_id = media_id
        this.title = this@toMangaTrackSearch.title
        cover_url = this@toMangaTrackSearch.cover_url
        score = this@toMangaTrackSearch.score
        publishing_type = this@toMangaTrackSearch.publishing_type
        publishing_status = this@toMangaTrackSearch.publishing_status
        summary = this@toMangaTrackSearch.summary
        total_chapters = this@toMangaTrackSearch.total_chapters
        tracking_url = this@toMangaTrackSearch.tracking_url
    }

    private fun AnimeTrackSearch.toCached() = CachedAnimeEntry(
        media_id = remote_id,
        title = title,
        cover_url = cover_url,
        score = score,
        publishing_type = publishing_type,
        publishing_status = publishing_status,
        summary = summary,
        total_episodes = total_episodes,
        tracking_url = tracking_url,
    )

    private fun MangaTrackSearch.toCached() = CachedMangaEntry(
        media_id = remote_id,
        title = title,
        cover_url = cover_url,
        score = score,
        publishing_type = publishing_type,
        publishing_status = publishing_status,
        summary = summary,
        total_chapters = total_chapters,
        tracking_url = tracking_url,
    )
}

sealed interface TrackingState {
    data object Loading : TrackingState
    data class Success(
        val trendingAnime: List<AnimeTrackSearch>,
        val popularAnime: List<AnimeTrackSearch> = emptyList(),
        val trendingManga: List<MangaTrackSearch>,
        val popularManga: List<MangaTrackSearch> = emptyList(),
        val trackerSource: TrackerSource = TrackerSource.ANILIST,
        val isCached: Boolean = false,
    ) : TrackingState
    data class Error(val message: String) : TrackingState
}

/** Rich per-media details lifecycle for the deep details bottom sheet. */
sealed interface DeepDetailsState {
    data object Idle : DeepDetailsState
    data object Loading : DeepDetailsState
    data class Success(val details: DailyALMediaDetails) : DeepDetailsState
    data class Error(val message: String) : DeepDetailsState
}

/** AniList profile stats lifecycle for the Discover profile section. */
sealed interface ProfileState {
    data object Idle : ProfileState
    data object Loading : ProfileState
    data object NotLoggedIn : ProfileState
    data class Success(val stats: DailyALProfileStats) : ProfileState
    data class Error(val message: String) : ProfileState
}

/** Lifecycle for the user's AniList list browser inside the profile section. */
sealed interface UserListState {
    data object Idle : UserListState
    data object Loading : UserListState
    data object NotLoggedIn : UserListState
    data class Error(val message: String) : UserListState
    data class Success(
        val status: String,
        val entries: List<DailyALUserListEntry>,
    ) : UserListState
}

/** Lifecycle for the AniList activity feed inside the profile section. */
sealed interface ActivityState {
    data object Idle : ActivityState
    data object Loading : ActivityState
    data object NotLoggedIn : ActivityState
    data class Error(val message: String) : ActivityState
    data class Success(val entries: List<DailyALActivityEntry>) : ActivityState
}

/** One "continue from your AniList" rail item on the Discover home feed. */
data class TrackedRailItem(
    val mediaId: Long,
    val title: String,
    val coverUrl: String?,
    val progress: Int,
    val total: Int,
    val libraryAnimeId: Long?,
)

/** Lifecycle for the tracked-continue rail on the Discover home feed. */
sealed interface TrackedRailState {
    data object Idle : TrackedRailState
    data object Loading : TrackedRailState
    data class Success(val items: List<TrackedRailItem>) : TrackedRailState
}


/**
 * Best-effort provider requests must not turn coroutine cancellation into an empty result.
 */
internal suspend fun <T> runCatchingTrackerCall(block: suspend () -> T): Result<T> {
    return try {
        Result.success(block())
    } catch (error: kotlinx.coroutines.CancellationException) {
        throw error
    } catch (error: Throwable) {
        Result.failure(error)
    }
}


/** Result fallbacks for suspend provider APIs must not consume cancellation failures. */
internal inline fun <T> Result<T>.getOrElseRethrowingCancellation(onFailure: (Throwable) -> T): T =
    getOrElse { error ->
        if (error is kotlinx.coroutines.CancellationException) throw error
        onFailure(error)
    }
