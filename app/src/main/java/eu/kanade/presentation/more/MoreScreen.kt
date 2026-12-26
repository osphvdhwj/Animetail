package eu.kanade.presentation.more

import tachiyomi.i18n.tail.TLMR

import eu.kanade.presentation.design.DS
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.automirrored.outlined.Label
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Cast
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.GetApp
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.QueryStats
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.unit.dp
import eu.kanade.domain.ui.model.NavStyle
import eu.kanade.presentation.more.settings.widget.SwitchPreferenceWidget
import eu.kanade.presentation.more.settings.widget.TextPreferenceWidget
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.core.common.Constants
import eu.kanade.tachiyomi.ui.more.DownloadQueueState
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.automirroredrounded.Help
import mihon.icons.materialsymbols.automirroredrounded.Label
import mihon.icons.materialsymbols.rounded.CloudOff
import mihon.icons.materialsymbols.rounded.Download
import mihon.icons.materialsymbols.rounded.Folder
import mihon.icons.materialsymbols.rounded.Info
import mihon.icons.materialsymbols.rounded.QueryStats
import mihon.icons.materialsymbols.rounded.Settings
import mihon.icons.materialsymbols.rounded.Storage
import mihon.icons.materialsymbols.rounded.VolunteerActivism
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.presentation.core.components.ScrollbarLazyColumn
import tachiyomi.presentation.core.components.material.Scaffold
import tachiyomi.presentation.core.i18n.pluralStringResource
import tachiyomi.presentation.core.i18n.stringResource

