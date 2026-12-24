package eu.kanade.presentation.more.settings.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ChromeReaderMode
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.GetApp
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.VideoSettings
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.core.graphics.ColorUtils
import androidx.navigation3.runtime.NavKey
import dev.icerock.moko.resources.StringResource
import eu.kanade.presentation.components.AppBar
import eu.kanade.presentation.design.DS
import eu.kanade.presentation.more.settings.screen.about.getVersionName
import eu.kanade.presentation.more.settings.screen.player.PlayerSettingsMainScreen
import eu.kanade.presentation.more.settings.screen.player.openPlayerSettings
import eu.kanade.presentation.more.settings.widget.TextPreferenceWidget
import kotlinx.serialization.Serializable
import mihon.core.navigation.AboutRoute
import mihon.core.navigation.LocalNavigator
import mihon.core.navigation.Navigator
import mihon.core.navigation.SettingsSearchRoute
import mihon.presentation.core.util.isTabletUi
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.material.Scaffold
import tachiyomi.presentation.core.i18n.stringResource

@Serializable
data object SettingsMainScreen : NavKey {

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
    fun Content() {
        val navigator = LocalNavigator.current
        val twoPane = isTabletUi()
        val containerColor = if (twoPane) getPalerSurface() else MaterialTheme.colorScheme.surface
        val topBarState = androidx.compose.material3.rememberTopAppBarState()
        val state = rememberLazyListState()
        val flattenedItems = remember { groups.flatMap { it.items } }
        val activeRoute = if (twoPane) {
            navigator.routes.takeLastWhile { it != SettingsMainScreen }.firstOrNull()
        } else {
            null
        }
        val selectedGroupIndex = if (twoPane && activeRoute != null) {
            groups.indexOfFirst { group -> group.items.any { it.screen == activeRoute } }
                .takeIf { it >= 0 }
        } else {
            null
        }

        LaunchedEffect(selectedGroupIndex) {
            selectedGroupIndex?.let {
                state.animateScrollToItem(it)
                if (it > 0) topBarState.contentOffset = topBarState.heightOffsetLimit
            }
        }

        Scaffold(
            topBarScrollBehavior = androidx.compose.material3.TopAppBarDefaults.pinnedScrollBehavior(topBarState),
            topBar = { scrollBehavior ->
                AppBar(
                    title = stringResource(MR.strings.label_settings),
                    navigateUp = {
                        navigator.popTo { it == SettingsMainScreen }
                        navigator.pop()
                    },
                    actions = {
                        androidx.compose.material3.IconButton(
                            onClick = { navigator.navigate(SettingsSearchRoute(), twoPane) },
                        ) {
                            androidx.compose.material3.Icon(
                                androidx.compose.material.icons.Icons.Outlined.Search,
                                contentDescription = stringResource(MR.strings.action_search),
                            )
                        }
                    },
                    scrollBehavior = scrollBehavior,
                )
            },
            containerColor = containerColor,
            content = { contentPadding ->
                LazyColumn(
                    state = state,
                    contentPadding = contentPadding,
                ) {
                    flattenedItems.forEachIndexed { idx, item ->
                        item(
                            key = "settings_item_${item.titleRes.resourceId}",
                            contentType = "settings_item",
                        ) {
                            val selected = twoPane && item.screen == activeRoute
                            val modifier = if (twoPane && selected) {
                                Modifier
                                    .padding(horizontal = DS.Spacing.sm)
                                    .clip(DS.radiusCard)
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                            } else {
                                Modifier
                            }
                            CompositionLocalProvider(
                                LocalContentColor provides if (selected) {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                } else {
                                    LocalContentColor.current
                                },
                            ) {
                                TextPreferenceWidget(
                                    modifier = modifier,
                                    title = stringResource(item.titleRes),
                                    subtitle = item.formatSubtitle(),
                                    icon = item.icon,
                                    onPreferenceClick = { navigator.navigate(item.screen, twoPane) },
                                )
                            }
                        }
                    }
                }
            },
        )
    }

