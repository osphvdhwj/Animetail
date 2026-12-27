package mihon.core.migration.migrations

import android.content.Context
import androidx.core.content.edit
import androidx.preference.PreferenceManager
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoSet
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.data.track.TrackerManager
import mihon.core.migration.Migration
import mihon.core.migration.MigrationContext
import tachiyomi.core.common.preference.TriState

@Inject
@ContributesIntoSet(AppScope::class)
class MigrateTriStateMigration(
    private val context: Context,
    private val trackerManager: TrackerManager,
) : Migration {
    override val version = 99f

    // Migrate integer TriState values to the String-backed TriState enum.
    override suspend fun invoke(migrationContext: MigrationContext): Boolean {
        val prefs = PreferenceManager.getDefaultSharedPreferences(context)
        val existing = prefs.all
        val prefKeys = listOf(
            "pref_filter_library_downloaded",
            "pref_filter_library_unread",
            "pref_filter_library_unseen",
            "pref_filter_library_started",
            "pref_filter_library_bookmarked",
            "pref_filter_library_completed",
        ) + trackerManager.trackers.map { "pref_filter_library_tracked_${it.id}" }

        prefs.edit(commit = true) {
            prefKeys.forEach { key ->
                val newKey = "${key}_v2"
                val existingNewValue = existing[newKey]
                val converted = legacyTriState(existing[key])

                when {
                    existingNewValue is String -> Unit
                    converted != null -> putString(newKey, converted.name)
                    existingNewValue != null -> remove(newKey)
                }
                remove(key)
            }
        }

        return true
    }
}

internal fun legacyTriState(value: Any?): TriState? = when (value) {
    is Int -> when (value) {
        1 -> TriState.ENABLED_IS
        2 -> TriState.ENABLED_NOT
        else -> TriState.DISABLED
    }
    is String -> TriState.entries.firstOrNull { it.name == value }
    else -> null
}
