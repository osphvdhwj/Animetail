package eu.kanade.presentation.more.settings.screen.player

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import eu.kanade.presentation.more.settings.Preference
import eu.kanade.presentation.more.settings.screen.SearchableSettings
import eu.kanade.presentation.util.Screen
import eu.kanade.tachiyomi.ui.player.settings.PlayerPreferences
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentMapOf
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get

object PlayerSettingsLocalMediaScreen : Screen(), SearchableSettings {

    @ReadOnlyComposable
    @Composable
    override fun getTitleRes() = TLMR.strings.local_video_settings_title

    @Composable
    override fun getPreferences(): List<Preference> {
        val preferences = remember { Injekt.get<PlayerPreferences>() }

        return listOf(
            Preference.PreferenceGroup(
                title = stringResource(TLMR.strings.local_video_settings_title),
                preferenceItems = persistentListOf(
                    Preference.PreferenceItem.SwitchPreference(
                        preference = preferences.localVideoGridView(),
                        title = stringResource(TLMR.strings.local_video_default_grid),
                    ),
                    Preference.PreferenceItem.SwitchPreference(
                        preference = preferences.localVideoResumePlaybackEnabled(),
                        title = stringResource(TLMR.strings.local_video_resume_playback),
                    ),
                    Preference.PreferenceItem.ListPreference(
                        preference = preferences.localVideoSortOrder(),
                        entries = persistentMapOf(
                            "recent" to stringResource(TLMR.strings.local_video_sort_recent),
                            "name" to stringResource(TLMR.strings.local_video_sort_name),
                            "duration" to stringResource(TLMR.strings.local_video_sort_duration),
                            "size" to stringResource(TLMR.strings.local_video_sort_size),
                        ),
                        title = stringResource(TLMR.strings.local_video_default_sort),
                    ),
                ),
            ),
        )
    }
}