    private fun Navigator.navigate(screen: NavKey, twoPane: Boolean) {
        if (screen is PlayerSettingsMainScreen) {
            openPlayerSettings(screen.mainSettings, twoPane = twoPane)
            return
        }
        if (twoPane) popTo { it == SettingsMainScreen }
        push(screen)
    }

    private data class Item(
        val titleRes: StringResource,
        val subtitleRes: StringResource? = null,
        val formatSubtitle: @Composable () -> String? = { subtitleRes?.let { stringResource(it) } },
        val icon: ImageVector,
        val screen: NavKey,
    )

    private data class SectionGroup(
        val title: String,
        val items: List<Item>,
    )

    private val groups = listOf(
        SectionGroup(
            title = "General & Library",
            items = listOf(
                Item(MR.strings.pref_category_appearance, MR.strings.pref_appearance_summary, icon = Icons.Outlined.Palette, screen = SettingsAppearanceScreen),
                Item(MR.strings.pref_category_library, AYMR.strings.pref_library_summary, icon = Icons.Outlined.CollectionsBookmark, screen = SettingsLibraryScreen),
                Item(MR.strings.pref_category_downloads, MR.strings.pref_downloads_summary, icon = Icons.Outlined.GetApp, screen = SettingsDownloadScreen),
                Item(MR.strings.browse, MR.strings.pref_browse_summary, icon = Icons.Outlined.Public, screen = SettingsBrowseScreen),
            ),
        ),
        SectionGroup(
            title = "Playback & Reading",
            items = listOf(
                Item(AYMR.strings.label_player, AYMR.strings.pref_player_settings_summary, icon = Icons.Outlined.VideoSettings, screen = PlayerSettingsMainScreen(mainSettings = true)),
                Item(MR.strings.pref_category_reader, MR.strings.pref_reader_summary, icon = Icons.AutoMirrored.Outlined.ChromeReaderMode, screen = SettingsReaderScreen),
            ),
        ),
        SectionGroup(
            title = "Tracking & Services",
            items = listOf(
                Item(MR.strings.pref_category_tracking, MR.strings.pref_tracking_summary, icon = Icons.Outlined.Sync, screen = SettingsTrackingScreen),
                Item(TLMR.strings.pref_category_discover, TLMR.strings.pref_discover_summary, icon = Icons.Outlined.Explore, screen = SettingsDiscoverScreen),
            ),
        ),
        SectionGroup(
            title = "System & Info",
            items = listOf(
                Item(MR.strings.label_data_storage, MR.strings.pref_backup_summary, icon = Icons.Outlined.Storage, screen = SettingsDataScreen),
                Item(MR.strings.pref_category_security, MR.strings.pref_security_summary, icon = Icons.Outlined.Security, screen = SettingsSecurityScreen),
                Item(MR.strings.pref_category_advanced, MR.strings.pref_advanced_summary, icon = Icons.Outlined.Code, screen = SettingsAdvancedScreen),
                Item(
                    titleRes = MR.strings.pref_category_about,
                    formatSubtitle = {
                        val context = androidx.compose.ui.platform.LocalContext.current
                        "${stringResource(MR.strings.app_name)} ${getVersionName(context = context, withBuildDate = false)}"
                    },
                    icon = Icons.Outlined.Info,
                    screen = AboutRoute,
                ),
            ),
        ),
    )
}

/**
 * Opens settings at [screen], or at the main screen if null. In two panes, reuses open settings as the list pane and
 * shows Appearance when no [screen] is given.
 */
fun Navigator.openSettings(screen: NavKey? = null, twoPane: Boolean) {
    if (!twoPane) {
        push(screen ?: SettingsMainScreen)
        return
    }
    if (!popTo { it == SettingsMainScreen }) push(SettingsMainScreen)
    push(screen ?: SettingsAppearanceScreen)
}
