package mihon.core.migration.migrations

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import androidx.preference.PreferenceManager
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoSet
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.ui.player.settings.SubtitlePreferences
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import logcat.LogPriority
import mihon.core.migration.Migration
import mihon.core.migration.MigrationContext
import tachiyomi.core.common.util.system.logcat

@Inject
@ContributesIntoSet(AppScope::class)
class VideoPlayerPreferenceMigration(
    private val context: Context,
    private val subtitlePreferences: SubtitlePreferences,
    private val json: Json,
) : Migration {
    override val version = 126f

    override suspend fun invoke(migrationContext: MigrationContext): Boolean {
        val prefs = PreferenceManager.getDefaultSharedPreferences(context)
        return migrateSubtitlePreferences(
            preferences = prefs,
            json = json,
            languageKey = subtitlePreferences.preferredSubLanguages().key(),
            whitelistKey = subtitlePreferences.subtitleWhitelist().key(),
            blacklistKey = subtitlePreferences.subtitleBlacklist().key(),
        ) {
            logcat(LogPriority.WARN) {
                "Migration skipped: { name = VideoPlayerPreferenceMigration, version = $version, reason = invalid_json, key = $LEGACY_SUBTITLE_CONFIG_KEY }"
            }
        }
    }

    @Serializable
    data class SubConfig(
        val lang: List<String> = emptyList(),
        val blacklist: List<String> = emptyList(),
        val whitelist: List<String> = emptyList(),
    )
}

internal const val LEGACY_SUBTITLE_CONFIG_KEY = "pref_sub_select_conf"

internal fun migrateSubtitlePreferences(
    preferences: SharedPreferences,
    json: Json,
    languageKey: String,
    whitelistKey: String,
    blacklistKey: String,
    onMalformed: () -> Unit,
): Boolean {
    if (!preferences.contains(LEGACY_SUBTITLE_CONFIG_KEY)) return false
    val subtitleConf = preferences.getString(LEGACY_SUBTITLE_CONFIG_KEY, null)
        ?.takeIf { it.isNotBlank() }
        ?: return false

    val subtitleData = try {
        json.decodeFromString<VideoPlayerPreferenceMigration.SubConfig>(subtitleConf)
    } catch (e: SerializationException) {
        onMalformed()
        return false
    }

    preferences.edit {
        putString(languageKey, subtitleData.lang.joinToString(","))
        putString(whitelistKey, subtitleData.whitelist.joinToString(","))
        putString(blacklistKey, subtitleData.blacklist.joinToString(","))
    }
    return true
}
