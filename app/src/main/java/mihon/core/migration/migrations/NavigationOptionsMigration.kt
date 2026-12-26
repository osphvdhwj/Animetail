package mihon.core.migration.migrations

import android.content.Context
import androidx.core.content.edit
import androidx.preference.PreferenceManager
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoSet
import dev.zacsweers.metro.Inject
import eu.kanade.domain.ui.model.NavStyle
import eu.kanade.domain.ui.model.StartScreen
import mihon.core.migration.Migration
import mihon.core.migration.MigrationContext
import tachiyomi.core.common.preference.PreferenceStore
import tachiyomi.core.common.preference.getEnum

@Inject
@ContributesIntoSet(AppScope::class)
class NavigationOptionsMigration(
    private val context: Context,
    private val preferenceStore: PreferenceStore,
) : Migration {
    override val version = 120f

    // Bring back navigation options
    override suspend fun invoke(migrationContext: MigrationContext): Boolean {
        val prefs = PreferenceManager.getDefaultSharedPreferences(context)

        val bottomNavStyle = preferenceStore.getInt("bottom_nav_style", 0)
        val isDefaultTabManga = preferenceStore.getBoolean("default_home_tab_library", false)

        // Capture legacy values before removing them. Missing legacy keys must not replace
        // current defaults, and an already-migrated modern preference always takes precedence.
        val legacyBottomNavStyle = bottomNavStyle.takeIf { it.isSet() }?.get()
        val legacyDefaultTabManga = isDefaultTabManga.takeIf { it.isSet() }?.get()
        val startScreenPreference = preferenceStore.getEnum("start_screen", StartScreen.HOME)
        val navStylePreference = preferenceStore.getEnum(
            "bottom_rail_nav_style",
            NavStyle.MOVE_HISTORY_TO_MORE,
        )

        prefs.edit {
            remove("bottom_nav_style")
            remove("default_home_tab_library")
        }

        migratedStartScreen(legacyDefaultTabManga, startScreenPreference.isSet())?.let {
            startScreenPreference.set(it)
        }
        migratedNavStyle(legacyBottomNavStyle, navStylePreference.isSet())?.let {
            navStylePreference.set(it)
        }

        return true
    }
}

internal fun migratedStartScreen(
    defaultTabLibrary: Boolean?,
    hasCurrentPreference: Boolean,
): StartScreen? = defaultTabLibrary
    ?.takeUnless { hasCurrentPreference }
    ?.let { if (it) StartScreen.MANGA else StartScreen.ANIME }

internal fun migratedNavStyle(
    bottomNavStyle: Int?,
    hasCurrentPreference: Boolean,
): NavStyle? = bottomNavStyle
    ?.takeUnless { hasCurrentPreference }
    ?.let {
        when (it) {
            0 -> NavStyle.MOVE_HISTORY_TO_MORE
            1 -> NavStyle.MOVE_UPDATES_TO_MORE
            else -> NavStyle.MOVE_MANGA_TO_MORE
        }
    }
