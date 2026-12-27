package eu.kanade.tachiyomi.ui.history.anime

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.binding
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import eu.kanade.core.util.insertSeparators
import eu.kanade.domain.entries.anime.interactor.UpdateAnime
import eu.kanade.domain.track.anime.interactor.AddAnimeTracks
import eu.kanade.domain.ui.UiPreferences
import eu.kanade.domain.ui.model.HistorySwipeAction
import eu.kanade.presentation.history.anime.AnimeHistoryUiModel
import eu.kanade.tachiyomi.util.lang.toLocalDate
import eu.kanade.tachiyomi.ui.history.HistoryPageRequest
import eu.kanade.tachiyomi.ui.history.isCurrentHistoryPageRequest
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.WhileSubscribed
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import logcat.LogPriority
import tachiyomi.core.common.preference.CheckboxState
import tachiyomi.core.common.preference.mapAsCheckboxState
import tachiyomi.core.common.util.lang.launchIO
import tachiyomi.core.common.util.lang.withIOContext
import tachiyomi.core.common.util.system.logcat
import tachiyomi.domain.category.anime.interactor.GetAnimeCategories
import tachiyomi.domain.category.anime.interactor.SetAnimeCategories
import tachiyomi.domain.category.model.Category
import tachiyomi.domain.entries.anime.interactor.GetAnime
import tachiyomi.domain.items.episode.interactor.GetEpisode
import eu.kanade.domain.items.episode.interactor.SetSeenStatus
import tachiyomi.domain.entries.anime.interactor.GetDuplicateLibraryAnime
import tachiyomi.domain.entries.anime.model.Anime
import tachiyomi.domain.history.anime.interactor.GetAnimeHistory
import tachiyomi.domain.history.anime.interactor.CleanupAnimeHistory
import tachiyomi.domain.history.anime.interactor.GetNextEpisodes
import tachiyomi.domain.history.anime.interactor.RemoveAnimeHistory
import tachiyomi.domain.history.anime.interactor.UpsertAnimeHistory
import tachiyomi.domain.history.anime.model.AnimeHistoryUpdate
import tachiyomi.domain.history.anime.model.AnimeHistory
import tachiyomi.domain.history.anime.model.AnimeHistoryWithRelations
import tachiyomi.domain.items.episode.model.Episode
import tachiyomi.domain.library.service.LibraryPreferences
import tachiyomi.domain.source.anime.service.AnimeSourceManager
import java.util.Date
import java.util.Calendar
import tachiyomi.domain.history.model.HistoryUsageStats
import kotlin.time.Duration.Companion.seconds

private const val HISTORY_PAGE_SIZE = 200

private fun LocalDate.historyGroupDate(mode: Int): LocalDate = when (mode) {
    1 -> minus(DatePeriod(days = dayOfWeek.ordinal))
    2 -> LocalDate(year, monthNumber, 1)
    else -> this
}

