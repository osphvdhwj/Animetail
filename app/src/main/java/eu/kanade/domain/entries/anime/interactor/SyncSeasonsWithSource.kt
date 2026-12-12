package eu.kanade.domain.entries.anime.interactor

import dev.zacsweers.metro.Inject
import eu.kanade.domain.entries.anime.model.toDomainAnime
import eu.kanade.tachiyomi.animesource.AnimeSource
import eu.kanade.tachiyomi.animesource.model.SAnime
import eu.kanade.tachiyomi.rust.RustCoreEngine
import tachiyomi.domain.entries.anime.interactor.NetworkToLocalAnime
import tachiyomi.domain.entries.anime.model.Anime
import tachiyomi.domain.entries.anime.model.NoSeasonsException
import tachiyomi.domain.entries.anime.model.toAnimeUpdate
import tachiyomi.domain.entries.anime.repository.AnimeRepository
import tachiyomi.domain.items.season.interactor.GetAnimeSeasonsByParentId
import tachiyomi.domain.items.season.interactor.ShouldUpdateDbSeason
import tachiyomi.source.local.entries.anime.isLocal
import java.time.ZonedDateTime

@Inject
class SyncSeasonsWithSource(
    private val updateAnime: UpdateAnime,
    private val animeRepository: AnimeRepository,
    private val networkToLocalAnime: NetworkToLocalAnime,
    private val shouldUpdateDbSeason: ShouldUpdateDbSeason,
    private val getAnimeSeasonsByParentId: GetAnimeSeasonsByParentId,
) {
    suspend fun await(
        rawSourceSeasons: List<SAnime>,
        anime: Anime,
        source: AnimeSource,
        manualFetch: Boolean = false,
        fetchWindow: Pair<Long, Long> = Pair(0, 0),
    ): List<Anime> {
        if (rawSourceSeasons.isEmpty() && !source.isLocal()) {
            throw NoSeasonsException()
        }

        val now = ZonedDateTime.now()

        val sourceSeasons = rawSourceSeasons
            .distinctBy { it.url }
            .mapIndexed { i, sAnime ->
                networkToLocalAnime.await(sAnime.toDomainAnime(source.id))
                    .copy(parentId = anime.id, seasonSourceOrder = i.toLong())
            }

        val dbSeasons = getAnimeSeasonsByParentId.await(anime.id)

        val newSeasons = mutableListOf<Anime>()
        val updatedSeasons = mutableListOf<Anime>()
        val syncPlan = RustCoreEngine.planSeasonSync(
            sourceUrls = sourceSeasons.map { it.url },
            dbUrls = dbSeasons.map { it.anime.url },
        )
        val sourceToDbIndices = syncPlan.copyOfRange(0, sourceSeasons.size)
        val removedSeasons = dbSeasons.filterIndexed { index, _ ->
            syncPlan[sourceSeasons.size + index] != 0
        }

        // Recognize all season numbers in one native call rather than crossing JNI per season.
        val recognizedNumbers = RustCoreEngine.batchParseSeasonNumbers(
            animeTitle = anime.title,
            seasonNames = sourceSeasons.map { it.title },
            existingNumbers = DoubleArray(sourceSeasons.size) { sourceSeasons[it].seasonNumber },
        )

        for ((index, sourceSeason) in sourceSeasons.withIndex()) {
            var season = sourceSeason.copy(seasonNumber = recognizedNumbers[index])

            val dbSeason = dbSeasons.getOrNull(sourceToDbIndices[index])?.anime
            if (dbSeason == null) {
                newSeasons.add(season)
            } else {
                if (shouldUpdateDbSeason.await(dbSeason, season)) {
                    val toChangeSeason = dbSeason.copy(
                        ogTitle = season.ogTitle,
                        seasonNumber = season.seasonNumber,
                        seasonSourceOrder = season.seasonSourceOrder,
                        memo = season.memo,
                    )
                    updatedSeasons.add(toChangeSeason)
                }
            }
        }

        // Return if there's nothing to add, delete, or update to avoid unnecessary db transactions.
        if (newSeasons.isEmpty() && removedSeasons.isEmpty() && updatedSeasons.isEmpty()) {
            if (manualFetch || anime.fetchInterval == 0 || anime.nextUpdate < fetchWindow.first) {
                updateAnime.awaitUpdateFetchInterval(
                    anime,
                    now,
                    fetchWindow,
                )
            }
            return sourceSeasons
        }

        if (removedSeasons.isNotEmpty()) {
            val toDeleteIds = removedSeasons.map { it.id }
            animeRepository.removeParentIdByIds(toDeleteIds)
        }

        val toUpdate = newSeasons.map { it.toAnimeUpdate() } +
            updatedSeasons.map { it.toAnimeUpdate() }

        if (toUpdate.isNotEmpty()) {
            updateAnime.awaitAll(toUpdate)
        }

        updateAnime.awaitUpdateLastUpdate(anime.id)

        return sourceSeasons
    }
}
