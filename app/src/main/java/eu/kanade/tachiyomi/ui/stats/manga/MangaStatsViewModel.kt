package eu.kanade.tachiyomi.ui.stats.manga

import androidx.compose.ui.util.fastDistinctBy
import androidx.compose.ui.util.fastFilter
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.binding
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import eu.kanade.presentation.more.stats.StatsScreenState
import eu.kanade.presentation.more.stats.data.StatsData
import eu.kanade.tachiyomi.data.download.manga.MangaDownloadManager
import eu.kanade.tachiyomi.data.track.MangaTracker
import eu.kanade.tachiyomi.data.track.TrackerManager
import eu.kanade.tachiyomi.source.model.SManga
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import tachiyomi.core.common.util.lang.launchIO
import tachiyomi.domain.entries.manga.interactor.GetLibraryManga
import tachiyomi.domain.history.manga.interactor.GetTotalReadDuration
import tachiyomi.domain.library.manga.LibraryManga
import tachiyomi.domain.library.service.LibraryPreferences
import tachiyomi.domain.library.service.LibraryPreferences.Companion.ENTRY_HAS_UNVIEWED
import tachiyomi.domain.library.service.LibraryPreferences.Companion.ENTRY_NON_COMPLETED
import tachiyomi.domain.library.service.LibraryPreferences.Companion.ENTRY_NON_VIEWED
import tachiyomi.domain.track.manga.interactor.GetMangaTracks
import tachiyomi.domain.track.manga.model.MangaTrack
import tachiyomi.source.local.entries.manga.isLocal

