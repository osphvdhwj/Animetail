package eu.kanade.presentation.more.settings.screen.player

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Audiotrack
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Gesture
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Subtitles
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.core.graphics.ColorUtils
import androidx.navigation3.runtime.NavKey
import dev.icerock.moko.resources.StringResource
import eu.kanade.presentation.components.AppBar
import eu.kanade.presentation.components.AppBarActions
import eu.kanade.presentation.more.settings.Preference
import eu.kanade.presentation.more.settings.PreferenceScaffold
import eu.kanade.presentation.more.settings.PreferenceScreen
import eu.kanade.presentation.more.settings.screen.SettingsSearchScreen
import eu.kanade.presentation.more.settings.screen.player.custombutton.PlayerSettingsCustomButtonScreen
import eu.kanade.presentation.more.settings.screen.player.editor.PlayerSettingsEditorScreen
import eu.kanade.presentation.util.LocalBackPress
import eu.kanade.presentation.util.Screen
import kotlinx.collections.immutable.persistentListOf
import kotlinx.serialization.Serializable
import mihon.core.navigation.LocalNavigator
import mihon.core.navigation.Navigator
import mihon.core.navigation.PlayerSettingsCustomButtonRoute
import mihon.core.navigation.PlayerSettingsEditorRoute
import mihon.core.navigation.SettingsSearchRoute
import mihon.presentation.core.util.isTabletUi
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.material.Scaffold
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.icons.CustomIcons
import tachiyomi.presentation.core.icons.Magnet

class PlayerSettingsMainScreen(private val mainSettings: Boolean) : Screen() {
    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val backPress = LocalBackPress.currentOrThrow

