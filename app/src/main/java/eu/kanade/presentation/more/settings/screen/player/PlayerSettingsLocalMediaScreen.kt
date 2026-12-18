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
                    Preference.PreferenceItem.SwitchPreference(
                        preference = preferences.localVideoPlayVisibleQueue(),
                        title = "Queue remaining visible videos",
                        subtitle = "When opening a video, continue through the current playlist, folder, or filtered library order.",
                    ),
                    Preference.PreferenceItem.SwitchPreference(
                        preference = preferences.localVideoShowThumbnails(),
                        title = "Show video thumbnails",
                        subtitle = "Display video preview images in the library and folder cards.",
                    ),
                    Preference.PreferenceItem.SwitchPreference(
                        preference = preferences.localVideoShowFileSize(),
                        title = "Show file size",
                    ),
                    Preference.PreferenceItem.SwitchPreference(
                        preference = preferences.localVideoShowDuration(),
                        title = "Show video duration",
                    ),
                    Preference.PreferenceItem.SwitchPreference(
                        preference = preferences.localVideoShowProgress(),
                        title = "Show playback progress",
                    ),
                    Preference.PreferenceItem.SwitchPreference(
                        preference = preferences.localVideoShowFolderPath(),
                        title = "Show folder path",
                    ),
                    Preference.PreferenceItem.SwitchPreference(
                        preference = preferences.localVideoShowResolution(),
                        title = "Show video resolution",
                        subtitle = "Reads extra media metadata and may take longer on large libraries.",
                    ),
                    Preference.PreferenceItem.SwitchPreference(
                        preference = preferences.localVideoAutoScrollLastPlayed(),
                        title = "Scroll to last played video",
                    ),
                    Preference.PreferenceItem.SwitchPreference(
                        preference = preferences.localVideoHideDotFolders(),
                        title = "Hide hidden files and folders",
                    ),
                    Preference.PreferenceItem.SwitchPreference(
                        preference = preferences.localVideoRememberLastFolder(),
                        title = "Remember last Files folder",
                        subtitle = "Restore the last SAF folder when you reopen the local media browser.",
                    ),
                    Preference.PreferenceItem.ListPreference(
                        preference = preferences.localVideoGridColumns(),
                        entries = persistentMapOf(
                            1 to "1 column",
                            2 to "2 columns",
                            3 to "3 columns",
                            4 to "4 columns",
                            5 to "5 columns",
                        ),
                        title = "Grid columns",
                    ),
                    Preference.PreferenceItem.ListPreference(
                        preference = preferences.localVideoSortOrder(),
                        entries = persistentMapOf(
                            "recent" to "Recently added",
                            "oldest" to "Oldest first",
                            "name" to "Name",
                            "folder" to "Folder",
                            "duration" to "Longest duration",
                            "shortest" to "Shortest duration",
                            "size" to "Largest size",
                            "smallest" to "Smallest size",
                        ),
                        title = stringResource(TLMR.strings.local_video_default_sort),
                    ),
                ),
            ),
        )
    }
}