@Inject
@ViewModelKey
@ContributesIntoMap(AppScope::class, binding = binding<ViewModel>())
class MangaStatsViewModel(
    private val downloadManager: MangaDownloadManager,
    private val getLibraryManga: GetLibraryManga,
    private val getTotalReadDuration: GetTotalReadDuration,
    private val getTracks: GetMangaTracks,
    private val preferences: LibraryPreferences,
    private val trackerManager: TrackerManager,
) : ViewModel() {

    val state: StateFlow<StatsScreenState>
        field = MutableStateFlow<StatsScreenState>(StatsScreenState.Loading)

    private val loggedInTrackers by lazy { trackerManager.loggedInTrackers().filter { it is MangaTracker } }

    init {
        viewModelScope.launchIO {
            val libraryManga = getLibraryManga.await()

            val distinctLibraryManga = libraryManga.fastDistinctBy { it.id }

            val mangaTrackMap = getMangaTrackMap(distinctLibraryManga)
            val scoredMangaTrackerMap = getScoredMangaTrackMap(mangaTrackMap)

            val meanScore = getTrackMeanScore(scoredMangaTrackerMap)

            val completedCount = distinctLibraryManga.count {
                it.manga.status.toInt() == SManga.COMPLETED && it.unreadCount == 0L
            }
            val readingCount = distinctLibraryManga.count { it.hasStarted && it.unreadCount > 0L && it.manga.status.toInt() != SManga.COMPLETED }
            val onHoldCount = distinctLibraryManga.count { it.manga.status.toInt() == SManga.ON_HIATUS && !(it.hasStarted && it.unreadCount > 0L) && !(it.manga.status.toInt() == SManga.COMPLETED && it.unreadCount == 0L) }
            val droppedCount = distinctLibraryManga.count { it.manga.status.toInt() == SManga.CANCELLED && !(it.hasStarted && it.unreadCount > 0L) && !(it.manga.status.toInt() == SManga.COMPLETED && it.unreadCount == 0L) && it.manga.status.toInt() != SManga.ON_HIATUS }
            val planToReadCount = distinctLibraryManga.size - completedCount - readingCount - onHoldCount - droppedCount

            // Extract genres & score distribution via Rust native aggregation
            val rawGenres = distinctLibraryManga.flatMap { it.manga.genre.orEmpty() }
            val topGenres = eu.kanade.tachiyomi.rust.RustCoreEngine.topTagCounts(rawGenres, 8)

            // Score Distribution across trackers via Rust histogram
            val allScores = scoredMangaTrackerMap.values.flatten().map(::get10PointScore).toDoubleArray()
            val scoreDist = eu.kanade.tachiyomi.rust.RustCoreEngine.scoreHistogram10(allScores)

            // Per-Tracker Statistics Breakdown (AniList, MAL, Kitsu, Shikimori, Bangumi, Simkl, MangaUpdates, etc.)
            val allMangaTrackers = trackerManager.trackers.filter { it is MangaTracker }
            val trackerSiteStats = allMangaTrackers.map { tracker ->
                val tracksForTracker = mangaTrackMap.values.flatten().filter { it.trackerId == tracker.id }
                val scoredTracks = tracksForTracker.filter { it.score > 0.0 }
                val avgScore = if (scoredTracks.isNotEmpty()) {
                    scoredTracks.map(::get10PointScore).filter { !it.isNaN() }.average()
                } else Double.NaN

                StatsData.TrackerSiteStat(
                    trackerId = tracker.id,
                    trackerName = tracker.name,
                    username = if (tracker.isLoggedIn) tracker.getDisplayUsername().ifBlank { tracker.getUsername() } else null,
                    isLoggedIn = tracker.isLoggedIn,
                    trackedCount = tracksForTracker.size,
                    meanScore = avgScore,
                    logoRes = tracker.getLogo(),
                )
            }

            // Rust classifies each title/genre/description; Kotlin retains aggregation.
            val mangaFormatLabels = arrayOf("Manhwa", "Manhua", "Light Novel", "One-shot", "Manga")
            val mangaFormatInputs = distinctLibraryManga.map { m ->
                "${m.manga.title} ${m.manga.genre?.joinToString()} ${m.manga.description}"
            }.toTypedArray()
            val mangaFormatCounts = mutableMapOf<String, Int>()
            eu.kanade.tachiyomi.rust.RustCoreEngine.classifyLibraryFormats(mangaFormatInputs, false).forEach { code ->
                val format = mangaFormatLabels.getOrElse(code - 5) { "Manga" }
                mangaFormatCounts[format] = (mangaFormatCounts[format] ?: 0) + 1
            }

            // Top Authors: exact-value frequency aggregation in Rust.
            val authorValues = distinctLibraryManga.mapNotNull { libManga ->
                libManga.manga.author?.trim()?.takeIf { it.isNotBlank() }
                    ?: libManga.manga.artist?.trim()?.takeIf { it.isNotBlank() }
            }
            val topAuthors = eu.kanade.tachiyomi.rust.RustCoreEngine.topValueCounts(authorValues, 5)

            val totalReadChapters = distinctLibraryManga.sumOf { it.readCount }.toInt()
            val totalChapters = distinctLibraryManga.sumOf { it.totalChapters }.toInt()
            val totalReadDurationMs = getTotalReadDuration.await()
            val avgChPerManga = if (distinctLibraryManga.isNotEmpty()) totalChapters.toDouble() / distinctLibraryManga.size else 0.0
            val avgChDuration = if (totalReadChapters > 0) totalReadDurationMs / totalReadChapters else 0L
            val startedCount = distinctLibraryManga.count { it.hasStarted }
            val startedRate = if (distinctLibraryManga.isNotEmpty()) (startedCount.toFloat() / distinctLibraryManga.size) * 100f else 0f
            val completionRate = if (distinctLibraryManga.isNotEmpty()) (completedCount.toFloat() / distinctLibraryManga.size) * 100f else 0f

            val overviewStatData = StatsData.MangaOverview(
                libraryMangaCount = distinctLibraryManga.size,
                completedMangaCount = completedCount,
                totalReadDuration = totalReadDurationMs,
                readingCount = readingCount,
                planToReadCount = planToReadCount,
                onHoldCount = onHoldCount,
                droppedCount = droppedCount,
                topGenres = topGenres,
                topAuthors = topAuthors,
                formatDistribution = mangaFormatCounts,
                averageChaptersPerManga = avgChPerManga,
                averageChapterDurationMs = avgChDuration,
                completionRate = completionRate,
                startedRate = startedRate,
            )

            val titlesStatData = StatsData.MangaTitles(
                globalUpdateItemCount = getGlobalUpdateItemCount(libraryManga),
                startedMangaCount = distinctLibraryManga.count { it.hasStarted },
                localMangaCount = distinctLibraryManga.count { it.manga.isLocal() },
            )

            val chaptersStatData = StatsData.Chapters(
                totalChapterCount = distinctLibraryManga.sumOf { it.totalChapters }.toInt(),
                readChapterCount = distinctLibraryManga.sumOf { it.readCount }.toInt(),
                downloadCount = downloadManager.getDownloadCount(),
            )

            val trackersStatData = StatsData.Trackers(
                trackedTitleCount = mangaTrackMap.count { it.value.isNotEmpty() },
                meanScore = meanScore,
                trackerCount = loggedInTrackers.size,
                trackerSiteStats = trackerSiteStats,
                scoreDistribution = scoreDist,
            )

            state.update {
                StatsScreenState.SuccessManga(
                    overview = overviewStatData,
                    titles = titlesStatData,
                    chapters = chaptersStatData,
                    trackers = trackersStatData,
                )
            }
        }
    }

    private fun getGlobalUpdateItemCount(libraryManga: List<LibraryManga>): Int {
        val distinctManga = libraryManga.fastDistinctBy { it.manga.id }
        if (distinctManga.isEmpty()) return 0

        val categoryIndices = eu.kanade.tachiyomi.rust.RustCoreEngine.filterLibraryCategoryIndices(
            categoryIds = distinctManga.map { it.category }.toLongArray(),
            selectedCategoryId = -1L,
            includedCategoryIds = preferences.updateCategories.get().map { it.toLong() }.toLongArray(),
            excludedCategoryIds = preferences.updateCategoriesExclude.get().map { it.toLong() }.toLongArray(),
        )

        val restrictions = preferences.autoUpdateMangaRestrictions.get()
        var restrictionsMask = 0
        if (ENTRY_NON_COMPLETED in restrictions) restrictionsMask = restrictionsMask or 1
        if (ENTRY_HAS_UNVIEWED in restrictions) restrictionsMask = restrictionsMask or 2
        if (ENTRY_NON_VIEWED in restrictions) restrictionsMask = restrictionsMask or 4

        val flags = IntArray(distinctManga.size) { index ->
            val item = distinctManga[index]
            var mask = 1 // Eligibility is evaluated independently of update strategy.
            if (item.manga.status.toInt() == SManga.COMPLETED) mask = mask or 2
            if (item.unreadCount != 0L) mask = mask or 4
            if (item.totalChapters > 0 && !item.hasStarted) mask = mask or 8
            mask
        }
        val decisions = eu.kanade.tachiyomi.rust.RustCoreEngine.evaluateLibraryUpdateFilters(
            flags,
            restrictionsMask,
        )
        return categoryIndices.count { index -> decisions.getOrElse(index) { 1 } == 0 }
    }
    private suspend fun getMangaTrackMap(libraryManga: List<LibraryManga>): Map<Long, List<MangaTrack>> {
        val loggedInTrackerIds = loggedInTrackers.map { it.id }.toHashSet()
        return libraryManga.associate { manga ->
            val tracks = getTracks.await(manga.id)
                .fastFilter { it.trackerId in loggedInTrackerIds }

            manga.id to tracks
        }
    }

    private fun getScoredMangaTrackMap(mangaTrackMap: Map<Long, List<MangaTrack>>): Map<Long, List<MangaTrack>> {
        return mangaTrackMap.mapNotNull { (mangaId, tracks) ->
            val trackList = tracks.mapNotNull { track ->
                track.takeIf { track.score > 0.0 }
            }
            if (trackList.isEmpty()) return@mapNotNull null
            mangaId to trackList
        }.toMap()
    }

    private fun getTrackMeanScore(scoredMangaTrackMap: Map<Long, List<MangaTrack>>): Double {
        return scoredMangaTrackMap
            .map { (_, tracks) ->
                tracks.map(::get10PointScore).average()
            }
            .fastFilter { !it.isNaN() }
            .average()
    }

    private fun get10PointScore(track: MangaTrack): Double {
        val service = trackerManager.get(track.trackerId)!!
        return service.mangaService.get10PointScore(track)
    }
}
