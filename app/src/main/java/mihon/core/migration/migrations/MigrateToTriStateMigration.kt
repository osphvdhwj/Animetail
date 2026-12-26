package mihon.core.migration.migrations

import android.content.Context
import androidx.core.content.edit
import androidx.preference.PreferenceManager
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoSet
import dev.zacsweers.metro.Inject
import mihon.core.migration.Migration
import mihon.core.migration.MigrationContext

@Inject
@ContributesIntoSet(AppScope::class)
class MigrateToTriStateMigration(
    private val context: Context,
) : Migration {
    override val version = 52f

    // Migrate legacy boolean filters to the integer tri-state keys consumed by version 99.
    override suspend fun invoke(migrationContext: MigrationContext): Boolean {
        val prefs = PreferenceManager.getDefaultSharedPreferences(context)
        val existing = prefs.all
        val mappings = listOf(
            "pref_filter_downloaded_key" to "pref_filter_library_downloaded",
            "pref_filter_unread_key" to "pref_filter_library_unread",
            "pref_filter_completed_key" to "pref_filter_library_completed",
        )

        prefs.edit(commit = true) {
            mappings.forEach { (oldKey, intermediateKey) ->
                val converted = legacyBooleanToTriState(existing[oldKey])
                if (intermediateKey !in existing && converted != null) {
                    putInt(intermediateKey, converted)
                }
                remove(oldKey)
            }
        }

        return true
    }
}

internal fun legacyBooleanToTriState(value: Any?): Int? = when (value) {
    is Boolean -> if (value) 1 else 0
    else -> null
}
