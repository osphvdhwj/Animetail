package eu.kanade.tachiyomi.ui.more

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation3.runtime.result.ResultEffect
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.binding
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import dev.zacsweers.metrox.viewmodel.metroViewModel
import eu.kanade.core.preference.asState
import eu.kanade.domain.base.BasePreferences
import eu.kanade.domain.ui.UiPreferences
import eu.kanade.domain.ui.model.currentNavigationStyle
import eu.kanade.presentation.more.MoreScreen
import eu.kanade.presentation.util.Tab
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.data.download.anime.AnimeDownloadManager
import eu.kanade.tachiyomi.data.download.manga.MangaDownloadManager
import eu.kanade.tachiyomi.ui.category.CategoriesTab
import eu.kanade.tachiyomi.ui.download.DownloadsTab
import eu.kanade.tachiyomi.ui.entries.anime.AnimeScreen
import eu.kanade.tachiyomi.ui.entries.manga.MangaScreen
import eu.kanade.tachiyomi.ui.main.MainActivity
import eu.kanade.tachiyomi.ui.player.PlayerActivity
import eu.kanade.tachiyomi.ui.more.LocalVideoScreen
import eu.kanade.tachiyomi.ui.setting.PlayerSettingsScreen
import eu.kanade.tachiyomi.ui.setting.SettingsScreen
import eu.kanade.tachiyomi.ui.stats.StatsTab
import eu.kanade.tachiyomi.ui.storage.StorageTab
import tachiyomi.domain.history.anime.model.AnimeHistoryWithRelations
import tachiyomi.domain.history.manga.model.MangaHistoryWithRelations
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import mihon.core.navigation.AboutRoute
import mihon.core.navigation.CategoryRoute
import mihon.core.navigation.DownloadQueueRoute
import mihon.core.navigation.DownloadedTitlesRoute
import mihon.core.navigation.LibraryUpdateErrorsRoute
import mihon.core.navigation.LocalNavigator
import mihon.core.navigation.NetworkStreamRoute
import mihon.core.navigation.StatsRoute
import mihon.core.navigation.StorageRoute
import mihon.core.navigation.SupportUsRoute
import mihon.presentation.core.util.isTabletUi
import tachiyomi.core.common.util.lang.launchIO

@Composable
fun MoreTab() {
    val navigator = LocalNavigator.current
    val context = LocalContext.current
    val viewModel = metroViewModel<MoreViewModel>()
    val downloadQueueState by viewModel.downloadQueueState.collectAsState()
    val navStyle = currentNavigationStyle()
    val twoPane = isTabletUi()

    MoreScreen(
        downloadQueueStateProvider = { downloadQueueState },
        downloadedOnly = viewModel.downloadedOnly,
        onDownloadedOnlyChange = { viewModel.downloadedOnly = it },
        incognitoMode = viewModel.incognitoMode,
        onIncognitoModeChange = { viewModel.incognitoMode = it },
        // SY -->
        showNavUpdates = viewModel.showNavUpdates,
        showNavHistory = viewModel.showNavHistory,
        // SY <--
        navStyle = navStyle,
        onClickAlt = { navigator.push(navStyle.moreTab) },
        onClickDownloads = { navigator.push(DownloadedTitlesRoute(anime = true)) },
        onClickDownloadQueue = { navigator.push(DownloadQueueRoute) },
        onClickCategories = { navigator.push(CategoryRoute) },
        onClickStats = { navigator.push(StatsRoute) },
        onClickLibraryUpdateErrors = { navigator.push(LibraryUpdateErrorsRoute) },
        onClickNetworkStream = { navigator.push(NetworkStreamRoute) },
        onClickStorage = { navigator.push(StorageRoute) },
        onClickDataAndStorage = { navigator.openSettings(SettingsDataScreen, twoPane = twoPane) },
        onClickPlayerSettings = { navigator.openPlayerSettings(mainSettings = false, twoPane = twoPane) },
        onClickSettings = { navigator.openSettings(twoPane = twoPane) },
        onClickSupport = { navigator.push(SupportUsRoute) },
        onClickAbout = { navigator.openSettings(AboutRoute, twoPane = twoPane) },
    )

    ResultEffect<Unit>(resultKey = TopLevelRoute.More.reselectEventKey) {
        navigator.openSettings(twoPane = twoPane)
    }

    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val context = LocalContext.current
        val viewModel = metroViewModel<MoreViewModel>()
        val downloadQueueState by viewModel.downloadQueueState.collectAsState()
        val recentHistory by viewModel.recentHistory.collectAsState()
        val navStyle = currentNavigationStyle()
        val boundRecentHistory = remember(recentHistory, navigator, context) {
            recentHistory.map { entry ->
                entry.copy(
                    onClick = {
                        if (entry.isAnime) {
                            navigator.push(AnimeScreen(entry.id))
                        } else {
                            navigator.push(MangaScreen(entry.id))
                        }
                    },
                    onResumeClick = {
                        if (entry.isAnime) {
                            context.startActivity(PlayerActivity.newIntent(context, entry.id, null))
                        } else {
                            context.startActivity(eu.kanade.tachiyomi.ui.reader.ReaderActivity.newIntent(context, entry.id, null))
                        }
                    },
                )
            }
        }

        MoreScreen(
            downloadQueueStateProvider = { downloadQueueState },
            downloadedOnly = viewModel.downloadedOnly,
            onDownloadedOnlyChange = { viewModel.downloadedOnly = it },
            incognitoMode = viewModel.incognitoMode,
            onIncognitoModeChange = { viewModel.incognitoMode = it },
            showNavUpdates = viewModel.showNavUpdates,
            showNavHistory = viewModel.showNavHistory,
            navStyle = navStyle,
            recentHistoryProvider = { boundRecentHistory },
            onClickHistory = { navigator.push(eu.kanade.tachiyomi.ui.history.HistoriesTab) },
            onClickAlt = { navigator.push(navStyle.moreTab) },
            onClickDownloadQueue = { navigator.push(DownloadsTab) },
            onClickCategories = { navigator.push(CategoriesTab) },
            onClickStats = { navigator.push(StatsTab) },
            onClickPlayLocalVideo = { navigator.push(LocalVideoScreen) },
            onClickStorage = { navigator.push(StorageTab) },
            onClickDataAndStorage = { navigator.push(SettingsScreen(SettingsScreen.Destination.DataAndStorage)) },
            onClickPlayerSettings = { navigator.push(PlayerSettingsScreen(mainSettings = false)) },
            onClickSettings = { navigator.push(SettingsScreen()) },
            onClickSupport = { navigator.push(SupportUsScreen()) },
            onClickAbout = { navigator.push(SettingsScreen(SettingsScreen.Destination.About)) },
        )

        LaunchedEffect(Unit) {
            (context as? MainActivity)?.ready = true
        }
    }
}

