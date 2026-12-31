package eu.kanade.tachiyomi.ui.history.anime

import android.content.Context
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import cafe.adriel.voyager.core.model.rememberScreenModel
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.zacsweers.metrox.viewmodel.metroViewModel
import eu.kanade.domain.history.HistoryEntry
import eu.kanade.domain.history.HistoryMedia
import eu.kanade.presentation.category.components.ChangeCategoryDialog
import eu.kanade.presentation.components.AppBar
import eu.kanade.presentation.components.TabContent
import eu.kanade.presentation.entries.anime.DuplicateAnimeDialog
import eu.kanade.presentation.history.HistoryActions
import eu.kanade.presentation.history.HistoryDeleteAllDialog
import eu.kanade.presentation.history.HistoryScreen
import eu.kanade.presentation.history.HistorySelectionState
import tachiyomi.core.common.preference.toggle
import eu.kanade.presentation.history.rememberHistorySelection
import eu.kanade.tachiyomi.ui.browse.anime.migration.search.MigrateAnimeDialog
import eu.kanade.tachiyomi.ui.browse.anime.migration.search.MigrateAnimeDialogScreenModel
import eu.kanade.tachiyomi.ui.history.historyLayoutAction
import eu.kanade.tachiyomi.ui.history.showHistoryRemoved
import eu.kanade.tachiyomi.ui.main.MainActivity
import eu.kanade.tachiyomi.ui.player.PlayerActivity
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import mihon.app.di.appGraph
import eu.kanade.tachiyomi.ui.browse.anime.migration.anime.season.MigrateSeasonSelectScreen
import eu.kanade.tachiyomi.ui.entries.anime.AnimeScreen
import eu.kanade.tachiyomi.ui.category.CategoriesTab
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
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
): TabContent {
    val snackbarHostState = remember { SnackbarHostState() }

    val navigator = LocalNavigator.currentOrThrow
    val viewModel = metroViewModel<AnimeHistoryViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val searchQuery = state.searchQuery ?: ""
    val selection = rememberHistorySelection(state.list)
    val scope = rememberCoroutineScope()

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

    fun playEntries(entries: List<HistoryEntry>) {
        scope.launch {
            val single = entries.singleOrNull()
            if (single != null) {
                openEpisode(context, viewModel.getEpisode(single.itemId))
            } else {
                val first = entries.firstOrNull()
                if (first != null) {
                    context.startActivity(PlayerActivity.newIntent(context, first.titleId, first.itemId))
                }
            }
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
        content = { contentPadding, _ ->
            HistoryScreen(
                content = state.list,
                media = HistoryMedia.Anime,
                searchQuery = searchQuery,
                snackbarHostState = snackbarHostState,
                actions = HistoryActions(
                    onClickCover = { navigator.push(AnimeScreen(it.titleId)) },
                    onClickResume = {
                        viewModel.getNextEpisodeForAnime(it.titleId, it.itemId, toCast = false)
                    },
                    onClickFavorite = { viewModel.addFavorite(it.titleId) },
                    onRemove = viewModel::removeFromHistory,
                    onRemoveTitle = viewModel::removeTitleFromHistory,
                    onMarkSeen = viewModel::markEpisodesSeen,
                    onCast = null,
                    onPlaySelected = ::playEntries,
                    onCastSelected = null,
                ),
                contentPadding = contentPadding,
                selection = selection,
            )
                        val onDismissRequest = { viewModel.setDialog(null) }
            when (val dialog = state.dialog) {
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
                        screenModel = remember { MigrateAnimeDialogScreenModel() },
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
                // <-- AM (DISCORD)
                var removalSnackbar: Job? = null
                viewModel.events.collect { e ->
                    when (e) {
                        AnimeHistoryViewModel.Event.InternalError ->
                            snackbarHostState.showSnackbar(context.stringResource(MR.strings.internal_error))

                        AnimeHistoryViewModel.Event.HistoryCleared ->
                            snackbarHostState.showSnackbar(context.stringResource(MR.strings.clear_history_completed))

                        is AnimeHistoryViewModel.Event.EntriesRemoved -> {
                            // Cancelling commits the previous removal and frees the host for this snackbar.
                            removalSnackbar?.cancelAndJoin()
                            removalSnackbar = launch {
                                snackbarHostState.showHistoryRemoved(
                                    message = context.stringResource(MR.strings.history_removed),
                                    undoLabel = context.stringResource(MR.strings.history_undo),
                                    onUndo = { viewModel.restoreHistory(e.historyIds) },
                                    onCommit = { viewModel.commitRemoval(e.historyIds) },
                                )
                            }
                        }

                        is AnimeHistoryViewModel.Event.OpenEpisode -> openEpisode(context, e.episode)

                    }
                }
            }

            LaunchedEffect(Unit) {
                resumeLastEpisodeSeenEvent.receiveAsFlow().collectLatest {
                    val episode = viewModel.getNextEpisode()
                    openEpisode(context, episode)
                }
            }
        },
        actions = run {
            val uiPreferences = remember { context.appGraph.uiPreferences }
            persistentListOf(
                historyLayoutAction(),
                AppBar.OverflowAction(
                    title = stringResource(tachiyomi.i18n.tail.TLMR.strings.history_sort_newest),
                    onClick = { uiPreferences.historySortMode.set(0) },
                ),
                AppBar.OverflowAction(
                    title = stringResource(tachiyomi.i18n.tail.TLMR.strings.history_sort_oldest),
                    onClick = { uiPreferences.historySortMode.set(1) },
                ),
                AppBar.OverflowAction(
                    title = stringResource(tachiyomi.i18n.tail.TLMR.strings.history_filter_hide_seen),
                    onClick = { uiPreferences.historyHideCompleted.toggle() },
                ),
                AppBar.OverflowAction(
                    title = stringResource(tachiyomi.i18n.tail.TLMR.strings.history_select_all),
                    onClick = { selection.selectAll() },
                ),
                AppBar.OverflowAction(
                    title = stringResource(MR.strings.pref_clear_history),
                    onClick = { viewModel.setDialog(AnimeHistoryViewModel.Dialog.DeleteAll) },
                ),
            )
        },
        navigateUp = navigateUp,
    )
}
