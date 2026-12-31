package eu.kanade.tachiyomi.ui.download

import tachiyomi.presentation.core.components.AppIconButton
import androidx.compose.material.icons.outlined.Delete

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import tachiyomi.presentation.core.components.material.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.ui.text.font.FontWeight
import android.os.Environment
import eu.kanade.tachiyomi.util.storage.DiskUtil
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.graphics.res.animatedVectorResource
import androidx.compose.animation.graphics.res.rememberAnimatedVectorPainter
import androidx.compose.animation.graphics.vector.AnimatedImageVector
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Tv
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.TextButton
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cafe.adriel.voyager.core.model.rememberScreenModel
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import cafe.adriel.voyager.navigator.tab.LocalTabNavigator
import cafe.adriel.voyager.navigator.tab.TabOptions
import dev.zacsweers.metrox.viewmodel.metroViewModel
import eu.kanade.presentation.components.AppBar
import eu.kanade.presentation.components.AppBarActions
import eu.kanade.presentation.components.PillTab
import eu.kanade.presentation.components.PillTabRow
import eu.kanade.presentation.design.DS
import eu.kanade.presentation.components.DropdownMenu
import eu.kanade.presentation.components.NestedMenuItem
import eu.kanade.presentation.util.Tab
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.ui.download.library.DownloadedTitlesScreen
import eu.kanade.tachiyomi.ui.download.anime.AnimeDownloadQueueViewModel
import eu.kanade.tachiyomi.ui.download.anime.animeDownloadTab
import eu.kanade.tachiyomi.ui.download.manga.MangaDownloadQueueViewModel
import eu.kanade.tachiyomi.ui.download.manga.mangaDownloadTab
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.launch
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.Pill
import tachiyomi.presentation.core.components.material.Scaffold
import tachiyomi.presentation.core.components.material.TabText
import tachiyomi.presentation.core.i18n.pluralStringResource
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.collectAsState
import mihon.app.di.appGraph
import tachiyomi.domain.download.service.DownloadPreferences
import tachiyomi.domain.download.service.DownloadQueueSort

data object DownloadsTab : Tab {

    override val options: TabOptions
        @Composable
        get() {
            val isSelected = LocalTabNavigator.current.current.key == key
            val image = AnimatedImageVector.animatedVectorResource(R.drawable.anim_history_enter)
            return TabOptions(
                index = 6u,
                title = stringResource(MR.strings.label_download_queue),
                icon = rememberAnimatedVectorPainter(image, isSelected),
            )
        }

    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val context = LocalContext.current
        val downloadPreferences = remember { context.appGraph.downloadPreferences }
        var showDownloadSettings by rememberSaveable { mutableStateOf(false) }
        var libraryMode by rememberSaveable { mutableStateOf(false) }
        if (showDownloadSettings) {
            DownloadQueueSettingsDialog(downloadPreferences) { showDownloadSettings = false }
        }
        val scope = rememberCoroutineScope()
        val animeScreenModel = metroViewModel<AnimeDownloadQueueViewModel>()
        val mangaScreenModel = metroViewModel<MangaDownloadQueueViewModel>()
        val animeDownloadList by animeScreenModel.composeState.collectAsStateWithLifecycle()
        val mangaDownloadList by mangaScreenModel.composeState.collectAsStateWithLifecycle()
        val animeDownloadCount by remember {
            derivedStateOf { animeDownloadList.sumOf { it.downloads.size } }
        }
        val mangaDownloadCount by remember {
            derivedStateOf { mangaDownloadList.sumOf { it.downloads.size } }
        }
        val animeIsRunning by animeScreenModel.isDownloaderRunning.collectAsStateWithLifecycle()
        val mangaIsRunning by mangaScreenModel.isDownloaderRunning.collectAsStateWithLifecycle()

        val state = rememberPagerState { 2 }
        val snackbarHostState = remember { SnackbarHostState() }

