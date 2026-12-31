package eu.kanade.tachiyomi.ui.history.manga

import android.content.Context
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import cafe.adriel.voyager.core.model.rememberScreenModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.zacsweers.metrox.viewmodel.metroViewModel
import eu.kanade.domain.history.HistoryMedia
import eu.kanade.presentation.category.components.ChangeCategoryDialog
import eu.kanade.presentation.components.AppBar
import eu.kanade.presentation.components.TabContent
import eu.kanade.presentation.entries.manga.DuplicateMangaDialog
import eu.kanade.presentation.history.HistoryActions
import eu.kanade.presentation.history.HistoryDeleteAllDialog
import eu.kanade.presentation.history.HistoryScreen
import eu.kanade.presentation.history.HistorySelectionState
import mihon.app.di.appGraph
import tachiyomi.core.common.preference.toggle
import eu.kanade.presentation.history.rememberHistorySelection
import eu.kanade.tachiyomi.ui.browse.manga.migration.search.MigrateMangaDialog
import eu.kanade.tachiyomi.ui.browse.manga.migration.search.MigrateMangaDialogScreenModel
import eu.kanade.tachiyomi.ui.history.historyLayoutAction
import eu.kanade.tachiyomi.ui.history.showHistoryRemoved
import eu.kanade.tachiyomi.ui.main.MainActivity
import eu.kanade.tachiyomi.ui.reader.ReaderActivity
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import eu.kanade.tachiyomi.ui.entries.manga.MangaScreen
import eu.kanade.tachiyomi.ui.category.CategoriesTab
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import tachiyomi.core.common.i18n.stringResource
import tachiyomi.domain.items.chapter.model.Chapter
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.presentation.core.i18n.stringResource

val resumeLastChapterReadEvent = Channel<Unit>()

@Composable
fun mangaHistoryTab(
    context: Context,
    fromMore: Boolean,
): TabContent {
    val snackbarHostState = remember { SnackbarHostState() }

    val navigator = LocalNavigator.currentOrThrow
    val viewModel = metroViewModel<MangaHistoryViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val searchQuery = state.searchQuery ?: ""
    val selection = rememberHistorySelection(state.list)

    suspend fun openChapter(context: Context, chapter: Chapter?) {
        if (chapter != null) {
            val intent = ReaderActivity.newIntent(context, chapter.mangaId, chapter.id)
            context.startActivity(intent)
        } else {
            snackbarHostState.showSnackbar(context.stringResource(MR.strings.no_next_chapter))
        }
    }

    val navigateUp: (() -> Unit)? = if (fromMore) {
        { navigator.pop() }
    } else {
        null
    }

    return TabContent(
        titleRes = AYMR.strings.label_history,
        searchEnabled = true,
        content = { contentPadding, _ ->
            HistoryScreen(
                content = state.list,
                media = HistoryMedia.Manga,
                searchQuery = searchQuery,
                snackbarHostState = snackbarHostState,
                actions = HistoryActions(
                    onClickCover = { navigator.push(MangaScreen(it.titleId)) },
                    onClickResume = { viewModel.getNextChapterForManga(it.titleId, it.itemId) },
                    onClickFavorite = { viewModel.addFavorite(it.titleId) },
                    onRemove = viewModel::removeFromHistory,
                    onRemoveTitle = viewModel::removeTitleFromHistory,
                    onMarkSeen = { _, chapterIds -> viewModel.markChaptersRead(chapterIds) },
                ),
                contentPadding = contentPadding,
                selection = selection,
            )

            val onDismissRequest = { viewModel.setDialog(null) }
            when (val dialog = state.dialog) {
                is MangaHistoryViewModel.Dialog.DeleteAll -> {
                    HistoryDeleteAllDialog(
                        onDismissRequest = onDismissRequest,
                        onDelete = viewModel::removeAllHistory,
                    )
                }

                is MangaHistoryViewModel.Dialog.DuplicateManga -> {
                    DuplicateMangaDialog(
                        onDismissRequest = onDismissRequest,
                        onConfirm = {
                            viewModel.addFavorite(dialog.manga)
                        },
                        onOpenManga = { navigator.push(MangaScreen(dialog.duplicate.id)) },
                        onMigrate = {
                            viewModel.showMigrateDialog(dialog.manga, dialog.duplicate)
                        },
                    )
                }

                is MangaHistoryViewModel.Dialog.ChangeCategory -> {
                    ChangeCategoryDialog(
                        initialSelection = dialog.initialSelection,
                        onDismissRequest = onDismissRequest,
                        onEditCategories = {
                            navigator.push(CategoriesTab)
                        },
                        onConfirm = { include, _ ->
                            viewModel.moveMangaToCategoriesAndAddToLibrary(dialog.manga, include)
                        },
                    )
                }

                is MangaHistoryViewModel.Dialog.Migrate -> {
                    MigrateMangaDialog(
                        oldManga = dialog.oldManga,
                        newManga = dialog.newManga,
                        screenModel = remember { MigrateMangaDialogScreenModel() },
                        onDismissRequest = onDismissRequest,
                        onClickTitle = { navigator.push(MangaScreen(dialog.oldManga.id)) },
                        onPopScreen = { navigator.replace(MangaScreen(dialog.newManga.id)) },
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
                        MangaHistoryViewModel.Event.InternalError ->
                            snackbarHostState.showSnackbar(context.stringResource(MR.strings.internal_error))

                        MangaHistoryViewModel.Event.HistoryCleared ->
                            snackbarHostState.showSnackbar(context.stringResource(MR.strings.clear_history_completed))

                        is MangaHistoryViewModel.Event.EntriesRemoved -> {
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

                        is MangaHistoryViewModel.Event.OpenChapter -> openChapter(context, e.chapter)
                    }
                }
            }

            LaunchedEffect(Unit) {
                resumeLastChapterReadEvent.receiveAsFlow().collectLatest {
                    openChapter(context, viewModel.getNextChapter())
                }
            }
        },
        actions = run {
            persistentListOf(
                historyLayoutAction(),
                AppBar.OverflowAction(
                    title = stringResource(tachiyomi.i18n.tail.TLMR.strings.history_sort_newest),
                    onClick = { context.appGraph.uiPreferences.historySortMode.set(0) },
                ),
                AppBar.OverflowAction(
                    title = stringResource(tachiyomi.i18n.tail.TLMR.strings.history_sort_oldest),
                    onClick = { context.appGraph.uiPreferences.historySortMode.set(1) },
                ),
                AppBar.OverflowAction(
                    title = stringResource(tachiyomi.i18n.tail.TLMR.strings.history_filter_hide_seen),
                    onClick = { context.appGraph.uiPreferences.historyHideCompleted.toggle() },
                ),
                AppBar.OverflowAction(
                    title = stringResource(tachiyomi.i18n.tail.TLMR.strings.history_select_all),
                    onClick = { selection.selectAll() },
                ),
                AppBar.OverflowAction(
                    title = stringResource(MR.strings.pref_clear_history),
                    onClick = { viewModel.setDialog(MangaHistoryViewModel.Dialog.DeleteAll) },
                ),
            )
        },
        navigateUp = navigateUp,
    )
}
