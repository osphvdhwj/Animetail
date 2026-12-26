package tachiyomi.domain.history.manga.interactor

import dev.zacsweers.metro.Inject
import tachiyomi.domain.history.manga.model.MangaHistoryUpdate
import tachiyomi.domain.history.manga.repository.MangaHistoryRepository
import java.util.Date

@Inject
class UpsertMangaHistory(
    private val historyRepository: MangaHistoryRepository,
) {

    suspend fun await(historyUpdate: MangaHistoryUpdate) {
        historyRepository.upsertMangaHistory(historyUpdate)
    }

    suspend fun restore(historyId: Long, readAt: Date) {
        historyRepository.restoreMangaHistory(historyId, readAt)
    }
}
