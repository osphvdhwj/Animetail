package eu.kanade.presentation.more.settings.screen.player

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import eu.kanade.presentation.more.settings.Preference
import eu.kanade.presentation.more.settings.screen.SearchableSettings
import kotlinx.serialization.Serializable
import eu.kanade.tachiyomi.ui.player.settings.PlayerPreferences
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentMapOf
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get

/**
 * Local media browser preferences live in the same searchable settings system as
 * the built-in player, so browser and playback behavior remain discoverable together.
 */
@Serializable
data object PlayerSettingsLocalMediaScreen : SearchableSettings {

    @ReadOnlyComposable
    @Composable
    override fun getTitleRes() = TLMR.strings.local_video_settings_title

    @Composable
    override fun getPreferences(): List<Preference> {
        val preferences = remember { Injekt.get<PlayerPreferences>() }

        return listOf(
            Preference.PreferenceGroup(
                title = "Library layout",
                preferenceItems = persistentListOf(
                    Preference.PreferenceItem.SwitchPreference(
                        preference = preferences.localVideoGridView(),
                        title = stringResource(TLMR.strings.local_video_default_grid),
                        subtitle = "Use a poster grid instead of the compact list when the browser opens.",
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
                    Preference.PreferenceItem.SwitchPreference(
                        preference = preferences.localVideoShowThumbnails(),
                        title = "Show video thumbnails",
                        subtitle = "Display preview images in the library and folder lists.",
                    ),
                ),
            ),
            Preference.PreferenceGroup(
                title = "File information",
                preferenceItems = persistentListOf(
                    Preference.PreferenceItem.SwitchPreference(
                        preference = preferences.localVideoShowDuration(),
                        title = "Show video duration",
                    ),
                    Preference.PreferenceItem.SwitchPreference(
                        preference = preferences.localVideoShowFileSize(),
                        title = "Show file size",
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
                        preference = preferences.localVideoShowDate(),
                        title = "Show date added",
                        subtitle = "Display when each video was added to the device library.",
                    ),
                    Preference.PreferenceItem.SwitchPreference(
                        preference = preferences.localVideoShowResolution(),
                        title = "Show video resolution",
                        subtitle = "Reads extra media metadata and may take longer on large libraries.",
                    ),
                ),
            ),
            Preference.PreferenceGroup(
                title = "Playback behavior",
                preferenceItems = persistentListOf(
                    Preference.PreferenceItem.SwitchPreference(
                        preference = preferences.localVideoResumePlaybackEnabled(),
                        title = stringResource(TLMR.strings.local_video_resume_playback),
                        subtitle = "Continue from the last saved position when reopening a video.",
                    ),
                    Preference.PreferenceItem.SwitchPreference(
                        preference = preferences.localVideoPlayVisibleQueue(),
                        title = "Queue remaining visible videos",
                        subtitle = "Continue through the current playlist, folder, or filtered library order.",
                    ),
                    Preference.PreferenceItem.SwitchPreference(
                        preference = preferences.localVideoAutoScrollLastPlayed(),
                        title = "Scroll to last played video",
                    ),
                ),
            ),
            Preference.PreferenceGroup(
                title = "File browser",
                preferenceItems = persistentListOf(
                    Preference.PreferenceItem.SwitchPreference(
                        preference = preferences.localVideoHideDotFolders(),
                        title = "Hide hidden files and folders",
                        subtitle = "Exclude dot-prefixed entries from the SAF Files browser.",
                    ),
                    Preference.PreferenceItem.SwitchPreference(
                        preference = preferences.localVideoRememberLastFolder(),
                        title = "Remember last Files folder",
                        subtitle = "Restore the last SAF folder when you reopen the browser.",
                    ),
                ),
            ),
        )
    }
}
