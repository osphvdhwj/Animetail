package mihon.core.migration.migrations

import android.content.Context
import androidx.core.content.edit
import androidx.preference.PreferenceManager
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoSet
import dev.zacsweers.metro.Inject
import mihon.core.migration.Migration
import mihon.core.migration.MigrationContext
import tachiyomi.domain.library.service.LibraryPreferences

@Inject
@ContributesIntoSet(AppScope::class)
class MergeSortTypeDirectionMigration(
    private val context: Context,
    private val libraryPreferences: LibraryPreferences,
) : Migration {
    override val version = 82f

    // Merge Sort Type and Direction into one class.
    override suspend fun invoke(migrationContext: MigrationContext): Boolean {
        val prefs = PreferenceManager.getDefaultSharedPreferences(context)
        val mangaKey = libraryPreferences.mangaSortingMode.key()
        val animeKey = libraryPreferences.animeSortingMode.key()
        val mangaSort = prefs.all[mangaKey] as? String ?: return true
        val animeSort = prefs.all[animeKey] as? String ?: return true
        val direction = prefs.all[LEGACY_SORT_DIRECTION_KEY] as? String
        val (migratedMangaSort, migratedAnimeSort) =
            mergeSortDirectionValues(mangaSort, animeSort, direction)

        prefs.edit(commit = true) {
            putString(mangaKey, migratedMangaSort)
            putString(animeKey, migratedAnimeSort)
            remove(LEGACY_SORT_DIRECTION_KEY)
        }

        return true
    }

    private companion object {
        const val LEGACY_SORT_DIRECTION_KEY = "library_sorting_ascending"
    }
}

internal fun mergeSortDirectionValues(
    mangaSort: String,
    animeSort: String,
    legacyDirection: String?,
): Pair<String, String> {
    val direction = legacyDirection
        ?: listOf(mangaSort, animeSort).firstNotNullOfOrNull { value ->
            value.substringAfter(',', "").takeIf { it == "ASCENDING" || it == "DESCENDING" }
        }
        ?: "ASCENDING"

    fun withDirection(value: String): String = if (',' in value) value else "$value,$direction"

    return withDirection(mangaSort) to withDirection(animeSort)
}
