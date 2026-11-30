package eu.kanade.presentation.more

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.automirrored.outlined.Label
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.GetApp
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.QueryStats
import androidx.compose.material.icons.outlined.SdStorage
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material.icons.outlined.VideoSettings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import eu.kanade.domain.ui.model.NavStyle
import eu.kanade.presentation.components.AppBar
import eu.kanade.presentation.components.QuickActionTile
import eu.kanade.presentation.design.DS
import eu.kanade.presentation.design.glassBento
import eu.kanade.presentation.more.settings.screen.about.AboutScreen
import eu.kanade.presentation.more.settings.widget.SwitchPreferenceWidget
import eu.kanade.presentation.more.settings.widget.TextPreferenceWidget
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.core.common.Constants
import eu.kanade.tachiyomi.ui.more.DownloadQueueState
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.ScrollbarLazyColumn
import tachiyomi.presentation.core.components.material.Scaffold
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.plus

/**
 * A recently watched/read entry surfaced as a native preference row on More.
 */
data class RecentHistoryEntry(
    val id: Long,
    val title: String,
    val subtitle: String,
    val coverUrl: String,
    val progress: Float = 0f,
    val isAnime: Boolean = true,
    val onClick: () -> Unit = {},
    val onResumeClick: () -> Unit = {},
)

@Composable
private fun MoreQuickActionsGrid(
    downloadQueueState: DownloadQueueState,
    onClickDownloadQueue: () -> Unit,
    onClickStats: () -> Unit,
    onClickCategories: () -> Unit,
    onClickStorage: () -> Unit,
) {
    val downloadCount = when (downloadQueueState) {
        is DownloadQueueState.Downloading -> downloadQueueState.pending
        is DownloadQueueState.Paused -> downloadQueueState.pending
        else -> 0
    }
    val downloadLabel = if (downloadCount > 0) {
        "${stringResource(MR.strings.label_download_queue)} ($downloadCount)"
    } else {
        stringResource(MR.strings.label_download_queue)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            QuickActionTile(
                icon = Icons.Outlined.GetApp,
                label = downloadLabel,
                onClick = onClickDownloadQueue,
                modifier = Modifier.weight(1f),
            )
            QuickActionTile(
                icon = Icons.Outlined.QueryStats,
                label = stringResource(MR.strings.label_stats),
                onClick = onClickStats,
                modifier = Modifier.weight(1f),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            QuickActionTile(
                icon = Icons.AutoMirrored.Outlined.Label,
                label = stringResource(AYMR.strings.general_categories),
                onClick = onClickCategories,
                modifier = Modifier.weight(1f),
            )
            QuickActionTile(
                icon = Icons.Outlined.Storage,
                label = stringResource(AYMR.strings.label_storage),
                onClick = onClickStorage,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun MoreGroupCard(
    title: String? = null,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
    ) {
        if (!title.isNullOrBlank()) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = 6.dp, bottom = 6.dp),
            )
        }
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .glassBento(
                    shape = DS.radiusHero,
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.78f),
                    borderColor = DS.Glass.borderColor(0.24f),
                    elevation = DS.elevationNone,
                ),
            shape = DS.radiusHero,
            color = Color.Transparent,
        ) {
            Column {
                content()
            }
        }
    }
}

@Composable
private fun MoreGroupDivider() {
    HorizontalDivider(
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.16f),
        modifier = Modifier.padding(horizontal = 16.dp),
    )
}

