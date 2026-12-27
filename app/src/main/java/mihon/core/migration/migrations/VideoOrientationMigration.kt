package mihon.core.migration.migrations

import android.content.Context
import android.content.pm.ActivityInfo
import androidx.core.content.edit
import androidx.preference.PreferenceManager
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoSet
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.ui.player.PlayerOrientation
import eu.kanade.tachiyomi.ui.player.settings.PlayerPreferences
import mihon.core.migration.Migration
import mihon.core.migration.MigrationContext

@Inject
@ContributesIntoSet(AppScope::class)
class VideoOrientationMigration(
    private val context: Context,
    private val playerPreferences: PlayerPreferences,
) : Migration {
    override val version = 127f

    override suspend fun invoke(migrationContext: MigrationContext): Boolean {
        val prefs = PreferenceManager.getDefaultSharedPreferences(context)
        val key = playerPreferences.defaultPlayerOrientationType().key()
        val oldValue = prefs.all[key]

        // The enum preference is stored as a String. Preserve it when replaying a completed write.
        if (oldValue is String) return true

        val newPreference = legacyPlayerOrientation(oldValue as? Int ?: ActivityInfo.SCREEN_ORIENTATION_FULL_SENSOR)
        prefs.edit(commit = true) {
            putString(key, newPreference.name)
        }

        return true
    }
}

internal fun legacyPlayerOrientation(orientation: Int): PlayerOrientation = when (orientation) {
    ActivityInfo.SCREEN_ORIENTATION_FULL_SENSOR -> PlayerOrientation.Free
    ActivityInfo.SCREEN_ORIENTATION_PORTRAIT -> PlayerOrientation.Portrait
    ActivityInfo.SCREEN_ORIENTATION_REVERSE_PORTRAIT -> PlayerOrientation.ReversePortrait
    ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE -> PlayerOrientation.Landscape
    ActivityInfo.SCREEN_ORIENTATION_REVERSE_LANDSCAPE -> PlayerOrientation.ReverseLandscape
    ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT -> PlayerOrientation.SensorPortrait
    ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE -> PlayerOrientation.SensorLandscape
    else -> PlayerOrientation.Free
}
