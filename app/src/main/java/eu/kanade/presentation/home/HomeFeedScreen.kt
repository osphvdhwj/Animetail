package eu.kanade.presentation.home

import eu.kanade.presentation.design.DS
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import tachiyomi.presentation.core.components.AppIconButton
import androidx.compose.material3.MaterialTheme
import tachiyomi.presentation.core.components.material.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cafe.adriel.voyager.navigator.LocalNavigator
import coil3.compose.AsyncImage
import dev.zacsweers.metrox.viewmodel.metroViewModel
import eu.kanade.tachiyomi.ui.browse.anime.source.globalsearch.GlobalAnimeSearchScreen
import eu.kanade.tachiyomi.ui.browse.manga.source.globalsearch.GlobalMangaSearchScreen
import eu.kanade.tachiyomi.ui.entries.anime.AnimeScreen
import eu.kanade.tachiyomi.ui.entries.manga.MangaScreen
import eu.kanade.tachiyomi.ui.home.HomeFeedScreenModel
import eu.kanade.tachiyomi.ui.home.HomeScreen
import eu.kanade.tachiyomi.ui.home.HomeTab
import eu.kanade.tachiyomi.ui.home.HomeTabSwitcher
import eu.kanade.tachiyomi.ui.discover.components.DailyALAiringRail
import eu.kanade.tachiyomi.ui.main.MainActivity
import eu.kanade.tachiyomi.ui.reader.ReaderActivity
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import tachiyomi.domain.entries.anime.model.Anime
import tachiyomi.domain.entries.manga.model.Manga
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.material.PullRefresh
import tachiyomi.presentation.core.components.material.Scaffold
import tachiyomi.presentation.core.design.AppearanceSurfaceCategory
import tachiyomi.presentation.core.design.LocalAppearanceSurfaceCategory
import tachiyomi.presentation.core.design.LocalNavigationBarOverlayClearance
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.screens.LoadingScreen

