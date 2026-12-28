package eu.kanade.tachiyomi.ui.download
import androidx.compose.material.icons.outlined.Delete

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.LaunchedEffect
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.zacsweers.metrox.viewmodel.metroViewModel
import eu.kanade.presentation.components.AppBar
import eu.kanade.presentation.components.AppBarActions
import eu.kanade.presentation.components.DropdownMenu
import eu.kanade.presentation.components.NestedMenuItem
import eu.kanade.tachiyomi.ui.download.anime.AnimeDownloadQueueViewModel
import eu.kanade.tachiyomi.ui.download.anime.animeDownloadTab
import eu.kanade.tachiyomi.ui.download.manga.MangaDownloadQueueViewModel
import eu.kanade.tachiyomi.ui.download.manga.mangaDownloadTab
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.launch
import mihon.core.navigation.AnimeDownloadIssuesRoute
import mihon.core.navigation.LocalNavigator
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.Pill
import tachiyomi.presentation.core.components.material.Scaffold
import tachiyomi.presentation.core.components.material.TabText
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.collectAsState
import mihon.app.di.appGraph
import tachiyomi.domain.download.service.DownloadPreferences
import tachiyomi.domain.download.service.DownloadQueueSort

@Composable
fun DownloadsTab() {
    val navigator = LocalNavigator.current
    val scope = rememberCoroutineScope()
    val animeViewModel = metroViewModel<AnimeDownloadQueueViewModel>()
    val mangaScreenModel = metroViewModel<MangaDownloadQueueViewModel>()
    val animeDownloadList by animeViewModel.composeState.collectAsStateWithLifecycle()
    val mangaDownloadList by mangaScreenModel.composeState.collectAsStateWithLifecycle()
    val animeDownloadCount by remember {
        derivedStateOf { animeDownloadList.sumOf { it.downloads.size } }
    }
    val mangaDownloadCount by remember {
        derivedStateOf { mangaDownloadList.sumOf { it.downloads.size } }
    }

    val state = rememberPagerState { 2 }
    val snackbarHostState = remember { SnackbarHostState() }

    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val context = LocalContext.current
        val downloadPreferences = remember { context.appGraph.downloadPreferences }
        var showDownloadSettings by rememberSaveable { mutableStateOf(false) }
        if (showDownloadSettings) {
            DownloadQueueSettingsDialog(downloadPreferences) { showDownloadSettings = false }
        }
        val scope = rememberCoroutineScope()
        val animeScreenModel = metroViewModel<AnimeDownloadQueueViewModel>()
        val mangaScreenModel = metroViewModel<MangaDownloadQueueViewModel>()
        val animeDownloadList by animeScreenModel.state.collectAsStateWithLifecycle()
        val mangaDownloadList by mangaScreenModel.state.collectAsStateWithLifecycle()
        val animeDownloadCount by remember {
            derivedStateOf { animeDownloadList.sumOf { it.subItems.size } }
        }
        val mangaDownloadCount by remember {
            derivedStateOf { mangaDownloadList.sumOf { it.subItems.size } }
        }
        val animeIsRunning by animeScreenModel.isDownloaderRunning.collectAsStateWithLifecycle()
        val mangaIsRunning by mangaScreenModel.isDownloaderRunning.collectAsStateWithLifecycle()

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
                            androidx.compose.material3.IconButton(onClick = {
                                when (state.currentPage) {
                                    0 -> animeScreenModel.startSelected()
                                    1 -> mangaScreenModel.startSelected()
                                }
                            }) {
                                androidx.compose.material3.Icon(
                                    imageVector = androidx.compose.material.icons.Icons.Filled.PlayArrow,
                                    contentDescription = "Start"
                                )
                            }
                            androidx.compose.material3.IconButton(onClick = {
                                when (state.currentPage) {
                                    0 -> animeScreenModel.pauseSelected()
                                    1 -> mangaScreenModel.pauseSelected()
                                }
                            }) {
                                androidx.compose.material3.Icon(
                                    imageVector = androidx.compose.material.icons.Icons.Outlined.Pause,
                                    contentDescription = "Pause"
                                )
                            }
                            androidx.compose.material3.IconButton(onClick = {
                                when (state.currentPage) {
                                    0 -> animeScreenModel.deleteSelected()
                                    1 -> mangaScreenModel.deleteSelected()
                                }
                            }) {
                                androidx.compose.material3.Icon(
                                    imageVector = androidx.compose.material.icons.Icons.Outlined.Delete,
                                    contentDescription = "Delete"
                                )
                            }
                        } else {
                            when (state.currentPage) {
                                0 -> AnimeActions(animeScreenModel, animeDownloadList, downloadPreferences) { showDownloadSettings = true }
                                1 -> MangaActions(mangaScreenModel, mangaDownloadList, downloadPreferences) { showDownloadSettings = true }
                            }
                        }
                    },
                    scrollBehavior = scrollBehavior,
                )
            },
            floatingActionButton = {
                AnimatedVisibility(
                    visible = when (state.currentPage) {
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
                val freeSpace = remember { getFreeStorageSpace() }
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
                        Text("DOWNLOAD QUEUE", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("$totalCount items", fontSize = 21.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface)
                        Text("$runningCount of 2 queues running", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                        Text("DEVICE SPACE", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(freeSpace ?: "Unavailable", fontSize = 21.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface)
                        Text("Free storage", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    androidx.compose.material3.OutlinedButton(
                        onClick = {
                            if (animeIsRunning || mangaIsRunning) {
                                animeScreenModel.pauseDownloads()
                                mangaScreenModel.pauseDownloads()
                            } else {
                                animeScreenModel.startDownloads()
                                mangaScreenModel.startDownloads()
                            }
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(if (animeIsRunning || mangaIsRunning) Icons.Outlined.Pause else Icons.Filled.PlayArrow, contentDescription = null)
                        Text(if (animeIsRunning || mangaIsRunning) "Pause all" else "Resume all", modifier = Modifier.padding(start = 6.dp))
                    }
                    var showClearQueueDialog by remember { mutableStateOf(false) }
                    androidx.compose.material3.OutlinedButton(onClick = { showClearQueueDialog = true }) {
                        Icon(Icons.Outlined.Delete, contentDescription = null)
                        Text("Clear queue", modifier = Modifier.padding(start = 6.dp))
                    }
                    if (showClearQueueDialog) {
                        androidx.compose.material3.AlertDialog(
                            onDismissRequest = { showClearQueueDialog = false },
                            title = { Text("Clear download queue?") },
                            text = { Text("All queued anime and manga downloads will be removed.") },
                            confirmButton = {
                                androidx.compose.material3.TextButton(onClick = {
                                    animeScreenModel.clearQueue()
                                    mangaScreenModel.clearQueue()
                                    showClearQueueDialog = false
                                }) { Text("Clear") }
                            },
                            dismissButton = {
                                androidx.compose.material3.TextButton(onClick = { showClearQueueDialog = false }) { Text("Cancel") }
                            },
                        )
                    }
                }

                androidx.compose.foundation.layout.Box(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    eu.kanade.presentation.components.SegmentedPillSwitcher(
                        selectedIndex = state.currentPage,
                        options = listOf(
                            eu.kanade.presentation.components.SegmentedPillOption(
                                label = stringResource(AYMR.strings.label_anime),
                                icon = androidx.compose.material.icons.Icons.Outlined.Tv,
                                count = animeDownloadCount,
                            ),
                            eu.kanade.presentation.components.SegmentedPillOption(
                                label = stringResource(AYMR.strings.manga),
                                icon = androidx.compose.material.icons.Icons.Outlined.MenuBook,
                                count = mangaDownloadCount,
                            ),
                        ),
                        onSelect = { page -> scope.launch { state.animateScrollToPage(page) } },
                    )
                }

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
                },
                navigateUp = navigator::pop,
                actions = {
                    when (state.currentPage) {
                        0 -> AnimeActions(animeViewModel, animeDownloadList)
                        1 -> MangaActions(mangaScreenModel, mangaDownloadList)
                    }
                },
                scrollBehavior = scrollBehavior,
            )
        },
        floatingActionButton = {
            AnimatedVisibility(
                visible = when (state.currentPage) {
                    0 -> animeDownloadList.isNotEmpty()
                    1 -> mangaDownloadList.isNotEmpty()
                    else -> false
                },
                enter = fadeIn(),
                exit = fadeOut(),
            ) {
                val animeIsRunning by animeViewModel.isDownloaderRunning.collectAsStateWithLifecycle()
                val mangaIsRunning by mangaScreenModel.isDownloaderRunning.collectAsStateWithLifecycle()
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

                            else -> Icons.Filled.PlayArrow
                        }
                        Icon(imageVector = icon, contentDescription = null)
                    },
                    onClick = {
                        when (state.currentPage) {
                            0 -> if (animeIsRunning) {
                                animeViewModel.pauseDownloads()
                            } else {
                                animeViewModel.startDownloads()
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
            PrimaryTabRow(
                selectedTabIndex = state.currentPage,
                modifier = Modifier.zIndex(1f),
            ) {
                listOf(
                    Tab(
                        selected = state.currentPage == 0,
                        onClick = { scope.launch { state.animateScrollToPage(0) } },
                        text = {
                            TabText(
                                text = stringResource(AYMR.strings.label_anime),
                                badgeCount = animeDownloadCount,
                            )
                        },
                        unselectedContentColor = MaterialTheme.colorScheme.onSurface,
                    ),
                    Tab(
                        selected = state.currentPage == 1,
                        onClick = { scope.launch { state.animateScrollToPage(1) } },
                        text = {
                            TabText(
                                text = stringResource(AYMR.strings.manga),
                                badgeCount = mangaDownloadCount,
                            )
                        },
                        unselectedContentColor = MaterialTheme.colorScheme.onSurface,
                    ),
                )
            }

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

    @Composable
    private fun AnimeActions(
        animeScreenModel: AnimeDownloadQueueViewModel,
        animeDownloadList: List<AnimeDownloadHeaderItem>,
        downloadPreferences: DownloadPreferences,
        onSettingsClick: () -> Unit,
    ) {
        val sort by downloadPreferences.downloadQueueSort.collectAsState()
        LaunchedEffect(sort, animeDownloadList.size) {
            if (animeDownloadList.isNotEmpty()) when (sort) {
                DownloadQueueSort.ADDED_TIME.name -> animeScreenModel.reorderQueue({ it.download.episode.dateFetch })
                DownloadQueueSort.TITLE.name -> animeScreenModel.reorderQueue({ it.download.episode.name.lowercase() })
                DownloadQueueSort.PROGRESS.name -> animeScreenModel.reorderQueue({ it.download.progress })
                else -> Unit
            }
        }
        if (animeDownloadList.isNotEmpty()) {
            var sortExpanded by remember { mutableStateOf(false) }
            val onDismissRequest = { sortExpanded = false }
            DropdownMenu(
                expanded = sortExpanded,
                onDismissRequest = onDismissRequest,
            ) {
                NestedMenuItem(
                    text = { Text(text = stringResource(MR.strings.download_sort_queue)) },
                    children = { closeMenu ->
                        DropdownMenuItem(text = { Text(stringResource(MR.strings.download_sort_added_time)) }, onClick = { downloadPreferences.downloadQueueSort.set(DownloadQueueSort.ADDED_TIME.name); animeScreenModel.reorderQueue({ it.download.episode.dateFetch }); closeMenu() })
                        DropdownMenuItem(text = { Text(stringResource(MR.strings.download_sort_title)) }, onClick = { downloadPreferences.downloadQueueSort.set(DownloadQueueSort.TITLE.name); animeScreenModel.reorderQueue({ it.download.episode.name.lowercase() }); closeMenu() })
                        DropdownMenuItem(text = { Text(stringResource(MR.strings.download_sort_progress)) }, onClick = { downloadPreferences.downloadQueueSort.set(DownloadQueueSort.PROGRESS.name); animeScreenModel.reorderQueue({ it.download.progress }); closeMenu() })
                    },
                )
                NestedMenuItem(
                    text = { Text(text = stringResource(MR.strings.action_order_by_upload_date)) },
                    children = { closeMenu ->
                        DropdownMenuItem(
                            text = { Text(text = stringResource(MR.strings.action_newest)) },
                            onClick = {
                                animeScreenModel.reorderQueue(
                                    { it.download.episode.dateUpload },
                                    true,
                                )
                                closeMenu()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(text = stringResource(MR.strings.action_oldest)) },
                            onClick = {
                                animeScreenModel.reorderQueue(
                                    { it.download.episode.dateUpload },
                                    false,
                                )
                                closeMenu()
                            },
                        )
                    },
                )
                NestedMenuItem(
                    text = { Text(text = stringResource(AYMR.strings.action_order_by_episode_number)) },
                    children = { closeMenu ->
                        DropdownMenuItem(
                            text = { Text(text = stringResource(MR.strings.action_asc)) },
                            onClick = {
                                animeScreenModel.reorderQueue(
                                    { it.download.episode.episodeNumber },
                                    false,
                                )
                                closeMenu()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(text = stringResource(MR.strings.action_desc)) },
                            onClick = {
                                animeScreenModel.reorderQueue(
                                    { it.download.episode.episodeNumber },
                                    true,
                                )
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
                AppBar.OverflowAction(
                    title = stringResource(MR.strings.action_cancel_all),
                    onClick = { animeViewModel.clearQueue() },
                ),
                issuesAction,
            ),
        )
    }
}

@Composable
private fun MangaActions(
    mangaScreenModel: MangaDownloadQueueViewModel,
    mangaDownloadList: List<DownloadQueueSection>,
) {
    if (mangaDownloadList.isNotEmpty()) {
        var sortExpanded by remember { mutableStateOf(false) }
        val onDismissRequest = { sortExpanded = false }
        DropdownMenu(
            expanded = sortExpanded,
            onDismissRequest = onDismissRequest,
        ) {
            NestedMenuItem(
                text = { Text(text = stringResource(MR.strings.action_order_by_upload_date)) },
                children = { closeMenu ->
                    DropdownMenuItem(
                        text = { Text(text = stringResource(MR.strings.action_newest)) },
                        onClick = {
                            mangaScreenModel.reorderComposeQueue(
                                {
                                    it.chapter.let { c ->
                                        c.dateUploadOverride.takeIf { d -> d > 0 }
                                            ?: c.dateUpload
                                    }
                                },
                                true,
                            )
                            closeMenu()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(text = stringResource(MR.strings.action_oldest)) },
                        onClick = {
                            mangaScreenModel.reorderComposeQueue(
                                {
                                    it.chapter.let { c ->
                                        c.dateUploadOverride.takeIf { d -> d > 0 }
                                            ?: c.dateUpload
                                    }
                                },
                                false,
                            )
                            closeMenu()
                        },
                    )
                },
            )
        } else {
            AppBarActions(persistentListOf(AppBar.OverflowAction(title = stringResource(MR.strings.download_settings), onClick = onSettingsClick)))
        }

    @Composable
    private fun MangaActions(
        mangaScreenModel: MangaDownloadQueueViewModel,
        mangaDownloadList: List<MangaDownloadHeaderItem>,
        downloadPreferences: DownloadPreferences,
        onSettingsClick: () -> Unit,
    ) {
        val sort by downloadPreferences.downloadQueueSort.collectAsState()
        LaunchedEffect(sort, mangaDownloadList.size) {
            if (mangaDownloadList.isNotEmpty()) when (sort) {
                DownloadQueueSort.ADDED_TIME.name -> mangaScreenModel.reorderQueue({ it.download.chapter.dateFetch })
                DownloadQueueSort.TITLE.name -> mangaScreenModel.reorderQueue({ it.download.chapter.name.lowercase() })
                DownloadQueueSort.PROGRESS.name -> mangaScreenModel.reorderQueue({ it.download.progress })
                else -> Unit
            }
        }
        if (mangaDownloadList.isNotEmpty()) {
            var sortExpanded by remember { mutableStateOf(false) }
            val onDismissRequest = { sortExpanded = false }
            DropdownMenu(
                expanded = sortExpanded,
                onDismissRequest = onDismissRequest,
            ) {
                NestedMenuItem(
                    text = { Text(text = stringResource(MR.strings.download_sort_queue)) },
                    children = { closeMenu ->
                        DropdownMenuItem(text = { Text(stringResource(MR.strings.download_sort_added_time)) }, onClick = { downloadPreferences.downloadQueueSort.set(DownloadQueueSort.ADDED_TIME.name); mangaScreenModel.reorderQueue({ it.download.chapter.dateFetch }); closeMenu() })
                        DropdownMenuItem(text = { Text(stringResource(MR.strings.download_sort_title)) }, onClick = { downloadPreferences.downloadQueueSort.set(DownloadQueueSort.TITLE.name); mangaScreenModel.reorderQueue({ it.download.chapter.name.lowercase() }); closeMenu() })
                        DropdownMenuItem(text = { Text(stringResource(MR.strings.download_sort_progress)) }, onClick = { downloadPreferences.downloadQueueSort.set(DownloadQueueSort.PROGRESS.name); mangaScreenModel.reorderQueue({ it.download.progress }); closeMenu() })
                    },
                )
                NestedMenuItem(
                    text = { Text(text = stringResource(MR.strings.action_order_by_upload_date)) },
                    children = { closeMenu ->
                        DropdownMenuItem(
                            text = { Text(text = stringResource(MR.strings.action_newest)) },
                            onClick = {
                                mangaScreenModel.reorderQueue(
                                    {
                                        it.download.chapter.let { c ->
                                            c.dateUploadOverride.takeIf { d -> d > 0 }
                                                ?: c.dateUpload
                                        }
                                    },
                                    true,
                                )
                                closeMenu()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(text = stringResource(MR.strings.action_oldest)) },
                            onClick = {
                                mangaScreenModel.reorderQueue(
                                    {
                                        it.download.chapter.let { c ->
                                            c.dateUploadOverride.takeIf { d -> d > 0 }
                                                ?: c.dateUpload
                                        }
                                    },
                                    false,
                                )
                                closeMenu()
                            },
                        )
                    },
                )
                NestedMenuItem(
                    text = {
                        Text(
                            text = stringResource(MR.strings.action_order_by_chapter_number),
                        )
                    },
                    children = { closeMenu ->
                        DropdownMenuItem(
                            text = { Text(text = stringResource(MR.strings.action_asc)) },
                            onClick = {
                                mangaScreenModel.reorderQueue(
                                    { it.download.chapter.chapterNumber },
                                    false,
                                )
                                closeMenu()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(text = stringResource(MR.strings.action_desc)) },
                            onClick = {
                                mangaScreenModel.reorderQueue(
                                    { it.download.chapter.chapterNumber },
                                    true,
                                )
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
            AppBarActions(persistentListOf(AppBar.OverflowAction(title = stringResource(MR.strings.download_settings), onClick = onSettingsClick)))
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
        androidx.compose.material3.IconButton(onClick = onDecrease) { Text("−") }
        Text(value.toString())
        androidx.compose.material3.IconButton(onClick = onIncrease) { Text("+") }
    }
}

@Composable
private fun QueueSwitchRow(title: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
        Text(title, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
