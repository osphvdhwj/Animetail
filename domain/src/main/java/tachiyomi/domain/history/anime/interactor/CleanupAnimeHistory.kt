package tachiyomi.domain.history.anime.interactor

import dev.zacsweers.metro.Inject
import tachiyomi.domain.history.interactor.historyRetentionCutoff
import tachiyomi.domain.history.anime.repository.AnimeHistoryRepository

@Inject
class CleanupAnimeHistory(
    private val repository: AnimeHistoryRepository,
) {
    suspend fun await(days: Int) {
        val cutoff = historyRetentionCutoff(days, System.currentTimeMillis()) ?: return
        repository.deleteAnimeHistoryBefore(cutoff)
        repository.purgeDeletedAnimeHistoryBefore(cutoff)
    }
}
