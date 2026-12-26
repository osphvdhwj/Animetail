package mihon.core.migration.migrations

import android.content.Context
import android.content.SharedPreferences
import androidx.preference.PreferenceManager
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoSet
import dev.zacsweers.metro.Inject
import mihon.core.migration.Migration
import mihon.core.migration.MigrationContext
import tachiyomi.domain.library.service.LibraryPreferences

@Inject
@ContributesIntoSet(AppScope::class)
class RepairSortingModeMigration(
    private val context: Context,
    private val libraryPreferences: LibraryPreferences,
) : Migration {
    override val version = 147f

    override suspend fun invoke(migrationContext: MigrationContext): Boolean {
        val preferences = PreferenceManager.getDefaultSharedPreferences(context)
        return repairSortingModePreferences(
            preferences = preferences,
            mangaKey = libraryPreferences.mangaSortingMode.key(),
            animeKey = libraryPreferences.animeSortingMode.key(),
        )
    }
}

internal fun repairSortingModePreferences(
    preferences: SharedPreferences,
    mangaKey: String,
    animeKey: String,
): Boolean {
    val values = preferences.all
    val legacyDirection = values[LEGACY_SORTING_DIRECTION_KEY]
    val mangaValue = values[mangaKey]
    val animeValue = values[animeKey]
    val repairedManga = mangaValue?.let { migratedMangaSortingMode(it, legacyDirection) }
    val repairedAnime = animeValue?.let { migratedAnimeSortingMode(it, legacyDirection) }
    val removeLegacyDirection = values.containsKey(LEGACY_SORTING_DIRECTION_KEY)
    val mangaChanged = repairedManga != null && mangaValue != repairedManga
    val animeChanged = repairedAnime != null && animeValue != repairedAnime

    if (!mangaChanged && !animeChanged && !removeLegacyDirection) return false

    val editor = preferences.edit()
    if (mangaChanged) editor.putString(mangaKey, repairedManga)
    if (animeChanged) editor.putString(animeKey, repairedAnime)
    if (removeLegacyDirection) editor.remove(LEGACY_SORTING_DIRECTION_KEY)
    check(editor.commit()) { "Failed to commit legacy sorting preference repair" }
    return true
}
