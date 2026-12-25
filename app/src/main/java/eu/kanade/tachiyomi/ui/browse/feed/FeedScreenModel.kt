package eu.kanade.tachiyomi.ui.browse.feed

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.produceState
import androidx.compose.ui.util.fastAny
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.binding
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import eu.kanade.domain.entries.anime.model.toDomainAnime
import eu.kanade.domain.entries.manga.model.toDomainManga
import eu.kanade.domain.source.service.SourcePreferences
import eu.kanade.presentation.browse.FeedItemUI
import eu.kanade.presentation.browse.FeedSourceOption
import eu.kanade.tachiyomi.animesource.AnimeCatalogueSource
import eu.kanade.tachiyomi.animesource.model.AnimeFilterList
import eu.kanade.tachiyomi.source.CatalogueSource
import eu.kanade.tachiyomi.source.model.FilterList
import eu.kanade.tachiyomi.util.system.LocaleHelper
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import tachiyomi.core.common.util.lang.launchIO
import tachiyomi.core.common.util.lang.launchNonCancellable
import tachiyomi.core.common.util.lang.withIOContext
import tachiyomi.domain.entries.anime.interactor.GetAnime
import tachiyomi.domain.entries.manga.interactor.GetManga
import tachiyomi.domain.entries.anime.interactor.NetworkToLocalAnime
import tachiyomi.domain.entries.manga.interactor.NetworkToLocalManga
import tachiyomi.domain.source.anime.interactor.CountFeedSavedSearchGlobal
import tachiyomi.domain.source.anime.interactor.DeleteFeedSavedSearchById
import tachiyomi.domain.source.anime.interactor.GetFeedSavedSearchGlobal
import tachiyomi.domain.source.anime.interactor.GetSavedSearchBySourceId
import tachiyomi.domain.source.anime.interactor.GetSavedSearchGlobalFeed
import tachiyomi.domain.source.anime.interactor.InsertFeedSavedSearch
import tachiyomi.domain.source.anime.interactor.ReorderFeed
import tachiyomi.domain.source.anime.model.FeedSavedSearch
import tachiyomi.domain.source.anime.model.FeedSavedSearchUpdate
import tachiyomi.domain.source.anime.model.SavedSearch
import tachiyomi.domain.source.anime.service.AnimeSourceManager
import tachiyomi.domain.source.manga.service.MangaSourceManager
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get
import xyz.nulldev.ts.api.http.serializer.FilterSerializer
import java.util.concurrent.Executors
import tachiyomi.domain.entries.anime.model.Anime as DomainAnime
import tachiyomi.domain.entries.manga.model.Manga as DomainManga

/**
 * Presenter of [feedTab] supporting both Anime and Manga extensions.
 */
