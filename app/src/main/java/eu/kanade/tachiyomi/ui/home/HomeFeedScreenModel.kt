package eu.kanade.tachiyomi.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import eu.kanade.domain.source.service.SourcePreferences
import eu.kanade.domain.track.service.TrackPreferences
import eu.kanade.domain.ui.UiPreferences
import eu.kanade.presentation.home.HomeItemData
import eu.kanade.presentation.home.MediaType
import eu.kanade.tachiyomi.data.discover.cache.DiscoverCacheStore
import eu.kanade.tachiyomi.data.track.TrackerManager
import eu.kanade.tachiyomi.data.track.model.AiringEpisode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.joinAll
import tachiyomi.domain.entries.anime.interactor.GetLibraryAnime
import tachiyomi.domain.entries.manga.interactor.GetLibraryManga
import tachiyomi.domain.history.anime.interactor.GetAnimeHistory
import tachiyomi.domain.history.anime.model.AnimeHistoryWithRelations
import tachiyomi.domain.history.manga.interactor.GetMangaHistory
import tachiyomi.domain.history.manga.model.MangaHistoryWithRelations
import tachiyomi.domain.library.anime.LibraryAnime
import tachiyomi.domain.library.manga.LibraryManga
import tachiyomi.domain.source.anime.service.AnimeSourceManager
import logcat.LogPriority
import tachiyomi.core.common.util.system.logcat
import tachiyomi.domain.entries.anime.model.asAnimeCover
import tachiyomi.domain.entries.manga.model.asMangaCover
import tachiyomi.source.local.entries.anime.isLocal
import tachiyomi.source.local.entries.manga.isLocal
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get

enum class HomeMediaFilter {
    ALL,
    VIDEO_ONLY,
    MANGA_ONLY,
}

enum class HeroSource {
    BOTH,
    LIBRARY_ONLY,
    TRACKERS_ONLY,
}

internal class HomeFeedUpdateGeneration {
    private var current = 0L

    @Synchronized
    fun next(): Long = ++current

    @Synchronized
    fun isCurrent(generation: Long): Boolean = current == generation

    @Synchronized
    fun publishIfCurrent(generation: Long, publish: () -> Unit): Boolean {
        if (current != generation) return false
        publish()
        return true
    }
}

internal data class HomeCandidateKey(
    val mediaType: MediaType,
    val id: Long,
    val canonicalHash: Long,
)

internal fun topLibraryGenres(
    genreLists: Sequence<String>,
    limit: Int = 6,
): String {
    val counts = linkedMapOf<String, Int>()
    for (genreList in genreLists) {
        for (genre in genreList.splitToSequence(',')) {
            val normalized = genre.trim().lowercase()
            if (normalized.isNotEmpty()) {
                counts[normalized] = (counts[normalized] ?: 0) + 1
            }
        }
    }
    return counts.entries
        .sortedByDescending { it.value }
        .take(limit)
        .joinToString(",") { it.key }
}

internal fun <K> distinctIndicesByKey(
    size: Int,
    keyAt: (Int) -> K,
): List<Int> {
    val seen = HashSet<K>(size)
    val indices = ArrayList<Int>(size)
    for (index in 0 until size) {
        if (seen.add(keyAt(index))) indices += index
    }
    return indices
}

/** Builds a first-wins index so repeated history lookups stay O(1) without changing find() semantics. */
internal fun <K : Any, V> indexFirstByKey(
    items: Iterable<V>,
    keyOf: (V) -> K,
): Map<K, V> {
    val indexed = HashMap<K, V>()
    for (item in items) {
        val key = keyOf(item)
        if (key !in indexed) indexed[key] = item
    }
    return indexed
}


internal fun <T> buildHomeCandidatePool(
    heroSource: HeroSource,
    processedRemoteAnime: List<T>,
    processedRemoteManga: List<T>,
    movieSeriesList: List<T>,
    animeItems: List<T>,
    mangaItems: List<T>,
): List<T> {
    val capacity = when (heroSource) {
        HeroSource.LIBRARY_ONLY -> animeItems.size + mangaItems.size
        HeroSource.TRACKERS_ONLY -> processedRemoteAnime.size + processedRemoteManga.size + movieSeriesList.size
        HeroSource.BOTH -> processedRemoteAnime.size + processedRemoteManga.size + movieSeriesList.size +
            animeItems.size + mangaItems.size
    }
    return ArrayList<T>(capacity).apply {
        when (heroSource) {
            HeroSource.LIBRARY_ONLY -> {
                addAll(animeItems)
                addAll(mangaItems)
            }
            HeroSource.TRACKERS_ONLY -> {
                addAll(processedRemoteAnime)
                addAll(processedRemoteManga)
                addAll(movieSeriesList)
            }
            HeroSource.BOTH -> {
                addAll(processedRemoteAnime)
                addAll(processedRemoteManga)
                addAll(movieSeriesList)
                addAll(animeItems)
                addAll(mangaItems)
            }
        }
    }
}

