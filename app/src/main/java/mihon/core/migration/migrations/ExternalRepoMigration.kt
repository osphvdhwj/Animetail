package mihon.core.migration.migrations

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoSet
import dev.zacsweers.metro.Inject
import eu.kanade.domain.source.service.SourcePreferences
import mihon.core.migration.Migration
import mihon.core.migration.MigrationContext
import tachiyomi.core.common.preference.getAndSet

@Inject
@ContributesIntoSet(AppScope::class)
class ExternalRepoMigration(
    private val sourcePreferences: SourcePreferences,
) : Migration {
    override val version = 114f

    // Clean up external repos.
    override suspend fun invoke(migrationContext: MigrationContext): Boolean {
        sourcePreferences.extensionRepos.getAndSet { repos ->
            repos.map(::normalizeExternalRepoUrl).toSet()
        }
        return true
    }
}

internal fun normalizeExternalRepoUrl(repo: String): String {
    val value = repo.trim()
    if (value.isBlank()) return value
    if (
        value.startsWith("https://raw.githubusercontent.com/") ||
        value.startsWith("http://raw.githubusercontent.com/")
    ) {
        return value
    }

    val path = when {
        value.startsWith("https://github.com/") -> value.removePrefix("https://github.com/")
        value.startsWith("http://github.com/") -> value.removePrefix("http://github.com/")
        value.startsWith("github.com/") -> value.removePrefix("github.com/")
        else -> value
    }.trim('/')

    val segments = path.split('/')
    val normalizedPath = if (segments.size >= 3 && segments.last() == "repo") {
        path
    } else {
        "$path/repo"
    }
    return "https://raw.githubusercontent.com/$normalizedPath"
}
