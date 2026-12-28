package eu.kanade.tachiyomi.ui.library.manga
import uy.kohesive.injekt.api.get
import eu.kanade.core.preference.asState

import androidx.activity.compose.BackHandler
import androidx.compose.animation.graphics.ExperimentalAnimationGraphicsApi
import androidx.compose.animation.graphics.res.animatedVectorResource
import androidx.compose.animation.graphics.res.rememberAnimatedVectorPainter
import androidx.compose.animation.graphics.vector.AnimatedImageVector
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SnackbarDuration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastAll
import androidx.compose.ui.util.fastAny
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.result.LocalResultEventBus
import androidx.navigation3.runtime.result.ResultEffect
import dev.zacsweers.metrox.viewmodel.metroViewModel
import eu.kanade.domain.ui.model.NavStyle
import eu.kanade.domain.ui.model.currentNavigationStyle
import eu.kanade.presentation.category.components.ChangeCategoryDialog
import eu.kanade.presentation.category.visualName
import eu.kanade.presentation.components.SwipeableSnackbar
import eu.kanade.presentation.entries.components.LibraryBottomActionMenu
import eu.kanade.presentation.library.DeleteLibraryEntryDialog
import eu.kanade.presentation.category.visualName
import eu.kanade.presentation.library.components.LibraryToolbar
import eu.kanade.presentation.library.components.NothingDueSnackbarEffect
import eu.kanade.presentation.library.manga.MangaLibraryContent
import eu.kanade.presentation.library.manga.MangaLibrarySettingsDialog
import eu.kanade.presentation.more.onboarding.GETTING_STARTED_URL
import eu.kanade.presentation.util.Tab
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.data.library.manga.MangaLibraryUpdateJob
import eu.kanade.tachiyomi.data.sync.SyncDataJob
import eu.kanade.tachiyomi.ui.category.CategoriesShowMangaEvent
import eu.kanade.tachiyomi.ui.home.ShowBottomNavEvent
import eu.kanade.tachiyomi.ui.home.TopLevelRoute
import eu.kanade.tachiyomi.ui.library.requestSecretCategoryUnlock
import eu.kanade.tachiyomi.ui.main.MainActivity
import eu.kanade.tachiyomi.ui.reader.ReaderActivity
import eu.kanade.tachiyomi.util.system.toast
import kotlinx.coroutines.launch
import mihon.app.di.appGraph
import mihon.core.navigation.CategoryRoute
import mihon.core.navigation.GlobalMangaSearchRoute
import mihon.core.navigation.LocalNavigator
import mihon.core.navigation.MangaMigrationConfigRoute
import mihon.core.navigation.MangaRoute
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.automirroredrounded.Help
import tachiyomi.core.common.i18n.stringResource
import tachiyomi.core.common.util.lang.launchIO
import tachiyomi.domain.category.model.Category
import tachiyomi.domain.entries.manga.model.Manga
import tachiyomi.domain.library.manga.LibraryManga
import tachiyomi.domain.library.manga.model.MangaLibraryGroup
import tachiyomi.domain.library.service.LibraryPreferences.Companion.ENTRY_OUTSIDE_RELEASE_PERIOD
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.material.Scaffold
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.screens.EmptyScreen
import tachiyomi.presentation.core.screens.EmptyScreenAction
import tachiyomi.presentation.core.screens.LoadingScreen
import tachiyomi.presentation.core.util.collectAsState
import tachiyomi.source.local.entries.manga.isLocal

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MangaLibraryTab() {
    val navigator = LocalNavigator.current
    val context = LocalContext.current
    val resultEventBus = LocalResultEventBus.current
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current

    val viewModel = metroViewModel<MangaLibraryViewModel>()
    val settingsViewModel = metroViewModel<MangaLibrarySettingsViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    val libraryPreferences = context.appGraph.libraryPreferences
    val updateRestrictions by libraryPreferences.autoUpdateMangaRestrictions.collectAsState()
    val manualUpdateChecksEverything by libraryPreferences.manualUpdateIgnoresReleasePeriod.collectAsState()

    var lastUpdatedCategory by remember { mutableStateOf<Category?>(null) }

    fun startUpdate(category: Category?, checkEveryEntry: Boolean): Boolean {
        lastUpdatedCategory = category
        // SY -->
        val started = MangaLibraryUpdateJob.startNow(
            context = context,
            category = if (state.groupType == MangaLibraryGroup.BY_DEFAULT) category else null,
            group = state.groupType,
            groupExtra = when (state.groupType) {
                MangaLibraryGroup.BY_DEFAULT -> null

                MangaLibraryGroup.BY_SOURCE,
                MangaLibraryGroup.BY_TRACK_STATUS, MangaLibraryGroup.BY_TAG,
                -> category?.id?.toString()

                MangaLibraryGroup.BY_STATUS -> category?.id?.minus(1)?.toString()

                else -> null
            },
            checkEveryEntry = checkEveryEntry,
        )
        // SY <--
        scope.launch {
            val msgRes = when {
                !started -> MR.strings.update_already_running
                category == null -> MR.strings.updating_library
                else -> MR.strings.updating_category
            }
            snackbarHostState.showSnackbar(context.stringResource(msgRes))
        }
        return started
    }
    val onClickRefresh: (Category?) -> Boolean = { startUpdate(it, checkEveryEntry = false) }

    // SY -->
    @Composable
    override fun isEnabled(): Boolean {
        val scope = rememberCoroutineScope()
        return remember {
            uy.kohesive.injekt.Injekt.get<eu.kanade.domain.ui.UiPreferences>().showNavManga.asState(scope)
        }.value
    }
    // SY <--

    override suspend fun onReselect(navigator: Navigator) {
        requestOpenSettingsSheet()
    }

    @Composable
    override fun Content() {
        MangaLibraryScreen()
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    fun MangaLibraryScreen(
        mediaSwitcher: (@Composable () -> Unit)? = null,
    ) {
        val navigator = LocalNavigator.currentOrThrow
        val context = LocalContext.current
        val scope = rememberCoroutineScope()
        val haptic = LocalHapticFeedback.current

        val viewModel = metroViewModel<MangaLibraryViewModel>()
        val settingsViewModel = metroViewModel<MangaLibrarySettingsViewModel>()
        var librarySettingsPage by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableIntStateOf(0) }
        val state by viewModel.state.collectAsStateWithLifecycle()

    val defaultTitle = stringResource(AYMR.strings.label_manga_library)

    Scaffold(
        topBar = { scrollBehavior ->
            val title = state.getToolbarTitle(
                defaultTitle = defaultTitle,
                defaultCategoryTitle = stringResource(MR.strings.label_default),
                page = viewModel.activeCategoryIndex,
            )
            val tabVisible = state.showCategoryTabs && state.categories.size > 1
            LibraryToolbar(
                hasActiveFilters = state.hasActiveFilters,
                selectedCount = state.selection.size,
                title = title,
                onClickUnselectAll = viewModel::clearSelection,
                onClickSelectAll = { viewModel.selectAll(viewModel.activeCategoryIndex) },
                onClickInvertSelection = {
                    viewModel.invertSelection(
                        viewModel.activeCategoryIndex,
                    )
                },
                onClickFilter = viewModel::showSettingsDialog,
                categoryName = state.categories.takeIf { it.size > 1 }
                    ?.getOrNull(viewModel.activeCategoryIndex)
                    ?.visualName,
                onClickRefresh = {
                    onClickRefresh(
                        state.categories[viewModel.activeCategoryIndex],
                    )
                },
                onClickGlobalUpdate = { onClickRefresh(null) },
                // Only offered while plain updates skip the entries not predicted to release today
                onClickCheckEveryEntry = if (
                    ENTRY_OUTSIDE_RELEASE_PERIOD in updateRestrictions && !manualUpdateChecksEverything
                ) {
                    { startUpdate(null, checkEveryEntry = true) }
                } else {
                    navigator.pop()
                }
            }
        } else {
            null
        }

        val defaultTitle = stringResource(AYMR.strings.label_manga_library)

        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = { scrollBehavior ->
                val tabVisible = state.showCategoryTabs && state.categories.size > 1
                    val title = state.getToolbarTitle(
                        defaultTitle = defaultTitle,
                        defaultCategoryTitle = stringResource(MR.strings.label_default),
                        page = viewModel.activeCategoryIndex,
                    )
                    LibraryToolbar(
                            hasActiveFilters = state.hasActiveFilters,
                            selectedCount = state.selection.size,
                            title = title,
                            onClickUnselectAll = viewModel::clearSelection,
                            onClickSelectAll = { viewModel.selectAll(viewModel.activeCategoryIndex) },
                            onClickInvertSelection = {
                                viewModel.invertSelection(
                                    viewModel.activeCategoryIndex,
                                )
                            },
                            onClickFilter = {
                                librarySettingsPage = 0
                                viewModel.showSettingsDialog()
                            },
                            categoryName = state.categories.getOrNull(viewModel.activeCategoryIndex)?.visualName,
                            onClickRefresh = {
                                onClickRefresh(
                                    state.categories[viewModel.activeCategoryIndex],
                                )
                            },
                            onClickGlobalUpdate = { onClickRefresh(null) },
                            onClickOpenRandomEntry = {
                                scope.launch {
                                    val randomItem = viewModel.getRandomLibraryItemForCurrentCategory()
                                    if (randomItem != null) {
                                        navigator.push(MangaScreen(randomItem.libraryManga.manga.id))
                                    } else {
                                        snackbarHostState.showSnackbar(
                                            context.stringResource(MR.strings.information_no_entries_found),
                                        )
                                    }
                                }
                            },
                            onClickSyncNow = {
                                if (!SyncDataJob.isRunning(context)) {
                                    SyncDataJob.startNow(context)
                                } else {
                                    context.toast(TLMR.strings.sync_in_progress)
                                }
                            },
                        searchQuery = state.searchQuery,
                        onSearchQueryChange = viewModel::search,
                        scrollBehavior = scrollBehavior.takeIf { !tabVisible }, // For scroll overlay when no tab
                        navigateUp = navigateUp,
                        mediaSwitcher = mediaSwitcher,
                        isUngrouped = state.groupType == MangaLibraryGroup.UNGROUPED,
                    )
            },
            bottomBar = {
                LibraryBottomActionMenu(
                    visible = state.selectionMode,
                    onChangeCategoryClicked = viewModel::openChangeCategoryDialog,
                    onMarkAsViewedClicked = { viewModel.markReadSelection(true) },
                    onMarkAsUnviewedClicked = { viewModel.markReadSelection(false) },
                    onDownloadClicked = viewModel::runDownloadActionSelection
                        .takeIf { state.selection.fastAll { !it.manga.isLocal() } },
                    onDeleteClicked = viewModel::openDeleteMangaDialog,
                    onRemoveFromLibraryClicked = {
                        val selected = state.selection.map { it.manga }.distinctBy { it.id }
                        scope.launch {
                            val removed = viewModel.removeFromLibrary(selected)
                            viewModel.clearSelection()
                            if (removed.isNotEmpty()) {
                                val result = snackbarHostState.showSnackbar(
                                    message = "Removed ${removed.size} manga from Library",
                                    actionLabel = "Undo",
                                    withDismissAction = true,
                                    duration = SnackbarDuration.Short,
                                )
                                if (result == SnackbarResult.ActionPerformed) {
                                    viewModel.restoreLibraryEntries(removed)
                                }
                            }
                        }
                    },
                    onMigrateClicked = {
                        val selection = state.selection.map { it.manga.id }
                        navigator.push(MangaMigrationConfigScreen(selection))
                    },
                    // SY -->
                    onClickResetInfo = viewModel::resetInfo.takeIf { state.showResetInfo },
                    // SY <--
                    isManga = true,
                )
            },
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        ) { contentPadding ->
            when {
                state.isLoading -> LoadingScreen(
                    Modifier
                        .padding(contentPadding)
                        .padding(bottom = 96.dp),
                )

                state.searchQuery.isNullOrEmpty() && !state.hasActiveFilters && state.isLibraryEmpty -> {
                    val handler = LocalUriHandler.current
                    EmptyScreen(
                        stringRes = MR.strings.information_empty_library,
                        modifier = Modifier
                            .padding(contentPadding)
                            .padding(bottom = 96.dp),
                        actions = listOf(
                            EmptyScreenAction(
                                stringRes = MR.strings.getting_started_guide,
                                icon = Icons.AutoMirrored.Outlined.HelpOutline,
                                onClick = { handler.openUri(GETTING_STARTED_URL) },
                            ),
                        ),
                    ),
                )
            }

                else -> {
                    MangaLibraryContent(
                        categories = state.categories,
                        searchQuery = state.searchQuery,
                        selection = state.selection,
                        contentPadding = contentPadding,
                        currentPage = { viewModel.activeCategoryIndex },
                        hasActiveFilters = state.hasActiveFilters,
                        showPageTabs = state.showCategoryTabs || !state.searchQuery.isNullOrEmpty(),
                        onChangeCurrentPage = { viewModel.activeCategoryIndex = it },
                        onReorderCategory = viewModel::reorderCategories,
                        canReorderCategories = state.groupType == MangaLibraryGroup.BY_DEFAULT,
                        onMangaClicked = { navigator.push(MangaScreen(it)) },
                        onContinueReadingClicked = { it: LibraryManga ->
                            scope.launchIO {
                                val chapter = viewModel.getNextUnreadChapter(it.manga)
                                if (chapter != null) {
                                    context.startActivity(
                                        ReaderActivity.newIntent(
                                            context,
                                            chapter.mangaId,
                                            chapter.id,
                                        ),
                                    )
                                } else {
                                    snackbarHostState.showSnackbar(
                                        context.stringResource(MR.strings.no_next_chapter),
                                    )
                                }
                            }
                            Unit
                        }.takeIf { state.showMangaContinueButton },
                        onToggleSelection = viewModel::toggleSelection,
                        onToggleRangeSelection = {
                            viewModel.toggleRangeSelection(it)
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        },
                        onRefresh = onClickRefresh,
                        onGlobalSearchClicked = {
                            navigator.push(
                                GlobalMangaSearchScreen(viewModel.state.value.searchQuery ?: ""),
                            )
                        },
                        getNumberOfMangaForCategory = { state.getMangaCountForCategory(it) },
                        getDisplayMode = { viewModel.getDisplayMode() },
                        getColumnsForOrientation = {
                            viewModel.getColumnsPreferenceForCurrentOrientation(
                                it,
                            )
                        },
                        getLibraryForPage = { state.getLibraryItemsByPage(it) },
                        isTopBarsVisible = true,
                    )
                }
            }
        }

        val onDismissRequest = viewModel::closeDialog
        when (val dialog = state.dialog) {
            is MangaLibraryViewModel.Dialog.SettingsSheet -> run {
                val category = state.categories.getOrNull(viewModel.activeCategoryIndex)
                MangaLibrarySettingsDialog(
                    onDismissRequest = onDismissRequest,
                    initialPage = librarySettingsPage,
                    viewModel = settingsViewModel,
                    category = category,
                    // SY -->
                    hasCategories = state.categories.fastAny { !it.isSystemCategory },
                    // SY <--
                )
            }

            is MangaLibraryViewModel.Dialog.ChangeCategory -> {
                ChangeCategoryDialog(
                    initialSelection = dialog.initialSelection,
                    onDismissRequest = onDismissRequest,
                    onEditCategories = {
                        viewModel.clearSelection()
                        navigator.push(CategoriesTab)
                        CategoriesTab.showMangaCategory()
                    },
                    onRefresh = onClickRefresh,
                    onGlobalSearchClicked = {
                        navigator.push(
                            GlobalMangaSearchRoute(viewModel.state.value.searchQuery ?: ""),
                        )
                    },
                )
            }

            is MangaLibraryViewModel.Dialog.DeleteManga -> {
                DeleteLibraryEntryDialog(
                    containsLocalEntry = dialog.manga.any(Manga::isLocal),
                    onDismissRequest = onDismissRequest,
                    onConfirm = { deleteManga, deleteChapter ->
                        viewModel.removeMangas(dialog.manga, deleteManga, deleteChapter)
                        if (deleteManga || deleteChapter) {
                            val count = dialog.manga.size
                            eu.kanade.presentation.util.DataLossToast.show(
                                context,
                                "Removed $count manga entr${if (count == 1) "y" else "ies"} / downloads",
                            )
                        }
                        viewModel.clearSelection()
                    },
                ) { state.getLibraryItemsByPage(it) }
            }

            null -> {}
        }

        BackHandler(enabled = state.selectionMode || state.searchQuery != null) {
            when {
                state.selectionMode -> viewModel.clearSelection()
                state.searchQuery != null -> viewModel.search(null)
            }
        }

        LaunchedEffect(state.selectionMode, state.dialog) {
            HomeScreen.showBottomNav(!state.selectionMode)
        }

        LaunchedEffect(state.isLoading) {
            if (!state.isLoading) {
                (context as? MainActivity)?.ready = true
                            }
        }

        LaunchedEffect(Unit) {
            launch { queryEvent.receiveAsFlow().collect(viewModel::search) }
            launch { requestSettingsSheetEvent.receiveAsFlow().collectLatest { viewModel.showSettingsDialog() } }
        }
    }

    val onDismissRequest = viewModel::closeDialog
    when (val dialog = state.dialog) {
        is MangaLibraryViewModel.Dialog.SettingsSheet -> run {
            val category = state.categories.getOrNull(viewModel.activeCategoryIndex)
            MangaLibrarySettingsDialog(
                onDismissRequest = onDismissRequest,
                viewModel = settingsViewModel,
                category = category,
                // SY -->
                hasCategories = state.categories.fastAny { !it.isSystemCategory },
                // SY <--
            )
        }

        is MangaLibraryViewModel.Dialog.ChangeCategory -> {
            ChangeCategoryDialog(
                initialSelection = dialog.initialSelection,
                onDismissRequest = onDismissRequest,
                onEditCategories = {
                    viewModel.clearSelection()
                    navigator.push(CategoryRoute)
                    resultEventBus.sendResult(result = CategoriesShowMangaEvent)
                },
                onConfirm = { include, exclude ->
                    viewModel.clearSelection()
                    viewModel.setMangaCategories(dialog.manga, include, exclude)
                },
            )
        }

        is MangaLibraryViewModel.Dialog.DeleteManga -> {
            DeleteLibraryEntryDialog(
                containsLocalEntry = dialog.manga.any(Manga::isLocal),
                onDismissRequest = onDismissRequest,
                onConfirm = { deleteManga, deleteChapter ->
                    viewModel.removeMangas(dialog.manga, deleteManga, deleteChapter)
                    viewModel.clearSelection()
                },
                isManga = true,
            )
        }

        null -> {}
    }

    BackHandler(enabled = state.selectionMode || state.searchQuery != null) {
        when {
            state.selectionMode -> viewModel.clearSelection()
            state.searchQuery != null -> viewModel.search(null)
        }
    }

    LaunchedEffect(state.selectionMode, state.dialog) {
        resultEventBus.sendResult(result = ShowBottomNavEvent(!state.selectionMode))
    }

    LaunchedEffect(state.isLoading) {
        if (!state.isLoading) {
            (context as? MainActivity)?.ready = true
            // AM (DISCORD) -->
            DiscordRPCService.setScreen(context, DiscordScreen.LIBRARY)
            // <-- AM (DISCORD)
        }
    }

    ResultEffect<MangaLibrarySearchEvent> {
        viewModel.search(it.query)
    }

    ResultEffect<Unit>(resultKey = TopLevelRoute.MangaLibrary.reselectEventKey) {
        viewModel.showSettingsDialog()
    }
}

data class MangaLibrarySearchEvent(val query: String)
