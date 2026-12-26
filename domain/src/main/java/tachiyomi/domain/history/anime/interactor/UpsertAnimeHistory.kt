package tachiyomi.domain.history.anime.interactor

import dev.zacsweers.metro.Inject
import tachiyomi.domain.history.anime.model.AnimeHistoryUpdate
import tachiyomi.domain.history.anime.repository.AnimeHistoryRepository
import java.util.Date

@Inject
class UpsertAnimeHistory(
    private val historyRepository: AnimeHistoryRepository,
) {

    suspend fun await(historyUpdate: AnimeHistoryUpdate) {
        historyRepository.upsertAnimeHistory(historyUpdate)
    }

    suspend fun restore(historyId: Long, seenAt: Date) {
        historyRepository.restoreAnimeHistory(historyId, seenAt)
    }
}
