package tachiyomi.data.history.anime

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import logcat.LogPriority
import tachiyomi.core.common.util.system.logcat
import tachiyomi.data.handlers.anime.AnimeDatabaseHandler
import tachiyomi.domain.history.anime.model.AnimeHistory
import tachiyomi.domain.history.anime.model.AnimeHistoryUpdate
import tachiyomi.domain.history.anime.model.AnimeHistoryWithRelations
import tachiyomi.domain.history.anime.repository.AnimeHistoryRepository
import java.util.Date
import tachiyomi.domain.history.model.HistoryUsageStats

@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
class AnimeHistoryRepositoryImpl(
    private val handler: AnimeDatabaseHandler,
) : AnimeHistoryRepository {

    override fun getAnimeHistory(query: String): Flow<List<AnimeHistoryWithRelations>> {
        return handler.subscribeToList {
            animehistoryViewQueries.animehistory(
                query,
                {
                    historyId,
                    animeId,
                    episodeId,
                    title,
                    thumbnailUrl,
                    sourceId,
                    isFavorite,
                    coverLastModified,
                    episodeNumber,
                    episodeName,
                    seen,
                    lastSecondSeen,
                    totalSeconds,
                    seenAt,
                    watchedCount,
                ->
                    AnimeHistoryMapper.mapAnimeHistoryWithRelations(
                        historyId!!,
                        animeId!!,
                        episodeId!!,
                        title!!,
                        thumbnailUrl,
                        sourceId!!,
                        isFavorite!!,
                        coverLastModified!!,
                        episodeNumber!!,
                        episodeName!!,
                        seen!!,
                        lastSecondSeen!!,
                        totalSeconds!!,
                        seenAt,
                        watchedCount!!,
                    )
            })
        }
    }

    override fun getAnimeHistoryPaged(query: String, sortMode: Long, limit: Long, offset: Long): Flow<List<AnimeHistoryWithRelations>> {
        return handler.subscribeToList {
            animehistoryViewQueries.animehistoryPaged(query, sortMode, limit, offset) { historyId, animeId, episodeId,
                title, thumbnailUrl, sourceId, isFavorite, coverLastModified, episodeNumber, episodeName,
                seen, lastSecondSeen, totalSeconds, seenAt, watchedCount ->
                AnimeHistoryMapper.mapAnimeHistoryWithRelations(
                    historyId!!, animeId!!, episodeId!!, title!!, thumbnailUrl, sourceId!!, isFavorite!!,
                    coverLastModified!!, episodeNumber!!, episodeName!!, seen!!, lastSecondSeen!!,
                    totalSeconds!!, seenAt, watchedCount!!,
                )
            }
        }
    }

    override suspend fun getAnimeHistoryPage(query: String, sortMode: Long, limit: Long, offset: Long): List<AnimeHistoryWithRelations> {
        return handler.awaitList {
            animehistoryViewQueries.animehistoryPaged(query, sortMode, limit, offset) { historyId, animeId, episodeId,
                title, thumbnailUrl, sourceId, isFavorite, coverLastModified, episodeNumber, episodeName,
                seen, lastSecondSeen, totalSeconds, seenAt, watchedCount ->
                AnimeHistoryMapper.mapAnimeHistoryWithRelations(
                    historyId!!, animeId!!, episodeId!!, title!!, thumbnailUrl, sourceId!!, isFavorite!!,
                    coverLastModified!!, episodeNumber!!, episodeName!!, seen!!, lastSecondSeen!!,
                    totalSeconds!!, seenAt, watchedCount!!,
                )
            }
        }
    }

    override fun getRecentlyDeletedAnimeHistory(): Flow<List<AnimeHistoryWithRelations>> {
        return handler.subscribeToList {
            animehistoryViewQueries.recentlyDeletedAnimeHistory(
                {
                    historyId, animeId, episodeId, title, thumbnailUrl, sourceId, isFavorite,
                    coverLastModified, episodeNumber, episodeName, seen, lastSecondSeen,
                    totalSeconds, seenAt, watchedCount,
                ->
                    AnimeHistoryMapper.mapAnimeHistoryWithRelations(
                        historyId!!, animeId!!, episodeId!!, title!!, thumbnailUrl,
                        sourceId!!, isFavorite!!, coverLastModified!!, episodeNumber!!,
                        episodeName!!, seen!!, lastSecondSeen!!, totalSeconds!!, seenAt, watchedCount!!,
                    )
                },
            )
        }
    }

    override suspend fun getLastAnimeHistory(): AnimeHistoryWithRelations? {
        return handler.awaitOneOrNull {
            animehistoryViewQueries.getLatestAnimeHistory(
                {
                    historyId,
                    animeId,
                    episodeId,
                    title,
                    thumbnailUrl,
                    sourceId,
                    isFavorite,
                    coverLastModified,
                    episodeNumber,
                    episodeName,
                    seen,
                    lastSecondSeen,
                    totalSeconds,
                    seenAt,
                    watchedCount,
                ->
                    AnimeHistoryMapper.mapAnimeHistoryWithRelations(
                        historyId!!,
                        animeId!!,
                        episodeId!!,
                        title!!,
                        thumbnailUrl,
                        sourceId!!,
                        isFavorite!!,
                        coverLastModified!!,
                        episodeNumber!!,
                        episodeName!!,
                        seen!!,
                        lastSecondSeen!!,
                        totalSeconds!!,
                        seenAt,
                        watchedCount!!,
                    )
            })
        }
    }

    override suspend fun getHistoryByAnimeId(animeId: Long): List<AnimeHistory> {
        return handler.awaitList {
            animehistoryQueries.getHistoryByAnimeId(
                animeId,
                AnimeHistoryMapper::mapAnimeHistory,
            )
        }
    }

    override suspend fun getHistoryByAnimeIds(animeIds: List<Long>): Map<Long, List<AnimeHistory>> {
        return handler.awaitList {
            animehistoryQueries.getHistoryByAnimeIds(animeIds) { animeId, id, episodeId, lastSeen ->
                animeId to AnimeHistoryMapper.mapAnimeHistory(id, episodeId, lastSeen)
            }
        }
            .groupBy({ it.first }, { it.second })
    }

    override suspend fun resetAnimeHistory(historyId: Long) {
        try {
            handler.await { animehistoryQueries.resetAnimeHistoryById(Date(), historyId) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logcat(LogPriority.ERROR, throwable = e)
        }
    }

    override suspend fun restoreAnimeHistory(historyId: Long, seenAt: Date) {
        try {
            handler.await { animehistoryQueries.restoreAnimeHistory(seenAt, historyId) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logcat(LogPriority.ERROR, throwable = e)
        }
    }

    override suspend fun resetHistoryByAnimeId(animeId: Long) {
        try {
            handler.await { animehistoryQueries.resetHistoryByAnimeId(Date(), animeId) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logcat(LogPriority.ERROR, throwable = e)
        }
    }

    override suspend fun deleteAllAnimeHistory(): Boolean {
        return try {
            handler.await { animehistoryQueries.removeAllHistory() }
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logcat(LogPriority.ERROR, throwable = e)
            false
        }
    }

    override suspend fun getAnimeHistoryUsageStatsSince(cutoff: Date): HistoryUsageStats {
        return handler.awaitOne {
            animehistoryQueries.getHistoryUsageStatsSince(cutoff) { entryCount, duration ->
                HistoryUsageStats(entryCount, duration ?: 0L)
            }
        }
    }

    override suspend fun deleteAnimeHistoryBefore(cutoff: Date) {
        try {
            handler.await { animehistoryQueries.removeHistoryBefore(cutoff) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logcat(LogPriority.ERROR, throwable = e)
        }
    }

    override suspend fun purgeDeletedAnimeHistoryBefore(cutoff: Date) {
        try {
            handler.await { animehistoryQueries.purgeDeletedHistoryBefore(cutoff) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logcat(LogPriority.ERROR, throwable = e)
        }
    }

    override suspend fun upsertAnimeHistory(historyUpdate: AnimeHistoryUpdate) {
        try {
            handler.await {
                animehistoryQueries.upsert(
                    historyUpdate.episodeId,
                    historyUpdate.seenAt,
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logcat(LogPriority.ERROR, throwable = e)
        }
    }
}
