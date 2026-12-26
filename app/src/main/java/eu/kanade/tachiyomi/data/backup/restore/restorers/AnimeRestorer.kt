package eu.kanade.tachiyomi.data.backup.restore.restorers

import dev.zacsweers.metro.Inject
import eu.kanade.domain.entries.anime.interactor.UpdateAnime
import eu.kanade.tachiyomi.data.backup.models.BackupAnime
import eu.kanade.tachiyomi.data.backup.models.BackupAnimeHistory
import eu.kanade.tachiyomi.data.backup.models.BackupAnimeTracking
import eu.kanade.tachiyomi.data.backup.models.BackupCategory
import eu.kanade.tachiyomi.data.backup.models.BackupEpisode
import tachiyomi.data.CastColumnAdapter
import tachiyomi.data.handlers.anime.AnimeDatabaseHandler
import tachiyomi.domain.category.anime.interactor.GetAnimeCategories
import tachiyomi.domain.entries.anime.interactor.AnimeFetchInterval
import tachiyomi.domain.entries.anime.interactor.GetAnimeByUrlAndSourceId
import tachiyomi.domain.entries.anime.model.Anime
import tachiyomi.domain.items.episode.interactor.GetEpisodesByAnimeId
import tachiyomi.domain.items.episode.model.Episode
import tachiyomi.domain.track.anime.interactor.GetAnimeTracks
import tachiyomi.domain.track.anime.interactor.UpsertAnimeTrack
import tachiyomi.domain.track.anime.model.AnimeTrack
import java.time.ZonedDateTime
import java.util.Date
import kotlin.math.max