        val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior(rememberTopAppBarState())
        var fabExpanded by remember { mutableStateOf(true) }
        val nestedScrollConnection = remember {
            // All this lines just for fab state :/
            object : NestedScrollConnection {
                override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                    fabExpanded = available.y >= 0
                    return scrollBehavior.nestedScrollConnection.onPreScroll(available, source)
                }

                override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                    return scrollBehavior.nestedScrollConnection.onPostScroll(consumed, available, source)
                }

                override suspend fun onPreFling(available: Velocity): Velocity {
                    return scrollBehavior.nestedScrollConnection.onPreFling(available)
                }

                override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                    return scrollBehavior.nestedScrollConnection.onPostFling(consumed, available)
                }
            }
        }

        val animeSelected by animeScreenModel.selectedItems.collectAsStateWithLifecycle()
        val mangaSelected by mangaScreenModel.selectedItems.collectAsStateWithLifecycle()

        val actionModeCounter = when (state.currentPage) {
            0 -> animeSelected.size
            1 -> mangaSelected.size
            else -> 0
        }

        val onCancelActionMode = {
            when (state.currentPage) {
                0 -> animeScreenModel.clearSelection()
                1 -> mangaScreenModel.clearSelection()
            }
        }

        Scaffold(
            topBar = {
                AppBar(
                    isActionMode = actionModeCounter > 0,
                    onCancelActionMode = onCancelActionMode,
                    titleContent = {
                        if (actionModeCounter > 0) {
                            eu.kanade.presentation.components.AppBarTitle(title = "", count = actionModeCounter)
                        } else {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = stringResource(MR.strings.label_download_queue),
                                    maxLines = 1,
                                    modifier = Modifier.weight(1f, false),
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (animeDownloadCount > 0) {
                                    val pillAlpha = if (isSystemInDarkTheme()) 0.12f else 0.08f
                                    Pill(
                                        text = "$animeDownloadCount",
                                        modifier = Modifier.padding(start = 4.dp),
                                        color = MaterialTheme.colorScheme.onBackground
                                            .copy(alpha = pillAlpha),
                                        fontSize = 14.sp,
                                    )
                                }
                            }
                        }
                    },
                    navigateUp = navigator::pop,
                    actions = {
                        if (actionModeCounter > 0) {
                            AppIconButton(onClick = {
                                when (state.currentPage) {
                                    0 -> animeScreenModel.startSelected()
                                    1 -> mangaScreenModel.startSelected()
                                }
                            }) {
                                androidx.compose.material3.Icon(
                                    imageVector = androidx.compose.material.icons.Icons.Filled.PlayArrow,
                                    contentDescription = stringResource(MR.strings.action_start)
                                )
                            }
                            AppIconButton(onClick = {
                                when (state.currentPage) {
                                    0 -> animeScreenModel.pauseSelected()
                                    1 -> mangaScreenModel.pauseSelected()
                                }
                            }) {
                                androidx.compose.material3.Icon(
                                    imageVector = androidx.compose.material.icons.Icons.Outlined.Pause,
                                    contentDescription = stringResource(MR.strings.action_pause)
                                )
                            }
                            AppIconButton(onClick = {
                                when (state.currentPage) {
                                    0 -> animeScreenModel.deleteSelected()
                                    1 -> mangaScreenModel.deleteSelected()
                                }
                            }) {
                                androidx.compose.material3.Icon(
                                    imageVector = androidx.compose.material.icons.Icons.Outlined.Delete,
                                    contentDescription = stringResource(MR.strings.action_delete)
                                )
                            }
                        } else if (libraryMode) {
                            AppBarActions(
                                persistentListOf(
                                    AppBar.OverflowAction(
                                        title = stringResource(MR.strings.download_settings),
                                        onClick = { showDownloadSettings = true },
                                    ),
                                ),
                            )
                        } else {
                            when (state.currentPage) {
                                0 -> AnimeActions(animeScreenModel, animeDownloadList, downloadPreferences, onSettingsClick = { showDownloadSettings = true }, onOpenLibrary = { libraryMode = true })
                                1 -> MangaActions(mangaScreenModel, mangaDownloadList, downloadPreferences, onSettingsClick = { showDownloadSettings = true }, onOpenLibrary = { libraryMode = true })
                            }
                        }
                    },
                    scrollBehavior = scrollBehavior,
                )
            },
            floatingActionButton = {
                AnimatedVisibility(
                    visible = !libraryMode && when (state.currentPage) {
                        0 -> animeDownloadList.isNotEmpty()
                        1 -> mangaDownloadList.isNotEmpty()
                        else -> false
                    },
                    enter = fadeIn(),
                    exit = fadeOut(),
                ) {
                    ExtendedFloatingActionButton(
                        text = {
                            val id = when (state.currentPage) {
                                0 -> if (animeIsRunning) {
                                    AYMR.strings.action_stop
                                } else {
                                    AYMR.strings.action_continue
                                }

                                1 -> if (mangaIsRunning) {
                                    MR.strings.action_pause
                                } else {
                                    MR.strings.action_resume
                                }

                                else -> MR.strings.action_pause
                            }
                            Text(text = stringResource(id))
                        },
                        icon = {
                            val icon = when (state.currentPage) {
                                0 -> if (animeIsRunning) {
                                    Icons.Outlined.Pause
                                } else {
                                    Icons.Filled.PlayArrow
                                }

                                1 -> if (mangaIsRunning) {
                                    Icons.Outlined.Pause
                                } else {
                                    Icons.Filled.PlayArrow
                                }

                                else -> Icons.Outlined.Pause
                            }
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                            )
                        },
                        onClick = {
                            when (state.currentPage) {
                                0 -> if (animeIsRunning) {
                                    animeScreenModel.pauseDownloads()
                                } else {
                                    animeScreenModel.startDownloads()
                                }

                                1 -> if (mangaIsRunning) {
                                    mangaScreenModel.pauseDownloads()
                                } else {
                                    mangaScreenModel.startDownloads()
                                }
                            }
                        },
                        expanded = fabExpanded,
                    )
                }
            },
        ) { contentPadding ->
            Column(
                modifier = Modifier.padding(
                    top = contentPadding.calculateTopPadding(),
                    start = contentPadding.calculateStartPadding(LocalLayoutDirection.current),
                    end = contentPadding.calculateEndPadding(LocalLayoutDirection.current),
                ),
            ) {
                var freeSpace by remember { mutableStateOf(getFreeStorageSpace()) }
                val lifecycleOwner = LocalLifecycleOwner.current
                DisposableEffect(lifecycleOwner) {
                    val observer = LifecycleEventObserver { _, event ->
                        if (event == Lifecycle.Event.ON_RESUME) freeSpace = getFreeStorageSpace()
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
                }
                LaunchedEffect(animeDownloadCount, mangaDownloadCount) {
                    freeSpace = getFreeStorageSpace()
                }
                val totalCount = animeDownloadCount + mangaDownloadCount
                val runningCount = listOf(animeIsRunning, mangaIsRunning).count { it }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(stringResource(TLMR.strings.download_queue_active_downloads).uppercase(), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(pluralStringResource(TLMR.plurals.download_queue_items, totalCount, totalCount), fontSize = 21.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface)
                        Text(
                            if (totalCount == 0) stringResource(TLMR.strings.download_queue_no_active_downloads)
                            else if (runningCount == 0) stringResource(TLMR.strings.download_queue_idle)
                            else pluralStringResource(TLMR.plurals.download_queue_queues_running, runningCount, runningCount),
                            fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                        Text(stringResource(TLMR.strings.download_queue_device_storage).uppercase(), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(freeSpace ?: stringResource(TLMR.strings.download_queue_free_space_unknown), fontSize = 21.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface)
                        Text(stringResource(TLMR.strings.download_queue_free_storage), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                if (!libraryMode) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    FilledTonalButton(
                        onClick = {
                            if (animeIsRunning || mangaIsRunning) {
                                animeScreenModel.pauseDownloads()
                                mangaScreenModel.pauseDownloads()
                            } else {
                                animeScreenModel.startDownloads()
                                mangaScreenModel.startDownloads()
                            }
                        },
                        enabled = totalCount > 0,
                        shape = DS.radiusMedium,
                        modifier = Modifier.weight(1f).height(48.dp),
                    ) {
                        Icon(if (animeIsRunning || mangaIsRunning) Icons.Outlined.Pause else Icons.Filled.PlayArrow, contentDescription = null)
                        Text(if (animeIsRunning || mangaIsRunning) stringResource(TLMR.strings.download_queue_pause_all) else stringResource(TLMR.strings.download_queue_resume_all), modifier = Modifier.padding(start = 6.dp))
                    }
                    var showClearQueueDialog by remember { mutableStateOf(false) }
                    OutlinedButton(
                        onClick = { showClearQueueDialog = true },
                        enabled = totalCount > 0,
                        shape = DS.radiusMedium,
                        modifier = Modifier.weight(1f).height(48.dp),
                    ) {
                        Icon(Icons.Outlined.Delete, contentDescription = null)
                        Text(stringResource(TLMR.strings.download_queue_clear_queue), modifier = Modifier.padding(start = 6.dp))
                    }
                    if (showClearQueueDialog) {
                        androidx.compose.material3.AlertDialog(
                            onDismissRequest = { showClearQueueDialog = false },
                            title = { Text(stringResource(TLMR.strings.download_queue_clear_queue_title)) },
                            text = { Text(stringResource(TLMR.strings.download_queue_clear_queue_message)) },
                            confirmButton = {
                                androidx.compose.material3.TextButton(onClick = {
                                    animeScreenModel.clearQueue()
                                    mangaScreenModel.clearQueue()
                                    showClearQueueDialog = false
                                }) { Text(stringResource(TLMR.strings.download_queue_clear_queue)) }
                            },
                            dismissButton = {
                                androidx.compose.material3.TextButton(onClick = { showClearQueueDialog = false }) { Text(stringResource(MR.strings.action_cancel)) }
                            },
                        )
                    }
                }
                }

                // One left-aligned tab row replaces the two stacked centered pill tracks.
                PillTabRow(
                    tabs = listOf(
                        PillTab(
                            label = stringResource(AYMR.strings.label_anime),
                            badgeCount = animeDownloadCount,
                        ),
                        PillTab(
                            label = stringResource(AYMR.strings.manga),
                            badgeCount = mangaDownloadCount,
                        ),
                        PillTab(label = stringResource(MR.strings.label_library)),
                    ),
                    selectedIndex = if (libraryMode) 2 else state.currentPage,
                    onSelect = { index ->
                        when (index) {
                            0 -> {
                                libraryMode = false
                                scope.launch { state.animateScrollToPage(0) }
                            }
                            1 -> {
                                libraryMode = false
                                scope.launch { state.animateScrollToPage(1) }
                            }
                            else -> libraryMode = true
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 0.dp, bottom = 4.dp),
                )

                if (libraryMode) {
                    DownloadedTitlesScreen(
                        initialAnime = state.currentPage == 0,
                        embeddedAnime = state.currentPage == 0,
                    )
                } else {
                    HorizontalPager(
                        modifier = Modifier.fillMaxSize(),
                        state = state,
                        verticalAlignment = Alignment.Top,
                        pageNestedScrollConnection = nestedScrollConnection,
                    ) { page ->
                        when (page) {
                            0 -> animeDownloadTab(
                                nestedScrollConnection,
                            ).content(
                                PaddingValues(bottom = contentPadding.calculateBottomPadding()),
                                snackbarHostState,
                            )

                            1 -> mangaDownloadTab(
                                nestedScrollConnection,
                            ).content(
                                PaddingValues(bottom = contentPadding.calculateBottomPadding()),
                                snackbarHostState,
                            )
                        }
                    }
                }
            }
        }
    }

    @Composable
    private fun AnimeActions(
        animeScreenModel: AnimeDownloadQueueViewModel,
        animeDownloadList: List<DownloadQueueSection>,
        downloadPreferences: DownloadPreferences,
        onSettingsClick: () -> Unit,
        onOpenLibrary: () -> Unit,
    ) {
        val sort by downloadPreferences.downloadQueueSort.collectAsState()
        val selectedSort = DownloadQueueSort.values().firstOrNull { it.name == sort }
            ?: DownloadQueueSort.ADDED_TIME
        val selectedSortLabel = stringResource(
            when (selectedSort) {
                DownloadQueueSort.ADDED_TIME -> MR.strings.download_sort_added_time
                DownloadQueueSort.TITLE -> MR.strings.download_sort_title
                DownloadQueueSort.SIZE -> MR.strings.download_sort_size
                DownloadQueueSort.PROGRESS -> MR.strings.download_sort_progress
            },
        )
        if (animeDownloadList.isNotEmpty()) {
            var sortExpanded by remember { mutableStateOf(false) }
            val onDismissRequest = { sortExpanded = false }
            DropdownMenu(
                expanded = sortExpanded,
                onDismissRequest = onDismissRequest,
            ) {
                NestedMenuItem(
                    text = {
                        Text(
                            text = stringResource(MR.strings.download_sort_queue) + " · " + selectedSortLabel,
                        )
                    },
                    children = { closeMenu ->
                        DropdownMenuItem(
                            text = { Text(stringResource(MR.strings.download_sort_added_time)) },
                            onClick = {
                                downloadPreferences.downloadQueueSort.set(DownloadQueueSort.ADDED_TIME.name)
                                closeMenu()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(MR.strings.download_sort_title)) },
                            onClick = {
                                downloadPreferences.downloadQueueSort.set(DownloadQueueSort.TITLE.name)
                                closeMenu()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(MR.strings.download_sort_size)) },
                            onClick = {
                                downloadPreferences.downloadQueueSort.set(DownloadQueueSort.SIZE.name)
                                closeMenu()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(MR.strings.download_sort_progress)) },
                            onClick = {
                                downloadPreferences.downloadQueueSort.set(DownloadQueueSort.PROGRESS.name)
                                closeMenu()
                            },
                        )
                    },
                )
            }

            AppBarActions(
                persistentListOf(
                    AppBar.Action(
                        title = stringResource(MR.strings.action_sort),
                        icon = Icons.AutoMirrored.Outlined.Sort,
                        onClick = { sortExpanded = true },
                    ),
                    AppBar.OverflowAction(
                        title = stringResource(MR.strings.download_sort_queue),
                        onClick = { sortExpanded = true },
                    ),
                    AppBar.OverflowAction(
                        title = stringResource(TLMR.strings.download_queue_downloads_library),
                        onClick = onOpenLibrary,
                    ),
                    AppBar.OverflowAction(
                        title = stringResource(MR.strings.download_settings),
                        onClick = onSettingsClick,
                    ),
                    AppBar.OverflowAction(
                        title = stringResource(MR.strings.action_cancel_all),
                        onClick = { animeScreenModel.clearQueue() },
                    ),
                    AppBar.OverflowAction(
                        title = stringResource(TLMR.strings.download_queue_clear_completed),
                        onClick = { animeScreenModel.clearCompletedDownloads() },
                    ),
                    AppBar.OverflowAction(
                        title = stringResource(TLMR.strings.download_queue_clear_errors),
                        onClick = { animeScreenModel.clearErrorDownloads() },
                    ),
                ),
            )
        } else {
            AppBarActions(persistentListOf(AppBar.OverflowAction(title = stringResource(TLMR.strings.download_queue_downloads_library), onClick = onOpenLibrary), AppBar.OverflowAction(title = stringResource(MR.strings.download_settings), onClick = onSettingsClick)))
        }
    }

    @Composable
    private fun MangaActions(
        mangaScreenModel: MangaDownloadQueueViewModel,
        mangaDownloadList: List<DownloadQueueSection>,
        downloadPreferences: DownloadPreferences,
        onSettingsClick: () -> Unit,
        onOpenLibrary: () -> Unit,
    ) {
        val sort by downloadPreferences.downloadQueueSort.collectAsState()
        val selectedSort = DownloadQueueSort.values().firstOrNull { it.name == sort }
            ?: DownloadQueueSort.ADDED_TIME
        val selectedSortLabel = stringResource(
            when (selectedSort) {
                DownloadQueueSort.ADDED_TIME -> MR.strings.download_sort_added_time
                DownloadQueueSort.TITLE -> MR.strings.download_sort_title
                DownloadQueueSort.SIZE -> MR.strings.download_sort_size
                DownloadQueueSort.PROGRESS -> MR.strings.download_sort_progress
            },
        )
        if (mangaDownloadList.isNotEmpty()) {
            var sortExpanded by remember { mutableStateOf(false) }
            val onDismissRequest = { sortExpanded = false }
            DropdownMenu(
                expanded = sortExpanded,
                onDismissRequest = onDismissRequest,
            ) {
                NestedMenuItem(
                    text = {
                        Text(
                            text = stringResource(MR.strings.download_sort_queue) + " · " + selectedSortLabel,
                        )
                    },
                    children = { closeMenu ->
                        DropdownMenuItem(
                            text = { Text(stringResource(MR.strings.download_sort_added_time)) },
                            onClick = {
                                downloadPreferences.downloadQueueSort.set(DownloadQueueSort.ADDED_TIME.name)
                                closeMenu()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(MR.strings.download_sort_title)) },
                            onClick = {
                                downloadPreferences.downloadQueueSort.set(DownloadQueueSort.TITLE.name)
                                closeMenu()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(MR.strings.download_sort_size)) },
                            onClick = {
                                downloadPreferences.downloadQueueSort.set(DownloadQueueSort.SIZE.name)
                                closeMenu()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(MR.strings.download_sort_progress)) },
                            onClick = {
                                downloadPreferences.downloadQueueSort.set(DownloadQueueSort.PROGRESS.name)
                                closeMenu()
                            },
                        )
                    },
                )
            }

            AppBarActions(
                persistentListOf(
                    AppBar.Action(
                        title = stringResource(MR.strings.action_sort),
                        icon = Icons.AutoMirrored.Outlined.Sort,
                        onClick = { sortExpanded = true },
                    ),
                    AppBar.OverflowAction(
                        title = stringResource(MR.strings.download_sort_queue),
                        onClick = { sortExpanded = true },
                    ),
                    AppBar.OverflowAction(
                        title = stringResource(TLMR.strings.download_queue_downloads_library),
                        onClick = onOpenLibrary,
                    ),
                    AppBar.OverflowAction(
                        title = stringResource(MR.strings.download_settings),
                        onClick = onSettingsClick,
                    ),
                    AppBar.OverflowAction(
                        title = stringResource(MR.strings.action_cancel_all),
                        onClick = { mangaScreenModel.clearQueue() },
                    ),
                    AppBar.OverflowAction(
                        title = stringResource(TLMR.strings.download_queue_clear_completed),
                        onClick = { mangaScreenModel.clearCompletedDownloads() },
                    ),
                    AppBar.OverflowAction(
                        title = stringResource(TLMR.strings.download_queue_clear_errors),
                        onClick = { mangaScreenModel.clearErrorDownloads() },
                    ),
                ),
            )
        } else {
            AppBarActions(persistentListOf(AppBar.OverflowAction(title = stringResource(TLMR.strings.download_queue_downloads_library), onClick = onOpenLibrary), AppBar.OverflowAction(title = stringResource(MR.strings.download_settings), onClick = onSettingsClick)))
        }
    }

    private fun getFreeStorageSpace(): String? {
        return try {
            val dir = Environment.getExternalStorageDirectory()
            val bytes = DiskUtil.getAvailableStorageSpace(dir)
            String.format(java.util.Locale.US, "%.1f GB", bytes / (1024.0 * 1024.0 * 1024.0))
        } catch (e: Exception) {
            null
        }
    }
}



