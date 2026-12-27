package mihon.core.migration.migrations

import android.content.Context
import androidx.core.content.edit
import androidx.preference.PreferenceManager
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoSet
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.ui.player.settings.SubtitleAssOverride
import mihon.core.migration.Migration
import mihon.core.migration.MigrationContext

@Inject
@ContributesIntoSet(AppScope::class)
class SubtitleAssEnumMigration(
    private val context: Context,
) : Migration {
    override val version = 131f

    override suspend fun invoke(migrationContext: MigrationContext): Boolean {
        val prefs = PreferenceManager.getDefaultSharedPreferences(context)
        val existing = prefs.all
        val oldKey = "pref_override_subtitles_ass"
        val newKey = "pref_override_subtitles_ass_enum"
        val converted = legacySubtitleAssOverride(existing[oldKey])

        prefs.edit(commit = true) {
            if (existing[newKey] !is String) {
                if (converted != null) putString(newKey, converted.name)
                else if (existing[newKey] != null) remove(newKey)
            }
            remove(oldKey)
        }

        return true
    }
}

internal fun legacySubtitleAssOverride(value: Any?): SubtitleAssOverride? = when (value) {
    is Boolean -> if (value) SubtitleAssOverride.Force else SubtitleAssOverride.No
    else -> null
}
