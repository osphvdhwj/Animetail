package eu.kanade.tachiyomi.ui.history.anime

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Sort
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.navigation3.runtime.result.LocalResultEventBus
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.zacsweers.metrox.viewmodel.metroViewModel
import eu.kanade.presentation.category.components.ChangeCategoryDialog
import eu.kanade.presentation.components.AppBar
import eu.kanade.presentation.components.TabContent
import eu.kanade.presentation.entries.anime.DuplicateAnimeDialog
import eu.kanade.presentation.history.HistoryDeleteAllDialog
import eu.kanade.presentation.history.HistoryDeleteDialog
import eu.kanade.presentation.history.anime.AnimeHistoryScreen
import eu.kanade.tachiyomi.ui.browse.anime.migration.anime.season.MigrateSeasonSelectScreen
import eu.kanade.tachiyomi.ui.browse.anime.migration.search.MigrateAnimeDialog
import eu.kanade.tachiyomi.ui.browse.anime.migration.search.MigrateAnimeDialogScreenModel
import eu.kanade.tachiyomi.ui.main.MainActivity
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import mihon.app.di.appGraph
import eu.kanade.tachiyomi.ui.home.ShowBottomNavEvent
import mihon.core.navigation.AnimeRoute
import mihon.core.navigation.CategoryRoute
import mihon.core.navigation.LocalNavigator
import mihon.core.navigation.MigrateSeasonSelectRoute
import tachiyomi.core.common.i18n.stringResource
import tachiyomi.domain.items.episode.model.Episode
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.presentation.core.i18n.stringResource

val resumeLastEpisodeSeenEvent = Channel<Unit>()

