package tachiyomi.domain.history.anime.interactor

import dev.zacsweers.metro.Inject
import tachiyomi.domain.history.anime.repository.AnimeHistoryRepository
import java.util.Date

@Inject
class CleanupAnimeHistory(
    private val repository: AnimeHistoryRepository,
) {
    suspend fun await(days: Int) {
        if (days !in setOf(30, 60, 90)) return
        val cutoff = Date(System.currentTimeMillis() - days.toLong() * 24 * 60 * 60 * 1000)
        repository.deleteAnimeHistoryBefore(cutoff)
    }
}