@Inject
class AnimeRestorer(
    private val handler: AnimeDatabaseHandler,
    private val getCategories: GetAnimeCategories,
    private val getAnimeByUrlAndSourceId: GetAnimeByUrlAndSourceId,
    private val getEpisodesByAnimeId: GetEpisodesByAnimeId,
    private val updateAnime: UpdateAnime,
    private val getTracks: GetAnimeTracks,
    private val upsertTrack: UpsertAnimeTrack,
    fetchInterval: AnimeFetchInterval,
) {

    private var now = ZonedDateTime.now()
    private var currentFetchWindow = fetchInterval.getWindow(now)

    init {
        now = ZonedDateTime.now()
        currentFetchWindow = fetchInterval.getWindow(now)
    }

    suspend fun sortByNew(backupAnimes: List<BackupAnime>): List<BackupAnime> {
        val localEntries = handler.awaitList { animesQueries.getAllAnimeSourceAndUrl() }
        val indices = eu.kanade.tachiyomi.rust.RustCoreEngine.sortBackupEntryIndices(
            backupSourceIds = backupAnimes.map { it.source }.toLongArray(),
            backupUrls = backupAnimes.map { it.url }.toTypedArray(),
            backupModifiedAt = backupAnimes.map { it.lastModifiedAt }.toLongArray(),
            localSourceIds = localEntries.map { it.source }.toLongArray(),
            localUrls = localEntries.map { it.url }.toTypedArray(),
        )
        return indices.map { backupAnimes.getOrNull(it) }.filterNotNull()
    }
    suspend fun restore(
        backupAnime: BackupAnime,
        backupCategories: List<BackupCategory>,
        backupSeasons: List<BackupAnime>,
        isSync: Boolean = false,
        restoreCategoryAssignments: Boolean = true,
    ) {
        handler.await(inTransaction = true) {
            val dbAnime = findExistingAnime(backupAnime)
            val anime = backupAnime.getAnimeImpl()
            val restoredAnime = if (dbAnime == null) {
                restoreNewAnime(anime)
            } else {
                restoreExistingAnime(anime, dbAnime)
            }

            backupSeasons.forEach { backupSeason ->
                val dbSeason = findExistingAnime(backupSeason)
                val season = backupSeason.getAnimeImpl().copy(
                    parentId = restoredAnime.id,
                )
                val restoredSeason = if (dbSeason == null) {
                    restoreNewAnime(season)
                } else {
                    restoreExistingAnime(season, dbSeason)
                }

                // Each season is a separate anime entry in the backup and owns its own
                // episodes, category assignments, tracking state, history and exclusions.
                restoreAnimeDetails(
                    anime = restoredSeason,
                    episodes = backupSeason.episodes,
                    categories = backupSeason.categories,
                    backupCategories = backupCategories,
                    history = backupSeason.history,
                    tracks = backupSeason.tracking,
                    excludedScanlators = backupSeason.excludedScanlators,
                    excludedScanlatorsIncluded = backupSeason.excludedScanlatorsIncluded,
                    isSync = isSync,
                    restoreCategoryAssignments = restoreCategoryAssignments,
                )
            }

            restoreAnimeDetails(
                anime = restoredAnime,
                episodes = backupAnime.episodes,
                categories = backupAnime.categories,
                backupCategories = backupCategories,
                history = backupAnime.history,
                tracks = backupAnime.tracking,
                excludedScanlators = backupAnime.excludedScanlators,
                excludedScanlatorsIncluded = backupAnime.excludedScanlatorsIncluded,
                isSync = isSync,
                restoreCategoryAssignments = restoreCategoryAssignments,
            )

            // Always clear is_syncing after restore because updateAnime sets is_syncing = 1
            // even during non-sync manual restores.
            animesQueries.resetIsSyncing()
            episodesQueries.resetIsSyncing()
        }
    }

    private suspend fun findExistingAnime(backupAnime: BackupAnime): Anime? {
        return getAnimeByUrlAndSourceId.await(backupAnime.url, backupAnime.source)
    }

    private suspend fun restoreExistingAnime(anime: Anime, dbAnime: Anime): Anime {
        return updateAnime(mergeRestoredAnime(backup = anime, existing = dbAnime))
    }

    suspend fun updateAnime(anime: Anime): Anime {
        handler.await(true) {
            animesQueries.update(
                source = anime.source,
                url = anime.url,
                artist = anime.artist,
                author = anime.author,
                description = anime.description,
                genre = anime.genre,
                title = anime.title,
                status = anime.status,
                thumbnailUrl = anime.thumbnailUrl,
                favorite = anime.favorite,
                lastUpdate = anime.lastUpdate,
                nextUpdate = null,
                calculateInterval = null,
                initialized = anime.initialized,
                viewer = anime.viewerFlags,
                episodeFlags = anime.episodeFlags,
                coverLastModified = anime.coverLastModified,
                dateAdded = anime.dateAdded,
                animeId = anime.id,
                updateStrategy = anime.updateStrategy,
                version = anime.version,
                isSyncing = 1,
                notes = anime.notes,
                fetchType = anime.fetchType,
                parentId = anime.parentId,
                seasonFlags = anime.seasonFlags,
                seasonNumber = anime.seasonNumber,
                seasonSourceOrder = anime.seasonSourceOrder,
                cast = anime.cast?.let(CastColumnAdapter::encode),
                backgroundUrl = anime.backgroundUrl,
                backgroundLastModified = anime.backgroundLastModified,
                memo = anime.memo,
                audioLanguage = anime.audioLanguage,
                originalLanguage = null,
                autoDownload = anime.autoDownload,
            )
        }
        return anime
    }

    private suspend fun restoreNewAnime(
        anime: Anime,
    ): Anime {
        return anime.copy(
            initialized = anime.description != null,
            id = insertAnime(anime),
            version = anime.version,
        )
    }

    private suspend fun restoreEpisodes(anime: Anime, backupEpisodes: List<BackupEpisode>, isSync: Boolean = false) {
        val dbEpisodes = getEpisodesByAnimeId.await(anime.id)
        val dbByUrl = dbEpisodes.associateBy { it.url }
        val localUrls = dbEpisodes.map { it.url }
        val localFlags = IntArray(dbEpisodes.size) { i ->
            val e = dbEpisodes[i]
            (if (e.seen) 1 else 0) or (if (e.bookmark) 2 else 0) or (if (e.fillermark) 4 else 0) or (if (e.lastSecondSeen != 0L) 8 else 0)
        }
        val localHashes = LongArray(dbEpisodes.size) { 1L }

        val mapped = backupEpisodes.map { it.toEpisodeImpl().copy(animeId = anime.id) }
        val remoteHashes = LongArray(mapped.size) { i ->
            val ep = mapped[i]
            val dbEp = dbByUrl[ep.url]
            if (dbEp != null && ep.forComparison() == dbEp.forComparison()) 1L else 2L
        }
        val decisions = eu.kanade.tachiyomi.rust.RustCoreEngine.resolveRestoreItemStates(
            localUrls = localUrls,
            localFlags = localFlags,
            localCompHashes = localHashes,
            remoteUrls = mapped.map { it.url },
            remoteFlags = IntArray(mapped.size) { i ->
                val e = mapped[i]
                (if (e.seen) 1 else 0) or (if (e.bookmark) 2 else 0) or (if (e.fillermark) 4 else 0) or (if (e.lastSecondSeen != 0L) 8 else 0)
            },
            remoteCompHashes = remoteHashes,
            isSync = isSync,
        )

        val (existingEpisodes, newEpisodes) = decisions.mapIndexedNotNull { i, d ->
            val ep = mapped[i]
            when (d.action) {
                0 -> null
                1 -> ep
                else -> {
                    val dbEp = dbEpisodes[d.localIndex]
                    val base = if (isSync) ep else ep.copyFrom(dbEp)
                    base.copy(
                        id = dbEp.id,
                        seen = d.nextSeenOrRead,
                        bookmark = d.bookmark,
                        fillermark = d.fillermark,
                        lastSecondSeen = if (d.useLocalPos) dbEp.lastSecondSeen else base.lastSecondSeen,
                    )
                }
            }
        }.partition { it.id > 0 }

        insertNewEpisodes(newEpisodes)
        updateExistingEpisodes(existingEpisodes)
    }

    private fun Episode.forComparison() =
        this.copy(id = 0L, animeId = 0L, dateFetch = 0L, dateUpload = 0L, lastModifiedAt = 0L, version = 0L)

    private suspend fun insertNewEpisodes(episodes: List<Episode>) {
        handler.await(true) {
            episodes.forEach { episode ->
                episodesQueries.insert(
                    episode.animeId,
                    episode.url,
                    episode.name,
                    episode.scanlator,
                    episode.seen,
                    episode.bookmark,
                    episode.lastSecondSeen,
                    episode.totalSeconds,
                    episode.episodeNumber,
                    episode.sourceOrder,
                    episode.dateFetch,
                    episode.dateUpload,
                    episode.version,
                    episode.summary,
                    episode.previewUrl,
                    episode.fillermark,
                    episode.memo,
                    episode.dateUploadOverride,
                )
            }
        }
    }

    private suspend fun updateExistingEpisodes(episodes: List<Episode>) {
        handler.await(true) {
            episodes.forEach { episode ->
                episodesQueries.update(
                    animeId = null,
                    url = null,
                    name = null,
                    scanlator = null,
                    summary = null,
                    previewUrl = null,
                    seen = episode.seen,
                    bookmark = episode.bookmark,
                    fillermark = episode.fillermark,
                    lastSecondSeen = episode.lastSecondSeen,
                    totalSeconds = episode.totalSeconds,
                    episodeNumber = null,
                    sourceOrder = null,
                    dateFetch = null,
                    dateUpload = null,
                    episodeId = episode.id,
                    version = episode.version,
                    isSyncing = 0,
                    dateUploadOverride = episode.dateUploadOverride,
                    memo = episode.memo,
                )
            }
        }
    }

    /**
     * Inserts anime and returns id
     *
     * @return id of [Anime], null if not found
     */
    private suspend fun insertAnime(anime: Anime): Long {
        return handler.awaitOneExecutable(true) {
            animesQueries.insertReturningId(
                source = anime.source,
                url = anime.url,
                artist = anime.artist,
                author = anime.author,
                description = anime.description,
                genre = anime.genre,
                title = anime.title,
                status = anime.status,
                thumbnailUrl = anime.thumbnailUrl,
                favorite = anime.favorite,
                lastUpdate = anime.lastUpdate,
                nextUpdate = 0L,
                calculateInterval = 0L,
                initialized = anime.initialized,
                viewerFlags = anime.viewerFlags,
                episodeFlags = anime.episodeFlags,
                coverLastModified = anime.coverLastModified,
                dateAdded = anime.dateAdded,
                updateStrategy = anime.updateStrategy,
                version = anime.version,
                notes = anime.notes,
                fetchType = anime.fetchType,
                parentId = anime.parentId,
                seasonFlags = anime.seasonFlags,
                seasonNumber = anime.seasonNumber,
                seasonSourceOrder = anime.seasonSourceOrder,
                backgroundUrl = anime.backgroundUrl,
                cast = anime.cast,
                backgroundLastModified = anime.backgroundLastModified,
                memo = anime.memo,
                audioLanguage = anime.audioLanguage,
                autoDownload = anime.autoDownload,
            )
        }
    }

    private suspend fun restoreAnimeDetails(
        anime: Anime,
        episodes: List<BackupEpisode>,
        categories: List<Long>,
        backupCategories: List<BackupCategory>,
        history: List<BackupAnimeHistory>,
        tracks: List<BackupAnimeTracking>,
        excludedScanlators: List<String>,
        excludedScanlatorsIncluded: Boolean,
        isSync: Boolean = false,
        restoreCategoryAssignments: Boolean = true,
    ): Anime {
        if (restoreCategoryAssignments) restoreCategories(anime, categories, backupCategories)
        restoreEpisodes(anime, episodes, isSync)
        restoreTracking(anime, tracks)
        restoreHistory(anime, history)
        if (excludedScanlatorsIncluded) restoreExcludedScanlators(anime, excludedScanlators)
        updateAnime.awaitUpdateFetchInterval(anime, now, currentFetchWindow)
        return anime
    }

    /**
     * Restores the excluded scanlators for the anime.
     */
    private suspend fun restoreExcludedScanlators(anime: Anime, excludedScanlators: List<String>) {
        // The backup is the source of truth, including an intentionally empty list.
        handler.await {
            excluded_scanlatorsQueries.deleteByAnimeId(anime.id)
            excludedScanlators.forEach { scanlator ->
                excluded_scanlatorsQueries.insert(anime.id, scanlator)
            }
        }
    }

    /**
     * Restores the categories a anime is in.
     *
     * @param anime the anime whose categories have to be restored.
     * @param categories the categories to restore.
     */
    private suspend fun restoreCategories(
        anime: Anime,
        categories: List<Long>,
        backupCategories: List<BackupCategory>,
    ) {
        val dbCategories = getCategories.await()
        val dbCategoriesByName = dbCategories.associateBy { it.name }

        val backupCategoriesByOrder = backupCategories.associateBy { it.order }

        val animeCategoriesToUpdate = categories.mapNotNull { backupCategoryOrder ->
            backupCategoriesByOrder[backupCategoryOrder]?.let { backupCategory ->
                dbCategoriesByName[backupCategory.name]?.let { dbCategory ->
                    Pair(anime.id, dbCategory.id)
                }
            }
        }

        handler.await(true) {
            // Replace assignments even when the backup list is empty; that means no categories.
            animes_categoriesQueries.deleteAnimeCategoryByAnimeId(anime.id)
            animeCategoriesToUpdate.forEach { (animeId, categoryId) ->
                animes_categoriesQueries.insert(animeId, categoryId)
            }
        }
    }

    private suspend fun restoreHistory(anime: Anime, backupHistory: List<BackupAnimeHistory>) {
        val toUpdate = backupHistory
            .groupBy { it.url }
            .mapNotNull { (url, copies) ->
                val seenAt = copies.maxOf { it.lastRead }
                val dbHistory = handler.awaitOneOrNull {
                    animehistoryQueries.getHistoryByEpisodeUrlAndAnimeId(url, anime.id)
                }

                if (dbHistory == null) {
                    val episode = handler.awaitOneOrNull {
                        episodesQueries.getEpisodeByUrlAndAnimeId(url, anime.id)
                    }
                        // Episode doesn't exist; skip
                        ?: return@mapNotNull null
                    // New history entry
                    return@mapNotNull Pair(episode._id, Date(seenAt))
                }

                // Update history entry
                Pair(
                    dbHistory.episode_id,
                    Date(max(seenAt, dbHistory.last_seen?.time ?: 0L)),
                )
            }

        if (toUpdate.isNotEmpty()) {
            handler.await(true) {
                toUpdate.forEach { (episodeId, seenAt) ->
                    animehistoryQueries.upsert(
                        episodeId,
                        seenAt,
                    )
                }
            }
        }
    }

    private suspend fun restoreTracking(anime: Anime, backupTracks: List<BackupAnimeTracking>) {
        val dbTrackByTrackerId = getTracks.await(anime.id).associateBy { it.trackerId }

        val (existingTracks, newTracks) = backupTracks
            .mapNotNull {
                val track = it.getTrackImpl()
                val dbTrack = dbTrackByTrackerId[track.trackerId]
                    ?: // New track
                    return@mapNotNull track.copy(
                        id = 0, // Let DB assign new ID
                        animeId = anime.id,
                    )

                if (track.lastEpisodeSeen <= dbTrack.lastEpisodeSeen) return@mapNotNull null

                // Update to an existing track
                dbTrack.copy(lastEpisodeSeen = track.lastEpisodeSeen)
            }
            .partition { it.id > 0 }

        if (newTracks.isNotEmpty()) {
            upsertTrack.awaitAll(newTracks)
        }
        if (existingTracks.isNotEmpty()) {
            handler.await(true) {
                existingTracks.forEach { track ->
                    anime_syncQueries.update(
                        track.animeId,
                        track.trackerId,
                        track.remoteId,
                        track.libraryId,
                        track.title,
                        track.lastEpisodeSeen,
                        track.totalEpisodes,
                        track.status,
                        track.score,
                        track.remoteUrl,
                        track.startDate,
                        track.finishDate,
                        track.private,
                        track.id,
                    )
                }
            }
        }
    }
}

/**
 * Merges a backup entry into the one already in the library, taking the details from whichever has the newer version.
 * The airing time always comes from [existing]: backups don't carry it (see [Anime.ANIME_BACKUP_VIEWER_MASK]).
 */
internal fun mergeRestoredAnime(backup: Anime, existing: Anime): Anime {
    val merged = if (backup.version > existing.version) existing.copyFrom(backup) else backup.copyFrom(existing)
    val viewerFlags = (merged.viewerFlags and Anime.ANIME_AIRING_TIME_MASK.inv()) or
        (existing.viewerFlags and Anime.ANIME_AIRING_TIME_MASK)
    return merged.copy(id = existing.id, parentId = backup.parentId, viewerFlags = viewerFlags)
}

private fun Anime.copyFrom(newer: Anime): Anime {
    return this.copy(
        favorite = this.favorite || newer.favorite,
        ogAuthor = newer.author,
        ogArtist = newer.artist,
        ogDescription = newer.description,
        ogGenre = newer.genre,
        thumbnailUrl = newer.thumbnailUrl,
        ogStatus = newer.status,
        initialized = this.initialized || newer.initialized,
        version = newer.version,
        fetchType = newer.fetchType,
        parentId = newer.parentId,
    )
}
