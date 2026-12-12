package eu.kanade.domain.entries.anime.interactor

import dev.zacsweers.metro.Inject
import eu.kanade.domain.entries.anime.model.toDomainAnime
import eu.kanade.domain.entries.anime.model.toSAnime
import eu.kanade.tachiyomi.rust.RustCoreEngine
import tachiyomi.domain.entries.anime.interactor.NetworkToLocalAnime
import tachiyomi.domain.entries.anime.model.Anime
import tachiyomi.domain.entries.anime.repository.AnimeRelationRepository
import tachiyomi.domain.source.anime.service.AnimeSourceManager
import java.time.Instant
import kotlin.time.Duration.Companion.days

@Inject
class SyncRelatedAnimeWithSource(
    private val sourceManager: AnimeSourceManager,
    private val networkToLocalAnime: NetworkToLocalAnime,
    private val relationRepository: AnimeRelationRepository,
) {

    suspend fun await(anime: Anime, forceRefresh: Boolean = false) {
        val source = sourceManager.get(anime.source)?.takeIf { it.supportsRelatedAnime } ?: return

        val now = Instant.now().toEpochMilli()
        if (!forceRefresh) {
            val lastFetchedAt = relationRepository.getLastFetchedAt(anime.id)
            if (lastFetchedAt != null && now - lastFetchedAt < TTL) return
        }

        val sourceGroups = source.getRelatedAnimeList(anime.toSAnime())
        val groupSizes = sourceGroups.map { it.animes.size }.toIntArray()
        val flattened = sourceGroups.flatMap { it.animes }
        val plan = RustCoreEngine.planRelatedAnimeGroups(
            groupSizes = groupSizes,
            urls = flattened.map { it.url },
            currentUrl = anime.url,
            maxPerGroup = MAX_PER_GROUP,
        )
        var cursor = 1
        val groups = buildList {
            repeat(plan.firstOrNull()?.coerceAtLeast(0) ?: 0) {
                val groupIndex = plan[cursor++]
                val itemCount = plan[cursor++].coerceAtLeast(0)
                val ids = buildList {
                    repeat(itemCount) {
                        val sourceIndex = plan[cursor++]
                        flattened.getOrNull(sourceIndex)?.let { related ->
                            add(networkToLocalAnime.await(related.toDomainAnime(anime.source)).id)
                        }
                    }
                }
                sourceGroups.getOrNull(groupIndex)?.name?.let { name ->
                    if (ids.isNotEmpty()) add(name to ids)
                }
            }
        }

        relationRepository.replaceRelations(anime.id, groups, now)
    }

    companion object {
        private val TTL = 7.days.inWholeMilliseconds
        private const val MAX_PER_GROUP = 10
    }
}