@Composable
private fun DownloadQueueSettingsDialog(preferences: DownloadPreferences, onDismissRequest: () -> Unit) {
    var concurrent by remember { mutableIntStateOf(preferences.numberOfDownloads.get().coerceIn(1, 5)) }
    var speedLimit by remember { mutableIntStateOf(preferences.downloadSpeedLimit.get().coerceIn(0, 2048)) }
    var wifiOnly by remember { mutableStateOf(preferences.downloadOnlyOverWifi.get()) }
    var autoDelete by remember { mutableStateOf(preferences.removeAfterMarkedAsRead.get()) }
    var retryCount by remember { mutableIntStateOf(preferences.downloadRetryCount.get().coerceIn(0, 5)) }
    var notifications by remember { mutableStateOf(preferences.downloadNotificationsEnabled.get()) }
    var multiThreadMp4 by remember { mutableStateOf(preferences.multiThreadMp4Download.get()) }
    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = { Text(stringResource(MR.strings.download_settings)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                QueueStepperRow(stringResource(AYMR.strings.pref_download_slots), concurrent, "1–5", { concurrent = (concurrent - 1).coerceAtLeast(1) }, { concurrent = (concurrent + 1).coerceAtMost(5) })
                Text(stringResource(AYMR.strings.download_speed_limit) + if (speedLimit == 0) " · " + stringResource(MR.strings.off) else " · $speedLimit KiB/s")
                Slider(value = speedLimit.toFloat(), onValueChange = { speedLimit = it.toInt() }, valueRange = 0f..2048f, steps = 31)
                QueueSwitchRow(stringResource(MR.strings.connected_to_wifi), wifiOnly) { wifiOnly = it }
                QueueSwitchRow(stringResource(AYMR.strings.pref_remove_after_marked_as_read), autoDelete) { autoDelete = it }
                QueueStepperRow(stringResource(MR.strings.pref_download_retry_count), retryCount, "0–5", { retryCount = (retryCount - 1).coerceAtLeast(0) }, { retryCount = (retryCount + 1).coerceAtMost(5) })
                QueueSwitchRow(stringResource(MR.strings.pref_download_notifications_enabled), notifications) { notifications = it }
                QueueSwitchRow(stringResource(MR.strings.pref_download_multi_thread_mp4), multiThreadMp4) { multiThreadMp4 = it }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                preferences.numberOfDownloads.set(concurrent)
                preferences.downloadSpeedLimit.set(speedLimit)
                preferences.downloadOnlyOverWifi.set(wifiOnly)
                preferences.removeAfterMarkedAsRead.set(autoDelete)
                preferences.downloadRetryCount.set(retryCount)
                preferences.downloadNotificationsEnabled.set(notifications)
                preferences.multiThreadMp4Download.set(multiThreadMp4)
                onDismissRequest()
            }) { Text(stringResource(MR.strings.action_save)) }
        },
        dismissButton = { TextButton(onClick = onDismissRequest) { Text(stringResource(MR.strings.action_cancel)) } },
    )
}

@Composable
private fun QueueStepperRow(title: String, value: Int, range: String, onDecrease: () -> Unit, onIncrease: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium)
            Text(range, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        AppIconButton(onClick = onDecrease) { Text("−") }
        Text(value.toString())
        AppIconButton(onClick = onIncrease) { Text("+") }
    }
}

@Composable
private fun QueueSwitchRow(title: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
        Text(title, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