@Inject
@ViewModelKey
@ContributesIntoMap(AppScope::class, binding = binding<ViewModel>())
class AnimeHistoryViewModel(
    private val addTracks: AddAnimeTracks,
    private val getCategories: GetAnimeCategories,
    private val getDuplicateLibraryAnime: GetDuplicateLibraryAnime,
    private val getHistory: GetAnimeHistory,
    private val cleanupAnimeHistory: CleanupAnimeHistory,
    private val getAnime: GetAnime,
    private val getNextEpisodes: GetNextEpisodes,
    private val libraryPreferences: LibraryPreferences,
    private val removeHistory: RemoveAnimeHistory,
    private val upsertHistory: UpsertAnimeHistory,
    private val getEpisode: GetEpisode,
    private val setSeenStatus: SetSeenStatus,
    private val uiPreferences: UiPreferences,
    private val setAnimeCategories: SetAnimeCategories,
    private val updateAnime: UpdateAnime,
    private val sourceManager: AnimeSourceManager,
) : ViewModel() {

    val snackbarHostState: SnackbarHostState = SnackbarHostState()

    init {
        val retentionDays = uiPreferences.historyAutoCleanupDays.get()
        if (retentionDays in setOf(30, 60, 90)) {
            viewModelScope.launchIO { cleanupAnimeHistory.await(retentionDays) }
        }
    }

    private val _events: Channel<Event> = Channel(Channel.UNLIMITED)
    val events: Flow<Event> = _events.receiveAsFlow()

    private val searchQuery = MutableStateFlow<String?>(null)

    private val dialog = MutableStateFlow<Dialog?>(null)

    /** 0 = newest, 1 = oldest, 2 = title A–Z. */
    private val sortMode = MutableStateFlow(uiPreferences.historySortMode.get())
    private val historyPageRequest = MutableStateFlow(HistoryPageRequest("", sortMode.value, 0L))

    private val retryTrigger = MutableStateFlow(0)
    private val hasError = MutableStateFlow(false)
    private val selectedIds = MutableStateFlow<Set<Long>>(emptySet())

    private val additionalHistory = MutableStateFlow<List<AnimeHistoryWithRelations>>(emptyList())
    private val baseHistoryCount = MutableStateFlow(0)
    private val hasMoreHistory = MutableStateFlow(true)
    private val loadingMoreHistory = MutableStateFlow(false)
    private val weeklyUsageStats = MutableStateFlow(HistoryUsageStats())
    private val monthlyUsageStats = MutableStateFlow(HistoryUsageStats())

    init {
        refreshUsageStats()
    }
    private val history = combine(searchQuery.debounce(250), sortMode, uiPreferences.historyGroupingMode.changes(), retryTrigger) { query, sort, grouping, _ -> Triple(query, sort, grouping) }
        .flatMapLatest { (query, sort, grouping) ->
            val request = HistoryPageRequest(query.orEmpty(), sort, historyPageRequest.value.generation + 1L)
            historyPageRequest.value = request
            additionalHistory.value = emptyList()
            baseHistoryCount.value = 0
            hasMoreHistory.value = sort < 2
            loadingMoreHistory.value = false
            hasError.value = false
            val pageLimit = if (sort >= 2) 100_000L else HISTORY_PAGE_SIZE.toLong()
            combine(
                getHistory.subscribePaged(query ?: "", sort.toLong(), pageLimit, 0L).onEach { refreshUsageStats() },
                additionalHistory,
            ) { firstPage, extra ->
                baseHistoryCount.value = firstPage.size
                hasMoreHistory.value = sort < 2 && firstPage.size >= HISTORY_PAGE_SIZE
                (firstPage + extra).distinctBy { it.id }
            }
                .distinctUntilChanged()
                .map<List<AnimeHistoryWithRelations>, List<AnimeHistoryUiModel>?> {
                    hasError.value = false
                    it.toAnimeHistoryUiModels(sort, grouping)
                }
                .catch { error ->
                    logcat(LogPriority.ERROR, error)
                    hasError.value = true
                    _events.send(Event.InternalError)
                }
                .flowOn(Dispatchers.IO)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5.seconds), null)

    private val recentlyDeletedHistory = getHistory.subscribeRecentlyDeleted()
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5.seconds), emptyList())

    private val swipeActions = combine(
        uiPreferences.historySwipeGesturesEnabled.changes(),
        uiPreferences.historySwipeRightAction.changes(),
        uiPreferences.historySwipeLeftAction.changes(),
    ) { enabled, right, left ->
        if (enabled) right to left else HistorySwipeAction.DISABLED to HistorySwipeAction.DISABLED
    }

    val state: StateFlow<State> = combine(
        combine(searchQuery, history, dialog, sortMode, hasError) { query, list, dlg, sort, err ->
            Triple(query, list, dlg) to (sort to err)
        },
        selectedIds,
        swipeActions,
        combine(
            uiPreferences.historyHideCompleted.changes(),
            uiPreferences.historyRelativeDates.changes(),
            uiPreferences.historyGroupingMode.changes(),
            uiPreferences.historyTapResumes.changes(),
            uiPreferences.historyAutoCleanupDays.changes(),
        ) { hide, relative, grouping, tapResumes, cleanupDays ->
            Triple(hide, relative, grouping) to (tapResumes to cleanupDays)
        },
        combine(
            recentlyDeletedHistory,
            combine(weeklyUsageStats, monthlyUsageStats) { weekly, monthly -> weekly to monthly },
            uiPreferences.animeHistoryCollapsedGroups.changes(),
        ) { deleted, stats, collapsedGroupsStorage -> Triple(deleted, stats, collapsedGroupsStorage) },
    ) { (triple, sortAndErr), selected, (swipeRight, swipeLeft), (displayPreferences, tapPreferences), deletedAndUsage ->
        val validIds = triple.second
            ?.mapNotNull { (it as? AnimeHistoryUiModel.Item)?.item?.id }
            ?.toSet()
        val prunedSelected = if (validIds != null) selected.intersect(validIds) else selected
        State(
            searchQuery = triple.first,
            list = triple.second,
            dialog = triple.third,
            sortMode = sortAndErr.first,
            hasError = sortAndErr.second,
            selectedIds = prunedSelected,
            swipeRightAction = swipeRight,
            swipeLeftAction = swipeLeft,
            hideCompleted = displayPreferences.first,
            relativeDates = displayPreferences.second,
            groupingMode = displayPreferences.third.coerceIn(0, 2),
            tapResumes = tapPreferences.first,
            autoCleanupDays = tapPreferences.second,
            collapsedGroups = deletedAndUsage.third.split('\n').filter { it.isNotBlank() }.toSet(),
            recentlyDeleted = deletedAndUsage.first,
            weeklyUsageStats = deletedAndUsage.second.first,
            monthlyUsageStats = deletedAndUsage.second.second,
        )
    }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5.seconds), State())

    fun refreshUsageStats() {
        val now = System.currentTimeMillis()
        val weekCutoff = Date(now - 7L * 24 * 60 * 60 * 1000)
        val monthCutoff = Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.time
        viewModelScope.launchIO {
            weeklyUsageStats.value = getHistory.awaitUsageStatsSince(weekCutoff)
            monthlyUsageStats.value = getHistory.awaitUsageStatsSince(monthCutoff)
        }
    }
    fun loadMore() {
        val request = historyPageRequest.value
        if (!hasMoreHistory.value || loadingMoreHistory.value || request.sortMode >= 2) return
        val offset = baseHistoryCount.value + additionalHistory.value.size
        viewModelScope.launchIO {
            loadingMoreHistory.value = true
            try {
                val page = getHistory.awaitPage(
                    request.query,
                    request.sortMode.toLong(),
                    HISTORY_PAGE_SIZE.toLong(),
                    offset.toLong(),
                )
                if (!isCurrentHistoryPageRequest(request, historyPageRequest.value)) return@launchIO
                if (page.size < HISTORY_PAGE_SIZE) hasMoreHistory.value = false
                if (page.isNotEmpty()) additionalHistory.update { current -> (current + page).distinctBy { it.id } }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                if (isCurrentHistoryPageRequest(request, historyPageRequest.value)) {
                    logcat(LogPriority.ERROR, error)
                    hasMoreHistory.value = false
                }
            } finally {
                if (isCurrentHistoryPageRequest(request, historyPageRequest.value)) {
                    loadingMoreHistory.value = false
                }
            }
        }
    }
    fun retry() {
        hasError.value = false
        retryTrigger.update { it + 1 }
    }

    fun getSourceName(sourceId: Long): String = sourceManager.getOrStub(sourceId).name

    fun search(query: String?) {
        updateSearchQuery(query)
    }

    fun updateSearchQuery(query: String?) {
        searchQuery.update { query }
    }

    fun setHideCompleted(hidden: Boolean) {
        uiPreferences.historyHideCompleted.set(hidden)
    }

    fun setRelativeDates(relative: Boolean) {
        uiPreferences.historyRelativeDates.set(relative)
    }

    fun setGroupingMode(mode: Int) {
        uiPreferences.historyGroupingMode.set(mode.coerceIn(0, 2))
    }

    fun setCollapsedGroups(groups: Set<String>) {
        uiPreferences.animeHistoryCollapsedGroups.set(groups.sorted().joinToString("\n"))
    }

    fun setTapResumes(enabled: Boolean) {
        uiPreferences.historyTapResumes.set(enabled)
    }

    fun setAutoCleanupDays(days: Int) {
        if (days !in setOf(0, 30, 60, 90)) return
        uiPreferences.historyAutoCleanupDays.set(days)
        if (days > 0) viewModelScope.launchIO { cleanupAnimeHistory.await(days) }
    }

    fun setSortMode(mode: Int) {
        val coerced = mode.coerceIn(0, 3)
        uiPreferences.historySortMode.set(coerced)
        sortMode.update { coerced }
    }

    private fun List<AnimeHistoryWithRelations>.toAnimeHistoryUiModels(sortMode: Int, groupingMode: Int): List<AnimeHistoryUiModel> {
        val sorted = when (sortMode) {
            1 -> sortedBy { it.seenAt?.time ?: Long.MIN_VALUE }
            2 -> eu.kanade.tachiyomi.rust.RustCoreEngine.naturalSortedBy(
                items = this,
                titleSelector = { it.title },
                secondaryNumberSelector = { it.episodeNumber },
            )
            3 -> eu.kanade.tachiyomi.rust.RustCoreEngine.naturalSortedBy(
                items = this,
                titleSelector = { it.title },
                secondaryNumberSelector = { it.episodeNumber },
            ).asReversed()

            else -> this // SQL already returns newest-first
        }
        if (sortMode >= 2) {
            return sorted.map { AnimeHistoryUiModel.Item(it) }
        }
        return sorted.map { AnimeHistoryUiModel.Item(it) }
            .insertSeparators { before, after ->
                val beforeDate = before?.item?.seenAt?.time?.toLocalDate()?.historyGroupDate(groupingMode)
                val afterDate = after?.item?.seenAt?.time?.toLocalDate()?.historyGroupDate(groupingMode)
                when {
                    beforeDate != afterDate && afterDate != null -> AnimeHistoryUiModel.Header(afterDate, groupingMode)
                    else -> null
                }
            }
    }

    /**
     * Marks the given history entry's episode seen/unseen; the library update
     * pipeline runs as usual via [SetSeenStatus].
     */
    fun markEpisodeSeen(history: AnimeHistoryWithRelations, seen: Boolean) {
        viewModelScope.launchIO {
            val episode = getEpisode.await(history.episodeId) ?: return@launchIO
            setSeenStatus.await(seen = seen, episode)
        }
    }

    suspend fun getNextEpisode(): Episode? {
        return withIOContext { getNextEpisodes.await(onlyUnseen = false).firstOrNull() }
    }

    fun getNextEpisodeForAnime(animeId: Long, episodeId: Long) {
        viewModelScope.launchIO {
            sendNextEpisodeEvent(getNextEpisodes.await(animeId, episodeId, onlyUnseen = false))
        }
    }

    private suspend fun sendNextEpisodeEvent(episodes: List<Episode>) {
        val episode = episodes.firstOrNull()
        _events.send(Event.OpenEpisode(episode))
    }

    fun removeFromHistory(history: AnimeHistoryWithRelations) {
        viewModelScope.launchIO {
            removeHistory.await(history)
            _events.send(Event.HistoryRemoved(listOf(history)))
        }
    }

    fun removeAllFromHistory(animeId: Long) {
        viewModelScope.launchIO {
            // The visible list is paged; capture the complete database history before deleting it.
            val snapshot = getHistory.await(animeId)
            removeHistory.await(animeId)
            if (snapshot.isNotEmpty()) {
                val anime = state.value.list
                    ?.filterIsInstance<AnimeHistoryUiModel.Item>()
                    ?.firstOrNull { it.item.animeId == animeId }
                    ?.item
                _events.send(Event.HistoryRemovedForAnime(anime?.title.orEmpty(), snapshot))
            }
        }
    }

    fun restoreRecentlyDeleted(historyId: Long) {
        val item = state.value.recentlyDeleted.firstOrNull { it.id == historyId } ?: return
        viewModelScope.launchIO {
            upsertHistory.restore(historyId = item.id, seenAt = item.seenAt ?: Date())
        }
    }

    fun restoreHistory(items: List<AnimeHistoryWithRelations>) {
        if (items.isEmpty()) return
        viewModelScope.launchIO {
            items.forEach { item ->
                upsertHistory.await(
                    AnimeHistoryUpdate(
                        episodeId = item.episodeId,
                        seenAt = item.seenAt ?: Date(),
                    ),
                )
            }
        }
    }

    fun restoreHistoryRecords(items: List<AnimeHistory>) {
        if (items.isEmpty()) return
        viewModelScope.launchIO {
            items.forEach { item ->
                upsertHistory.await(
                    AnimeHistoryUpdate(
                        episodeId = item.episodeId,
                        seenAt = item.seenAt ?: Date(),
                    ),
                )
            }
        }
    }

    fun toggleDateSelection(date: LocalDate) {
        val ids = state.value.list
            ?.mapNotNull { (it as? AnimeHistoryUiModel.Item)?.item }
            ?.filter { it.seenAt?.time?.toLocalDate()?.historyGroupDate(state.value.groupingMode) == date }
            ?.map { it.id }
            ?.toSet()
            .orEmpty()
        if (ids.isEmpty()) return
        selectedIds.update { current ->
            if (current.containsAll(ids)) current - ids else current + ids
        }
    }

    fun toggleSelection(historyId: Long) {
        selectedIds.update { current ->
            if (historyId in current) current - historyId else current + historyId
        }
    }

    fun toggleAllSelection() {
        val allIds = state.value.list
            ?.mapNotNull { (it as? AnimeHistoryUiModel.Item)?.item?.id }
            ?.toSet()
            .orEmpty()
        selectedIds.update { current ->
            if (allIds.isNotEmpty() && current.containsAll(allIds)) emptySet() else allIds
        }
    }

    fun invertSelection() {
        val allIds = state.value.list
            ?.mapNotNull { (it as? AnimeHistoryUiModel.Item)?.item?.id }
            ?.toSet()
            .orEmpty()
        selectedIds.update { current -> allIds - current }
    }

    fun clearSelection() {
        selectedIds.value = emptySet()
    }

    fun markSelectedSeen() {
        val selected = selectedIds.value
        val items = state.value.list
            ?.mapNotNull { (it as? AnimeHistoryUiModel.Item)?.item }
            ?.filter { it.id in selected }
            .orEmpty()
        if (items.isEmpty()) return
        val targetSeen = items.any { !it.seen }
        clearSelection()
        viewModelScope.launchIO {
            items.forEach { item ->
                val episode = getEpisode.await(item.episodeId) ?: return@forEach
                setSeenStatus.await(seen = targetSeen, episode)
            }
        }
    }

    fun removeSelectedFromHistory() {
        val selected = selectedIds.value
        val items = state.value.list
            ?.mapNotNull { (it as? AnimeHistoryUiModel.Item)?.item }
            ?.filter { it.id in selected }
            .orEmpty()
        if (items.isEmpty()) return
        clearSelection()
        viewModelScope.launchIO {
            items.forEach { removeHistory.await(it) }
            _events.send(Event.HistoryRemoved(items))
        }
    }

    fun toggleSelectedFavorites() {
        val selected = selectedIds.value
        val items = state.value.list
            ?.mapNotNull { (it as? AnimeHistoryUiModel.Item)?.item }
            ?.filter { it.id in selected }
            .orEmpty()
        if (items.isEmpty()) return
        clearSelection()
        viewModelScope.launchIO {
            val previousStates = linkedMapOf<Long, Boolean>()
            var skippedCount = 0
            val categories = getCategories()
            val defaultCategoryId = libraryPreferences.defaultAnimeCategory.get().toLong()
            val defaultCategory = categories.find { it.id == defaultCategoryId }
            items.map { it.animeId }.distinct().forEach { animeId ->
                val anime = getAnime.await(animeId) ?: run {
                    skippedCount++
                    return@forEach
                }
                val targetFavorite = !anime.favorite
                if (targetFavorite) {
                    val duplicate = getDuplicateLibraryAnime.await(anime).getOrNull(0)
                    if (duplicate != null) {
                        skippedCount++
                        return@forEach
                    }
                    if (defaultCategoryId != 0L && defaultCategory == null && categories.isNotEmpty()) {
                        skippedCount++
                        return@forEach
                    }
                }
                val updated = updateAnime.awaitUpdateFavorite(anime.id, targetFavorite)
                if (!updated) {
                    skippedCount++
                    return@forEach
                }
                previousStates[anime.id] = anime.favorite
                if (targetFavorite) {
                    moveAnimeToCategory(anime.id, defaultCategory)
                    addTracks.bindEnhancedTrackers(anime, sourceManager.getOrStub(anime.source))
                }
            }
            if (previousStates.isNotEmpty() || skippedCount > 0) {
                _events.send(Event.BulkFavoriteChanged(previousStates, skippedCount))
            }
        }
    }

    fun restoreFavorites(previousStates: Map<Long, Boolean>) {
        viewModelScope.launchIO {
            previousStates.forEach { (animeId, wasFavorite) ->
                updateAnime.awaitUpdateFavorite(animeId, wasFavorite)
            }
        }
    }

    fun toggleFavorite(animeId: Long) {
        viewModelScope.launchIO {
            val anime = getAnime.await(animeId) ?: return@launchIO
            if (anime.favorite) {
                val result = updateAnime.awaitUpdateFavorite(anime.id, false)
                if (result) _events.send(Event.FavoriteChanged(animeId = anime.id, title = anime.title, wasFavorite = true))
            } else {
                val duplicate = getDuplicateLibraryAnime.await(anime).getOrNull(0)
                if (duplicate != null) {
                    dialog.update { Dialog.DuplicateAnime(anime, duplicate) }
                    return@launchIO
                }
                addFavorite(anime)
            }
        }
    }

    fun restoreFavorite(animeId: Long, favorite: Boolean) {
        viewModelScope.launchIO {
            updateAnime.awaitUpdateFavorite(animeId, favorite)
        }
    }

    fun removeAllHistory() {
        viewModelScope.launchIO {
            val result = removeHistory.awaitAll()
            if (!result) return@launchIO
            _events.send(Event.HistoryCleared)
        }
    }

    fun setDialog(dialog: Dialog?) {
        this.dialog.update { dialog }
    }

    /**
     * Get user categories.
     *
     * @return List of categories, not including the default category
     */
    suspend fun getCategories(): List<Category> {
        return getCategories.await().filterNot { it.isSystemCategory }
    }

    private fun moveAnimeToCategory(animeId: Long, categories: Category?) {
        val categoryIds = listOfNotNull(categories).map { it.id }
        moveAnimeToCategory(animeId, categoryIds)
    }

    private fun moveAnimeToCategory(animeId: Long, categoryIds: List<Long>) {
        viewModelScope.launchIO {
            setAnimeCategories.await(animeId, categoryIds)
        }
    }

    fun moveAnimeToCategoriesAndAddToLibrary(anime: Anime, categories: List<Long>) {
        moveAnimeToCategory(anime.id, categories)
        if (anime.favorite) return

        viewModelScope.launchIO {
            val result = updateAnime.awaitUpdateFavorite(anime.id, true)
            if (!result) return@launchIO
            _events.send(Event.FavoriteChanged(animeId = anime.id, title = anime.title, wasFavorite = false))
        }
    }

    private suspend fun getAnimeCategoryIds(anime: Anime): List<Long> {
        return getCategories.await(anime.id)
            .map { it.id }
    }

    fun addFavorite(animeId: Long) {
        viewModelScope.launchIO {
            val anime = getAnime.await(animeId) ?: return@launchIO

            val duplicate = getDuplicateLibraryAnime.await(anime).getOrNull(0)
            if (duplicate != null) {
                dialog.update { Dialog.DuplicateAnime(anime, duplicate) }
                return@launchIO
            }

            addFavorite(anime)
        }
    }

    fun addFavorite(anime: Anime) {
        viewModelScope.launchIO {
            // Move to default category if applicable
            val categories = getCategories()
            val defaultCategoryId = libraryPreferences.defaultAnimeCategory.get().toLong()
            val defaultCategory = categories.find { it.id == defaultCategoryId }

            when {
                // Default category set
                defaultCategory != null -> {
                    val result = updateAnime.awaitUpdateFavorite(anime.id, true)
                    if (!result) return@launchIO
                    _events.send(Event.FavoriteChanged(animeId = anime.id, title = anime.title, wasFavorite = false))
                    moveAnimeToCategory(anime.id, defaultCategory)
                }

                // Automatic 'Default' or no categories
                defaultCategoryId == 0L || categories.isEmpty() -> {
                    val result = updateAnime.awaitUpdateFavorite(anime.id, true)
                    if (!result) return@launchIO
                    _events.send(Event.FavoriteChanged(animeId = anime.id, title = anime.title, wasFavorite = false))
                    moveAnimeToCategory(anime.id, null)
                }

                // Choose a category
                else -> showChangeCategoryDialog(anime)
            }

            // Sync with tracking services if applicable
            addTracks.bindEnhancedTrackers(anime, sourceManager.getOrStub(anime.source))
        }
    }

    fun showMigrateDialog(currentAnime: Anime, duplicate: Anime) {
        dialog.update { Dialog.Migrate(newAnime = currentAnime, oldAnime = duplicate) }
    }

    fun showChangeCategoryDialog(animeId: Long) {
        viewModelScope.launchIO {
            val anime = getAnime.await(animeId) ?: return@launchIO
            showChangeCategoryDialog(anime)
        }
    }

    fun showChangeCategoryDialog(anime: Anime) {
        viewModelScope.launch {
            val categories = getCategories()
            val selection = getAnimeCategoryIds(anime)
            dialog.update {
                Dialog.ChangeCategory(
                    anime = anime,
                    initialSelection = categories.mapAsCheckboxState { it.id in selection }.toImmutableList(),
                )
            }
        }
    }

    @Immutable
    data class State(
        val searchQuery: String? = null,
        val list: List<AnimeHistoryUiModel>? = null,
        val dialog: Dialog? = null,
        val sortMode: Int = 0,
        val hasError: Boolean = false,
        val selectedIds: Set<Long> = emptySet(),
        val swipeRightAction: HistorySwipeAction = HistorySwipeAction.DISABLED,
        val swipeLeftAction: HistorySwipeAction = HistorySwipeAction.DISABLED,
        val hideCompleted: Boolean = false,
        val relativeDates: Boolean = true,
        val groupingMode: Int = 0,
        val tapResumes: Boolean = false,
        val autoCleanupDays: Int = 0,
        val collapsedGroups: Set<String> = emptySet(),
        val recentlyDeleted: List<AnimeHistoryWithRelations> = emptyList(),
        val weeklyUsageStats: HistoryUsageStats = HistoryUsageStats(),
        val monthlyUsageStats: HistoryUsageStats = HistoryUsageStats(),
    ) {
        val selectionMode: Boolean get() = selectedIds.isNotEmpty()
    }

    sealed interface Dialog {
        data object DeleteAll : Dialog
        data class Delete(val history: AnimeHistoryWithRelations) : Dialog
        data class DuplicateAnime(val anime: Anime, val duplicate: Anime) : Dialog
        data class ChangeCategory(
            val anime: Anime,
            val initialSelection: ImmutableList<CheckboxState<Category>>,
        ) : Dialog
        data class Migrate(val newAnime: Anime, val oldAnime: Anime) : Dialog
    }

    sealed interface Event {
        data class BulkFavoriteChanged(val previousStates: Map<Long, Boolean>, val skippedCount: Int) : Event
        data class OpenEpisode(val episode: Episode?) : Event
        data object InternalError : Event
        data object HistoryCleared : Event
        data class HistoryRemoved(val items: List<AnimeHistoryWithRelations>) : Event
        data class HistoryRemovedForAnime(val title: String, val items: List<AnimeHistory>) : Event
        data class FavoriteChanged(val animeId: Long, val title: String, val wasFavorite: Boolean) : Event
    }
}
