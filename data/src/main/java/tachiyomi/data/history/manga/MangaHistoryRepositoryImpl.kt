package tachiyomi.data.history.manga

import app.cash.sqldelight.async.coroutines.awaitAsList
import app.cash.sqldelight.async.coroutines.awaitAsOne
import app.cash.sqldelight.async.coroutines.awaitAsOneOrNull
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import logcat.LogPriority
import tachiyomi.core.common.util.system.logcat
import tachiyomi.data.Database
import tachiyomi.data.subscribeToList
import tachiyomi.domain.history.manga.model.MangaHistory
import tachiyomi.domain.history.manga.model.MangaHistoryUpdate
import tachiyomi.domain.history.manga.model.MangaHistoryWithRelations
import tachiyomi.domain.history.manga.repository.MangaHistoryRepository
import java.util.Date
import tachiyomi.domain.history.model.HistoryUsageStats

@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
class MangaHistoryRepositoryImpl(
    private val database: Database,
) : MangaHistoryRepository {

    override fun getMangaHistory(query: String): Flow<List<MangaHistoryWithRelations>> {
        return database.historyViewQueries
            .history(
                query,
                {
                    historyId,
                    mangaId,
                    chapterId,
                    title,
                    thumbnailUrl,
                    sourceId,
                    isFavorite,
                    coverLastModified,
                    chapterNumber,
                    chapterName,
                    isRead,
                    lastPageRead,
                    readAt,
                    readDuration,
                    readCount,
                ->
                    MangaHistoryMapper.mapMangaHistoryWithRelations(
                        historyId!!,
                        mangaId!!,
                        chapterId!!,
                        title!!,
                        thumbnailUrl,
                        sourceId!!,
                        isFavorite!!,
                        coverLastModified!!,
                        chapterNumber!!,
                        chapterName!!,
                        isRead!!,
                        lastPageRead!!,
                        readAt,
                        readDuration!!,
                        readCount!!,
                    )
            })
            .subscribeToList()
    }

    override fun getMangaHistoryPaged(query: String, sortMode: Long, limit: Long, offset: Long): Flow<List<MangaHistoryWithRelations>> {
        return database.historyViewQueries
            .historyPaged(query, sortMode, limit, offset) { historyId, mangaId, chapterId, title, thumbnailUrl,
                sourceId, isFavorite, coverLastModified, chapterNumber, chapterName, isRead, lastPageRead,
                readAt, readDuration, readCount ->
                MangaHistoryMapper.mapMangaHistoryWithRelations(
                    historyId!!, mangaId!!, chapterId!!, title!!, thumbnailUrl, sourceId!!, isFavorite!!,
                    coverLastModified!!, chapterNumber!!, chapterName!!, isRead!!, lastPageRead!!,
                    readAt, readDuration!!, readCount!!,
                )
            }
            .subscribeToList()
    }

    override suspend fun getMangaHistoryPage(query: String, sortMode: Long, limit: Long, offset: Long): List<MangaHistoryWithRelations> {
        return database.historyViewQueries
            .historyPaged(query, sortMode, limit, offset) { historyId, mangaId, chapterId, title, thumbnailUrl,
                sourceId, isFavorite, coverLastModified, chapterNumber, chapterName, isRead, lastPageRead,
                readAt, readDuration, readCount ->
                MangaHistoryMapper.mapMangaHistoryWithRelations(
                    historyId!!, mangaId!!, chapterId!!, title!!, thumbnailUrl, sourceId!!, isFavorite!!,
                    coverLastModified!!, chapterNumber!!, chapterName!!, isRead!!, lastPageRead!!,
                    readAt, readDuration!!, readCount!!,
                )
            }
            .awaitAsList()
    }

    override fun getRecentlyDeletedMangaHistory(): Flow<List<MangaHistoryWithRelations>> {
        return database.historyViewQueries
            .recentlyDeletedHistory(
                { historyId, mangaId, chapterId, title, thumbnailUrl, sourceId, isFavorite,
                    coverLastModified, chapterNumber, chapterName, isRead, lastPageRead,
                    readAt, readDuration, readCount ->
                    MangaHistoryMapper.mapMangaHistoryWithRelations(
                        historyId!!, mangaId!!, chapterId!!, title!!, thumbnailUrl,
                        sourceId!!, isFavorite!!, coverLastModified!!, chapterNumber!!,
                        chapterName!!, isRead!!, lastPageRead!!, readAt, readDuration!!, readCount!!,
                    )
                },
            )
            .subscribeToList()
    }

    override suspend fun getLastMangaHistory(): MangaHistoryWithRelations? {
        return database.historyViewQueries
            .getLatestHistory(
                {
                    historyId,
                    mangaId,
                    chapterId,
                    title,
                    thumbnailUrl,
                    sourceId,
                    isFavorite,
                    coverLastModified,
                    chapterNumber,
                    chapterName,
                    isRead,
                    lastPageRead,
                    readAt,
                    readDuration,
                    readCount,
                ->
                    MangaHistoryMapper.mapMangaHistoryWithRelations(
                        historyId!!,
                        mangaId!!,
                        chapterId!!,
                        title!!,
                        thumbnailUrl,
                        sourceId!!,
                        isFavorite!!,
                        coverLastModified!!,
                        chapterNumber!!,
                        chapterName!!,
                        isRead!!,
                        lastPageRead!!,
                        readAt,
                        readDuration!!,
                        readCount!!,
                    )
            })
            .awaitAsOneOrNull()
    }

    override suspend fun getTotalReadDuration(): Long {
        return database.historyQueries
            .getReadDuration()
            .awaitAsOne()
    }

    override suspend fun getHistoryByMangaId(mangaId: Long): List<MangaHistory> {
        return database.historyQueries
            .getHistoryByMangaId(mangaId, MangaHistoryMapper::mapMangaHistory)
            .awaitAsList()
    }

    override suspend fun getHistoryByMangaIds(mangaIds: List<Long>): Map<Long, List<MangaHistory>> {
        return database.historyQueries
            .getHistoryByMangaIds(mangaIds) { mangaId, id, chapterId, readAt, readDuration ->
                mangaId to MangaHistoryMapper.mapMangaHistory(id, chapterId, readAt, readDuration)
            }
            .awaitAsList()
            .groupBy({ it.first }, { it.second })
    }

    override suspend fun resetMangaHistory(historyId: Long) {
        try {
            withContext(Dispatchers.IO) { database.historyQueries.resetHistoryById(Date(), historyId) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logcat(LogPriority.ERROR, throwable = e)
        }
    }

    override suspend fun restoreMangaHistory(historyId: Long, readAt: Date) {
        try {
            withContext(Dispatchers.IO) { database.historyQueries.restoreHistory(readAt, historyId) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logcat(LogPriority.ERROR, throwable = e)
        }
    }

    override suspend fun resetHistoryByMangaId(mangaId: Long) {
        try {
            withContext(Dispatchers.IO) { database.historyQueries.resetHistoryByMangaId(Date(), mangaId) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logcat(LogPriority.ERROR, throwable = e)
        }
    }

    override suspend fun deleteAllMangaHistory(): Boolean {
        return try {
            withContext(Dispatchers.IO) { database.historyQueries.removeAllHistory() }
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logcat(LogPriority.ERROR, throwable = e)
            false
        }
    }

    override suspend fun getMangaHistoryUsageStatsSince(cutoff: Date): HistoryUsageStats {
        return database.historyQueries
            .getHistoryUsageStatsSince(cutoff) { entryCount, duration ->
                HistoryUsageStats(entryCount, duration ?: 0L)
            }
            .awaitAsOne()
    }

    override suspend fun deleteMangaHistoryBefore(cutoff: Date) {
        try {
            withContext(Dispatchers.IO) { database.historyQueries.removeHistoryBefore(cutoff) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logcat(LogPriority.ERROR, throwable = e)
        }
    }

    override suspend fun purgeDeletedMangaHistoryBefore(cutoff: Date) {
        try {
            withContext(Dispatchers.IO) { database.historyQueries.purgeDeletedHistoryBefore(cutoff) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logcat(LogPriority.ERROR, throwable = e)
        }
    }

    override suspend fun upsertMangaHistory(historyUpdate: MangaHistoryUpdate) {
        try {
            withContext(Dispatchers.IO) {
                database.historyQueries.upsert(
                    chapterId = historyUpdate.chapterId,
                    readAt = historyUpdate.readAt,
                    readDuration = historyUpdate.sessionReadDuration,
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logcat(LogPriority.ERROR, throwable = e)
        }
    }
}