@Inject
@ViewModelKey
@ContributesIntoMap(AppScope::class, binding = binding<ViewModel>())
class MoreViewModel(
    private val downloadManager: MangaDownloadManager,
    private val animeDownloadManager: AnimeDownloadManager,
    private val getAnimeHistory: tachiyomi.domain.history.anime.interactor.GetAnimeHistory,
    private val getMangaHistory: tachiyomi.domain.history.manga.interactor.GetMangaHistory,
    preferences: BasePreferences,
    // SY -->
    uiPreferences: UiPreferences,
    // SY <--
) : ViewModel() {

    var downloadedOnly by preferences.downloadedOnly.asState(viewModelScope)
    var incognitoMode by preferences.incognitoMode.asState(viewModelScope)

    // SY -->
    val showNavUpdates by uiPreferences.showNavUpdates.asState(viewModelScope)
    val showNavHistory by uiPreferences.showNavHistory.asState(viewModelScope)
    // SY <--

    private var _downloadQueueState: MutableStateFlow<DownloadQueueState> = MutableStateFlow(
        DownloadQueueState.Stopped,
    )
    val downloadQueueState: StateFlow<DownloadQueueState> = _downloadQueueState.asStateFlow()

    private val _recentHistory = MutableStateFlow<List<eu.kanade.presentation.more.RecentHistoryEntry>>(emptyList())
    val recentHistory: StateFlow<List<eu.kanade.presentation.more.RecentHistoryEntry>> = _recentHistory.asStateFlow()

    init {
        // Load YouTube-style recent history shelf
        viewModelScope.launchIO {
            try {
                combine(
                    getAnimeHistory.subscribe(""),
                    getMangaHistory.subscribe(""),
                ) { animeList: List<AnimeHistoryWithRelations>, mangaList: List<MangaHistoryWithRelations> ->
                    val animeEntries = animeList.take(8).map { anime ->
                        eu.kanade.presentation.more.RecentHistoryEntry(
                            id = anime.animeId,
                            title = anime.title,
                            subtitle = "Ep. ${anime.episodeNumber.toInt()}",
                            coverUrl = anime.coverData.url ?: "",
                            progress = 0.5f,
                            isAnime = true,
                            onClick = {},
                            onResumeClick = {},
                        )
                    }
                    val mangaEntries = mangaList.take(8).map { manga ->
                        eu.kanade.presentation.more.RecentHistoryEntry(
                            id = manga.mangaId,
                            title = manga.title,
                            subtitle = "Ch. ${manga.chapterNumber.toInt()}",
                            coverUrl = manga.coverData.url ?: "",
                            progress = 0.5f,
                            isAnime = false,
                            onClick = {},
                            onResumeClick = {},
                        )
                    }
                    (animeEntries + mangaEntries).take(12)
                }.collectLatest { items ->
                    _recentHistory.value = items
                }
            } catch (_: Exception) {}
        }
        // Handle running/paused status change and queue progress updating
        viewModelScope.launchIO {
            combine(
                downloadManager.isDownloaderRunning,
                downloadManager.queueState,
            ) { isRunningManga, mangaDownloadQueue -> Pair(isRunningManga, mangaDownloadQueue.size) }
                .collectLatest { (isDownloadingManga, mangaDownloadQueueSize) ->
                    combine(
                        animeDownloadManager.isDownloaderRunning,
                        animeDownloadManager.queueState,
                    ) { isRunningAnime, animeDownloadQueue ->
                        Pair(
                            isRunningAnime,
                            animeDownloadQueue.size,
                        )
                    }
                        .collectLatest { (isDownloadingAnime, animeDownloadQueueSize) ->
                            val isDownloading = isDownloadingAnime || isDownloadingManga
                            val downloadQueueSize = mangaDownloadQueueSize + animeDownloadQueueSize
                            val pendingDownloadExists = downloadQueueSize != 0
                            _downloadQueueState.value = when {
                                !pendingDownloadExists -> DownloadQueueState.Stopped
                                !isDownloading -> DownloadQueueState.Paused(downloadQueueSize)
                                else -> DownloadQueueState.Downloading(downloadQueueSize)
                            }
                        }
                }
        }
    }
}

sealed interface DownloadQueueState {
    data object Stopped : DownloadQueueState
    data class Paused(val pending: Int) : DownloadQueueState
    data class Downloading(val pending: Int) : DownloadQueueState
}
