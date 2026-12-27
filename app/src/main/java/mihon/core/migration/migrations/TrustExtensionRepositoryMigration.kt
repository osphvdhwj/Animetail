package mihon.core.migration.migrations

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoSet
import dev.zacsweers.metro.Inject
import eu.kanade.domain.source.service.SourcePreferences
import kotlinx.coroutines.CancellationException
import logcat.LogPriority
import mihon.core.migration.Migration
import mihon.core.migration.MigrationContext
import mihon.domain.extension.anime.repository.AnimeExtensionStoreRepository
import mihon.domain.extension.manga.repository.MangaExtensionStoreRepository
import tachiyomi.core.common.util.lang.withIOContext
import tachiyomi.core.common.util.system.logcat

@Inject
@ContributesIntoSet(AppScope::class)
class TrustExtensionRepositoryMigration(
    private val sourcePreferences: SourcePreferences,
    private val animeRepository: AnimeExtensionStoreRepository,
    private val mangaRepository: MangaExtensionStoreRepository,
) : Migration {
    override val version: Float = 7f

    override suspend fun invoke(migrationContext: MigrationContext): Boolean = withIOContext {
        val failedAnimeRepos = migrateLegacyExtensionRepositories(
            sources = sourcePreferences.animeExtensionRepos.get(),
            insert = animeRepository::insertFromPreference,
        ) { source, error ->
            logcat(LogPriority.ERROR, error) {
                "Error migrating Anime Extension Store with baseUrl: $source"
            }
        }
        if (failedAnimeRepos.isEmpty()) {
            sourcePreferences.animeExtensionRepos.delete()
        } else {
            sourcePreferences.animeExtensionRepos.set(failedAnimeRepos)
        }

        val failedMangaRepos = migrateLegacyExtensionRepositories(
            sources = sourcePreferences.extensionRepos.get(),
            insert = mangaRepository::insertFromPreference,
        ) { source, error ->
            logcat(LogPriority.ERROR, error) {
                "Error migrating Manga Extension Store with baseUrl: $source"
            }
        }
        if (failedMangaRepos.isEmpty()) {
            sourcePreferences.extensionRepos.delete()
        } else {
            sourcePreferences.extensionRepos.set(failedMangaRepos)
        }

        return@withIOContext true
    }
}

internal suspend fun migrateLegacyExtensionRepositories(
    sources: Set<String>,
    insert: suspend (indexUrl: String, name: String) -> Unit,
    onFailure: (source: String, error: Exception) -> Unit,
): Set<String> {
    val failed = linkedSetOf<String>()
    for ((index, source) in sources.withIndex()) {
        try {
            val indexUrl = source.removeSuffix("/index.min.json").removeSuffix("/index.json") + "/repo.json"
            insert(indexUrl, "Repo #${index + 1}")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            onFailure(source, e)
            failed += source
        }
    }
    return failed
}
