package eu.kanade.tachiyomi.ui.history.anime

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Sort
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import dev.zacsweers.metrox.viewmodel.metroViewModel
import eu.kanade.presentation.category.components.ChangeCategoryDialog
import eu.kanade.presentation.components.AppBar
import eu.kanade.presentation.components.TabContent
import eu.kanade.presentation.entries.anime.DuplicateAnimeDialog
import eu.kanade.presentation.history.HistoryDeleteAllDialog
import eu.kanade.presentation.history.HistoryDeleteDialog
import eu.kanade.presentation.history.anime.AnimeHistoryScreen
import eu.kanade.tachiyomi.data.connections.discord.DiscordRPCService
import eu.kanade.tachiyomi.data.connections.discord.DiscordScreen
import eu.kanade.tachiyomi.ui.browse.anime.migration.anime.season.MigrateSeasonSelectScreen
import eu.kanade.tachiyomi.ui.browse.anime.migration.search.MigrateAnimeDialog
import eu.kanade.tachiyomi.ui.browse.anime.migration.search.MigrateAnimeDialogScreenModel
import eu.kanade.tachiyomi.ui.category.CategoriesTab
import eu.kanade.tachiyomi.ui.entries.anime.AnimeScreen
import eu.kanade.tachiyomi.ui.home.HomeScreen
import eu.kanade.tachiyomi.ui.main.MainActivity
import eu.kanade.tachiyomi.ui.player.settings.PlayerPreferences
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import mihon.app.di.appGraph
import tachiyomi.core.common.i18n.stringResource
import tachiyomi.domain.items.episode.model.Episode
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.presentation.core.i18n.stringResource

val resumeLastEpisodeSeenEvent = Channel<Unit>()

@Composable
fun Screen.animeHistoryTab(
    context: Context,
    fromMore: Boolean,
    snackbarHostState: SnackbarHostState = SnackbarHostState(),
): TabContent {
    val navigator = LocalNavigator.currentOrThrow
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

    val scope = rememberCoroutineScope()
    val navigateUp: (() -> Unit)? = if (fromMore) {
        {
            if (navigator.lastItem == HomeScreen) {
                scope.launch { HomeScreen.openTab(HomeScreen.Tab.AnimeLib()) }
            } else {
                navigator.pop()
            }
        }
    } else {
        null
    }

    return TabContent(
        titleRes = AYMR.strings.label_anime_history,
        searchEnabled = true,
        actions = persistentListOf(
            AppBar.Action(
                title = stringResource(MR.strings.action_sort),
                icon = Icons.Outlined.Sort,
                onClick = {
                    val nextMode = (state.sortMode + 1) % 3
                    viewModel.setSortMode(nextMode)
                    val label = when (nextMode) {
                        1 -> "Sorted: Oldest first"
                        2 -> "Sorted: Title A–Z"
                        else -> "Sorted: Newest first"
                    }
                    scope.launch {
                        snackbarHostState.currentSnackbarData?.dismiss()
                        snackbarHostState.showSnackbar(label)
                    }
                },
            ),
            AppBar.Action(
                title = stringResource(MR.strings.pref_clear_history),
                icon = Icons.Outlined.DeleteSweep,
                onClick = { viewModel.setDialog(AnimeHistoryViewModel.Dialog.DeleteAll) },
            ),
        ),
        content = { contentPadding, _ ->
            AnimeHistoryScreen(
                state = state,
                searchQuery = searchQuery,
                snackbarHostState = snackbarHostState,
                contentPadding = contentPadding,
                onClickCover = { navigator.push(AnimeScreen(it)) },
                onClickResume = viewModel::getNextEpisodeForAnime,
                onDialogChange = viewModel::setDialog,
                onClickFavorite = viewModel::showChangeCategoryDialog,
                onMarkSeen = viewModel::markEpisodeSeen,
                onQuickRemove = viewModel::removeFromHistory,
                onToggleFavorite = viewModel::toggleFavorite,
                onToggleSelect = viewModel::toggleSelection,
                onSetSortMode = viewModel::setSortMode,
                onToggleSelectDate = viewModel::toggleDateSelection,
                onCycleSortMode = { viewModel.setSortMode((state.sortMode + 1) % 3) },
                onRetry = viewModel::retry,
            )

            BackHandler(enabled = state.selectionMode, onBack = viewModel::clearSelection)

            LaunchedEffect(state.selectionMode) {
                HomeScreen.showBottomNav(!state.selectionMode)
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
                        onOpenAnime = { navigator.push(AnimeScreen(dialog.duplicate.id)) },
                        onMigrate = {
                            viewModel.showMigrateDialog(dialog.anime, dialog.duplicate)
                        },
                    )
                }

                is AnimeHistoryViewModel.Dialog.ChangeCategory -> {
                    ChangeCategoryDialog(
                        initialSelection = dialog.initialSelection,
                        onDismissRequest = onDismissRequest,
                        onEditCategories = { navigator.push(CategoriesTab) },
                        onConfirm = { include, _ ->
                            viewModel.moveAnimeToCategoriesAndAddToLibrary(dialog.anime, include)
                        },
                    )
                }

                is AnimeHistoryViewModel.Dialog.Migrate -> {
                    MigrateAnimeDialog(
                        oldAnime = dialog.oldAnime,
                        newAnime = dialog.newAnime,
                        screenModel = MigrateAnimeDialogScreenModel(),
                        onDismissRequest = onDismissRequest,
                        onClickTitle = { navigator.push(AnimeScreen(dialog.oldAnime.id)) },
                        onClickSeasons = {
                            navigator.push(MigrateSeasonSelectScreen(dialog.oldAnime, dialog.newAnime))
                        },
                        onPopScreen = { navigator.replace(AnimeScreen(dialog.oldAnime.id)) },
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
                // AM (DISCORD) -->
                DiscordRPCService.setScreen(context, DiscordScreen.HISTORY)
                // <-- AM (DISCORD)
                viewModel.events.collectLatest { e ->
                    when (e) {
                        AnimeHistoryViewModel.Event.InternalError ->
                            snackbarHostState.showSnackbar(context.stringResource(MR.strings.internal_error))

                        AnimeHistoryViewModel.Event.HistoryCleared ->
                            with(eu.kanade.presentation.util.DataLossToast) {
                                snackbarHostState.showDataLossSnackbar(context.stringResource(MR.strings.clear_history_completed))
                            }

                        is AnimeHistoryViewModel.Event.OpenEpisode -> openEpisode(context, e.episode)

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
                                        maxDurationMs = 5_000L,
                                    )
                                    if (result == SnackbarResult.ActionPerformed) {
                                        viewModel.restoreHistory(e.items)
                                    }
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
