package mihon.core.migration.migrations

import android.content.Context
import androidx.core.content.edit
import androidx.preference.PreferenceManager
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoSet
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.ui.player.settings.GesturePreferences
import eu.kanade.tachiyomi.ui.player.settings.PlayerPreferences
import mihon.core.migration.Migration
import mihon.core.migration.MigrationContext

@Inject
@ContributesIntoSet(AppScope::class)
class MovePlayerPreferencesMigration(
    private val context: Context,
    private val playerPreferences: PlayerPreferences,
    private val gesturePreferences: GesturePreferences,
) : Migration {
    override val version = 93f

    // Convert legacy numeric player preferences and tracking-queue positions.
    override suspend fun invoke(migrationContext: MigrationContext): Boolean {
        val prefs = PreferenceManager.getDefaultSharedPreferences(context)
        val existingPreferences = prefs.all
        val preferences = listOf(
            playerPreferences.defaultPlayerOrientationType(),
            gesturePreferences.skipLengthPreference(),
        )

        prefs.edit(commit = true) {
            preferences.forEach { preference ->
                val key = preference.key()
                val converted = legacyPlayerPreferenceInteger(existingPreferences[key])
                if (converted != null) putInt(key, converted)
            }
        }

        val trackingQueue = context.getSharedPreferences(TRACKING_QUEUE_PREFERENCES, Context.MODE_PRIVATE)
        val existingQueue = trackingQueue.all
        trackingQueue.edit(commit = true) {
            existingQueue.forEach { (key, value) ->
                val position = migratedTrackingQueuePosition(value)
                if (position != null) putFloat(key, position)
            }
        }

        return true
    }

    private companion object {
        const val TRACKING_QUEUE_PREFERENCES = "tracking_queue"
    }
}

internal fun legacyPlayerPreferenceInteger(value: Any?): Int? = when (value) {
    is String -> value.toIntOrNull()
    else -> null
}

internal fun migratedTrackingQueuePosition(value: Any?): Float? {
    if (value !is String) return null
    return value.split(':').getOrNull(1)?.toFloatOrNull()?.takeIf { it.isFinite() && it >= 0f }
}