@Inject
@ViewModelKey
@ContributesIntoMap(AppScope::class, binding = binding<ViewModel>())
open class FeedScreenModel(
    val sourceManager: AnimeSourceManager = Injekt.get(),
    val mangaSourceManager: MangaSourceManager = Injekt.get(),
    val sourcePreferences: SourcePreferences = Injekt.get(),
    private val getAnime: GetAnime = Injekt.get(),
    private val getMangaEntry: GetManga = Injekt.get(),
    val networkToLocalAnime: NetworkToLocalAnime = Injekt.get(),
    val networkToLocalManga: NetworkToLocalManga = Injekt.get(),
    getFeedSavedSearchGlobal: GetFeedSavedSearchGlobal = Injekt.get(),
    private val getSavedSearchGlobalFeed: GetSavedSearchGlobalFeed = Injekt.get(),
    private val countFeedSavedSearchGlobal: CountFeedSavedSearchGlobal = Injekt.get(),
    private val getSavedSearchBySourceId: GetSavedSearchBySourceId = Injekt.get(),
    private val insertFeedSavedSearch: InsertFeedSavedSearch = Injekt.get(),
    private val deleteFeedSavedSearchById: DeleteFeedSavedSearchById = Injekt.get(),
    // KMK -->
    private val reorderFeed: ReorderFeed,
    // KMK <--
) : ViewModel() {

    private val mutableState = MutableStateFlow(FeedScreenState())
    val state: StateFlow<FeedScreenState> = mutableState.asStateFlow()

    private val _events = Channel<Event>(Int.MAX_VALUE)
    val events = _events.receiveAsFlow()

    private val coroutineDispatcher = Executors.newFixedThreadPool(1).asCoroutineDispatcher()
    var pushed: Boolean = false

    init {
        getFeedSavedSearchGlobal.subscribe()
            .distinctUntilChanged()
            .onEach {
                val items = getSourcesToGetFeed(it).map { (feed, savedSearch) ->
                    val animeSource = sourceManager.get(feed.source) as? AnimeCatalogueSource
                    val mangaSource = if (animeSource == null) {
                        mangaSourceManager.get(feed.source) as? CatalogueSource
                    } else {
                        null
                    }
                    createCatalogueSearchItem(
                        feed = feed,
                        savedSearch = savedSearch,
                        source = animeSource,
                        mangaSource = mangaSource,
                        results = null,
                    )
                }
                mutableState.update { state ->
                    state.copy(
                        items = items,
                    )
                }
                getFeed(items)
            }
            .catch { _events.send(Event.FailedFetchingSources) }
            .launchIn(viewModelScope)
    }

    fun init() {
        pushed = false
        viewModelScope.launchIO {
            val newItems = state.value.items?.map {
                it.copy(results = null, mangaResults = null)
            } ?: return@launchIO
            mutableState.update { state ->
                state.copy(
                    items = newItems,
                )
            }
            getFeed(newItems)
        }
    }

    fun openAddDialog(isAnime: Boolean? = null) {
        viewModelScope.launchIO {
            if (hasTooManyFeeds()) {
                _events.send(Event.TooManyFeeds)
                return@launchIO
            }
            mutableState.update { state ->
                state.copy(
                    dialog = Dialog.AddFeed(getEnabledSources(isAnime)),
                )
            }
        }
    }

    fun openAddSearchDialog(option: FeedSourceOption) {
        viewModelScope.launchIO {
            val savedSearches = when (option) {
                is FeedSourceOption.Anime -> getSourceSavedSearches(option.id)
                is FeedSourceOption.Manga -> emptyList<SavedSearch>().toImmutableList()
            }
            mutableState.update { state ->
                state.copy(
                    dialog = Dialog.AddFeedSearch(
                        option,
                        (persistentListOf(null) + savedSearches).toImmutableList(),
                    ),
                )
            }
        }
    }

    fun openDeleteDialog(feed: FeedSavedSearch) {
        viewModelScope.launchIO {
            mutableState.update { state ->
                state.copy(
                    dialog = Dialog.DeleteFeed(feed),
                )
            }
        }
    }

    // KMK -->
    fun openActionsDialog(
        feed: FeedItemUI,
        canMoveUp: Boolean,
        canMoveDown: Boolean,
    ) {
        viewModelScope.launchIO {
            mutableState.update { state ->
                state.copy(
                    dialog = Dialog.FeedActions(
                        feedItem = feed,
                        canMoveUp = canMoveUp,
                        canMoveDown = canMoveDown,
                    ),
                )
            }
        }
    }
    // KMK <--

    private suspend fun hasTooManyFeeds(): Boolean {
        return countFeedSavedSearchGlobal.await() > MAX_FEED_ITEMS
    }

    private suspend fun getEnabledSources(isAnime: Boolean? = null): ImmutableList<FeedSourceOption> {
        val languages = sourcePreferences.enabledLanguages.get()
        val pinnedSources = sourcePreferences.pinnedSources.get()
        val disabledSources = sourcePreferences.disabledSources.get()
            .mapNotNull { it.toLongOrNull() }

        val disabledSet = disabledSources.toSet()
        val pinnedSet = pinnedSources.mapNotNull { it.toLongOrNull() }.toSet()

        val animeOptions = if (isAnime != false) {
            val allAnime = sourceManager.getVisibleCatalogueSources()
            val idx = eu.kanade.tachiyomi.rust.RustCoreEngine.filterAndSortFeedSources(
                sourceIds = LongArray(allAnime.size) { allAnime[it].id },
                names = allAnime.map { it.name },
                langs = allAnime.map { it.lang },
                enabledLangs = languages,
                disabledIds = disabledSet,
                pinnedIds = emptySet(),
            )
            idx.map { FeedSourceOption.Anime(allAnime[it]) }
        } else {
            emptyList()
        }

        val mangaOptions = if (isAnime != true) {
            val allManga = mangaSourceManager.getCatalogueSources()
            val idx = eu.kanade.tachiyomi.rust.RustCoreEngine.filterAndSortFeedSources(
                sourceIds = LongArray(allManga.size) { allManga[it].id },
                names = allManga.map { it.name },
                langs = allManga.map { it.lang },
                enabledLangs = languages,
                disabledIds = disabledSet,
                pinnedIds = emptySet(),
            )
            idx.map { FeedSourceOption.Manga(allManga[it]) }
        } else {
            emptyList()
        }

        return (animeOptions + mangaOptions)
            .sortedBy { it.id !in pinnedSet }
            .toImmutableList()
    }

    private suspend fun getSourceSavedSearches(sourceId: Long): ImmutableList<SavedSearch> {
        return getSavedSearchBySourceId.await(sourceId).toImmutableList()
    }

    fun createFeed(source: FeedSourceOption, savedSearch: SavedSearch?) {
        viewModelScope.launchNonCancellable {
            insertFeedSavedSearch.await(
                FeedSavedSearch(
                    id = -1,
                    source = source.id,
                    savedSearch = savedSearch?.id,
                    global = true,
                    feedOrder = 0,
                ),
            )
        }
    }

    fun deleteFeed(feed: FeedSavedSearch) {
        viewModelScope.launchNonCancellable {
            deleteFeedSavedSearchById.await(feed.id)
        }
    }

    // KMK -->
    fun moveUp(feed: FeedSavedSearch) {
        viewModelScope.launch {
            reorderFeed.moveUp(feed)
        }
    }

    fun moveDown(feed: FeedSavedSearch) {
        viewModelScope.launch {
            reorderFeed.moveDown(feed)
        }
    }

    fun sortAlphabetically() {
        viewModelScope.launch {
            reorderFeed.sortAlphabetically(
                state.value.items
                    ?.sortedBy { feed -> feed.title }
                    ?.mapIndexed { index, feed ->
                        FeedSavedSearchUpdate(
                            id = feed.feed.id,
                            feedOrder = index.toLong(),
                        )
                    },
            )
        }
    }
    // KMK <--

    private suspend fun getSourcesToGetFeed(
        feedSavedSearch: List<FeedSavedSearch>,
    ): List<
        Pair<
            FeedSavedSearch,
            SavedSearch?,
            >,
        > {
        val savedSearches = getSavedSearchGlobalFeed.await()
            .associateBy { it.id }
        return feedSavedSearch
            .map { it to savedSearches[it.savedSearch] }
    }

    /**
     * Creates a catalogue search item
     */
    private fun createCatalogueSearchItem(
        feed: FeedSavedSearch,
        savedSearch: SavedSearch?,
        source: AnimeCatalogueSource?,
        mangaSource: CatalogueSource?,
        @Suppress("SameParameterValue") results: List<DomainAnime>?,
    ): FeedItemUI {
        val sourceName = source?.name ?: mangaSource?.name ?: feed.source.toString()
        val sourceLang = source?.lang ?: mangaSource?.lang
        return FeedItemUI(
            feed = feed,
            savedSearch = savedSearch,
            source = source,
            title = savedSearch?.name ?: sourceName,
            subtitle = if (savedSearch != null) {
                sourceName
            } else {
                LocaleHelper.getLocalizedDisplayName(sourceLang)
            },
            results = results,
            mangaSource = mangaSource,
            mangaResults = null,
        )
    }

    // KMK -->
    private val hideInLibraryFeedItems = sourcePreferences.hideInLibraryFeedItems
    // KMK <--

    /**
     * Initiates get anime/manga per feed.
     */
    private fun getFeed(feedSavedSearch: List<FeedItemUI>) {
        viewModelScope.launch {
            feedSavedSearch.map { itemUI ->
                async {
                    val result = when {
                        itemUI.source != null -> {
                            val page = try {
                                withContext(coroutineDispatcher) {
                                    if (itemUI.savedSearch == null) {
                                        if (itemUI.source.supportsLatest) {
                                            itemUI.source.getLatestUpdates(1)
                                        } else {
                                            itemUI.source.getPopularAnime(1)
                                        }
                                    } else {
                                        itemUI.source.getSearchAnime(
                                            1,
                                            itemUI.savedSearch.query.orEmpty(),
                                            getFilterList(itemUI.savedSearch, itemUI.source),
                                        )
                                    }
                                }.animes
                            } catch (e: Exception) {
                                emptyList()
                            }
                            withIOContext {
                                itemUI.copy(
                                    results = page.map { it.toDomainAnime(itemUI.source.id) }
                                        .filter { !hideInLibraryFeedItems.get() || !it.favorite },
                                )
                            }
                        }

                        itemUI.mangaSource != null -> {
                            val page = try {
                                withContext(coroutineDispatcher) {
                                    if (itemUI.savedSearch == null) {
                                        if (itemUI.mangaSource.supportsLatest) {
                                            itemUI.mangaSource.getLatestUpdates(1)
                                        } else {
                                            itemUI.mangaSource.getPopularManga(1)
                                        }
                                    } else {
                                        itemUI.mangaSource.getSearchManga(
                                            1,
                                            itemUI.savedSearch.query.orEmpty(),
                                            FilterList(),
                                        )
                                    }
                                }.mangas
                            } catch (e: Exception) {
                                emptyList()
                            }
                            withIOContext {
                                itemUI.copy(
                                    mangaResults = page.map { it.toDomainManga(itemUI.mangaSource.id) }
                                        .filter { !hideInLibraryFeedItems.get() || !it.favorite },
                                )
                            }
                        }

                        else -> itemUI.copy(results = emptyList())
                    }

                    mutableState.update { state ->
                        state.copy(
                            items = state.items?.map { if (it.feed.id == result.feed.id) result else it },
                        )
                    }
                }
            }.awaitAll()
        }
    }

    private val filterSerializer = FilterSerializer()

    private fun getFilterList(savedSearch: SavedSearch, source: AnimeCatalogueSource): AnimeFilterList {
        val filters = savedSearch.filtersJson ?: return AnimeFilterList()
        return runCatching {
            val originalFilters = source.getFilterList()
            filterSerializer.deserialize(
                filters = originalFilters,
                json = Json.decodeFromString(filters),
            )
            originalFilters
        }.getOrElse { AnimeFilterList() }
    }

    @Composable
    fun getManga(initialanime: DomainAnime): State<DomainAnime> {
        return produceState(initialValue = initialanime) {
            getAnime.subscribe(initialanime.url, initialanime.source)
                .collectLatest { anime ->
                    value = anime
                        ?.withSourceCover(initialanime)
                        // KMK -->
                        ?: initialanime
                    // KMK <--
                }
        }
    }

    @Composable
    fun getMangaEntry(initialManga: DomainManga): State<DomainManga> {
        return produceState(initialValue = initialManga) {
            getMangaEntry.subscribe(initialManga.url, initialManga.source)
                .collectLatest { manga ->
                    value = manga ?: initialManga
                }
        }
    }

    override fun onCleared() {
        super.onCleared()
        coroutineDispatcher.close()
    }

    // KMK -->
    fun showDialog(dialog: Dialog) {
        if (!state.value.isLoading) {
            mutableState.update {
                it.copy(dialog = dialog)
            }
        }
    }
    // KMK <--

    fun dismissDialog() {
        mutableState.update { it.copy(dialog = null) }
    }

    sealed class Dialog {
        data class AddFeed(val options: ImmutableList<FeedSourceOption>) : Dialog()
        data class AddFeedSearch(val source: FeedSourceOption, val options: ImmutableList<SavedSearch?>) : Dialog()
        data class DeleteFeed(val feed: FeedSavedSearch) : Dialog()

        // KMK -->
        data class FeedActions(
            val feedItem: FeedItemUI,
            val canMoveUp: Boolean,
            val canMoveDown: Boolean,
        ) : Dialog()

        data object SortAlphabetically : Dialog()
        // KMK <--
    }

    sealed class Event {
        data object FailedFetchingSources : Event()
        data object TooManyFeeds : Event()
    }
}

data class FeedScreenState(
    val dialog: FeedScreenModel.Dialog? = null,
    val items: List<FeedItemUI>? = null,
) {
    val isLoading
        get() = items == null

    val isEmpty
        get() = items.isNullOrEmpty()

    val isLoadingItems
        get() = items?.fastAny {
            if (it.mangaSource != null) it.mangaResults == null else it.results == null
        } != false
}

const val MAX_FEED_ITEMS = 20


private fun DomainAnime.withSourceCover(fallback: DomainAnime): DomainAnime = copy(
    thumbnailUrl = thumbnailUrl ?: fallback.thumbnailUrl,
    backgroundUrl = backgroundUrl ?: fallback.backgroundUrl,
)
