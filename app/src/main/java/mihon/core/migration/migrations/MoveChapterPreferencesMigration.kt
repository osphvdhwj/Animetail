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
class MoveChapterPreferencesMigration(
    private val context: Context,
    private val libraryPreferences: LibraryPreferences,
) : Migration {
    override val version = 85f

    // Move chapter preferences from PreferencesHelper to LibraryPreferences.
    override suspend fun invoke(migrationContext: MigrationContext): Boolean {
        val prefs = PreferenceManager.getDefaultSharedPreferences(context)
        val existing = prefs.all

        val preferences = listOf(
            libraryPreferences.filterChapterByRead,
            libraryPreferences.filterChapterByDownloaded,
            libraryPreferences.filterChapterByBookmarked,
            libraryPreferences.sortChapterBySourceOrNumber,
            libraryPreferences.displayChapterByNameOrNumber,
            libraryPreferences.sortChapterByAscendingOrDescending,
            libraryPreferences.filterEpisodeBySeen,
            libraryPreferences.filterEpisodeByDownloaded,
            libraryPreferences.filterEpisodeByBookmarked,
            libraryPreferences.sortEpisodeBySourceOrNumber,
            libraryPreferences.displayEpisodeByNameOrNumber,
            libraryPreferences.sortEpisodeByAscendingOrDescending,
        )

        prefs.edit(commit = true) {
            preferences.forEach { preference ->
                val key = preference.key()
                val value = existing[key]
                val migratedValue = migratedChapterPreferenceValue(value)
                when {
                    value is Int && migratedValue != null -> putLong(key, migratedValue)
                    value is Long -> Unit
                    value != null -> remove(key)
                }
            }
        }

        return true
    }
}

internal fun migratedChapterPreferenceValue(value: Any?): Long? = when (value) {
    is Int -> value.toLong()
    is Long -> value
    else -> null
}