@Composable
fun animeHistoryTab(
    context: Context,
    fromMore: Boolean,
    snackbarHostState: SnackbarHostState = SnackbarHostState(),
): TabContent {
    val navigator = LocalNavigator.current
    val scope = rememberCoroutineScope()
    val resultEventBus = LocalResultEventBus.current
    val viewModel = metroViewModel<AnimeHistoryViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val searchQuery = state.searchQuery ?: ""

    suspend fun openEpisode(context: Context, episode: Episode?) {
        val playerPreferences = context.appGraph.playerPreferences
        val extPlayer = playerPreferences.alwaysUseExternalPlayer().get()
        if (episode != null) {
            MainActivity.startPlayerActivity(
                context,
                episode.animeId,
                episode.id,
                extPlayer,
            )
        } else {
            snackbarHostState.showSnackbar(context.stringResource(AYMR.strings.no_next_episode))
        }
    }

    val navigateUp: (() -> Unit)? = if (fromMore) {
        { navigator.pop() }
    } else {
        null
    }

    return TabContent(
        titleRes = AYMR.strings.label_anime_history,
        searchEnabled = true,
        actions = persistentListOf(),
        content = { contentPadding, _ ->
            AnimeHistoryScreen(
                state = state,
                searchQuery = searchQuery,
                sourceNameForId = viewModel::getSourceName,
                onToggleHideCompleted = { viewModel.setHideCompleted(!state.hideCompleted) },
                onSetRelativeDates = viewModel::setRelativeDates,
                onSetGroupingMode = viewModel::setGroupingMode,
                onSetCollapsedGroups = viewModel::setCollapsedGroups,
                onSetTapResumes = viewModel::setTapResumes,
                onSetAutoCleanupDays = viewModel::setAutoCleanupDays,
                onRestoreRecentlyDeleted = viewModel::restoreRecentlyDeleted,
                onLoadMore = viewModel::loadMore,
                onUpdateSearchQuery = viewModel::updateSearchQuery,
                snackbarHostState = snackbarHostState,
                contentPadding = contentPadding,
                onClickCover = { navigator.push(AnimeRoute(it)) },
                onClickResume = viewModel::getNextEpisodeForAnime,
                onDialogChange = viewModel::setDialog,
                onClickFavorite = viewModel::showChangeCategoryDialog,
                onMarkSeen = viewModel::markEpisodeSeen,
                onQuickRemove = viewModel::removeFromHistory,
                onToggleFavorite = viewModel::toggleFavorite,
                onToggleSelectedFavorites = viewModel::toggleSelectedFavorites,
                onToggleSelect = viewModel::toggleSelection,
                onToggleAllSelection = viewModel::toggleAllSelection,
                onMarkSelected = viewModel::markSelectedSeen,
                onRemoveSelected = viewModel::removeSelectedFromHistory,
                onClearSelection = viewModel::clearSelection,
                onSetSortMode = viewModel::setSortMode,
                onToggleSelectDate = viewModel::toggleDateSelection,
                onCycleSortMode = { viewModel.setSortMode((state.sortMode + 1) % 3) },
                onRetry = viewModel::retry,
                onClearAll = { viewModel.setDialog(AnimeHistoryViewModel.Dialog.DeleteAll) },
            )

            BackHandler(enabled = state.selectionMode, onBack = viewModel::clearSelection)

            LaunchedEffect(state.selectionMode) {
                resultEventBus.sendResult(ShowBottomNavEvent(!state.selectionMode))
            }

            val onDismissRequest = { viewModel.setDialog(null) }
            when (val dialog = state.dialog) {
                is AnimeHistoryViewModel.Dialog.Delete -> {
                    HistoryDeleteDialog(
                        onDismissRequest = onDismissRequest,
                        onDelete = { all ->
                            if (all) {
                                viewModel.removeAllFromHistory(dialog.history.animeId)
                            } else {
                                viewModel.removeFromHistory(dialog.history)
                            }
                        },
                        isManga = false,
                    )
                }

                is AnimeHistoryViewModel.Dialog.DeleteAll -> {
                    HistoryDeleteAllDialog(
                        onDismissRequest = onDismissRequest,
                        onDelete = viewModel::removeAllHistory,
                    )
                }

                is AnimeHistoryViewModel.Dialog.DuplicateAnime -> {
                    DuplicateAnimeDialog(
                        onDismissRequest = onDismissRequest,
                        onConfirm = {
                            viewModel.addFavorite(dialog.anime)
                        },
                        onOpenAnime = { navigator.push(AnimeRoute(dialog.duplicate.id)) },
                        onMigrate = {
                            viewModel.showMigrateDialog(dialog.anime, dialog.duplicate)
                        },
                    )
                }

                is AnimeHistoryViewModel.Dialog.ChangeCategory -> {
                    ChangeCategoryDialog(
                        initialSelection = dialog.initialSelection,
                        onDismissRequest = onDismissRequest,
                        onEditCategories = { navigator.push(CategoryRoute) },
                        onConfirm = { include, _ ->
                            viewModel.moveAnimeToCategoriesAndAddToLibrary(dialog.anime, include)
                        },
                    )
                }

                is AnimeHistoryViewModel.Dialog.Migrate -> {
                    MigrateAnimeDialog(
                        oldAnime = dialog.oldAnime,
                        newAnime = dialog.newAnime,
                        screenModel = metroViewModel<MigrateAnimeDialogScreenModel>(),
                        onDismissRequest = onDismissRequest,
                        onClickTitle = { navigator.push(AnimeRoute(dialog.oldAnime.id)) },
                        onClickSeasons = {
                            navigator.push(MigrateSeasonSelectRoute(dialog.oldAnime.id, dialog.newAnime.id))
                        },
                        onPopScreen = { navigator.replace(AnimeRoute(dialog.oldAnime.id)) },
                    )
                }

                null -> {}
            }

            LaunchedEffect(state.list) {
                if (state.list != null) {
                    (context as? MainActivity)?.ready = true
                }
            }

            LaunchedEffect(Unit) {
                                viewModel.events.collectLatest { e ->
                    when (e) {
                        AnimeHistoryViewModel.Event.InternalError ->
                            snackbarHostState.showSnackbar(context.stringResource(MR.strings.internal_error))

                        AnimeHistoryViewModel.Event.HistoryCleared ->
                            with(eu.kanade.presentation.util.DataLossToast) {
                                snackbarHostState.showDataLossSnackbar(context.stringResource(MR.strings.clear_history_completed))
                            }

                        is AnimeHistoryViewModel.Event.OpenEpisode -> openEpisode(context, e.episode)

                        is AnimeHistoryViewModel.Event.FavoriteChanged -> {
                            val message = if (e.wasFavorite) "Removed ${e.title} from Library" else "Added ${e.title} to Library"
                            scope.launch {
                                with(eu.kanade.presentation.util.DataLossToast) {
                                    val result = snackbarHostState.showDataLossSnackbar(
                                        message = message,
                                        actionLabel = "Undo",
                                        maxDurationMs = 4_000L,
                                    )
                                    if (result == SnackbarResult.ActionPerformed) {
                                        viewModel.restoreFavorite(e.animeId, e.wasFavorite)
                                    }
                                }
                            }
                        }

                        is AnimeHistoryViewModel.Event.BulkFavoriteChanged -> {
                            scope.launch {
                                val result = snackbarHostState.showSnackbar(
                                    message = buildString {
                                        append("Updated Library status for ${e.previousStates.size} anime")
                                        if (e.skippedCount > 0) append("; skipped ${e.skippedCount}")
                                    },
                                    actionLabel = if (e.previousStates.isNotEmpty()) "Undo" else null,
                                    withDismissAction = true,
                                    duration = androidx.compose.material3.SnackbarDuration.Short,
                                )
                                if (result == SnackbarResult.ActionPerformed) viewModel.restoreFavorites(e.previousStates)
                            }
                        }

                        is AnimeHistoryViewModel.Event.HistoryRemoved -> {
                            val message = if (e.items.size == 1) {
                                "Removed ${e.items.first().title}"
                            } else {
                                "Removed ${e.items.size} items from history"
                            }
                            scope.launch {
                                with(eu.kanade.presentation.util.DataLossToast) {
                                    val result = snackbarHostState.showDataLossSnackbar(
                                        message = message,
                                        actionLabel = "Undo",
                                        maxDurationMs = 4_000L,
                                    )
                                    if (result == SnackbarResult.ActionPerformed) {
                                        viewModel.restoreHistory(e.items)
                                    }
                                }
                            }
                        }

                        is AnimeHistoryViewModel.Event.HistoryRemovedForAnime -> {
                            scope.launch {
                                val result = with(eu.kanade.presentation.util.DataLossToast) {
                                    snackbarHostState.showDataLossSnackbar(
                                        message = "Removed all history for ${e.title.ifBlank { "anime" }}",
                                    actionLabel = "Undo",
                                    maxDurationMs = 4_000L,
                                    )
                                }
                                if (result == SnackbarResult.ActionPerformed) {
                                    viewModel.restoreHistoryRecords(e.items)
                                }
                            }
                        }
                    }
                }
            }

            LaunchedEffect(Unit) {
                resumeLastEpisodeSeenEvent.receiveAsFlow().collectLatest {
                    openEpisode(context, viewModel.getNextEpisode())
                }
            }
        },
        navigateUp = navigateUp,
    )
}