/**
 * Pantalla completa de Inicio (Home Feed) conectada a datos reales de la base de datos.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeFeedScreen(
    screenModel: HomeFeedScreenModel = metroViewModel(),
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val navigator = LocalNavigator.current
    val model = screenModel
    val state by model.state.collectAsState()
    var selectedMediaType by remember { mutableStateOf(MediaType.ALL) }
    var selectedGenre by remember { mutableStateOf("") }
    var showSettingsDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        HomeTab.openSettingsSheetEvent.receiveAsFlow().collectLatest {
            showSettingsDialog = true
        }
    }

    val onItemClick: (HomeItemData) -> Unit = { item ->
        if (item.inLibrary) {
            if (item.isAnime) {
                navigator?.push(AnimeScreen(item.id))
            } else {
                navigator?.push(MangaScreen(item.id))
            }
        } else {
            if (item.isAnime) {
                navigator?.push(GlobalAnimeSearchScreen(item.title))
            } else {
                navigator?.push(GlobalMangaSearchScreen(item.title))
            }
        }
    }

    // Acción directa de reproductor / lector al tocar "Continuar viendo y leyendo"
    val onContinueItemClick: (HomeItemData) -> Unit = { item ->
        if (item.isAnime && item.episodeId != null) {
            scope.launch {
                MainActivity.startPlayerActivity(context, item.id, item.episodeId, false)
            }
        } else if (!item.isAnime && item.chapterId != null) {
            context.startActivity(ReaderActivity.newIntent(context, item.id, item.chapterId))
        } else {
            onItemClick(item)
        }
    }

    if (showSettingsDialog) {
        HomeFeedSettingsDialog(
            state = state,
            onToggleSection = { model.toggleSection(it) },
            onSetMediaFilter = { model.setMediaFilter(it) },
            onToggleAutoScrollHero = { model.toggleAutoScrollHero() },
            onSetHeroSource = { model.setHeroSource(it) },
            onSetItemsPerSection = { model.setItemsPerSection(it) },
            onToggleHideCompleted = { model.toggleHideCompletedInRecommended() },
            onToggleEnableTmdb = { model.toggleEnableTmdb() },
            onToggleEnableAnilist = { model.toggleEnableAnilist() },
            onMoveSection = { key, delta -> model.moveSection(key, delta) },
            onDismissRequest = { showSettingsDialog = false },
        )
    }

    Scaffold(
        topBar = {
            CompositionLocalProvider(
                LocalAppearanceSurfaceCategory provides AppearanceSurfaceCategory.TOP_BAR,
            ) {
            TopAppBar(
                title = {
                    HomeTabSwitcher(
                        selectedTab = 0,
                        onSelectTab = { if (it != 0) HomeTab.activeSubTab.value = it },
                    )
                },
                actions = {
                    AppIconButton(
                        onClick = {
                            if (selectedMediaType == MediaType.MANGA) {
                                navigator?.push(GlobalMangaSearchScreen())
                            } else {
                                navigator?.push(GlobalAnimeSearchScreen())
                            }
                        },
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = stringResource(MR.strings.action_search),
                        )
                    }
                    AppIconButton(
                        onClick = {
                            scope.launch { HomeScreen.openTab(HomeScreen.Tab.Updates) }
                        },
                    ) {
                        Icon(
                            imageVector = Icons.Default.Notifications,
                            contentDescription = stringResource(MR.strings.label_notifications),
                        )
                    }
                    AppIconButton(onClick = { showSettingsDialog = true }) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = "Customize Home Feed",
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                ),
            )
            }
        },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { padding ->
        val layoutDirection = LocalLayoutDirection.current
        val topHorizontalPadding = PaddingValues(
            start = padding.calculateStartPadding(layoutDirection),
            top = padding.calculateTopPadding(),
            end = padding.calculateEndPadding(layoutDirection),
        )
        val navBottomInset = WindowInsets.navigationBars
            .only(WindowInsetsSides.Bottom)
            .asPaddingValues()
            .calculateBottomPadding()

        tachiyomi.presentation.core.components.material.PullRefresh(
            refreshing = state.isRefreshing,
            onRefresh = { model.refresh() },
            enabled = true,
            indicatorPadding = topHorizontalPadding,
        ) {
            if (state.isLoading) {
                LoadingScreen(
                    modifier = modifier
                        .fillMaxSize()
                        .padding(topHorizontalPadding),
                )
            } else {
                val filteredHeroList = remember(selectedMediaType, state.heroList) {
                    if (selectedMediaType == MediaType.ALL) {
                        state.heroList
                    } else {
                        state.heroList.filter { it.mediaType == selectedMediaType }
                    }
                }
                val filteredContinue = remember(selectedMediaType, state.continueList) {
                    if (selectedMediaType == MediaType.ALL) {
                        state.continueList
                    } else {
                        state.continueList.filter { it.mediaType == selectedMediaType }
                    }
                }

                LazyColumn(
                    modifier = modifier
                        .fillMaxSize()
                        .padding(
                            start = padding.calculateStartPadding(layoutDirection),
                            end = padding.calculateEndPadding(layoutDirection),
                        ),
                    contentPadding = PaddingValues(
                        top = padding.calculateTopPadding(),
                        // Include the measured floating bottom bar overlay clearance plus a 16dp gap.
                        bottom = maxOf(
                            DS.navIslandBottomClearance + DS.Spacing.xs,
                            DS.Size.navigationBarHeight + DS.Spacing.xs + navBottomInset,
                            LocalNavigationBarOverlayClearance.current + DS.Spacing.lg,
                        ),
                    ),
                    verticalArrangement = Arrangement.spacedBy(DS.Spacing.lg),
                ) {
                    item(
                        key = "home_filters",
                        contentType = "filters",
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(DS.Spacing.xs)) {
                            MediaFormatFilterChips(
                                selectedMediaType = selectedMediaType,
                                onMediaTypeSelected = { selectedMediaType = it },
                            )
                            GenreFilterChips(
                                selectedGenre = selectedGenre,
                                onGenreSelected = { selectedGenre = it },
                            )
                        }
                    }

                    state.sectionOrder.forEach { sectionKey ->
                        when (sectionKey) {
                            "featured" -> if (state.showFeatured && filteredHeroList.isNotEmpty()) {
                                item(
                                    key = "home_hero_carousel",
                                    contentType = "hero_carousel",
                                ) {
                                    HeroMediaCarousel(
                                        heroList = filteredHeroList,
                                        onItemClick = onContinueItemClick,
                                        modifier = Modifier.padding(horizontal = DS.Spacing.lg),
                                        autoScrollHero = state.autoScrollHero,
                                        onDetailsClick = onItemClick,
                                        onToggleAutoScroll = { model.toggleAutoScrollHero() },
                                    )
                                }
                            }

                            "continue" -> if (state.showContinue && filteredContinue.isNotEmpty()) {
                                item(
                                    key = "home_continue_rail",
                                    contentType = "continue_rail",
                                ) {
                                    val historyItems = remember(filteredContinue) {
                                        filteredContinue.map { item ->
                                            eu.kanade.presentation.history.components.RecentHistoryEntry(
                                                id = item.id,
                                                title = item.title,
                                                subtitle = item.subtitle,
                                                coverUrl = item.coverUrl ?: "",
                                                coverData = item.coverData,
                                                progress = item.progress,
                                                isAnime = item.isAnime,
                                                onClick = { onItemClick(item) },
                                                onResumeClick = { onContinueItemClick(item) },
                                            )
                                        }
                                    }
                                    eu.kanade.presentation.history.components.YouTubeRecentHistoryRail(
                                        historyItems = historyItems,
                                        onViewAllClick = {
                                            scope.launch { HomeScreen.openTab(HomeScreen.Tab.History) }
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            }

                            "airing_today" -> if (state.showAiringToday && state.airingToday.isNotEmpty()) {
                                item(
                                    key = "airing_today",
                                    contentType = "airing_rail",
                                ) {
                                    DailyALAiringRail(
                                        title = stringResource(TLMR.strings.home_feed_airing_today),
                                        items = state.airingToday,
                                        onItemClick = { episode ->
                                            navigator?.push(GlobalAnimeSearchScreen(episode.title))
                                        },
                                    )
                                }
                            }

                            "because_you_watched" -> {
                                val becauseTitle = state.becauseYouWatchedTitle
                                if (state.showBecauseYouWatched && becauseTitle != null) {
                                    item(
                                        key = "home_because_you_watched",
                                        contentType = "section_rail",
                                    ) {
                                        val headerText = if (state.becauseYouWatchedIsAnime) {
                                            stringResource(MR.strings.because_you_watched, becauseTitle)
                                        } else {
                                            stringResource(MR.strings.because_you_read, becauseTitle)
                                        }
                                        HomeFeedSection(
                                            title = headerText,
                                            items = state.becauseYouWatchedList,
                                            selectedMediaType = selectedMediaType,
                                            selectedGenre = selectedGenre,
                                            itemsPerSection = state.itemsPerSection,
                                            onItemClick = onItemClick,
                                        )
                                    }
                                }
                            }

                            "recommended" -> if (state.showRecommended) {
                                item(
                                    key = "home_recommended",
                                    contentType = "section_rail",
                                ) {
                                    HomeFeedSection(
                                        title = stringResource(MR.strings.label_recommended_for_you),
                                        items = state.recommendedList,
                                        selectedMediaType = selectedMediaType,
                                        selectedGenre = selectedGenre,
                                        itemsPerSection = state.itemsPerSection,
                                        onItemClick = onItemClick,
                                    )
                                }
                            }

                            "popular_movies" -> if (state.showPopularMovies) {
                                item(
                                    key = "home_popular_movies",
                                    contentType = "section_rail",
                                ) {
                                    HomeFeedSection(
                                        title = stringResource(MR.strings.label_popular_movies),
                                        items = state.movieList,
                                        selectedMediaType = selectedMediaType,
                                        selectedGenre = selectedGenre,
                                        itemsPerSection = state.itemsPerSection,
                                        onItemClick = onItemClick,
                                    )
                                }
                            }

                            "popular_series" -> if (state.showPopularSeries) {
                                item(
                                    key = "home_popular_series",
                                    contentType = "section_rail",
                                ) {
                                    HomeFeedSection(
                                        title = stringResource(MR.strings.label_popular_series),
                                        items = state.seriesList,
                                        selectedMediaType = selectedMediaType,
                                        selectedGenre = selectedGenre,
                                        itemsPerSection = state.itemsPerSection,
                                        onItemClick = onItemClick,
                                    )
                                }
                            }

                            "popular_anime" -> if (state.showPopularAnime) {
                                item(
                                    key = "home_popular_anime",
                                    contentType = "section_rail",
                                ) {
                                    HomeFeedSection(
                                        title = stringResource(MR.strings.label_popular_anime),
                                        items = state.animeList,
                                        selectedMediaType = selectedMediaType,
                                        selectedGenre = selectedGenre,
                                        itemsPerSection = state.itemsPerSection,
                                        onItemClick = onItemClick,
                                    )
                                }
                            }

                            "popular_manga" -> if (state.showPopularManga) {
                                item(
                                    key = "home_popular_manga",
                                    contentType = "section_rail",
                                ) {
                                    HomeFeedSection(
                                        title = stringResource(MR.strings.label_popular_manga),
                                        items = state.mangaList,
                                        selectedMediaType = selectedMediaType,
                                        selectedGenre = selectedGenre,
                                        itemsPerSection = state.itemsPerSection,
                                        onItemClick = onItemClick,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
