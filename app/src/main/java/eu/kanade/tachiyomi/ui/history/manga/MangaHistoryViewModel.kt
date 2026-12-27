package eu.kanade.tachiyomi.ui.history.manga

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
import eu.kanade.domain.entries.manga.interactor.UpdateManga
import eu.kanade.domain.items.chapter.interactor.SetReadStatus
import eu.kanade.domain.track.manga.interactor.AddMangaTracks
import eu.kanade.domain.ui.UiPreferences
import eu.kanade.domain.ui.model.HistorySwipeAction
import eu.kanade.presentation.history.manga.MangaHistoryUiModel
import eu.kanade.tachiyomi.util.lang.toLocalDate
import eu.kanade.tachiyomi.ui.history.HistoryPageRequest
import eu.kanade.tachiyomi.ui.history.isCurrentHistoryPageRequest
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
import tachiyomi.domain.category.manga.interactor.GetMangaCategories
import tachiyomi.domain.category.manga.interactor.SetMangaCategories
import tachiyomi.domain.category.model.Category
import tachiyomi.domain.entries.manga.interactor.GetDuplicateLibraryManga
import tachiyomi.domain.entries.manga.interactor.GetManga
import tachiyomi.domain.entries.manga.model.Manga
import tachiyomi.domain.history.manga.interactor.GetMangaHistory
import tachiyomi.domain.history.manga.interactor.CleanupMangaHistory
import tachiyomi.domain.history.manga.interactor.GetNextChapters
import tachiyomi.domain.history.manga.interactor.RemoveMangaHistory
import tachiyomi.domain.history.manga.interactor.UpsertMangaHistory
import tachiyomi.domain.history.manga.model.MangaHistoryUpdate
import tachiyomi.domain.history.manga.model.MangaHistory
import tachiyomi.domain.history.manga.model.MangaHistoryWithRelations
import tachiyomi.domain.items.chapter.interactor.GetChapter
import tachiyomi.domain.items.chapter.model.Chapter
import tachiyomi.domain.library.service.LibraryPreferences
import tachiyomi.domain.source.manga.service.MangaSourceManager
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
class MangaHistoryViewModel(
    private val addTracks: AddMangaTracks,
    private val getCategories: GetMangaCategories,
    private val getDuplicateLibraryManga: GetDuplicateLibraryManga,
    private val getHistory: GetMangaHistory,
    private val cleanupMangaHistory: CleanupMangaHistory,
    private val getManga: GetManga,
    private val getNextChapters: GetNextChapters,
    private val libraryPreferences: LibraryPreferences,
    private val removeHistory: RemoveMangaHistory,
    private val upsertHistory: UpsertMangaHistory,
    private val getChapter: GetChapter,
    private val setReadStatus: SetReadStatus,
    private val uiPreferences: UiPreferences,
    private val setMangaCategories: SetMangaCategories,
    private val updateManga: UpdateManga,
    private val sourceManager: MangaSourceManager,
) : ViewModel() {

    val snackbarHostState: SnackbarHostState = SnackbarHostState()

    init {
        val retentionDays = uiPreferences.historyAutoCleanupDays.get()
        if (retentionDays in setOf(30, 60, 90)) {
            viewModelScope.launchIO { cleanupMangaHistory.await(retentionDays) }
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

    private val additionalHistory = MutableStateFlow<List<MangaHistoryWithRelations>>(emptyList())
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
                .map<List<MangaHistoryWithRelations>, List<MangaHistoryUiModel>?> {
                    hasError.value = false
                    it.toHistoryUiModels(sort, grouping)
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
            uiPreferences.mangaHistoryCollapsedGroups.changes(),
        ) { deleted, stats, collapsedGroupsStorage -> Triple(deleted, stats, collapsedGroupsStorage) },
    ) { (triple, sortAndErr), selected, (swipeRight, swipeLeft), (displayPreferences, tapPreferences), deletedAndUsage ->
        val validIds = triple.second
            ?.mapNotNull { (it as? MangaHistoryUiModel.Item)?.item?.id }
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
        uiPreferences.mangaHistoryCollapsedGroups.set(groups.sorted().joinToString("\n"))
    }

    fun setTapResumes(enabled: Boolean) {
        uiPreferences.historyTapResumes.set(enabled)
    }

    fun setAutoCleanupDays(days: Int) {
        if (days !in setOf(0, 30, 60, 90)) return
        uiPreferences.historyAutoCleanupDays.set(days)
        if (days > 0) viewModelScope.launchIO { cleanupMangaHistory.await(days) }
    }

    fun setSortMode(mode: Int) {
        val coerced = mode.coerceIn(0, 3)
        uiPreferences.historySortMode.set(coerced)
        sortMode.update { coerced }
    }

    private fun List<MangaHistoryWithRelations>.toHistoryUiModels(sortMode: Int, groupingMode: Int): List<MangaHistoryUiModel> {
        val sorted = when (sortMode) {
            1 -> sortedBy { it.readAt?.time ?: Long.MIN_VALUE }
            2 -> eu.kanade.tachiyomi.rust.RustCoreEngine.naturalSortedBy(
                items = this,
                titleSelector = { it.title },
                secondaryNumberSelector = { it.chapterNumber },
            )
            3 -> eu.kanade.tachiyomi.rust.RustCoreEngine.naturalSortedBy(
                items = this,
                titleSelector = { it.title },
                secondaryNumberSelector = { it.chapterNumber },
            ).asReversed()

            else -> this // SQL already returns newest-first
        }
        if (sortMode >= 2) {
            return sorted.map { MangaHistoryUiModel.Item(it) }
        }
        return sorted.map { MangaHistoryUiModel.Item(it) }
            .insertSeparators { before, after ->
                val beforeDate = before?.item?.readAt?.time?.toLocalDate()?.historyGroupDate(groupingMode)
                val afterDate = after?.item?.readAt?.time?.toLocalDate()?.historyGroupDate(groupingMode)
                when {
                    beforeDate != afterDate && afterDate != null -> MangaHistoryUiModel.Header(afterDate, groupingMode)
                    else -> null
                }
            }
    }

    /**
     * Marks the given history entry's chapter read/unread; the library update
     * pipeline runs as usual via [SetReadStatus].
     */
    fun markChapterRead(history: MangaHistoryWithRelations, read: Boolean) {
        viewModelScope.launchIO {
            val chapter = getChapter.await(history.chapterId) ?: return@launchIO
            setReadStatus.await(read = read, chapter)
        }
    }

    suspend fun getNextChapter(): Chapter? {
        return withIOContext { getNextChapters.await(onlyUnread = false).firstOrNull() }
    }

    fun getNextChapterForManga(mangaId: Long, chapterId: Long) {
        viewModelScope.launchIO {
            sendNextChapterEvent(getNextChapters.await(mangaId, chapterId, onlyUnread = false))
        }
    }

    private suspend fun sendNextChapterEvent(chapters: List<Chapter>) {
        val chapter = chapters.firstOrNull()
        _events.send(Event.OpenChapter(chapter))
    }

    fun removeFromHistory(history: MangaHistoryWithRelations) {
        viewModelScope.launchIO {
            removeHistory.await(history)
            _events.send(Event.HistoryRemoved(listOf(history)))
        }
    }

    fun removeAllFromHistory(mangaId: Long) {
        viewModelScope.launchIO {
            // The visible list is paged; capture the complete database history before deleting it.
            val snapshot = getHistory.await(mangaId)
            removeHistory.await(mangaId)
            if (snapshot.isNotEmpty()) {
                val manga = state.value.list
                    ?.filterIsInstance<MangaHistoryUiModel.Item>()
                    ?.firstOrNull { it.item.mangaId == mangaId }
                    ?.item
                _events.send(Event.HistoryRemovedForManga(manga?.title.orEmpty(), snapshot))
            }
        }
    }

    fun restoreRecentlyDeleted(historyId: Long) {
        val item = state.value.recentlyDeleted.firstOrNull { it.id == historyId } ?: return
        viewModelScope.launchIO {
            upsertHistory.restore(historyId = item.id, readAt = item.readAt ?: Date())
        }
    }

    fun restoreHistory(items: List<MangaHistoryWithRelations>) {
        if (items.isEmpty()) return
        viewModelScope.launchIO {
            items.forEach { item ->
                upsertHistory.await(
                    MangaHistoryUpdate(
                        chapterId = item.chapterId,
                        readAt = item.readAt ?: Date(),
                        sessionReadDuration = 0L,
                    ),
                )
            }
        }
    }

    fun restoreHistoryRecords(items: List<MangaHistory>) {
        if (items.isEmpty()) return
        viewModelScope.launchIO {
            items.forEach { item ->
                upsertHistory.await(
                    MangaHistoryUpdate(
                        chapterId = item.chapterId,
                        readAt = item.readAt ?: Date(),
                        sessionReadDuration = 0L,
                    ),
                )
            }
        }
    }

    fun toggleDateSelection(date: LocalDate) {
        val ids = state.value.list
            ?.mapNotNull { (it as? MangaHistoryUiModel.Item)?.item }
            ?.filter { it.readAt?.time?.toLocalDate()?.historyGroupDate(state.value.groupingMode) == date }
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
            ?.mapNotNull { (it as? MangaHistoryUiModel.Item)?.item?.id }
            ?.toSet()
            .orEmpty()
        selectedIds.update { current ->
            if (allIds.isNotEmpty() && current.containsAll(allIds)) emptySet() else allIds
        }
    }

    fun invertSelection() {
        val allIds = state.value.list
            ?.mapNotNull { (it as? MangaHistoryUiModel.Item)?.item?.id }
            ?.toSet()
            .orEmpty()
        selectedIds.update { current -> allIds - current }
    }

    fun clearSelection() {
        selectedIds.value = emptySet()
    }

    fun markSelectedRead() {
        val selected = selectedIds.value
        val items = state.value.list
            ?.mapNotNull { (it as? MangaHistoryUiModel.Item)?.item }
            ?.filter { it.id in selected }
            .orEmpty()
        if (items.isEmpty()) return
        val targetRead = items.any { !it.isRead }
        clearSelection()
        viewModelScope.launchIO {
            items.forEach { item ->
                val chapter = getChapter.await(item.chapterId) ?: return@forEach
                setReadStatus.await(read = targetRead, chapter)
            }
        }
    }

    fun removeSelectedFromHistory() {
        val selected = selectedIds.value
        val items = state.value.list
            ?.mapNotNull { (it as? MangaHistoryUiModel.Item)?.item }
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
            ?.mapNotNull { (it as? MangaHistoryUiModel.Item)?.item }
            ?.filter { it.id in selected }
            .orEmpty()
        if (items.isEmpty()) return
        clearSelection()
        viewModelScope.launchIO {
            val previousStates = linkedMapOf<Long, Boolean>()
            var skippedCount = 0
            val categories = getCategories()
            val defaultCategoryId = libraryPreferences.defaultCategory.get().toLong()
            val defaultCategory = categories.find { it.id == defaultCategoryId }
            items.map { it.mangaId }.distinct().forEach { mangaId ->
                val manga = getManga.await(mangaId) ?: run {
                    skippedCount++
                    return@forEach
                }
                val targetFavorite = !manga.favorite
                if (targetFavorite) {
                    val duplicate = getDuplicateLibraryManga.await(manga).getOrNull(0)
                    if (duplicate != null) {
                        skippedCount++
                        return@forEach
                    }
                    if (defaultCategoryId != 0L && defaultCategory == null && categories.isNotEmpty()) {
                        skippedCount++
                        return@forEach
                    }
                }
                val updated = updateManga.awaitUpdateFavorite(manga.id, targetFavorite)
                if (!updated) {
                    skippedCount++
                    return@forEach
                }
                previousStates[manga.id] = manga.favorite
                if (targetFavorite) {
                    moveMangaToCategory(manga.id, defaultCategory)
                    addTracks.bindEnhancedTrackers(manga, sourceManager.getOrStub(manga.source))
                }
            }
            if (previousStates.isNotEmpty() || skippedCount > 0) {
                _events.send(Event.BulkFavoriteChanged(previousStates, skippedCount))
            }
        }
    }

    fun restoreFavorites(previousStates: Map<Long, Boolean>) {
        viewModelScope.launchIO {
            previousStates.forEach { (mangaId, wasFavorite) ->
                updateManga.awaitUpdateFavorite(mangaId, wasFavorite)
            }
        }
    }

    fun toggleFavorite(mangaId: Long) {
        viewModelScope.launchIO {
            val manga = getManga.await(mangaId) ?: return@launchIO
            if (manga.favorite) {
                val result = updateManga.awaitUpdateFavorite(manga.id, false)
                if (result) _events.send(Event.FavoriteChanged(mangaId = manga.id, title = manga.title, wasFavorite = true))
            } else {
                val duplicate = getDuplicateLibraryManga.await(manga).getOrNull(0)
                if (duplicate != null) {
                    dialog.update { Dialog.DuplicateManga(manga, duplicate) }
                    return@launchIO
                }
                addFavorite(manga)
            }
        }
    }

    fun restoreFavorite(mangaId: Long, favorite: Boolean) {
        viewModelScope.launchIO {
            updateManga.awaitUpdateFavorite(mangaId, favorite)
        }
    }

    fun removeAllHistory() {
        viewModelScope.launchIO {
            val result = removeHistory.awaitAll()
            if (!result) return@launchIO
            _events.send(Event.HistoryCleared)
        }
    }

    fun getSourceName(sourceId: Long): String = sourceId.toString()

    fun updateSearchQuery(query: String?) {
        searchQuery.update { query }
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

    private fun moveMangaToCategory(mangaId: Long, categories: Category?) {
        val categoryIds = listOfNotNull(categories).map { it.id }
        moveMangaToCategory(mangaId, categoryIds)
    }

    private fun moveMangaToCategory(mangaId: Long, categoryIds: List<Long>) {
        viewModelScope.launchIO {
            setMangaCategories.await(mangaId, categoryIds)
        }
    }

    fun moveMangaToCategoriesAndAddToLibrary(manga: Manga, categories: List<Long>) {
        moveMangaToCategory(manga.id, categories)

        if (manga.favorite) return

        viewModelScope.launchIO {
            val result = updateManga.awaitUpdateFavorite(manga.id, true)
            if (!result) return@launchIO
            _events.send(Event.FavoriteChanged(mangaId = manga.id, title = manga.title, wasFavorite = false))
        }
    }

    private suspend fun getMangaCategoryIds(manga: Manga): List<Long> {
        return getCategories.await(manga.id)
            .map { it.id }
    }

    fun addFavorite(mangaId: Long) {
        viewModelScope.launchIO {
            val manga = getManga.await(mangaId) ?: return@launchIO

            val duplicate = getDuplicateLibraryManga.await(manga).getOrNull(0)
            if (duplicate != null) {
                dialog.update { Dialog.DuplicateManga(manga, duplicate) }
                return@launchIO
            }

            addFavorite(manga)
        }
    }

    fun addFavorite(manga: Manga) {
        viewModelScope.launchIO {
            // Move to default category if applicable
            val categories = getCategories()
            val defaultCategoryId = libraryPreferences.defaultCategory.get().toLong()
            val defaultCategory = categories.find { it.id == defaultCategoryId }

            when {
                // Default category set
                defaultCategory != null -> {
                    val result = updateManga.awaitUpdateFavorite(manga.id, true)
                    if (!result) return@launchIO
                    _events.send(Event.FavoriteChanged(mangaId = manga.id, title = manga.title, wasFavorite = false))
                    moveMangaToCategory(manga.id, defaultCategory)
                }

                // Automatic 'Default' or no categories
                defaultCategoryId == 0L || categories.isEmpty() -> {
                    val result = updateManga.awaitUpdateFavorite(manga.id, true)
                    if (!result) return@launchIO
                    _events.send(Event.FavoriteChanged(mangaId = manga.id, title = manga.title, wasFavorite = false))
                    moveMangaToCategory(manga.id, null)
                }

                // Choose a category
                else -> showChangeCategoryDialog(manga)
            }

            // Sync with tracking services if applicable
            addTracks.bindEnhancedTrackers(manga, sourceManager.getOrStub(manga.source))
        }
    }

    fun showMigrateDialog(currentManga: Manga, duplicate: Manga) {
        dialog.update { Dialog.Migrate(newManga = currentManga, oldManga = duplicate) }
    }

    fun showChangeCategoryDialog(mangaId: Long) {
        viewModelScope.launchIO {
            val manga = getManga.await(mangaId) ?: return@launchIO
            showChangeCategoryDialog(manga)
        }
    }

    fun showChangeCategoryDialog(manga: Manga) {
        viewModelScope.launch {
            val categories = getCategories()
            val selection = getMangaCategoryIds(manga)
            dialog.update {
                Dialog.ChangeCategory(
                    manga = manga,
                    initialSelection = categories.mapAsCheckboxState { it.id in selection },
                )
            }
        }
    }

    @Immutable
    data class State(
        val searchQuery: String? = null,
        val list: List<MangaHistoryUiModel>? = null,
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
        val recentlyDeleted: List<MangaHistoryWithRelations> = emptyList(),
        val weeklyUsageStats: HistoryUsageStats = HistoryUsageStats(),
        val monthlyUsageStats: HistoryUsageStats = HistoryUsageStats(),
    ) {
        val selectionMode: Boolean get() = selectedIds.isNotEmpty()
    }

    sealed interface Dialog {
        data object DeleteAll : Dialog
        data class Delete(val history: MangaHistoryWithRelations) : Dialog
        data class DuplicateManga(val manga: Manga, val duplicate: Manga) : Dialog
        data class ChangeCategory(
            val manga: Manga,
            val initialSelection: List<CheckboxState<Category>>,
        ) : Dialog
        data class Migrate(val newManga: Manga, val oldManga: Manga) : Dialog
    }

    sealed interface Event {
        data class BulkFavoriteChanged(val previousStates: Map<Long, Boolean>, val skippedCount: Int) : Event
        data class OpenChapter(val chapter: Chapter?) : Event
        data object InternalError : Event
        data object HistoryCleared : Event
        data class HistoryRemoved(val items: List<MangaHistoryWithRelations>) : Event
        data class HistoryRemovedForManga(val title: String, val items: List<MangaHistory>) : Event
        data class FavoriteChanged(val mangaId: Long, val title: String, val wasFavorite: Boolean) : Event
    }
}
