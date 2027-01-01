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
import androidx.compose.foundation.pager.rememberPagerState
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
import androidx.lifecycle.viewmodel.compose.viewModel
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.Navigator
import cafe.adriel.voyager.navigator.currentOrThrow
import cafe.adriel.voyager.navigator.tab.LocalTabNavigator
import cafe.adriel.voyager.navigator.tab.TabOptions
import dev.zacsweers.metrox.viewmodel.metroViewModel
import eu.kanade.domain.ui.model.NavStyle
import eu.kanade.presentation.category.components.ChangeCategoryDialog
import eu.kanade.presentation.entries.components.LibraryBottomActionMenu
import eu.kanade.presentation.library.DeleteLibraryEntryDialog
import eu.kanade.presentation.library.DeleteRemovedDownloadsDialog
import eu.kanade.presentation.category.visualName
import eu.kanade.presentation.components.TopBarBackdrop
import eu.kanade.presentation.library.components.LibraryTabs
import eu.kanade.presentation.library.components.LibraryToolbar
import eu.kanade.presentation.library.manga.MangaLibraryContent
import eu.kanade.presentation.library.manga.MangaLibrarySettingsDialog
import eu.kanade.presentation.more.onboarding.GETTING_STARTED_URL
import eu.kanade.presentation.util.Tab
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.data.library.manga.MangaLibraryUpdateJob
import eu.kanade.tachiyomi.data.sync.SyncDataJob
import eu.kanade.tachiyomi.ui.browse.manga.source.globalsearch.GlobalMangaSearchScreen
import eu.kanade.tachiyomi.ui.category.CategoriesTab
import eu.kanade.tachiyomi.ui.entries.manga.MangaScreen
import eu.kanade.tachiyomi.ui.home.HomeScreen
import eu.kanade.tachiyomi.ui.main.MainActivity
import eu.kanade.tachiyomi.ui.reader.ReaderActivity
import eu.kanade.tachiyomi.util.system.toast
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import mihon.app.di.appGraph
import mihon.feature.migration.config.MangaMigrationConfigScreen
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
import tachiyomi.presentation.core.util.collectAsState
import tachiyomi.presentation.core.screens.EmptyScreen
import tachiyomi.presentation.core.screens.EmptyScreenAction
import tachiyomi.presentation.core.screens.LoadingScreen
import tachiyomi.source.local.entries.manga.isLocal

data object MangaLibraryTab : Tab {

    @OptIn(ExperimentalAnimationGraphicsApi::class)
    override val options: TabOptions
        @Composable
        get() {
            val fromMore = currentNavigationStyle() == NavStyle.MOVE_MANGA_TO_MORE
            val title = AYMR.strings.label_manga_library
            val isSelected = LocalTabNavigator.current.current.key == key
            val image = AnimatedImageVector.animatedVectorResource(R.drawable.anim_library_enter)
            val index: UShort = if (fromMore) 5u else 1u
            return TabOptions(
                index = index,
                title = stringResource(title),
                icon = rememberAnimatedVectorPainter(image, isSelected),
            )
        }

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
        val categories = state.categories
        val pagerState = rememberPagerState(
            initialPage = viewModel.activeCategoryIndex.coerceIn(0, categories.lastIndex.coerceAtLeast(0)),
        ) { state.categories.size }

        val snackbarHostState = remember { SnackbarHostState() }

        val libraryPreferences = context.appGraph.libraryPreferences
        val updateRestrictions by libraryPreferences.autoUpdateMangaRestrictions.collectAsState()
        val manualUpdateChecksEverything by libraryPreferences.manualUpdateIgnoresReleasePeriod.collectAsState()

