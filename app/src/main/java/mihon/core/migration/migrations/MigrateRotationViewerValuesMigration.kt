package mihon.core.migration.migrations

import android.content.Context
import androidx.core.content.edit
import androidx.preference.PreferenceManager
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoSet
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.ui.reader.setting.ReaderOrientation
import mihon.core.migration.Migration
import mihon.core.migration.MigrationContext

@Inject
@ContributesIntoSet(AppScope::class)
class MigrateRotationViewerValuesMigration(
    private val context: Context,
) : Migration {
    override val version = 60f

    // Migrate Rotation and Viewer values to default values for viewer_flags.
    override suspend fun invoke(migrationContext: MigrationContext): Boolean {
        val prefs = PreferenceManager.getDefaultSharedPreferences(context)
        val existing = prefs.all

        val oldOrientationKey = "pref_rotation_type_key"
        val newOrientationKey = "pref_default_orientation_type_key"
        val oldReadingModeKey = "pref_default_viewer_key"
        val newReadingModeKey = "pref_default_reading_mode_key"

        prefs.edit(commit = true) {
            if (newOrientationKey !in existing) {
                val oldRotation = existing[oldOrientationKey] as? Int ?: 1
                putInt(newOrientationKey, legacyReaderOrientationFlag(oldRotation))
            }
            if (newReadingModeKey !in existing) {
                val oldReadingMode = existing[oldReadingModeKey] as? Int ?: 1
                putInt(newReadingModeKey, oldReadingMode)
            }
            remove(oldOrientationKey)
            remove(oldReadingModeKey)
        }

        return true
    }
}

internal fun legacyReaderOrientationFlag(rotationType: Int): Int = when (rotationType) {
    1 -> ReaderOrientation.FREE.flagValue
    2 -> ReaderOrientation.PORTRAIT.flagValue
    3 -> ReaderOrientation.LANDSCAPE.flagValue
    4 -> ReaderOrientation.LOCKED_PORTRAIT.flagValue
    5 -> ReaderOrientation.LOCKED_LANDSCAPE.flagValue
    else -> ReaderOrientation.FREE.flagValue
}
