package eu.kanade.presentation.more.settings.screen.player

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.graphics.ColorUtils
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.Navigator
import cafe.adriel.voyager.navigator.currentOrThrow
import dev.icerock.moko.resources.StringResource
import eu.kanade.presentation.components.AppBar
import eu.kanade.presentation.components.AppBarActions
import eu.kanade.presentation.design.DS
import eu.kanade.presentation.design.glassBento
import eu.kanade.presentation.more.settings.screen.SettingsSearchScreen
import eu.kanade.presentation.more.settings.screen.player.custombutton.PlayerSettingsCustomButtonScreen
import eu.kanade.presentation.more.settings.screen.player.editor.PlayerSettingsEditorScreen
import eu.kanade.presentation.more.settings.widget.TextPreferenceWidget
import eu.kanade.presentation.util.LocalBackPress
import eu.kanade.presentation.util.Screen
import kotlinx.collections.immutable.persistentListOf
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.presentation.core.components.material.Scaffold
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.icons.CustomIcons
import tachiyomi.presentation.core.icons.Magnet
import cafe.adriel.voyager.core.screen.Screen as VoyagerScreen

class PlayerSettingsMainScreen(private val mainSettings: Boolean) : Screen() {
    @Composable
    override fun Content() {
        Content(twoPane = false)
    }

    @Composable
    private fun getPalerSurface(): Color {
        val surface = MaterialTheme.colorScheme.surface
        val dark = isSystemInDarkTheme()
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
        val containerColor = if (twoPane) getPalerSurface() else MaterialTheme.colorScheme.surface
        val topBarState = rememberTopAppBarState()

        Scaffold(
            topBarScrollBehavior = TopAppBarDefaults.pinnedScrollBehavior(topBarState),
            topBar = { scrollBehavior ->
                AppBar(
                    title = stringResource(
                        if (mainSettings) {
                            AYMR.strings.label_player
                        } else {
                            AYMR.strings.label_player_settings
                        },
                    ),
                    navigateUp = backPress::invoke,
                    actions = {
                        AppBarActions(
                            persistentListOf(
                                AppBar.Action(
                                    title = stringResource(MR.strings.action_search),
                                    icon = Icons.Outlined.Search,
                                    onClick = { navigator.navigate(SettingsSearchScreen(true), twoPane) },
                                ),
                            ),
                        )
                    },
                    scrollBehavior = scrollBehavior,
                )
            },
            containerColor = containerColor,
            content = { contentPadding ->
                val state = rememberLazyListState()
                val activeClass = if (twoPane) navigator.items.firstOrNull()?.let { it::class } else null
                val selectedGroupIndex = if (twoPane && activeClass != null) {
                    groups.indexOfFirst { group -> group.items.any { it.screen::class == activeClass } }
                        .coerceAtLeast(0)
                        .also {
                            LaunchedEffect(Unit) {
                                state.animateScrollToItem(it)
                                if (it > 0) {
                                    topBarState.contentOffset = topBarState.heightOffsetLimit
                                }
                            }
                        }
                } else {
                    null
                }

                LazyColumn(
                    state = state,
                    contentPadding = PaddingValues(
                        top = contentPadding.calculateTopPadding() + 4.dp,
                        bottom = contentPadding.calculateBottomPadding() + 16.dp,
                    ),
                ) {
                    groups.forEachIndexed { groupIndex, group ->
                        item(
                            key = "player_group_${group.title}",
                            contentType = "player_group",
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = if (twoPane) 10.dp else 16.dp, vertical = 6.dp),
                            ) {
                                Text(
                                    text = group.title,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(start = 8.dp, bottom = 6.dp),
                                )
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .glassBento(
                                            shape = DS.radiusBento,
                                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.80f),
                                            borderColor = DS.Glass.borderColor(0.25f),
                                            elevation = DS.elevationLow,
                                        ),
                                    shape = DS.radiusBento,
                                    color = Color.Transparent,
                                ) {
                                    Column {
                                        group.items.forEachIndexed { idx, item ->
                                            val selected = twoPane &&
                                                selectedGroupIndex == groupIndex &&
                                                item.screen::class == activeClass
                                            val rowModifier = if (twoPane && selected) {
                                                Modifier
                                                    .padding(4.dp)
                                                    .clip(DS.radiusCard)
                                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                            } else {
                                                Modifier
                                            }
                                            val rowContentColor = if (selected) {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            } else {
                                                LocalContentColor.current
                                            }
                                            CompositionLocalProvider(LocalContentColor provides rowContentColor) {
                                                TextPreferenceWidget(
                                                    modifier = rowModifier,
                                                    title = stringResource(item.titleRes),
                                                    subtitle = item.formatSubtitle(),
                                                    icon = item.icon,
                                                    onPreferenceClick = { navigator.navigate(item.screen, twoPane) },
                                                )
                                            }
                                            if (idx < group.items.lastIndex) {
                                                HorizontalDivider(
                                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.15f),
                                                    modifier = Modifier.padding(horizontal = 16.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    item(
                        key = "player_bottom_spacer",
                        contentType = "spacer",
                    ) {
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                }
            },
        )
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
            val screen: VoyagerScreen,
        )

        data class SectionGroup(
            val title: String,
            val items: List<Item>,
        )

        val groups = listOf(
            SectionGroup(
                title = "Playback & Controls",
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
                title = "Media & Streams",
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
                title = "Customization & Advanced",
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
