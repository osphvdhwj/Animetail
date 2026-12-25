package eu.kanade.tachiyomi.ui.updates.anime

import android.content.Context
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.DoneAll
import androidx.compose.material.icons.outlined.FlipToBack
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.SelectAll
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.result.LocalResultEventBus
import dev.zacsweers.metrox.viewmodel.metroViewModel
import eu.kanade.presentation.components.AppBar
import eu.kanade.presentation.components.TabContent
import eu.kanade.presentation.updates.UpdatesDeleteConfirmationDialog
import eu.kanade.presentation.updates.UpdatesFilterDialog
import eu.kanade.presentation.updates.anime.AnimeUpdateScreen
import eu.kanade.tachiyomi.ui.entries.anime.cast.AnimeCastDialogs
import eu.kanade.tachiyomi.ui.entries.anime.cast.rememberAnimeCastController
import eu.kanade.tachiyomi.ui.home.ShowBottomNavEvent
import eu.kanade.tachiyomi.ui.main.MainActivity
import eu.kanade.tachiyomi.ui.player.settings.PlayerPreferences
import eu.kanade.tachiyomi.ui.updates.UpdatesSettingsViewModel
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.flow.collectLatest
import mihon.app.di.appGraph
import mihon.core.navigation.AnimeRoute
import mihon.core.navigation.EpisodeOptionsDialogRoute
import mihon.core.navigation.LocalNavigator
import mihon.core.navigation.UpcomingAnimeRoute
import tachiyomi.core.common.i18n.stringResource
import tachiyomi.core.common.util.lang.launchIO
import tachiyomi.core.common.util.lang.withUIContext
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.theme.active