class HomeFeedScreenModel(
    private val getAnimeHistory: GetAnimeHistory,
    private val getMangaHistory: GetMangaHistory,
    private val getLibraryAnime: GetLibraryAnime,
    private val getLibraryManga: GetLibraryManga,
    private val sourcePreferences: SourcePreferences,
    private val trackerManager: TrackerManager,
    private val uiPreferences: UiPreferences,
    private val sourceManager: AnimeSourceManager,
    private val trackPreferences: TrackPreferences,
) : ViewModel() {

    private val _state = MutableStateFlow(State())
    val state: StateFlow<State> = _state.asStateFlow()

    // Resolved via Injekt directly: this ViewModel's @Inject constructor is Metro-managed
    private val discoverCacheStore: DiscoverCacheStore = Injekt.get()

    data class State(
        val isLoading: Boolean = true,
        val isRefreshing: Boolean = false,
        val heroList: List<HomeItemData> = emptyList(),
        val continueList: List<HomeItemData> = emptyList(),
        val airingToday: List<AiringEpisode> = emptyList(),
        val becauseYouWatchedTitle: String? = null,
        val becauseYouWatchedIsAnime: Boolean = true,
        val becauseYouWatchedList: List<HomeItemData> = emptyList(),
        val recommendedList: List<HomeItemData> = emptyList(),
        val animeList: List<HomeItemData> = emptyList(),
        val mangaList: List<HomeItemData> = emptyList(),
        val movieList: List<HomeItemData> = emptyList(),
        val seriesList: List<HomeItemData> = emptyList(),
        val showFeatured: Boolean = true,
        val showContinue: Boolean = true,
        val showAiringToday: Boolean = true,
        val showBecauseYouWatched: Boolean = true,
        val showRecommended: Boolean = true,
        val showPopularAnime: Boolean = true,
        val showPopularManga: Boolean = true,
        val showPopularMovies: Boolean = true,
        val showPopularSeries: Boolean = true,
        val mediaFilter: HomeMediaFilter = HomeMediaFilter.ALL,
        val autoScrollHero: Boolean = true,
        val heroSource: HeroSource = HeroSource.BOTH,
        val itemsPerSection: Int = 12,
        val hideCompletedInRecommended: Boolean = false,
        val enableTmdb: Boolean = true,
        val enableAnilist: Boolean = true,
        val sectionOrder: List<String> = DEFAULT_SECTION_ORDER,
    )

    companion object {
        val DEFAULT_SECTION_ORDER = listOf(
            "featured",
            "continue",
            "airing_today",
            "because_you_watched",
            "recommended",
            "popular_movies",
            "popular_series",
            "popular_anime",
            "popular_manga",
        )
    }

    // In-memory caches updated by individual observers
    private var cachedLibraryAnime: List<LibraryAnime> = emptyList()
    private var cachedLibraryManga: List<LibraryManga> = emptyList()
    private var cachedAnimeHistory: List<AnimeHistoryWithRelations> = emptyList()
    private var cachedMangaHistory: List<MangaHistoryWithRelations> = emptyList()
    private var cachedRemoteAnime: List<HomeItemData> = emptyList()
    private var cachedRemoteManga: List<HomeItemData> = emptyList()
    private var cachedRemoteMovieSeries: List<HomeItemData> = emptyList()
    private val stateUpdateGeneration = HomeFeedUpdateGeneration()
    private var stateUpdateJob: Job? = null
    private val remoteTrendGeneration = HomeFeedUpdateGeneration()
    private var remoteTrendJobs: List<Job> = emptyList()
    private var airingTodayJob: Job? = null
    private val airingTodayGeneration = HomeFeedUpdateGeneration()
    private val refreshGeneration = HomeFeedUpdateGeneration()
    private var refreshJob: Job? = null

    private val remoteAnimeState = MutableStateFlow<List<HomeItemData>>(emptyList())
    private val remoteMangaState = MutableStateFlow<List<HomeItemData>>(emptyList())
    private val remoteMovieSeriesState = MutableStateFlow<List<HomeItemData>>(emptyList())

    init {
        observeHomeData()
        fetchRemoteTrendsAsync()
        loadAiringToday()
    }

    fun refresh() {
        val generation = refreshGeneration.next()
        refreshJob?.cancel()
        refreshJob = viewModelScope.launch {
            _state.update { current ->
                val newShuffledRecs = current.recommendedList.shuffled()
                current.copy(
                    isRefreshing = true,
                    recommendedList = newShuffledRecs,
                )
            }
            try {
                var awaitedTrendJobs = fetchRemoteTrendsAsync()
                var awaitedAiringJob = loadAiringToday()
                var minimumIndicatorDelayApplied = false
                while (true) {
                    (awaitedTrendJobs + awaitedAiringJob).joinAll()
                    // Provider settings can replace these jobs while a refresh is suspended.
                    // Keep waiting until the jobs currently owned by the ViewModel have settled.
                    val latestTrendJobs = remoteTrendJobs
                    val latestAiringJob = airingTodayJob
                    if (awaitedTrendJobs !== latestTrendJobs || awaitedAiringJob !== latestAiringJob) {
                        awaitedTrendJobs = latestTrendJobs
                        awaitedAiringJob = latestAiringJob ?: loadAiringToday()
                        continue
                    }
                    if (!minimumIndicatorDelayApplied) {
                        // Keep the indicator visible long enough to register on a warm cache.
                        delay(600L)
                        minimumIndicatorDelayApplied = true
                        continue
                    }
                    // Re-check after the delay because settings may have changed while suspended.
                    if (awaitedTrendJobs === remoteTrendJobs && awaitedAiringJob === airingTodayJob) break
                    awaitedTrendJobs = remoteTrendJobs
                    awaitedAiringJob = airingTodayJob ?: loadAiringToday()
                }
            } finally {
                if (refreshGeneration.isCurrent(generation)) {
                    _state.update { it.copy(isRefreshing = false) }
                }
            }
        }
    }

    /**
     * Loads today's airing episodes from the Discover airing cache (refreshed by the
     * Discover tab). Cache-only: the rail hides itself when the cache is empty or stale.
     */
    private fun loadAiringToday(): Job {
        val generation = airingTodayGeneration.next()
        airingTodayJob?.cancel()
        val job = viewModelScope.launch(Dispatchers.IO) {
            val airing = try {
                discoverCacheStore.loadAiringCache(maxAgeMs = 3 * 3600 * 1000L)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                logcat(LogPriority.WARN, e) { "Failed to load cached airing episodes" }
                emptyList()
            }
            airingTodayGeneration.publishIfCurrent(generation) {
                _state.update { it.copy(airingToday = airing.orEmpty().take(15)) }
            }
        }
        airingTodayJob = job
        return job
    }

    fun toggleSection(key: String) {
        when (key) {
            "featured" -> uiPreferences.homeShowFeatured.set(!uiPreferences.homeShowFeatured.get())

            "continue" -> uiPreferences.homeShowContinue.set(!uiPreferences.homeShowContinue.get())

            "airing_today" -> uiPreferences.homeShowAiringToday.set(!uiPreferences.homeShowAiringToday.get())

            "because_you_watched" -> uiPreferences.homeShowBecauseYouWatched.set(
                !uiPreferences.homeShowBecauseYouWatched.get(),
            )

            "recommended" -> uiPreferences.homeShowRecommended.set(!uiPreferences.homeShowRecommended.get())

            "popular_anime" -> uiPreferences.homeShowPopularAnime.set(!uiPreferences.homeShowPopularAnime.get())

            "popular_manga" -> uiPreferences.homeShowPopularManga.set(!uiPreferences.homeShowPopularManga.get())

            "popular_movies" -> uiPreferences.homeShowPopularMovies.set(!uiPreferences.homeShowPopularMovies.get())

            "popular_series" -> uiPreferences.homeShowPopularSeries.set(!uiPreferences.homeShowPopularSeries.get())
        }
        updateStateWithData()
    }

    fun moveSection(key: String, delta: Int) {
        val current = parseSectionOrder(uiPreferences.homeSectionOrder.get()).toMutableList()
        val idx = current.indexOf(key)
        val target = idx + delta
        if (idx >= 0 && target in current.indices) {
            current[idx] = current[target].also { current[target] = current[idx] }
            uiPreferences.homeSectionOrder.set(current.joinToString(","))
            updateStateWithData()
        }
    }

    private fun parseSectionOrder(raw: String): List<String> {
        val parsed = raw.split(",").map { it.trim() }.filter { it in DEFAULT_SECTION_ORDER }.distinct()
        return parsed + DEFAULT_SECTION_ORDER.filter { it !in parsed }
    }

    fun setMediaFilter(filter: HomeMediaFilter) {
        uiPreferences.homeMediaFilter.set(filter.ordinal)
        updateStateWithData()
    }

    fun toggleAutoScrollHero() {
        uiPreferences.homeAutoScrollHero.set(!uiPreferences.homeAutoScrollHero.get())
        updateStateWithData()
    }

    fun setHeroSource(source: HeroSource) {
        uiPreferences.homeHeroSource.set(source.ordinal)
        updateStateWithData()
        fetchRemoteTrendsAsync()
    }

    fun setItemsPerSection(count: Int) {
        uiPreferences.homeItemsPerSection.set(count)
        updateStateWithData()
    }

    fun toggleHideCompletedInRecommended() {
        uiPreferences.homeHideCompleted.set(!uiPreferences.homeHideCompleted.get())
        updateStateWithData()
    }

    fun toggleEnableTmdb() {
        uiPreferences.homeEnableTmdb.set(!uiPreferences.homeEnableTmdb.get())
        updateStateWithData()
        fetchRemoteTrendsAsync()
    }

    fun toggleEnableAnilist() {
        uiPreferences.homeEnableAnilist.set(!uiPreferences.homeEnableAnilist.get())
        updateStateWithData()
        fetchRemoteTrendsAsync()
    }

    private fun fetchRemoteTrendsAsync(): List<Job> {
        val generation = remoteTrendGeneration.next()
        remoteTrendJobs.forEach { it.cancel() }
        remoteTrendJobs = emptyList()

        // 1. Tendencias de AniList (Anime)
        val animeJob = viewModelScope.launch(Dispatchers.IO) {
            try {
                if (!uiPreferences.homeEnableAnilist.get()) {
                    remoteTrendGeneration.publishIfCurrent(generation) { remoteAnimeState.value = emptyList() }
                    return@launch
                }
                logcat(LogPriority.DEBUG) { "Fetching AniList popular anime..." }
                val popularAnime = trackerManager.aniList.getPopularAnime()
                logcat(LogPriority.DEBUG) { "AniList popular anime returned ${popularAnime.size} items" }
                val animeItems = popularAnime.map { track ->
                    val classified = classifyMedia(
                        title = track.title,
                        description = track.summary,
                    )
                    HomeItemData(
                        id = track.remote_id,
                        isAnime = true,
                        inLibrary = false,
                        title = track.title,
                        subtitle = classified.name,
                        coverUrl = track.cover_url,
                        coverData = track.cover_url,
                        mediaType = classified,
                        rating = if (track.score > 0) String.format("%.1f", track.score / 10.0) else "",
                        synopsis = track.summary,
                    )
                }
                remoteTrendGeneration.publishIfCurrent(generation) { remoteAnimeState.value = animeItems }
                logcat(LogPriority.DEBUG) { "remoteAnimeState updated with ${animeItems.size} items" }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                logcat(LogPriority.ERROR, e) { "Failed to fetch AniList popular anime" }
            }
        }

        // 2. Tendencias de AniList (Manga)
        val mangaJob = viewModelScope.launch(Dispatchers.IO) {
            try {
                if (!uiPreferences.homeEnableAnilist.get()) {
                    remoteTrendGeneration.publishIfCurrent(generation) { remoteMangaState.value = emptyList() }
                    return@launch
                }
                logcat(LogPriority.DEBUG) { "Fetching AniList popular manga..." }
                val popularManga = trackerManager.aniList.getPopularManga()
                logcat(LogPriority.DEBUG) { "AniList popular manga returned ${popularManga.size} items" }
                val mangaItems = popularManga.map { track ->
                    HomeItemData(
                        id = track.remote_id,
                        isAnime = false,
                        inLibrary = false,
                        title = track.title,
                        subtitle = "Manga",
                        coverUrl = track.cover_url,
                        coverData = track.cover_url,
                        mediaType = MediaType.MANGA,
                        rating = if (track.score > 0) String.format("%.1f", track.score / 10.0) else "",
                        synopsis = track.summary,
                    )
                }
                remoteTrendGeneration.publishIfCurrent(generation) { remoteMangaState.value = mangaItems }
                logcat(LogPriority.DEBUG) { "remoteMangaState updated with ${mangaItems.size} items" }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                logcat(LogPriority.ERROR, e) { "Failed to fetch AniList popular manga" }
            }
        }

        // 3. Tendencias de TMDB (Películas y Series)
        val tmdbJob = viewModelScope.launch(Dispatchers.IO) {
            try {
                if (!uiPreferences.homeEnableTmdb.get()) {
                    remoteTrendGeneration.publishIfCurrent(generation) { remoteMovieSeriesState.value = emptyList() }
                    return@launch
                }
                val tmdbAvailable = trackerManager.tmdb.isAvailableForUse()
                val tmdbLoggedIn = trackerManager.tmdb.isLoggedIn
                logcat(LogPriority.DEBUG) {
                    "TMDB check: isAvailableForUse=$tmdbAvailable, isLoggedIn=$tmdbLoggedIn"
                }
                if (tmdbLoggedIn || tmdbAvailable) {
                    val movies = try {
                        trackerManager.tmdb.getTrendingMovies().also {
                            logcat(LogPriority.DEBUG) { "TMDB getTrendingMovies returned ${it.size} items" }
                        }.map { track ->
                            HomeItemData(
                                id = track.remote_id,
                                isAnime = true,
                                inLibrary = false,
                                title = track.title,
                                subtitle = "Película",
                                coverUrl = track.cover_url,
                                coverData = track.cover_url,
                                mediaType = MediaType.MOVIES,
                                rating = if (track.score > 0) String.format("%.1f", track.score) else "",
                                synopsis = track.summary,
                                genres = "Película, Cine, Movie",
                            )
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        logcat(LogPriority.ERROR, e) { "Failed to fetch TMDB movies" }
                        emptyList()
                    }

                    val series = try {
                        trackerManager.tmdb.getTrendingTv().also {
                            logcat(LogPriority.DEBUG) { "TMDB getTrendingTv returned ${it.size} items" }
                        }.map { track ->
                            HomeItemData(
                                id = track.remote_id,
                                isAnime = true,
                                inLibrary = false,
                                title = track.title,
                                subtitle = "Serie",
                                coverUrl = track.cover_url,
                                coverData = track.cover_url,
                                mediaType = MediaType.SERIES,
                                rating = if (track.score > 0) String.format("%.1f", track.score) else "",
                                synopsis = track.summary,
                                genres = "Serie, TV, Show",
                            )
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        logcat(LogPriority.ERROR, e) { "Failed to fetch TMDB series" }
                        emptyList()
                    }

                    remoteTrendGeneration.publishIfCurrent(generation) { remoteMovieSeriesState.value = movies + series }
                    logcat(LogPriority.DEBUG) {
                        "remoteMovieSeriesState updated with ${movies.size + series.size} items"
                    }
                } else {
                    remoteTrendGeneration.publishIfCurrent(generation) { remoteMovieSeriesState.value = emptyList() }
                    logcat(LogPriority.WARN) { "TMDB skipped: not logged in and not available for use" }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                logcat(LogPriority.ERROR, e) { "Critical error in TMDB fetch coroutine" }
            }
        }
        remoteTrendJobs = listOf(animeJob, mangaJob, tmdbJob)
        return remoteTrendJobs
    }

    private fun observeHomeData() {
        logcat(LogPriority.DEBUG) { "observeHomeData: initializing observers..." }
        // Set loading false immediately — UI is always interactive
        _state.update { it.copy(isLoading = false) }

        // Observe uiPreferences changes so UI state updates instantly in real time
        viewModelScope.launch {
            try {
                merge(
                    uiPreferences.homeShowFeatured.changes(),
                    uiPreferences.homeShowContinue.changes(),
                    uiPreferences.homeShowAiringToday.changes(),
                    uiPreferences.homeShowBecauseYouWatched.changes(),
                    uiPreferences.homeShowRecommended.changes(),
                    uiPreferences.homeShowPopularAnime.changes(),
                    uiPreferences.homeShowPopularManga.changes(),
                    uiPreferences.homeShowPopularMovies.changes(),
                    uiPreferences.homeShowPopularSeries.changes(),
                    uiPreferences.homeSectionOrder.changes(),
                    uiPreferences.homeMediaFilter.changes(),
                    uiPreferences.homeAutoScrollHero.changes(),
                    uiPreferences.homeHeroSource.changes(),
                    uiPreferences.homeItemsPerSection.changes(),
                    uiPreferences.homeHideCompleted.changes(),
                    uiPreferences.homeEnableTmdb.changes(),
                    uiPreferences.homeEnableAnilist.changes(),
                )
                    .catch { e -> logcat(LogPriority.ERROR, e) { "Error observing uiPreferences" } }
                    .collect {
                        logcat(LogPriority.DEBUG) { "uiPreferences changed, updating state" }
                        updateStateWithData()
                    }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                logcat(LogPriority.ERROR, e) { "Fatal error in uiPreferences observer" }
            }
        }

        // Observe TMDB API key changes to auto-refetch trends when key is configured
        viewModelScope.launch {
            try {
                trackPreferences.trackApiKey(trackerManager.tmdb as eu.kanade.tachiyomi.data.track.Tracker).changes()
                    .catch { e -> logcat(LogPriority.ERROR, e) { "Error observing TMDB API key" } }
                    .collect {
                        logcat(LogPriority.DEBUG) { "TMDB key changed, refetching trends" }
                        fetchRemoteTrendsAsync()
                    }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                logcat(LogPriority.ERROR, e) { "Fatal error observing TMDB API key" }
            }
        }

        // Observe library anime
        viewModelScope.launch {
            try {
                getLibraryAnime.subscribe()
                    .flowOn(Dispatchers.IO)
                    .catch { e -> logcat(LogPriority.ERROR, e) { "Error observing library anime" } }
                    .collect { libraryAnimeList ->
                        logcat(LogPriority.DEBUG) { "Library anime collected: size=${libraryAnimeList.size}" }
                        updateStateWithData(libraryAnime = libraryAnimeList)
                    }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                logcat(LogPriority.ERROR, e) { "Fatal error in library anime observer" }
            }
        }

        // Observe library manga
        viewModelScope.launch {
            try {
                getLibraryManga.subscribe()
                    .flowOn(Dispatchers.IO)
                    .catch { e -> logcat(LogPriority.ERROR, e) { "Error observing library manga" } }
                    .collect { libraryMangaList ->
                        logcat(LogPriority.DEBUG) { "Library manga collected: size=${libraryMangaList.size}" }
                        updateStateWithData(libraryManga = libraryMangaList)
                    }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                logcat(LogPriority.ERROR, e) { "Fatal error in library manga observer" }
            }
        }

        // Observe anime history
        viewModelScope.launch {
            try {
                getAnimeHistory.subscribe("")
                    .flowOn(Dispatchers.IO)
                    .catch { e -> logcat(LogPriority.ERROR, e) { "Error observing anime history" } }
                    .collect { histories ->
                        logcat(LogPriority.DEBUG) { "Anime history collected: size=${histories.size}" }
                        updateStateWithData(animeHistory = histories)
                    }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                logcat(LogPriority.ERROR, e) { "Fatal error in anime history observer" }
            }
        }

        // Observe manga history
        viewModelScope.launch {
            try {
                getMangaHistory.subscribe("")
                    .flowOn(Dispatchers.IO)
                    .catch { e -> logcat(LogPriority.ERROR, e) { "Error observing manga history" } }
                    .collect { histories ->
                        logcat(LogPriority.DEBUG) { "Manga history collected: size=${histories.size}" }
                        updateStateWithData(mangaHistory = histories)
                    }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                logcat(LogPriority.ERROR, e) { "Fatal error in manga history observer" }
            }
        }

        // Observe remote anime
        viewModelScope.launch {
            try {
                remoteAnimeState.collect { items ->
                    logcat(LogPriority.DEBUG) { "remoteAnimeState collected: size=${items.size}" }
                    updateStateWithData(remoteAnime = items)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                logcat(LogPriority.ERROR, e) { "Error observing remote anime" }
            }
        }

        // Observe remote manga
        viewModelScope.launch {
            try {
                remoteMangaState.collect { items ->
                    logcat(LogPriority.DEBUG) { "remoteMangaState collected: size=${items.size}" }
                    updateStateWithData(remoteManga = items)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                logcat(LogPriority.ERROR, e) { "Error observing remote manga" }
            }
        }

        // Observe remote movies and series
        viewModelScope.launch {
            try {
                remoteMovieSeriesState.collect { items ->
                    logcat(LogPriority.DEBUG) { "remoteMovieSeriesState collected: size=${items.size}" }
                    updateStateWithData(remoteMovieSeries = items)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                logcat(LogPriority.ERROR, e) { "Error observing remote movie series" }
            }
        }
    }

    @Synchronized
    private fun updateStateWithData(
        libraryAnime: List<LibraryAnime>? = null,
        libraryManga: List<LibraryManga>? = null,
        animeHistory: List<AnimeHistoryWithRelations>? = null,
        mangaHistory: List<MangaHistoryWithRelations>? = null,
        remoteAnime: List<HomeItemData>? = null,
        remoteManga: List<HomeItemData>? = null,
        remoteMovieSeries: List<HomeItemData>? = null,
    ) {
        val generation = stateUpdateGeneration.next()
        stateUpdateJob?.cancel()

        // Update caches with new data
        if (libraryAnime != null) cachedLibraryAnime = libraryAnime
        if (libraryManga != null) cachedLibraryManga = libraryManga
        if (animeHistory != null) cachedAnimeHistory = animeHistory
        if (mangaHistory != null) cachedMangaHistory = mangaHistory
        if (remoteAnime != null) cachedRemoteAnime = remoteAnime
        if (remoteManga != null) cachedRemoteManga = remoteManga
        if (remoteMovieSeries != null) cachedRemoteMovieSeries = remoteMovieSeries

        val libraryAnimeList = cachedLibraryAnime
        val libraryMangaList = cachedLibraryManga
        val animeHistories = cachedAnimeHistory
        val mangaHistories = cachedMangaHistory
        val rawRemoteAnime = cachedRemoteAnime
        val rawRemoteManga = cachedRemoteManga
        val movieSeriesList = cachedRemoteMovieSeries
        stateUpdateJob = viewModelScope.launch(Dispatchers.Default) {
            try {
                currentCoroutineContext().ensureActive()

                // Read preferences synchronously
                val filter = HomeMediaFilter.entries.getOrElse(uiPreferences.homeMediaFilter.get()) { HomeMediaFilter.ALL }
                val heroSource = HeroSource.entries.getOrElse(uiPreferences.homeHeroSource.get()) { HeroSource.BOTH }
                val limit = uiPreferences.homeItemsPerSection.get()
                val hideCompleted = uiPreferences.homeHideCompleted.get()
                val autoScrollHero = uiPreferences.homeAutoScrollHero.get()

                val showFeatured = uiPreferences.homeShowFeatured.get()
                val showContinue = uiPreferences.homeShowContinue.get()
                val showAiringToday = uiPreferences.homeShowAiringToday.get()
                val showBecauseYouWatched = uiPreferences.homeShowBecauseYouWatched.get()
                val showRecommended = uiPreferences.homeShowRecommended.get()
                val showPopularAnime = uiPreferences.homeShowPopularAnime.get()
                val showPopularManga = uiPreferences.homeShowPopularManga.get()
                val showPopularMovies = uiPreferences.homeShowPopularMovies.get()
                val showPopularSeries = uiPreferences.homeShowPopularSeries.get()
                val sectionOrder = parseSectionOrder(uiPreferences.homeSectionOrder.get())

                val enableTmdb = uiPreferences.homeEnableTmdb.get()
                val enableAnilist = uiPreferences.homeEnableAnilist.get()

                val pinnedAnimeSources = sourcePreferences.pinnedAnimeSources.get()
                val pinnedMangaSources = sourcePreferences.pinnedMangaSources.get()

                val animeMap = libraryAnimeList.associateBy { it.anime.id }
                val mangaMap = indexFirstByKey(libraryMangaList) { it.id }

                logcat(LogPriority.DEBUG) {
                    "HomeFeed update: remoteAnime=${rawRemoteAnime.size}, remoteManga=${rawRemoteManga.size}, " +
                        "remoteMovies=${movieSeriesList.size}, animeHistory=${animeHistories.size}, " +
                        "mangaHistory=${mangaHistories.size}, libraryAnime=${libraryAnimeList.size}, " +
                        "libraryManga=${libraryMangaList.size}"
                }

                currentCoroutineContext().ensureActive()

                // 1. Continue Watching (Anime)
                val continueAnime = if (filter != HomeMediaFilter.MANGA_ONLY) {
                    animeHistories.map { relation ->
                        val epNum = if (relation.episodeNumber % 1.0 == 0.0) {
                            relation.episodeNumber.toInt().toString()
                        } else {
                            relation.episodeNumber.toString()
                        }

                        val libAnime = animeMap[relation.animeId]?.anime
                        val realSourceName = libAnime?.source?.let { sourceManager.getOrStub(it).name } ?: ""

                        val classifiedType = classifyMedia(
                            title = relation.title,
                            genre = libAnime?.genre,
                            description = libAnime?.description,
                            sourceName = realSourceName,
                        )

                        val subtitleText = when (classifiedType) {
                            MediaType.MOVIES -> "Película"
                            MediaType.SERIES -> "Serie • Ep. $epNum"
                            else -> "Episodio $epNum"
                        }

                        HomeItemData(
                            id = relation.animeId,
                            isAnime = true,
                            inLibrary = true,
                            episodeId = relation.episodeId,
                            title = relation.title,
                            subtitle = subtitleText,
                            coverData = relation.coverData,
                            mediaType = classifiedType,
                            progress = 0.5f,
                            remainingInfo = "Ep. $epNum",
                            synopsis = libAnime?.description ?: relation.title,
                            genres = libAnime?.genre?.joinToString(", ") ?: "",
                            lastUpdatedTimestamp = relation.seenAt?.time ?: 0L,
                        )
                    }
                } else {
                    emptyList()
                }

                // 2. Continue Reading (Manga)
                val continueManga = if (filter != HomeMediaFilter.VIDEO_ONLY) {
                    mangaHistories.map { relation ->
                        val chNum = if (relation.chapterNumber % 1.0 == 0.0) {
                            relation.chapterNumber.toInt().toString()
                        } else {
                            relation.chapterNumber.toString()
                        }

                        val libManga = mangaMap[relation.mangaId]?.manga
                        val genreStr = libManga?.genre?.joinToString(", ") ?: ""
                        val detectedType = classifyMedia(
                            title = relation.title,
                            genre = libManga?.genre,
                            isAnime = false,
                        )

                        HomeItemData(
                            id = relation.mangaId,
                            isAnime = false,
                            inLibrary = true,
                            chapterId = relation.chapterId,
                            title = relation.title,
                            subtitle = "Capítulo $chNum",
                            coverData = relation.coverData,
                            mediaType = detectedType,
                            progress = 0.8f,
                            remainingInfo = "Cap. $chNum",
                            synopsis = relation.title,
                            genres = genreStr,
                            lastUpdatedTimestamp = relation.readAt?.time ?: 0L,
                        )
                    }
                } else {
                    emptyList()
                }

                val unifiedContinue = (continueAnime + continueManga)
                    .sortedByDescending { it.lastUpdatedTimestamp }
                    .take(20)

                currentCoroutineContext().ensureActive()

                // 3. Library lists
                val nonLocalAnime = if (filter != HomeMediaFilter.MANGA_ONLY) {
                    libraryAnimeList.filterNot { it.anime.isLocal() }
                } else {
                    emptyList()
                }
                val nonLocalManga = if (filter != HomeMediaFilter.VIDEO_ONLY) {
                    libraryMangaList.filterNot { it.manga.isLocal() }
                } else {
                    emptyList()
                }

                val pinnedAnimeList = nonLocalAnime.filter { "${it.anime.source}" in pinnedAnimeSources }
                val sourceAnimeList = if (pinnedAnimeList.isNotEmpty()) pinnedAnimeList else nonLocalAnime

                val pinnedMangaList = nonLocalManga.filter { "${it.manga.source}" in pinnedMangaSources }
                val sourceMangaList = if (pinnedMangaList.isNotEmpty()) pinnedMangaList else nonLocalManga

                val animeItems = sourceAnimeList.map { lib ->
                    val anime = lib.anime
                    val realSourceName = sourceManager.getOrStub(anime.source).name

                    val mediaType = classifyMedia(
                        title = anime.title,
                        genre = anime.genre,
                        description = anime.description,
                        sourceName = realSourceName,
                    )

                    HomeItemData(
                        id = anime.id,
                        isAnime = true,
                        inLibrary = true,
                        title = anime.title,
                        subtitle = anime.genre?.firstOrNull() ?: mediaType.name,
                        coverData = anime.asAnimeCover(),
                        mediaType = mediaType,
                        rating = "",
                        synopsis = anime.description ?: anime.title,
                        genres = anime.genre?.joinToString(", ") ?: "",
                    )
                }

                val mangaItems = sourceMangaList.map { lib ->
                    val manga = lib.manga
                    val genreStr = manga.genre?.joinToString(", ") ?: ""
                    val detectedType = classifyMedia(
                        title = manga.title,
                        genre = manga.genre,
                        isAnime = false,
                    )
                    HomeItemData(
                        id = manga.id,
                        isAnime = false,
                        inLibrary = true,
                        title = manga.title,
                        subtitle = manga.genre?.firstOrNull() ?: detectedType.name.lowercase().replaceFirstChar { it.uppercase() },
                        coverData = manga.asMangaCover(),
                        mediaType = detectedType,
                        rating = "",
                        synopsis = manga.description ?: manga.title,
                        genres = genreStr,
                    )
                }

                currentCoroutineContext().ensureActive()

                // Cross-reference remote items with local library using batch Rust canonical title hashing
                val processedRemoteAnime = crossReferenceWithLibrary(
                    remoteItems = rawRemoteAnime,
                    libraryItems = libraryAnimeList,
                    libraryTitle = { it.anime.title },
                    applyLibraryMatch = { item, match ->
                        item.copy(
                            id = match.anime.id,
                            inLibrary = true,
                            coverData = match.anime.asAnimeCover(),
                            genres = match.anime.genre?.joinToString(", ") ?: item.genres,
                        )
                    },
                )
                val processedRemoteManga = crossReferenceWithLibrary(
                    remoteItems = rawRemoteManga,
                    libraryItems = libraryMangaList,
                    libraryTitle = { it.manga.title },
                    applyLibraryMatch = { item, match ->
                        item.copy(
                            id = match.manga.id,
                            inLibrary = true,
                            coverData = match.manga.asMangaCover(),
                            genres = match.manga.genre?.joinToString(", ") ?: item.genres,
                        )
                    },
                )

                val finalPopularAnime = selectByHeroSource(
                    heroSource = heroSource,
                    libraryItems = animeItems.filter { it.mediaType == MediaType.ANIME },
                    remoteItems = processedRemoteAnime,
                )
                val finalPopularManga = selectByHeroSource(
                    heroSource = heroSource,
                    libraryItems = mangaItems,
                    remoteItems = processedRemoteManga,
                )
                val movieItems = selectByHeroSource(
                    heroSource = heroSource,
                    libraryItems = animeItems.filter { it.mediaType == MediaType.MOVIES },
                    remoteItems = movieSeriesList.filter { it.mediaType == MediaType.MOVIES },
                )
                val seriesItems = selectByHeroSource(
                    heroSource = heroSource,
                    libraryItems = animeItems.filter { it.mediaType == MediaType.SERIES },
                    remoteItems = movieSeriesList.filter { it.mediaType == MediaType.SERIES },
                )

                val displayPopularAnime = if (filter != HomeMediaFilter.MANGA_ONLY) finalPopularAnime else emptyList()
                val displayPopularManga = if (filter != HomeMediaFilter.VIDEO_ONLY) finalPopularManga else emptyList()
                val displayPopularMovies = if (filter != HomeMediaFilter.MANGA_ONLY) movieItems else emptyList()
                val displayPopularSeries = if (filter != HomeMediaFilter.MANGA_ONLY) seriesItems else emptyList()

                currentCoroutineContext().ensureActive()

                // 4. "Because you watched" & personalized recommendations via Rust genre affinity
                val lastInteractedItem = unifiedContinue.firstOrNull()
                val candidateItems = buildHomeCandidatePool(
                    heroSource = heroSource,
                    processedRemoteAnime = processedRemoteAnime,
                    processedRemoteManga = processedRemoteManga,
                    movieSeriesList = movieSeriesList,
                    animeItems = animeItems,
                    mangaItems = mangaItems,
                )
                // One JNI crossing for all candidate titles instead of canonicalMatchKey per item.
                val candidateHashes = if (candidateItems.isEmpty()) {
                    LongArray(0)
                } else {
                    eu.kanade.tachiyomi.rust.RustCoreEngine.batchCanonicalHashes(candidateItems.map { it.title })
                }
                val candidateIndices = distinctIndicesByKey(candidateItems.size) { index ->
                    val item = candidateItems[index]
                    HomeCandidateKey(item.mediaType, item.id, candidateHashes[index])
                }
                val candidatePool = candidateIndices.map { candidateItems[it] }

                val becauseYouWatchedList = if (lastInteractedItem != null && lastInteractedItem.genres.isNotBlank()) {
                    val targetHash = eu.kanade.tachiyomi.rust.RustCoreEngine
                        .batchCanonicalHashes(listOf(lastInteractedItem.title))
                        .firstOrNull()
                    val eligible = buildList(candidateIndices.size) {
                        for (index in candidateIndices) {
                            val item = candidateItems[index]
                            if (
                                item.id != lastInteractedItem.id &&
                                candidateHashes[index] != targetHash &&
                                (!hideCompleted || item.progress < 1.0f)
                            ) {
                                add(item)
                            }
                        }
                    }
                    eu.kanade.tachiyomi.rust.RustCoreEngine.rankByGenreAffinity(
                        targetGenres = lastInteractedItem.genres,
                        items = eligible,
                        genreSelector = { it.genres },
                    )
                } else {
                    emptyList()
                }

                val filteredRecs = candidatePool
                    .filter { !hideCompleted || it.progress < 1.0f }
                val libraryTopGenres = topLibraryGenres(
                    sequenceOf(animeItems.asSequence(), mangaItems.asSequence())
                        .flatten()
                        .map { it.genres },
                )
                val rankedRecs = if (libraryTopGenres.isNotEmpty()) {
                    val affinityRanked = eu.kanade.tachiyomi.rust.RustCoreEngine.rankByGenreAffinity(
                        targetGenres = libraryTopGenres,
                        items = filteredRecs,
                        genreSelector = { it.genres },
                    )
                    val affinitySet = affinityRanked.toHashSet()
                    affinityRanked + filteredRecs.filterNot { it in affinitySet }.shuffled()
                } else {
                    filteredRecs.shuffled()
                }
                val unifiedRecommended = rankedRecs

                val displayBecauseYouWatched = when (filter) {
                    HomeMediaFilter.VIDEO_ONLY -> becauseYouWatchedList.filter { it.mediaType.isVideo }
                    HomeMediaFilter.MANGA_ONLY -> becauseYouWatchedList.filter { it.mediaType.isReading }
                    HomeMediaFilter.ALL -> becauseYouWatchedList
                }

                val displayRecommended = when (filter) {
                    HomeMediaFilter.VIDEO_ONLY -> unifiedRecommended.filter { it.mediaType.isVideo }
                    HomeMediaFilter.MANGA_ONLY -> unifiedRecommended.filter { it.mediaType.isReading }
                    HomeMediaFilter.ALL -> unifiedRecommended
                }

                val allRemoteHeroItems = if (movieSeriesList.isNotEmpty()) {
                    (
                        movieSeriesList.shuffled().take(
                            4,
                        ) + (processedRemoteAnime + processedRemoteManga).shuffled().take(3)
                        ).shuffled()
                } else {
                    (processedRemoteAnime + processedRemoteManga).shuffled()
                }
                val videoItems = animeItems.filter { it.mediaType.isVideo }
                val fallbackCarousel = if (videoItems.isNotEmpty()) {
                    videoItems.distinctBy { it.id }.take(7)
                } else {
                    animeItems.distinctBy { it.id }.take(7)
                }

                val currentHeroList = when (heroSource) {
                    HeroSource.LIBRARY_ONLY -> fallbackCarousel
                    HeroSource.TRACKERS_ONLY -> allRemoteHeroItems
                    HeroSource.BOTH -> allRemoteHeroItems.ifEmpty { fallbackCarousel }
                }

                logcat(LogPriority.DEBUG) {
                    "HomeFeed State build: heroList=${currentHeroList.size}, " +
                        "allRemoteHero=${allRemoteHeroItems.size}, fallback=${fallbackCarousel.size}, " +
                        "remoteAnime=${processedRemoteAnime.size}, remoteManga=${processedRemoteManga.size}, " +
                        "movies=${movieItems.size}, series=${seriesItems.size}, " +
                        "heroSource=$heroSource"
                }

                val nextState = State(
                    isLoading = false,
                    isRefreshing = false,
                    heroList = currentHeroList,
                    continueList = unifiedContinue,
                    becauseYouWatchedTitle = lastInteractedItem?.title,
                    becauseYouWatchedIsAnime = lastInteractedItem?.isAnime ?: true,
                    becauseYouWatchedList = displayBecauseYouWatched,
                    recommendedList = displayRecommended,
                    animeList = displayPopularAnime.take(limit),
                    mangaList = displayPopularManga.take(limit),
                    movieList = displayPopularMovies.take(limit),
                    seriesList = displayPopularSeries.take(limit),
                    showFeatured = showFeatured,
                    showContinue = showContinue,
                    showAiringToday = showAiringToday,
                    showBecauseYouWatched = showBecauseYouWatched,
                    showRecommended = showRecommended,
                    showPopularAnime = showPopularAnime,
                    showPopularManga = showPopularManga,
                    showPopularMovies = showPopularMovies,
                    showPopularSeries = showPopularSeries,
                    mediaFilter = filter,
                    autoScrollHero = autoScrollHero,
                    heroSource = heroSource,
                    itemsPerSection = limit,
                    hideCompletedInRecommended = hideCompleted,
                    enableTmdb = enableTmdb,
                    enableAnilist = enableAnilist,
                    sectionOrder = sectionOrder,
                    // airingToday is loaded asynchronously from the Discover cache; keep the
                    // latest loaded value instead of resetting it on every state rebuild
                )
                currentCoroutineContext().ensureActive()
                stateUpdateGeneration.publishIfCurrent(generation) {
                    _state.update { current ->
                        nextState.copy(airingToday = current.airingToday)
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                logcat(LogPriority.ERROR, e) { "Error building home feed state" }
            }
        }
    }
    private fun classifyMedia(
        title: String,
        genre: List<String>? = null,
        @Suppress("UNUSED_PARAMETER") description: String? = null,
        sourceName: String? = null,
        isAnime: Boolean = true,
    ): MediaType {
        val code = eu.kanade.tachiyomi.rust.RustCoreEngine.classifyMediaKind(
            title = title,
            genres = genre?.joinToString(", ").orEmpty(),
            sourceName = sourceName.orEmpty(),
            isAnime = isAnime,
        )
        return when (code) {
            1 -> MediaType.MOVIES
            2 -> MediaType.SERIES
            3 -> MediaType.MANGA
            4 -> MediaType.MANHWA
            5 -> MediaType.MANHUA
            6 -> MediaType.WEBTOON
            7 -> MediaType.NOVEL
            else -> MediaType.ANIME
        }
    }

    private inline fun <T> crossReferenceWithLibrary(
        remoteItems: List<HomeItemData>,
        libraryItems: List<T>,
        libraryTitle: (T) -> String,
        applyLibraryMatch: (HomeItemData, T) -> HomeItemData,
    ): List<HomeItemData> {
        if (remoteItems.isEmpty() || libraryItems.isEmpty()) return remoteItems
        val libHashes = eu.kanade.tachiyomi.rust.RustCoreEngine.batchCanonicalHashes(libraryItems.map(libraryTitle))
        val libByHash = HashMap<Long, T>(libraryItems.size)
        for (i in libraryItems.indices) {
            libByHash[libHashes[i]] = libraryItems[i]
        }
        val remoteHashes = eu.kanade.tachiyomi.rust.RustCoreEngine.batchCanonicalHashes(remoteItems.map { it.title })
        return List(remoteItems.size) { i ->
            val item = remoteItems[i]
            val match = libByHash[remoteHashes[i]]
            if (match != null) applyLibraryMatch(item, match) else item
        }
    }

    private fun selectByHeroSource(
        heroSource: HeroSource,
        libraryItems: List<HomeItemData>,
        remoteItems: List<HomeItemData>,
    ): List<HomeItemData> = when (heroSource) {
        HeroSource.LIBRARY_ONLY -> libraryItems
        HeroSource.TRACKERS_ONLY -> remoteItems
        HeroSource.BOTH -> remoteItems.ifEmpty { libraryItems }
    }
}