        PreferenceScaffold(
            titleRes = if (mainSettings) AYMR.strings.label_player else AYMR.strings.label_player_settings,
            onBackPressed = backPress::invoke,
            actions = {
                AppBarActions(
                    persistentListOf(
                        AppBar.Action(
                            title = stringResource(MR.strings.action_search),
                            icon = Icons.Outlined.Search,
                            onClick = { navigator.push(SettingsSearchScreen(true)) },
                        ),
                    ),
                )
            },
            itemsProvider = { getPreferences(twoPane = false) },
        )
    }

    @Composable
    private fun getPalerSurface(): Color {
        val surface = MaterialTheme.colorScheme.surface
        val dark = androidx.compose.foundation.isSystemInDarkTheme()
        return remember(surface, dark) {
            val arr = FloatArray(3)
            ColorUtils.colorToHSL(surface.toArgb(), arr)
            arr[2] = if (dark) {
                arr[2] - 0.05f
            } else {
                arr[2] + 0.02f
            }.coerceIn(0f, 1f)
            Color.hsl(arr[0], arr[1], arr[2])
        }
    }

    @Composable
    fun Content(twoPane: Boolean) {
        val navigator = LocalNavigator.currentOrThrow
        val backPress = LocalBackPress.currentOrThrow
        val topBarState = rememberTopAppBarState()

        Scaffold(
            topBarScrollBehavior = TopAppBarDefaults.pinnedScrollBehavior(topBarState),
            topBar = { scrollBehavior ->
                AppBar(
                    title = stringResource(
                        if (mainSettings) AYMR.strings.label_player else AYMR.strings.label_player_settings,
                    ),
                    navigateUp = {
                        navigator.popTo { it == this }
                        navigator.pop()
                    },
                    actions = {
                        AppBarActions(
                            persistentListOf(
                                AppBar.Action(
                                    title = stringResource(MR.strings.action_search),
                                    icon = Icons.Outlined.Search,
                                    onClick = { navigator.navigate(SettingsSearchRoute(isPlayer = true), twoPane) },
                                ),
                            ),
                        )
                    },
                    scrollBehavior = scrollBehavior,
                )
            },
            containerColor = if (twoPane) getPalerSurface() else MaterialTheme.colorScheme.surface,
            content = { contentPadding ->
                PreferenceScreen(
                    items = getPreferences(twoPane),
                    contentPadding = contentPadding,
                )
            },
        )
    }

    @Composable
    private fun getPreferences(twoPane: Boolean): List<Preference> {
        val navigator = LocalNavigator.currentOrThrow
        return groups.map { group ->
            Preference.PreferenceGroup(
                title = stringResource(group.titleRes),
                preferenceItems = group.items.map { item ->
                    Preference.PreferenceItem.TextPreference(
                        title = stringResource(item.titleRes),
                        subtitle = item.formatSubtitle(),
                        icon = item.icon,
                        onClick = { navigator.navigate(item.screen, twoPane) },
                    )
                },
            )
        }
    }

    private fun Navigator.navigate(screen: VoyagerScreen, twoPane: Boolean) {
        if (twoPane) replaceAll(screen) else push(screen)
    }

    private companion object {
        data class Item(
            val titleRes: StringResource,
            val subtitleRes: StringResource? = null,
            val formatSubtitle: @Composable () -> String? = { subtitleRes?.let { stringResource(it) } },
            val icon: ImageVector,
            val screen: NavKey,
        )

        data class SectionGroup(
            val titleRes: StringResource,
            val items: List<Item>,
        )

        val groups = listOf(
            SectionGroup(
                titleRes = MR.strings.player_settings_group_playback_controls,
                items = listOf(
                    Item(
                        titleRes = AYMR.strings.pref_player_internal,
                        subtitleRes = AYMR.strings.pref_player_internal_summary,
                        icon = Icons.Outlined.PlayCircleOutline,
                        screen = PlayerSettingsPlayerScreen,
                    ),
                    Item(
                        titleRes = AYMR.strings.pref_player_gestures,
                        subtitleRes = AYMR.strings.pref_player_gestures_summary,
                        icon = Icons.Outlined.Gesture,
                        screen = PlayerSettingsGesturesScreen,
                    ),
                    Item(
                        titleRes = AYMR.strings.pref_player_decoder,
                        subtitleRes = AYMR.strings.pref_player_decoder_summary,
                        icon = Icons.Outlined.Memory,
                        screen = PlayerSettingsDecoderScreen,
                    ),
                ),
            ),
            SectionGroup(
                titleRes = MR.strings.player_settings_group_local_media,
                items = listOf(
                    Item(
                        titleRes = TLMR.strings.local_video_settings_title,
                        subtitleRes = TLMR.strings.local_video_settings_summary,
                        icon = Icons.Outlined.VideoLibrary,
                        screen = PlayerSettingsLocalMediaScreen,
                    ),
                ),
            ),
            SectionGroup(
                titleRes = MR.strings.player_settings_group_media_streams,
                items = listOf(
                    Item(
                        titleRes = AYMR.strings.pref_player_audio,
                        subtitleRes = AYMR.strings.pref_player_audio_summary,
                        icon = Icons.Outlined.Audiotrack,
                        screen = PlayerSettingsAudioScreen,
                    ),
                    Item(
                        titleRes = AYMR.strings.pref_player_subtitle,
                        subtitleRes = AYMR.strings.pref_player_subtitle_summary,
                        icon = Icons.Outlined.Subtitles,
                        screen = PlayerSettingsSubtitleScreen,
                    ),
                    Item(
                        titleRes = AYMR.strings.pref_player_torrents,
                        subtitleRes = AYMR.strings.pref_player_torrents_summary,
                        icon = CustomIcons.Magnet,
                        screen = PlayerSettingsTorrentScreen,
                    ),
                ),
            ),
            SectionGroup(
                titleRes = MR.strings.player_settings_group_customization_advanced,
                items = listOf(
                    Item(
                        titleRes = AYMR.strings.pref_player_custom_button,
                        subtitleRes = AYMR.strings.pref_player_custom_button_summary,
                        icon = Icons.Outlined.Terminal,
                        screen = PlayerSettingsCustomButtonScreen,
                    ),
                    Item(
                        titleRes = AYMR.strings.pref_player_editor,
                        subtitleRes = AYMR.strings.pref_player_editor_summary,
                        icon = Icons.Outlined.EditNote,
                        screen = PlayerSettingsEditorScreen,
                    ),
                    Item(
                        titleRes = AYMR.strings.pref_player_advanced,
                        subtitleRes = AYMR.strings.pref_player_advanced_summary,
                        icon = Icons.Outlined.Code,
                        screen = PlayerSettingsAdvancedScreen,
                    ),
                ),
            ),
        )
    }
}

/**
 * Opens player settings at [screen], or at the main player settings screen if null. In two panes, reuses open
 * player settings as the list pane and shows internal player settings when no [screen] is given.
 */
fun Navigator.openPlayerSettings(mainSettings: Boolean, screen: NavKey? = null, twoPane: Boolean) {
    if (!twoPane) {
        push(screen ?: PlayerSettingsMainScreen(mainSettings))
        return
    }
    val target = PlayerSettingsMainScreen(mainSettings)
    if (!popTo { it == target }) push(target)
    push(screen ?: PlayerSettingsPlayerScreen)
}