        fun startUpdate(category: Category?, checkEveryEntry: Boolean): Boolean {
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

        val fromMore = currentNavigationStyle() == NavStyle.MOVE_MANGA_TO_MORE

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

        val defaultTitle = stringResource(AYMR.strings.label_manga_library)

        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = { scrollBehavior ->
                val showCategoryTabs = (state.showCategoryTabs || !state.searchQuery.isNullOrEmpty()) &&
                    categories.size > 1
                val title = state.getToolbarTitle(
                    defaultTitle = defaultTitle,
                    defaultCategoryTitle = stringResource(MR.strings.label_default),
                    page = viewModel.activeCategoryIndex,
                )
                TopBarBackdrop(
                    tabs = if (showCategoryTabs) {
                        {
                            LibraryTabs(
                                categories = categories,
                                pagerState = pagerState,
                                getNumberOfItemsForCategory = { state.getMangaCountForCategory(it) },
                            ) { scope.launch { pagerState.animateScrollToPage(it) } }
                        }
                    } else {
                        null
                    },
                ) {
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
                            categoryName = state.categories.takeIf { it.size > 1 }
                                ?.getOrNull(viewModel.activeCategoryIndex)
                                ?.visualName,
                            onClickRefresh = {
                                onClickRefresh(
                                    state.categories.getOrNull(viewModel.activeCategoryIndex),
                                )
                            },
                            onClickGlobalUpdate = { onClickRefresh(null) },
                            onClickCheckEveryEntry = if (
                                ENTRY_OUTSIDE_RELEASE_PERIOD in updateRestrictions &&
                                !manualUpdateChecksEverything
                            ) {
                                { startUpdate(null, checkEveryEntry = true) }
                            } else {
                                null
                            },
                            onClickReshuffle = if (state.isRandomSortActive(viewModel.activeCategoryIndex)) {
                                viewModel::reshuffle
                            } else {
                                null
                            },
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
                                                        onClickSyncNow = if (context.appGraph.syncPreferences.isSyncEnabled()) {
                                {
                                    if (!SyncDataJob.isRunning(context)) {
                                        SyncDataJob.startNow(context)
                                    } else {
                                        context.toast(TLMR.strings.sync_in_progress)
                                    }
                                }
                            } else {
                                null
                            },
                            onClickReindexDownloads = {
                                context.appGraph.mangaDownloadCache.invalidateCache()
                                context.toast(MR.strings.download_cache_invalidated)
                            },
                            searchQuery = state.searchQuery,
                        onSearchQueryChange = viewModel::search,
                        scrollBehavior = scrollBehavior.takeIf { !showCategoryTabs }, // For scroll overlay when no tab
                        navigateUp = navigateUp,
                        mediaSwitcher = mediaSwitcher,
                        isUngrouped = state.groupType == MangaLibraryGroup.UNGROUPED,
                    )
                }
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
                                    message = context.stringResource(
                                        if (removed.size == 1) MR.strings.library_entry_removed else MR.strings.library_entries_removed,
                                        removed.size,
                                    ),
                                    actionLabel = context.stringResource(MR.strings.action_undo),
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
                    )
                }

                else -> {
                    MangaLibraryContent(
                        categories = categories,
                        searchQuery = state.searchQuery,
                        selection = state.selection,
                        contentPadding = contentPadding,
                        pagerState = pagerState,
                        hasActiveFilters = state.hasActiveFilters,
                        onChangeCurrentPage = { viewModel.activeCategoryIndex = it },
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
                    onConfirm = { include, exclude ->
                        viewModel.clearSelection()
                        viewModel.setMangaCategories(dialog.manga, include, exclude)
                    },
                )
            }

            is MangaLibraryViewModel.Dialog.DeleteDownloads -> {
                DeleteRemovedDownloadsDialog(
                    onDismissRequest = onDismissRequest,
                    onConfirm = { deleteDownloads ->
                        viewModel.removeMangas(
                            dialog.manga,
                            deleteFromLibrary = true,
                            deleteChapters = deleteDownloads,
                        )
                        viewModel.clearSelection()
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
                                context.stringResource(
                                    when {
                                        deleteManga && deleteChapter -> if (count == 1) {
                                            MR.strings.library_entry_and_downloads_removed
                                        } else {
                                            MR.strings.library_entries_and_downloads_removed
                                        }
                                        deleteManga -> if (count == 1) {
                                            MR.strings.library_entry_removed
                                        } else {
                                            MR.strings.library_entries_removed
                                        }
                                        else -> if (count == 1) {
                                            MR.strings.library_entry_downloads_removed
                                        } else {
                                            MR.strings.library_entries_downloads_removed
                                        }
                                    },
                                    count,
                                ),
                            )
                        }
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

    // For invoking search from other screen
    private val queryEvent = Channel<String>()
    suspend fun search(query: String) = queryEvent.send(query)

    // For opening settings sheet in LibraryController
    private val requestSettingsSheetEvent = Channel<Unit>()
    private suspend fun requestOpenSettingsSheet() = requestSettingsSheetEvent.send(Unit)
}
