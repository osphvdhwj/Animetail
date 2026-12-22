package eu.kanade.tachiyomi.ui.library.anime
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
import eu.kanade.presentation.category.components.ChangeCategoryDialog
import eu.kanade.presentation.category.visualName
import eu.kanade.presentation.components.SwipeableSnackbar
import eu.kanade.presentation.entries.anime.components.cast.CastEpisode
import eu.kanade.presentation.entries.components.LibraryBottomActionMenu
import eu.kanade.presentation.library.DeleteLibraryEntryDialog
import eu.kanade.presentation.library.anime.AnimeLibraryContent
import eu.kanade.presentation.library.anime.AnimeLibrarySettingsDialog
import eu.kanade.presentation.category.visualName
import eu.kanade.presentation.library.components.LibraryToolbar
import eu.kanade.presentation.library.components.NothingDueSnackbarEffect
import eu.kanade.presentation.more.onboarding.GETTING_STARTED_URL
import eu.kanade.presentation.util.Tab
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.data.library.anime.AnimeLibraryUpdateJob
import eu.kanade.tachiyomi.data.sync.SyncDataJob
import eu.kanade.tachiyomi.ui.entries.anime.cast.AnimeCastDialogs
import eu.kanade.tachiyomi.ui.entries.anime.cast.rememberAnimeCastController
import eu.kanade.tachiyomi.ui.home.ShowBottomNavEvent
import eu.kanade.tachiyomi.ui.home.TopLevelRoute
import eu.kanade.tachiyomi.ui.library.requestSecretCategoryUnlock
import eu.kanade.tachiyomi.ui.main.MainActivity
import eu.kanade.tachiyomi.util.system.toast
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.launch
import mihon.app.di.appGraph
import mihon.core.navigation.AnimeMigrationConfigRoute
import mihon.core.navigation.AnimeRoute
import mihon.core.navigation.CategoryRoute
import mihon.core.navigation.GlobalAnimeSearchRoute
import mihon.core.navigation.LocalNavigator
import tachiyomi.core.common.i18n.stringResource
import tachiyomi.core.common.util.lang.launchIO
import tachiyomi.core.common.util.lang.withUIContext
import tachiyomi.domain.category.model.Category
import tachiyomi.domain.entries.anime.model.Anime
import tachiyomi.domain.items.episode.model.Episode
import tachiyomi.domain.library.anime.LibraryAnime
import tachiyomi.domain.library.anime.model.AnimeLibraryGroup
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
import tachiyomi.source.local.entries.anime.isLocal

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnimeLibraryTab() {
    val navigator = LocalNavigator.current
    val context = LocalContext.current
    val resultEventBus = LocalResultEventBus.current
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current

    val viewModel = metroViewModel<AnimeLibraryViewModel>()
    val settingsViewModel = metroViewModel<AnimeLibrarySettingsViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val cast = rememberAnimeCastController()

    val libraryPreferences = context.appGraph.libraryPreferences
    val updateRestrictions by libraryPreferences.autoUpdateMangaRestrictions.collectAsState()
    val manualUpdateChecksEverything by libraryPreferences.manualUpdateIgnoresReleasePeriod.collectAsState()

    var lastUpdatedCategory by remember { mutableStateOf<Category?>(null) }

    fun startUpdate(category: Category?, checkEveryEntry: Boolean): Boolean {
        lastUpdatedCategory = category
        // SY -->
        val started = AnimeLibraryUpdateJob.startNow(
            context = context,
            category = if (state.groupType == AnimeLibraryGroup.BY_DEFAULT) category else null,
            group = state.groupType,
            groupExtra = when (state.groupType) {
                AnimeLibraryGroup.BY_DEFAULT -> null

                AnimeLibraryGroup.BY_SOURCE, AnimeLibraryGroup.BY_TRACK_STATUS,
                AnimeLibraryGroup.BY_TAG,
                -> category?.id?.toString()

                AnimeLibraryGroup.BY_STATUS -> category?.id?.minus(1)?.toString()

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

    NothingDueSnackbarEffect(LibraryUpdateKind.ANIME, snackbarHostState) {
        startUpdate(lastUpdatedCategory, checkEveryEntry = true)
    }

    // SY -->
    @Composable
    override fun isEnabled(): Boolean {
        val scope = rememberCoroutineScope()
        return remember {
            uy.kohesive.injekt.Injekt.get<eu.kanade.domain.ui.UiPreferences>().showNavAnime.asState(scope)
        }.value
    }
    // SY <--

    @Composable
    override fun Content() {
        AnimeLibraryScreen()
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    fun AnimeLibraryScreen(
        mediaSwitcher: (@Composable () -> Unit)? = null,
    ) {
        val navigator = LocalNavigator.currentOrThrow
        val context = LocalContext.current
        val scope = rememberCoroutineScope()
        val haptic = LocalHapticFeedback.current

        val viewModel = metroViewModel<AnimeLibraryViewModel>()
        val settingsViewModel = metroViewModel<AnimeLibrarySettingsViewModel>()
        var librarySettingsPage by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableIntStateOf(0) }
        val state by viewModel.state.collectAsStateWithLifecycle()

        val snackbarHostState = remember { SnackbarHostState() }

        val onClickRefresh: (Category?) -> Boolean = { category ->
            // SY -->
            val started = AnimeLibraryUpdateJob.startNow(
                context = context,
                category = if (state.groupType == AnimeLibraryGroup.BY_DEFAULT) category else null,
                group = state.groupType,
                groupExtra = when (state.groupType) {
                    AnimeLibraryGroup.BY_DEFAULT -> null

                    AnimeLibraryGroup.BY_SOURCE, AnimeLibraryGroup.BY_TRACK_STATUS,
                    AnimeLibraryGroup.BY_TAG,
                    -> category?.id?.toString()

                    AnimeLibraryGroup.BY_STATUS -> category?.id?.minus(1)?.toString()

                    else -> null
                },
            )
            // SY <--
            scope.launch {
                val msgRes = if (started) MR.strings.updating_category else MR.strings.update_already_running
                snackbarHostState.showSnackbar(context.stringResource(msgRes))
            }
        }
    }

    val defaultTitle = stringResource(AYMR.strings.label_anime_library)

    Scaffold(
        topBar = { scrollBehavior ->
            val title = state.getToolbarTitle(
                defaultTitle = defaultTitle,
                defaultCategoryTitle = stringResource(MR.strings.label_default),
                page = viewModel.activeCategoryIndex,
            )
        }

        val defaultTitle = stringResource(AYMR.strings.label_anime_library)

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
                                    val randomItem = viewModel.getRandomAnimelibItemForCurrentCategory()
                                    if (randomItem != null) {
                                        navigator.push(AnimeScreen(randomItem.libraryAnime.anime.id))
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
                        mediaSwitcher = mediaSwitcher,
                        isUngrouped = state.groupType == AnimeLibraryGroup.UNGROUPED,
                    )
            },
            bottomBar = {
                LibraryBottomActionMenu(
                    visible = state.selectionMode,
                    onChangeCategoryClicked = viewModel::openChangeCategoryDialog,
                    onMarkAsViewedClicked = { viewModel.markSeenSelection(true) },
                    onMarkAsUnviewedClicked = { viewModel.markSeenSelection(false) },
                    onDownloadClicked = viewModel::runDownloadActionSelection
                        .takeIf { state.selection.fastAll { !it.anime.isLocal() } },
                    onDeleteClicked = viewModel::openDeleteAnimeDialog,
                    onRemoveFromLibraryClicked = {
                        val selected = state.selection.map { it.anime }.distinctBy { it.id }
                        scope.launch {
                            val removed = viewModel.removeFromLibrary(selected)
                            viewModel.clearSelection()
                            if (removed.isNotEmpty()) {
                                val result = snackbarHostState.showSnackbar(
                                    message = "Removed ${removed.size} anime from Library",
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
                        val selection = state.selection.map { it.anime.id }
                        navigator.push(AnimeMigrationConfigScreen(selection))
                    },
                    onClickResetInfo = viewModel::resetInfo.takeIf { state.showResetInfo },
                    isManga = false,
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
                        actions = persistentListOf(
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
                    AnimeLibraryContent(
                        categories = state.categories,
                        searchQuery = state.searchQuery,
                        selection = state.selection,
                        contentPadding = contentPadding,
                        currentPage = { viewModel.activeCategoryIndex },
                        hasActiveFilters = state.hasActiveFilters,
                        showPageTabs = state.showCategoryTabs || !state.searchQuery.isNullOrEmpty(),
                        onChangeCurrentPage = { viewModel.activeCategoryIndex = it },
                        onReorderCategory = viewModel::reorderCategories,
                        canReorderCategories = state.groupType == AnimeLibraryGroup.BY_DEFAULT,
                        onAnimeClicked = { navigator.push(AnimeScreen(it)) },
                        onContinueWatchingClicked = { it: LibraryAnime ->
                            scope.launchIO {
                                val episode = viewModel.getNextUnseenEpisode(it.anime)
                                if (episode != null) openEpisode(episode)
                            }
                            Unit
                        }.takeIf { state.showAnimeContinueButton },
                        onToggleSelection = viewModel::toggleSelection,
                        onToggleRangeSelection = {
                            viewModel.toggleRangeSelection(it)
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        },
                        onRefresh = onClickRefresh,
                        onGlobalSearchClicked = {
                            navigator.push(
                                GlobalAnimeSearchScreen(viewModel.state.value.searchQuery ?: ""),
                            )
                        },
                        getNumberOfAnimeForCategory = { state.getAnimeCountForCategory(it) },
                        getDisplayMode = { viewModel.getDisplayMode() },
                        getColumnsForOrientation = {
                            viewModel.getColumnsPreferenceForCurrentOrientation(
                                it,
                            )
                        },
                        getAnimeLibraryForPage = { state.getAnimelibItemsByPage(it) },
                        isTopBarsVisible = true,
                    )
                }
            }
        }

        val onDismissRequest = viewModel::closeDialog
        when (val dialog = state.dialog) {
            is AnimeLibraryViewModel.Dialog.SettingsSheet -> run {
                val category = state.categories.getOrNull(viewModel.activeCategoryIndex)
                AnimeLibrarySettingsDialog(
                    onDismissRequest = onDismissRequest,
                    initialPage = librarySettingsPage,
                    screenModel = settingsViewModel,
                    category = category,
                    // SY -->
                    hasCategories = state.categories.fastAny { !it.isSystemCategory },
                    // SY <--
                )
            }

            is AnimeLibraryViewModel.Dialog.ChangeCategory -> {
                ChangeCategoryDialog(
                    initialSelection = dialog.initialSelection,
                    onDismissRequest = onDismissRequest,
                    onEditCategories = {
                        viewModel.clearSelection()
                        navigator.push(CategoriesTab)
                    },
                    onRefresh = onClickRefresh,
                    onGlobalSearchClicked = {
                        navigator.push(
                            GlobalAnimeSearchRoute(viewModel.state.value.searchQuery ?: ""),
                        )
                    },
                )
            }

            is AnimeLibraryViewModel.Dialog.DeleteAnime -> {
                DeleteLibraryEntryDialog(
                    containsLocalEntry = dialog.anime.any(Anime::isLocal),
                    onDismissRequest = onDismissRequest,
                    onConfirm = { deleteAnime, deleteEpisode ->
                        viewModel.removeAnimes(dialog.anime, deleteAnime, deleteEpisode)
                        if (deleteAnime || deleteEpisode) {
                            val count = dialog.anime.size
                            eu.kanade.presentation.util.DataLossToast.show(
                                context,
                                "Removed $count anime entr${if (count == 1) "y" else "ies"} / downloads",
                            )
                        }
                        viewModel.clearSelection()
                    },
                ) { state.getAnimelibItemsByPage(it) }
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

    AnimeCastDialogs(cast)

    val onDismissRequest = viewModel::closeDialog
    when (val dialog = state.dialog) {
        is AnimeLibraryViewModel.Dialog.SettingsSheet -> run {
            val category = state.categories.getOrNull(viewModel.activeCategoryIndex)
            AnimeLibrarySettingsDialog(
                onDismissRequest = onDismissRequest,
                screenModel = settingsViewModel,
                category = category,
                // SY -->
                hasCategories = state.categories.fastAny { !it.isSystemCategory },
                // SY <--
            )
        }

        is AnimeLibraryViewModel.Dialog.ChangeCategory -> {
            ChangeCategoryDialog(
                initialSelection = dialog.initialSelection,
                onDismissRequest = onDismissRequest,
                onEditCategories = {
                    viewModel.clearSelection()
                    navigator.push(CategoryRoute)
                },
                onConfirm = { include, exclude ->
                    viewModel.clearSelection()
                    viewModel.setAnimeCategories(dialog.anime, include, exclude)
                },
            )
        }

        is AnimeLibraryViewModel.Dialog.DeleteAnime -> {
            DeleteLibraryEntryDialog(
                containsLocalEntry = dialog.anime.any(Anime::isLocal),
                onDismissRequest = onDismissRequest,
                onConfirm = { deleteAnime, deleteEpisode ->
                    viewModel.removeAnimes(dialog.anime, deleteAnime, deleteEpisode)
                    viewModel.clearSelection()
                },
                isManga = false,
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

    ResultEffect<AnimeLibrarySearchEvent> {
        viewModel.search(it.query)
    }

    ResultEffect<Unit>(resultKey = TopLevelRoute.AnimeLibrary.reselectEventKey) {
        viewModel.showSettingsDialog()
    }
}

data class AnimeLibrarySearchEvent(val query: String)
