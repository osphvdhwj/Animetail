package eu.kanade.presentation.more.settings.screen.player

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.PlaylistPlay
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material.icons.outlined.AspectRatio
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.VerticalAlignBottom
import androidx.compose.material.icons.outlined.ViewAgenda
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import eu.kanade.presentation.more.settings.Preference
import eu.kanade.presentation.more.settings.screen.SearchableSettings
import eu.kanade.presentation.util.Screen
import eu.kanade.tachiyomi.ui.more.LocalVideoViewMode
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
object PlayerSettingsLocalMediaScreen : Screen(), SearchableSettings {

    @ReadOnlyComposable
    @Composable
    override fun getTitleRes() = TLMR.strings.local_video_settings_title

    @Composable
    override fun getPreferences(): List<Preference> {
        val preferences = remember { Injekt.get<PlayerPreferences>() }

        return listOf(
            Preference.PreferenceGroup(
                title = "Library layout",
                icon = Icons.Outlined.GridView,
                preferenceItems = persistentListOf(
                    Preference.PreferenceItem.SwitchPreference(
                        preference = preferences.localVideoGridView(),
                        title = stringResource(TLMR.strings.local_video_default_grid),
                        subtitle = "Use a poster grid instead of the compact list when the browser opens.",
                        icon = Icons.Outlined.GridView,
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
                        icon = Icons.Outlined.ViewAgenda,
                    ),
                    Preference.PreferenceItem.ListPreference(
                        preference = preferences.localVideoViewMode(),
                        entries = persistentMapOf(
                            LocalVideoViewMode.ALBUM to "Folders (album)",
                            LocalVideoViewMode.TREE to "Device files (tree)",
                        ),
                        title = "Default browser view",
                        subtitle = "%s",
                        icon = Icons.Outlined.FolderOpen,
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
                        icon = Icons.AutoMirrored.Outlined.Sort,
                    ),
                    Preference.PreferenceItem.SwitchPreference(
                        preference = preferences.localVideoShowThumbnails(),
                        title = "Show video thumbnails",
                        subtitle = "Display preview images in the library and folder lists.",
                        icon = Icons.Outlined.Image,
                    ),
                ),
            ),
            Preference.PreferenceGroup(
                title = "File information",
                icon = Icons.Outlined.Info,
                preferenceItems = persistentListOf(
                    Preference.PreferenceItem.SwitchPreference(
                        preference = preferences.localVideoShowDuration(),
                        title = "Show video duration",
                        icon = Icons.Outlined.Timer,
                    ),
                    Preference.PreferenceItem.SwitchPreference(
                        preference = preferences.localVideoShowFileSize(),
                        title = "Show file size",
                        icon = Icons.Outlined.Storage,
                    ),
                    Preference.PreferenceItem.SwitchPreference(
                        preference = preferences.localVideoShowProgress(),
                        title = "Show playback progress",
                        icon = Icons.Outlined.PlayCircleOutline,
                    ),
                    Preference.PreferenceItem.SwitchPreference(
                        preference = preferences.localVideoShowFolderPath(),
                        title = "Show folder path",
                        icon = Icons.Outlined.FolderOpen,
                    ),
                    Preference.PreferenceItem.SwitchPreference(
                        preference = preferences.localVideoShowDate(),
                        title = "Show date added",
                        subtitle = "Display when each video was added to the device library.",
                        icon = Icons.Outlined.Schedule,
                    ),
                    Preference.PreferenceItem.SwitchPreference(
                        preference = preferences.localVideoShowResolution(),
                        title = "Show video resolution",
                        subtitle = "Reads extra media metadata and may take longer on large libraries.",
                        icon = Icons.Outlined.AspectRatio,
                    ),
                ),
            ),
            Preference.PreferenceGroup(
                title = "Playback behavior",
                icon = Icons.Outlined.PlayCircleOutline,
                preferenceItems = persistentListOf(
                    Preference.PreferenceItem.SwitchPreference(
                        preference = preferences.localVideoResumePlaybackEnabled(),
                        title = stringResource(TLMR.strings.local_video_resume_playback),
                        subtitle = "Continue from the last saved position when reopening a video.",
                        icon = Icons.Outlined.PlayArrow,
                    ),
                    Preference.PreferenceItem.SwitchPreference(
                        preference = preferences.localVideoPlayVisibleQueue(),
                        title = "Queue remaining visible videos",
                        subtitle = "Continue through the current playlist, folder, or filtered library order.",
                        icon = Icons.AutoMirrored.Outlined.PlaylistPlay,
                    ),
                    Preference.PreferenceItem.SwitchPreference(
                        preference = preferences.localVideoAutoScrollLastPlayed(),
                        title = "Scroll to last played video",
                        icon = Icons.Outlined.VerticalAlignBottom,
                    ),
                ),
            ),
            Preference.PreferenceGroup(
                title = "File browser",
                icon = Icons.Outlined.FolderOpen,
                preferenceItems = persistentListOf(
                    Preference.PreferenceItem.SwitchPreference(
                        preference = preferences.localVideoHideDotFolders(),
                        title = "Hide hidden files and folders",
                        subtitle = "Exclude dot-prefixed entries from the SAF Files browser.",
                        icon = Icons.Outlined.VisibilityOff,
                    ),
                    Preference.PreferenceItem.SwitchPreference(
                        preference = preferences.localVideoRememberLastFolder(),
                        title = "Remember last Files folder",
                        subtitle = "Restore the last SAF folder when you reopen the browser.",
                        icon = Icons.Outlined.History,
                    ),
                ),
            ),
        )
    }
}