@Composable
fun MoreScreen(
    downloadQueueStateProvider: () -> DownloadQueueState,
    downloadedOnly: Boolean,
    onDownloadedOnlyChange: (Boolean) -> Unit,
    incognitoMode: Boolean,
    onIncognitoModeChange: (Boolean) -> Unit,
    // SY -->
    showNavUpdates: Boolean,
    showNavHistory: Boolean,
    // SY <--
    navStyle: NavStyle,
    recentHistoryProvider: () -> List<RecentHistoryEntry> = { emptyList() },
    onClickHistory: () -> Unit = {},
    onClickAlt: () -> Unit,
    onClickDownloadQueue: () -> Unit,
    onClickCategories: () -> Unit,
    onClickStats: () -> Unit,
    onClickPlayLocalVideo: () -> Unit = {},
    onClickNetworkStream: () -> Unit,
    onClickStorage: () -> Unit,
    onClickDataAndStorage: () -> Unit,
    onClickPlayerSettings: () -> Unit,
    onClickSettings: () -> Unit,
    @Suppress("UNUSED_PARAMETER")
    onClickSupport: () -> Unit,
    onClickAbout: () -> Unit,
) {
    val uriHandler = LocalUriHandler.current
    val navBottomInset = WindowInsets.navigationBars
        .only(WindowInsetsSides.Bottom)
        .asPaddingValues()
        .calculateBottomPadding()

    Scaffold(
        topBar = { scrollBehavior ->
            AppBar(
                title = stringResource(MR.strings.label_more),
                actions = {
                    IconButton(onClick = onClickSettings) {
                        Icon(
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = stringResource(MR.strings.label_settings),
                        )
                    }
                },
                scrollBehavior = scrollBehavior,
            )
        },
        contentWindowInsets = ScaffoldDefaults.contentWindowInsets.exclude(
            WindowInsets.navigationBars.only(WindowInsetsSides.Bottom),
        ),
    ) { contentPadding ->
        ScrollbarLazyColumn(
            contentPadding = contentPadding + PaddingValues(bottom = maxOf(104.dp, 96.dp + navBottomInset)),
        ) {
            item(
                key = "more_quick_actions",
                contentType = "quick_actions",
            ) {
                MoreQuickActionsGrid(
                    downloadQueueState = downloadQueueStateProvider(),
                    onClickDownloadQueue = onClickDownloadQueue,
                    onClickStats = onClickStats,
                    onClickCategories = onClickCategories,
                    onClickStorage = onClickStorage,
                )
            }

            val isHistoryInNavBar = showNavHistory && navStyle != NavStyle.MOVE_HISTORY_TO_MORE
            if (!isHistoryInNavBar) {
                val recentHistory = recentHistoryProvider()
                if (recentHistory.isNotEmpty()) {
                    item(
                        key = "more_recent_rail",
                        contentType = "recent_rail",
                    ) {
                        val mappedHistory = remember(recentHistory) {
                            recentHistory.map { entry ->
                                eu.kanade.presentation.history.components.RecentHistoryEntry(
                                    id = entry.id,
                                    title = entry.title,
                                    subtitle = entry.subtitle,
                                    coverUrl = entry.coverUrl,
                                    progress = entry.progress,
                                    isAnime = entry.isAnime,
                                    onClick = entry.onClick,
                                    onResumeClick = entry.onResumeClick,
                                )
                            }
                        }
                        Column(modifier = Modifier.padding(vertical = 6.dp)) {
                            eu.kanade.presentation.history.components.YouTubeRecentHistoryRail(
                                historyItems = mappedHistory,
                                onViewAllClick = onClickHistory,
                            )
                        }
                    }
                }
            }

            item(
                key = "more_prefs_group",
                contentType = "bento_group",
            ) {
                MoreGroupCard(title = stringResource(TLMR.strings.more_group_preferences)) {
                    SwitchPreferenceWidget(
                        title = stringResource(MR.strings.label_downloaded_only),
                        icon = Icons.Outlined.CloudOff,
                        checked = downloadedOnly,
                        onCheckedChanged = onDownloadedOnlyChange,
                    )
                    MoreGroupDivider()
                    SwitchPreferenceWidget(
                        title = stringResource(MR.strings.pref_incognito_mode),
                        icon = ImageVector.vectorResource(R.drawable.ic_glasses_24dp),
                        checked = incognitoMode,
                        onCheckedChanged = onIncognitoModeChange,
                    )
                    MoreGroupDivider()
                    TextPreferenceWidget(
                        title = navStyle.moreTab.options.title,
                        icon = navStyle.moreIcon,
                        onPreferenceClick = onClickAlt,
                    )
                }
            }

            item(
                key = "more_media_tools_group",
                contentType = "bento_group",
            ) {
                MoreGroupCard(title = stringResource(AYMR.strings.label_player)) {
                    TextPreferenceWidget(
                        title = stringResource(TLMR.strings.local_video_title),
                        icon = Icons.Outlined.VideoLibrary,
                        onPreferenceClick = onClickPlayLocalVideo,
                    )
                    MoreGroupDivider()
                    TextPreferenceWidget(
                        title = stringResource(TLMR.strings.network_stream),
                        icon = Icons.Outlined.Link,
                        onPreferenceClick = onClickNetworkStream,
                    )
                    MoreGroupDivider()
                    TextPreferenceWidget(
                        title = stringResource(AYMR.strings.label_player_settings),
                        icon = Icons.Outlined.VideoSettings,
                        onPreferenceClick = onClickPlayerSettings,
                    )
                }
            }

            item(
                key = "more_settings_group",
                contentType = "bento_group",
            ) {
                MoreGroupCard(title = stringResource(TLMR.strings.more_group_settings)) {
                    TextPreferenceWidget(
                        title = stringResource(MR.strings.label_data_storage),
                        icon = Icons.Outlined.SdStorage,
                        onPreferenceClick = onClickDataAndStorage,
                    )
                    MoreGroupDivider()
                    TextPreferenceWidget(
                        title = stringResource(MR.strings.label_settings),
                        icon = Icons.Outlined.Settings,
                        onPreferenceClick = onClickSettings,
                    )
                    MoreGroupDivider()
                    TextPreferenceWidget(
                        title = stringResource(MR.strings.pref_category_about),
                        subtitle = "${stringResource(MR.strings.app_name)} ${AboutScreen.getVersionName(withBuildDate = false)}",
                        icon = Icons.Outlined.Info,
                        onPreferenceClick = onClickAbout,
                    )
                    MoreGroupDivider()
                    TextPreferenceWidget(
                        title = stringResource(MR.strings.label_help),
                        icon = Icons.AutoMirrored.Outlined.HelpOutline,
                        onPreferenceClick = { uriHandler.openUri(Constants.URL_HELP) },
                    )
                }
            }
        }
    }
}
