package mihon.core.migration.migrations

import android.content.Context
import androidx.core.content.edit
import androidx.preference.PreferenceManager
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoSet
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.ui.player.Debanding
import eu.kanade.tachiyomi.ui.player.VideoAspect
import mihon.core.migration.Migration
import mihon.core.migration.MigrationContext

@Inject
@ContributesIntoSet(AppScope::class)
class EnumsMigration(
    private val context: Context,
) : Migration {
    override val version = 123f

    // Refactor player preferences to enum-backed values.
    override suspend fun invoke(migrationContext: MigrationContext): Boolean {
        val prefs = PreferenceManager.getDefaultSharedPreferences(context)
        val existing = prefs.all

        val oldDebandingKey = "pref_deband"
        val newDebandingKey = "pref_video_debanding"
        val oldAspectKey = "pref_player_view_mode"
        val newAspectKey = "pref_player_aspect_state"
        val oldGpuKey = "gpu_next"
        val newGpuKey = "pref_gpu_next"

        prefs.edit(commit = true) {
            remove("pref_invert_playback_txt")
            remove("pref_invert_duration_txt")
            remove("pref_hwdec")

            val debanding = legacyDebanding(existing[oldDebandingKey])
            if (existing[newDebandingKey] !is String) {
                if (debanding != null) putString(newDebandingKey, debanding.name)
                else if (existing[newDebandingKey] != null) remove(newDebandingKey)
            }

            val aspect = legacyVideoAspect(existing[oldAspectKey])
            if (existing[newAspectKey] !is String) {
                if (aspect != null) putString(newAspectKey, aspect.name)
                else if (existing[newAspectKey] != null) remove(newAspectKey)
            }

            val gpuNext = existing[oldGpuKey] as? Boolean
            if (existing[newGpuKey] !is Boolean) {
                if (gpuNext != null) putBoolean(newGpuKey, gpuNext)
                else if (existing[newGpuKey] != null) remove(newGpuKey)
            }

            remove(oldDebandingKey)
            remove(oldAspectKey)
            remove(oldGpuKey)
        }

        return true
    }
}

internal fun legacyDebanding(value: Any?): Debanding? = when (value) {
    is Int -> Debanding.entries.getOrNull(value) ?: Debanding.None
    else -> null
}

internal fun legacyVideoAspect(value: Any?): VideoAspect? = when (value) {
    is Int -> VideoAspect.entries.getOrNull(value) ?: VideoAspect.Fit
    else -> null
}