/**
 * A recently watched/read entry surfaced when History is moved into More.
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
fun MoreScreen(
    downloadQueueStateProvider: () -> DownloadQueueState,
    downloadedOnly: Boolean,
    onDownloadedOnlyChange: (Boolean) -> Unit,
    incognitoMode: Boolean,
    onIncognitoModeChange: (Boolean) -> Unit,
    // SY -->
    @Suppress("UNUSED_PARAMETER")
    showNavUpdates: Boolean,
    showNavHistory: Boolean,
    // SY <--
    navStyle: NavStyle,
    recentHistoryProvider: () -> List<RecentHistoryEntry> = { emptyList() },
    onClickHistory: () -> Unit = {},
    onClickAlt: () -> Unit,
    onClickDownloads: () -> Unit,
    onClickDownloadQueue: () -> Unit,
    onClickLibraryUpdateErrors: () -> Unit = {},
    onClickNetworkStream: () -> Unit = {},
    onClickCategories: () -> Unit,
    onClickStats: () -> Unit,
    onClickPlayLocalVideo: () -> Unit = {},
    onClickStorage: () -> Unit,
    onClickDataAndStorage: () -> Unit,
    @Suppress("UNUSED_PARAMETER")
    onClickPlayerSettings: () -> Unit,
    onClickSettings: () -> Unit,
    @Suppress("UNUSED_PARAMETER")
    onClickSupport: () -> Unit,
    onClickAbout: () -> Unit,
) {
    val uriHandler = LocalUriHandler.current
    val downloadQueueState = downloadQueueStateProvider()
    val downloadSubtitle = when (downloadQueueState) {
        DownloadQueueState.Stopped -> null
        is DownloadQueueState.Paused -> {
            val pending = downloadQueueState.pending
            if (pending == 0) {
                stringResource(MR.strings.paused)
            } else {
                "${stringResource(MR.strings.paused)} • ${
                    pluralStringResource(
                        MR.plurals.download_queue_summary,
                        count = pending,
                        pending,
                    )
                }"
            }
        }
        is DownloadQueueState.Downloading -> {
            val pending = downloadQueueState.pending
            pluralStringResource(MR.plurals.download_queue_summary, count = pending, pending)
        }
    }

    Scaffold(
        contentWindowInsets = ScaffoldDefaults.contentWindowInsets.only(WindowInsetsSides.Horizontal),
    ) { contentPadding ->
        ScrollbarLazyColumn(
            modifier = Modifier.windowInsetsPadding(WindowInsets.statusBars),
            contentPadding = contentPadding,
        ) {
            item(key = "logo_header") {
                LogoHeader()
            }

            item(key = "downloaded_only") {
                SwitchPreferenceWidget(
                    title = stringResource(MR.strings.label_downloaded_only),
                    subtitle = stringResource(MR.strings.downloaded_only_summary),
                    icon = MaterialSymbols.Rounded.CloudOff,
                    checked = downloadedOnly,
                    onCheckedChanged = onDownloadedOnlyChange,
                )
            }

            item(key = "incognito_mode") {
                SwitchPreferenceWidget(
                    title = stringResource(MR.strings.pref_incognito_mode),
                    subtitle = stringResource(MR.strings.pref_incognito_mode_summary),
                    icon = ImageVector.vectorResource(R.drawable.ic_glasses_24dp),
                    checked = incognitoMode,
                    onCheckedChanged = onIncognitoModeChange,
                )
            }

            item(key = "divider_modes") {
                HorizontalDivider()
            }

            item(key = "alt_nav_tab") {
                TextPreferenceWidget(
                    title = navStyle.moreTab.options(isSelected = false).title,
                    icon = navStyle.moreIcon,
                    onPreferenceClick = onClickAlt,
                )
            }

            val isHistoryInNavBar = showNavHistory && navStyle != NavStyle.MOVE_HISTORY_TO_MORE
            if (!isHistoryInNavBar && navStyle != NavStyle.MOVE_HISTORY_TO_MORE) {
                item(key = "history_row") {
                    TextPreferenceWidget(
                        title = stringResource(MR.strings.history),
                        icon = Icons.Outlined.History,
                        onPreferenceClick = onClickHistory,
                    )
                }
            }

            if (!isHistoryInNavBar) {
                val recentHistory = recentHistoryProvider()
                if (recentHistory.isNotEmpty()) {
                    item(key = "more_recent_rail") {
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
                        Column(modifier = Modifier.padding(vertical = DS.Spacing.compact)) {
                            eu.kanade.presentation.history.components.YouTubeRecentHistoryRail(
                                historyItems = mappedHistory,
                                onViewAllClick = onClickHistory,
                            )
                        }
                    }
                }
            }

            item(key = "download_queue") {
                TextPreferenceWidget(
                    title = stringResource(MR.strings.label_download_queue),
                    subtitle = downloadSubtitle,
                    icon = Icons.Outlined.GetApp,
                    onPreferenceClick = onClickDownloadQueue,
                )
            }

            item(key = "library_update_errors") {
                TextPreferenceWidget(
                    title = "Library update errors",
                    icon = Icons.Outlined.ErrorOutline,
                    onPreferenceClick = onClickLibraryUpdateErrors,
                )
            }

            item(key = "network_stream") {
                TextPreferenceWidget(
                    title = "Network stream",
                    icon = Icons.Outlined.Cast,
                    onPreferenceClick = onClickNetworkStream,
                )
            }

            item(key = "categories") {
                TextPreferenceWidget(
                    title = stringResource(AYMR.strings.general_categories),
                    icon = MaterialSymbols.AutoMirroredRounded.Label,
                    onPreferenceClick = onClickCategories,
                )
            }

            item(key = "stats") {
                TextPreferenceWidget(
                    title = stringResource(MR.strings.label_stats),
                    icon = MaterialSymbols.Rounded.QueryStats,
                    onPreferenceClick = onClickStats,
                )
            }

            item(key = "storage") {
                TextPreferenceWidget(
                    title = stringResource(AYMR.strings.label_storage),
                    icon = Icons.Outlined.Storage,
                    onPreferenceClick = onClickStorage,
                )
            }

            item(key = "local_video") {
                TextPreferenceWidget(
                    title = stringResource(TLMR.strings.local_video_title),
                    icon = Icons.Outlined.VideoLibrary,
                    onPreferenceClick = onClickPlayLocalVideo,
                )
            }

            item(key = "data_and_storage") {
                TextPreferenceWidget(
                    title = stringResource(MR.strings.label_data_storage),
                    icon = MaterialSymbols.Rounded.Storage,
                    onPreferenceClick = onClickDataAndStorage,
                )
            }

            item(key = "divider_settings") {
                HorizontalDivider()
            }

            item(key = "settings") {
                TextPreferenceWidget(
                    title = stringResource(MR.strings.label_settings),
                    icon = MaterialSymbols.Rounded.Settings,
                    onPreferenceClick = onClickSettings,
                )
            }

            item(key = "about") {
                TextPreferenceWidget(
                    title = stringResource(MR.strings.pref_category_about),
                    icon = MaterialSymbols.Rounded.Info,
                    onPreferenceClick = onClickAbout,
                )
            }

            item(key = "help") {
                TextPreferenceWidget(
                    title = stringResource(MR.strings.label_help),
                    icon = MaterialSymbols.AutoMirroredRounded.Help,
                    onPreferenceClick = { uriHandler.openUri(Constants.URL_HELP) },
                )
            }
        }
    }
}