@Composable
fun animeUpdatesTab(
    context: Context,
    fromMore: Boolean,
): TabContent {
    val navigator = LocalNavigator.current
    val resultEventBus = LocalResultEventBus.current
    val viewModel = metroViewModel<AnimeUpdatesViewModel>()
    val settingsViewModel = metroViewModel<UpdatesSettingsViewModel>()
    val scope = rememberCoroutineScope()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val cast = rememberAnimeCastController()

    val navigateUp: (() -> Unit)? = if (fromMore) {
        { navigator.pop() }
    } else {
        null
    }

    suspend fun openEpisode(updateItem: AnimeUpdatesItem, altPlayer: Boolean = false) {
        val playerPreferences = context.appGraph.playerPreferences
        val update = updateItem.update
        val extPlayer = playerPreferences.alwaysUseExternalPlayer().get() != altPlayer
        MainActivity.startPlayerActivity(context, update.animeId, update.episodeId, extPlayer, update.sourceId)
    }

    fun castUpdates(updates: List<AnimeUpdatesItem>) {
        scope.launchIO {
            val episodes = viewModel.castEpisodes(updates)
            if (episodes.isEmpty()) return@launchIO
            withUIContext { cast.send(episodes, onDispatched = { viewModel.toggleAllSelection(false) }) }
        }
    }

    return TabContent(
        titleRes = AYMR.strings.label_anime_updates,
        searchEnabled = false,
        content = { contentPadding, _ ->
            AnimeUpdateScreen(
                state = state,
                snackbarHostState = viewModel.snackbarHostState,
                lastUpdated = viewModel.lastUpdated,
                contentPadding = contentPadding,
                onClickCover = { item -> navigator.push(AnimeRoute(item.update.animeId)) },
                onSelectAll = viewModel::toggleAllSelection,
                onInvertSelection = viewModel::invertSelection,
                onUpdateLibrary = viewModel::updateLibrary,
                onDownloadEpisode = viewModel::downloadEpisodes,
                onMultiBookmarkClicked = viewModel::bookmarkUpdates,
                onMultiFillermarkClicked = viewModel::fillermarkUpdates,
                onMultiMarkAsSeenClicked = viewModel::markUpdatesSeen,
                onMultiDeleteClicked = viewModel::showConfirmDeleteEpisodes,
                onUpdateSelected = viewModel::toggleSelection,
                onOpenEpisode = { updateItem: AnimeUpdatesItem, altPlayer: Boolean ->
                    scope.launchIO {
                        openEpisode(updateItem, altPlayer)
                    }
                },
                onCastClicked = ::castUpdates.takeIf { cast.canSendEpisodes },
            )
            AnimeCastDialogs(cast)

            val onDismissDialog = { viewModel.setDialog(null) }
            when (val dialog = state.dialog) {
                is AnimeUpdatesViewModel.Dialog.DeleteConfirmation -> {
                    UpdatesDeleteConfirmationDialog(
                        onDismissRequest = onDismissDialog,
                        onConfirm = { viewModel.deleteEpisodes(dialog.toDelete) },
                        isManga = false,
                    )
                }

                is AnimeUpdatesViewModel.Dialog.FilterSheet -> {
                    UpdatesFilterDialog(
                        onDismissRequest = onDismissDialog,
                        viewModel = settingsViewModel,
                    )
                }

                is AnimeUpdatesViewModel.Dialog.ShowQualities -> {
                    LaunchedEffect(dialog) {
                        onDismissDialog()
                        navigator.push(
                            EpisodeOptionsDialogRoute(
                                useExternalDownloader = viewModel.useExternalDownloader,
                                episodeTitle = dialog.episodeTitle,
                                episodeId = dialog.episodeId,
                                animeId = dialog.animeId,
                                sourceId = dialog.sourceId,
                            ),
                        )
                    }
                }

                null -> {}
            }

            LaunchedEffect(Unit) {
                viewModel.events.collectLatest { event ->
                    when (event) {
                        AnimeUpdatesViewModel.Event.InternalError -> viewModel.snackbarHostState.showSnackbar(
                            context.stringResource(
                                MR.strings.internal_error,
                            ),
                        )

                        is AnimeUpdatesViewModel.Event.LibraryUpdateTriggered -> {
                            val msg = if (event.started) {
                                MR.strings.updating_library
                            } else {
                                MR.strings.update_already_running
                            }
                            viewModel.snackbarHostState.showSnackbar(context.stringResource(msg))
                        }
                    }
                }
            }

            LaunchedEffect(state.selectionMode) {
                resultEventBus.sendResult(result = ShowBottomNavEvent(!state.selectionMode))
            }

            LaunchedEffect(state.isLoading) {
                if (!state.isLoading) {
                    (context as? MainActivity)?.ready = true
                }
            }
            DisposableEffect(Unit) {
                viewModel.resetNewUpdatesCount()

                onDispose {
                    viewModel.resetNewUpdatesCount()
                }
            }
        },
        actions =
        if (state.selected.isNotEmpty()) {
            persistentListOf(
                AppBar.Action(
                    title = stringResource(MR.strings.action_select_all),
                    icon = Icons.Outlined.SelectAll,
                    onClick = { viewModel.toggleAllSelection(true) },
                ),
                AppBar.Action(
                    title = stringResource(MR.strings.action_select_inverse),
                    icon = Icons.Outlined.FlipToBack,
                    onClick = { viewModel.invertSelection() },
                ),
            )
        } else {
            persistentListOf(
                AppBar.Action(
                    title = stringResource(MR.strings.action_filter),
                    icon = Icons.Outlined.FilterList,
                    iconTint = if (state.hasActiveFilters) {
                        MaterialTheme.colorScheme.active
                    } else {
                        LocalContentColor.current
                    },
                    onClick = { viewModel.showFilterDialog() },
                ),
                AppBar.Action(
                    title = stringResource(MR.strings.action_update_library),
                    icon = Icons.Outlined.Refresh,
                    onClick = { viewModel.updateLibrary() },
                ),
                AppBar.OverflowAction(
                    title = stringResource(MR.strings.action_view_upcoming),
                    onClick = { navigator.push(UpcomingAnimeRoute) },
                ),
                AppBar.OverflowAction(
                    title = stringResource(TLMR.strings.updates_mark_all_seen),
                    onClick = { viewModel.markAllUpdatesSeen() },
                ),
            )
        },
        navigateUp = navigateUp,
    )
}
