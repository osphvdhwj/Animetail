package eu.kanade.tachiyomi.ui.download.anime

import android.view.MenuItem
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.binding
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.data.download.DownloadQueueSortHelper
import eu.kanade.tachiyomi.data.download.anime.AnimeDownloadManager
import eu.kanade.tachiyomi.data.download.anime.model.AnimeDownload
import eu.kanade.tachiyomi.ui.download.DownloadQueueEntry
import eu.kanade.tachiyomi.ui.download.DownloadQueueSection
import eu.kanade.tachiyomi.ui.download.moveToEdge
import eu.kanade.tachiyomi.ui.download.reconcileQueueOrder
import tachiyomi.domain.download.service.DownloadPreferences
import tachiyomi.domain.download.service.DownloadQueueSort
import eu.kanade.tachiyomi.databinding.DownloadListBinding
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.WhileSubscribed
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.seconds

@Inject
@ViewModelKey
@ContributesIntoMap(AppScope::class, binding = binding<ViewModel>())
class AnimeDownloadQueueViewModel(
    private val downloadManager: AnimeDownloadManager,
    private val downloadPreferences: DownloadPreferences,
) : ViewModel() {

    val state: StateFlow<List<AnimeDownloadHeaderItem>> = combine(
        downloadManager.queueState,
        downloadPreferences.downloadQueueSort.changes()
            .onStart { emit(downloadPreferences.downloadQueueSort.get()) },
    ) { downloads, sortName ->
        val sort = runCatching { DownloadQueueSort.valueOf(sortName) }
            .getOrDefault(DownloadQueueSort.ADDED_TIME)
        downloads
            .groupBy { it.source }
            .map { entry ->
                val sortedDownloads = DownloadQueueSortHelper.applySort(sort, entry.value)
                AnimeDownloadHeaderItem(entry.key.id, entry.key.name, sortedDownloads.size).apply {
                    addSubItems(0, sortedDownloads.map { AnimeDownloadItem(it, this) })
                }
            }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5.seconds), emptyList())

    val composeState: StateFlow<List<DownloadQueueSection>> = downloadManager.queueState
        .map { downloads ->
            downloads.groupBy { it.source }.map { (source, entries) ->
                DownloadQueueSection(source.id, source.name, entries.map(DownloadQueueEntry::Anime))
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5.seconds), emptyList())

    val queueSummary: StateFlow<AnimeDownloadQueueSummary> = downloadManager.queueState
        .map { downloads ->
            AnimeDownloadQueueSummary(
                downloading = downloads.count { it.status == AnimeDownload.State.DOWNLOADING },
                queued = downloads.count { it.status == AnimeDownload.State.QUEUE },
                failed = downloads.count { it.status == AnimeDownload.State.ERROR },
            )
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5.seconds), AnimeDownloadQueueSummary())

    private val _selectedItems = MutableStateFlow(emptyList<AnimeDownload>())
    val selectedItems = _selectedItems.asStateFlow()

    lateinit var controllerBinding: DownloadListBinding

    /**
     * Adapter containing the active downloads.
     */
    var adapter: AnimeDownloadAdapter? = null

    /**
     * Map of jobs for active downloads.
     */
    private val progressJobs = mutableMapOf<AnimeDownload, Job>()

    val listener = object : AnimeDownloadAdapter.DownloadItemListener {
        /**
         * Called when an item is released from a drag.
         *
         * @param position The position of the released item.
         */
        override fun onItemReleased(position: Int) {
            val adapter = adapter ?: return
            val downloads = adapter.headerItems.flatMap { header ->
                adapter.getSectionItems(header).map { item ->
                    (item as AnimeDownloadItem).download
                }
            }
            reorder(downloads)
        }

        /**
         * Called when the menu item of a download is pressed
         *
         * @param position The position of the item
         * @param menuItem The menu Item pressed
         */
        override fun onMenuItemClick(position: Int, menuItem: MenuItem) {
            val item = adapter?.getItem(position) ?: return
            if (item is AnimeDownloadItem) {
                when (menuItem.itemId) {
                    R.id.move_to_top, R.id.move_to_bottom -> {
                        val headerItems = adapter?.headerItems ?: return
                        val newAnimeDownloads = mutableListOf<AnimeDownload>()
                        headerItems.forEach { headerItem ->
                            headerItem as AnimeDownloadHeaderItem
                            if (headerItem == item.header) {
                                headerItem.removeSubItem(item)
                                if (menuItem.itemId == R.id.move_to_top) {
                                    headerItem.addSubItem(0, item)
                                } else {
                                    headerItem.addSubItem(item)
                                }
                            }
                            newAnimeDownloads.addAll(headerItem.subItems.map { it.download })
                        }
                        reorder(newAnimeDownloads)
                    }

                    R.id.move_to_top_series, R.id.move_to_bottom_series -> {
                        val (selectedSeries, otherSeries) = adapter?.currentItems
                            ?.filterIsInstance<AnimeDownloadItem>()
                            ?.map(AnimeDownloadItem::download)
                            ?.partition { item.download.anime.id == it.anime.id }
                            ?: Pair(emptyList(), emptyList())
                        if (menuItem.itemId == R.id.move_to_top_series) {
                            reorder(selectedSeries + otherSeries)
                        } else {
                            reorder(otherSeries + selectedSeries)
                        }
                    }

                    R.id.pause_download -> item.download.status = AnimeDownload.State.ERROR
                    R.id.resume_download -> {
                        item.download.status = AnimeDownload.State.QUEUE
                        downloadManager.startDownloads()
                    }
                    R.id.cancel_download -> {
                        cancel(listOf(item.download))
                    }

                    R.id.cancel_series -> {
                        val allAnimeDownloadsForSeries = adapter?.currentItems
                            ?.filterIsInstance<AnimeDownloadItem>()
                            ?.filter { item.download.anime.id == it.download.anime.id }
                            ?.map(AnimeDownloadItem::download)
                        if (!allAnimeDownloadsForSeries.isNullOrEmpty()) {
                            cancel(allAnimeDownloadsForSeries)
                        }
                    }
                }
            }
        }

        override fun onItemClick(view: android.view.View?, position: Int): Boolean {
            val adapter = adapter ?: return false
            if (adapter.selectedItemCount > 0) {
                adapter.toggleSelection(position)
                updateSelection()
                return true
            }
            return false
        }

        override fun onItemLongClick(position: Int) {
            val adapter = adapter ?: return
            adapter.toggleSelection(position)
            updateSelection()
        }
    }

    private fun updateSelection() {
        val adapter = adapter ?: return
        _selectedItems.value = adapter.selectedPositions.mapNotNull {
            (adapter.getItem(it) as? AnimeDownloadItem)?.download
        }
    }

    fun clearSelection() {
        adapter?.clearSelection()
        updateSelection()
    }

    fun deleteSelected() {
        cancel(selectedItems.value)
        clearSelection()
    }

    fun startSelected() {
        // Find episodes by id and add them to download manager queue
        val selected = selectedItems.value
        if (selected.isEmpty()) return
        
        // AnimeDownloadManager has `addDownloadsToStartOfQueue` but the downloads are already in the queue.
        // We just need to change their state back to QUEUE. Wait, if they are ERROR or STOPPED, they are still in queue.
        selected.forEach { download ->
            if (download.status != AnimeDownload.State.DOWNLOADING) {
                download.status = AnimeDownload.State.QUEUE
            }
        }
        downloadManager.startDownloads()
        clearSelection()
    }
    
    fun pauseSelected() {
        val selected = selectedItems.value
        if (selected.isEmpty()) return
        
        selected.forEach { download ->
            if (download.status == AnimeDownload.State.DOWNLOADING || download.status == AnimeDownload.State.QUEUE) {
                download.status = AnimeDownload.State.ERROR
            }
        }
        clearSelection()
    }

    override fun onCleared() {
        super.onCleared()
        for (job in progressJobs.values) {
            job.cancel()
        }
        progressJobs.clear()
        adapter = null
    }

    val isDownloaderRunning = downloadManager.isDownloaderRunning
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5.seconds), false)

    fun getDownloadStatusFlow() = downloadManager.statusFlow()
    fun getDownloadProgressFlow() = downloadManager.progressFlow()

    fun startDownloads() {
        downloadManager.startDownloads()
    }

    fun pauseDownloads() {
        downloadManager.pauseDownloads()
    }

    fun clearQueue() {
        downloadManager.clearQueue()
    }

    fun clearCompletedDownloads() {
        downloadManager.clearCompletedDownloads()
    }

    fun clearErrorDownloads() {
        downloadManager.clearErrorDownloads()
    }

    fun reorder(downloads: List<AnimeDownload>) {
        val current = downloadManager.queueState.value
        val reordered = reconcileQueueOrder(downloads, current) { it.episode.id }
        if (reordered != current) downloadManager.reorderQueue(reordered)
        downloadPreferences.downloadQueueSort.set(DownloadQueueSort.ADDED_TIME.name)
    }

    fun cancel(downloads: List<AnimeDownload>) {
        downloadManager.cancelQueuedDownloads(downloads)
    }

    fun move(download: AnimeDownload, toTop: Boolean) {
        val sections = composeState.value.map { section ->
            section.downloads.map { (it as DownloadQueueEntry.Anime).download }
        }
        reorder(moveToEdge(sections, download, toTop))
    }

    fun moveSeries(download: AnimeDownload, toTop: Boolean) {
        val (selected, others) = composeState.value.flatMap { section ->
            section.downloads.map { (it as DownloadQueueEntry.Anime).download }
        }.partition { it.anime.id == download.anime.id }
        reorder(if (toTop) selected + others else others + selected)
    }

    fun cancelSeries(download: AnimeDownload) {
        cancel(downloadManager.queueState.value.filter { it.anime.id == download.anime.id })
    }

    fun <R : Comparable<R>> reorderQueue(
        selector: (AnimeDownloadItem) -> R,
        reverse: Boolean = false,
    ) {
        val adapter = adapter ?: return
        val newAnimeDownloads = mutableListOf<AnimeDownload>()
        adapter.headerItems.forEach { headerItem ->
            headerItem as AnimeDownloadHeaderItem
            headerItem.subItems = headerItem.subItems.sortedBy(selector).toMutableList().apply {
                if (reverse) {
                    reverse()
                }
            }
            newAnimeDownloads.addAll(headerItem.subItems.map { it.download })
        }
        reorder(newAnimeDownloads)
    }

    /**
     * Called when the status of a download changes.
     *
     * @param download the download whose status has changed.
     */
    fun onStatusChange(download: AnimeDownload) {
        when (download.status) {
            AnimeDownload.State.DOWNLOADING -> {
                // Initial update of the downloaded pages
                onUpdateProgress(download)
                onUpdateDownloadedPages(download)
            }

            AnimeDownload.State.DOWNLOADED -> {
                cancelProgressJob(download)
                onUpdateProgress(download)
                onUpdateDownloadedPages(download)
            }

            AnimeDownload.State.ERROR -> cancelProgressJob(download)

            else -> {
                /* unused */
            }
        }
    }

    /**
     * Unsubscribes the given download from the progress subscriptions.
     *
     * @param download the download to unsubscribe.
     */
    private fun cancelProgressJob(download: AnimeDownload) {
        progressJobs.remove(download)?.cancel()
    }

    /**
     * Called when the progress of a download changes.
     *
     * @param download the download whose progress has changed.
     */
    private fun onUpdateProgress(download: AnimeDownload) {
        getHolder(download)?.notifyProgress()
        getHolder(download)?.notifyDownloadedPages()
    }

    /**
     * Called when a page of a download is downloaded.
     *
     * @param download the download whose page has been downloaded.
     */
    fun onUpdateDownloadedPages(download: AnimeDownload) {
        getHolder(download)?.notifyDownloadedPages()
        getHolder(download)?.notifyProgress()
    }

    /**
     * Returns the holder for the given download.
     *
     * @param download the download to find.
     * @return the holder of the download or null if it's not bound.
     */
    private fun getHolder(download: AnimeDownload): AnimeDownloadHolder? {
        return controllerBinding.root.findViewHolderForItemId(download.episode.id) as? AnimeDownloadHolder
    }
}

