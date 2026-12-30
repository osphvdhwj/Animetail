package eu.kanade.tachiyomi.ui.download.manga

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
import eu.kanade.tachiyomi.data.download.manga.MangaDownloadManager
import eu.kanade.tachiyomi.data.download.manga.model.MangaDownload
import eu.kanade.tachiyomi.ui.download.DownloadQueueEntry
import eu.kanade.tachiyomi.ui.download.DownloadQueueSection
import eu.kanade.tachiyomi.ui.download.moveToEdge
import eu.kanade.tachiyomi.ui.download.reconcileQueueOrder
import tachiyomi.domain.download.service.DownloadPreferences
import tachiyomi.domain.download.service.DownloadQueueSort
import eu.kanade.tachiyomi.databinding.DownloadListBinding
import eu.kanade.tachiyomi.source.model.Page
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.WhileSubscribed
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

@Inject
@ViewModelKey
@ContributesIntoMap(AppScope::class, binding = binding<ViewModel>())
class MangaDownloadQueueViewModel(
    private val downloadManager: MangaDownloadManager,
    private val downloadPreferences: DownloadPreferences,
) : ViewModel() {

    val state: StateFlow<List<MangaDownloadHeaderItem>> = combine(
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
                MangaDownloadHeaderItem(entry.key.id, entry.key.name, sortedDownloads.size).apply {
                    addSubItems(0, sortedDownloads.map { MangaDownloadItem(it, this) })
                }
            }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5.seconds), emptyList())

    val composeState: StateFlow<List<DownloadQueueSection>> = downloadManager.queueState
        .map { downloads ->
            downloads.groupBy { it.source }.map { (source, entries) ->
                DownloadQueueSection(source.id, source.name, entries.map(DownloadQueueEntry::Manga))
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5.seconds), emptyList())

    private val _selectedItems = MutableStateFlow(emptyList<MangaDownload>())
    val selectedItems = _selectedItems.asStateFlow()

    lateinit var controllerBinding: DownloadListBinding

    /**
     * Adapter containing the active downloads.
     */
    var adapter: MangaDownloadAdapter? = null

    /**
     * Map of jobs for active downloads.
     */
    private val progressJobs = mutableMapOf<MangaDownload, Job>()

    val listener = object : MangaDownloadAdapter.DownloadItemListener {
        /**
         * Called when an item is released from a drag.
         *
         * @param position The position of the released item.
         */
        override fun onItemReleased(position: Int) {
            val adapter = adapter ?: return
            val downloads = adapter.headerItems.flatMap { header ->
                adapter.getSectionItems(header).map { item ->
                    (item as MangaDownloadItem).download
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
            if (item is MangaDownloadItem) {
                when (menuItem.itemId) {
                    R.id.move_to_top, R.id.move_to_bottom -> {
                        val headerItems = adapter?.headerItems ?: return
                        val newDownloads = mutableListOf<MangaDownload>()
                        headerItems.forEach { headerItem ->
                            headerItem as MangaDownloadHeaderItem
                            if (headerItem == item.header) {
                                headerItem.removeSubItem(item)
                                if (menuItem.itemId == R.id.move_to_top) {
                                    headerItem.addSubItem(0, item)
                                } else {
                                    headerItem.addSubItem(item)
                                }
                            }
                            newDownloads.addAll(headerItem.subItems.map { it.download })
                        }
                        reorder(newDownloads)
                    }

                    R.id.move_to_top_series, R.id.move_to_bottom_series -> {
                        val (selectedSeries, otherSeries) = adapter?.currentItems
                            ?.filterIsInstance<MangaDownloadItem>()
                            ?.map(MangaDownloadItem::download)
                            ?.partition { item.download.manga.id == it.manga.id }
                            ?: Pair(emptyList(), emptyList())
                        if (menuItem.itemId == R.id.move_to_top_series) {
                            reorder(selectedSeries + otherSeries)
                        } else {
                            reorder(otherSeries + selectedSeries)
                        }
                    }

                    R.id.pause_download -> {
                        pauseDownload(item.download)
                        adapter?.notifyItemChanged(position)
                    }
                    R.id.resume_download -> {
                        if (item.download.isPaused) {
                            resumeDownload(item.download)
                        } else {
                            // Preserve the existing retry action for genuine failures.
                            item.download.status = MangaDownload.State.QUEUE
                            downloadManager.startDownloads()
                        }
                        adapter?.notifyItemChanged(position)
                    }
                    R.id.cancel_download -> {
                        cancel(listOf(item.download))
                    }

                    R.id.cancel_series -> {
                        val allDownloadsForSeries = adapter?.currentItems
                            ?.filterIsInstance<MangaDownloadItem>()
                            ?.filter { item.download.manga.id == it.download.manga.id }
                            ?.map(MangaDownloadItem::download)
                        if (!allDownloadsForSeries.isNullOrEmpty()) {
                            cancel(allDownloadsForSeries)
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
            (adapter.getItem(it) as? MangaDownloadItem)?.download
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
        val selected = selectedItems.value
        if (selected.isEmpty()) return

        selected.forEach { download ->
            if (download.isPaused) {
                resumeDownload(download)
            } else if (download.status != MangaDownload.State.DOWNLOADING) {
                download.status = MangaDownload.State.QUEUE
            }
        }
        adapter?.notifyDataSetChanged()
        downloadManager.startDownloads()
        clearSelection()
    }

    fun pauseSelected() {
        val selected = selectedItems.value
        if (selected.isEmpty()) return

        selected.forEach(::pauseDownload)
        adapter?.notifyDataSetChanged()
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

    fun pauseDownload(download: MangaDownload) = downloadManager.pauseDownload(download)

    fun resumeDownload(download: MangaDownload) = downloadManager.resumeDownload(download)

    fun clearQueue() {
        downloadManager.clearQueue()
    }

    fun clearCompletedDownloads() {
        downloadManager.clearCompletedDownloads()
    }

    fun clearErrorDownloads() {
        downloadManager.clearErrorDownloads()
    }

    fun reorder(downloads: List<MangaDownload>) {
        val current = downloadManager.queueState.value
        val reordered = reconcileQueueOrder(downloads, current) { it.chapter.id }
        if (reordered != current) downloadManager.reorderQueue(reordered)
        downloadPreferences.downloadQueueSort.set(DownloadQueueSort.ADDED_TIME.name)
    }

    fun cancel(downloads: List<MangaDownload>) {
        downloadManager.cancelQueuedDownloads(downloads)
    }

    fun move(download: MangaDownload, toTop: Boolean) {
        val sections = composeState.value.map { section ->
            section.downloads.map { (it as DownloadQueueEntry.Manga).download }
        }
        reorder(moveToEdge(sections, download, toTop))
    }

    fun moveSeries(download: MangaDownload, toTop: Boolean) {
        val (selected, others) = composeState.value.flatMap { section ->
            section.downloads.map { (it as DownloadQueueEntry.Manga).download }
        }.partition { it.manga.id == download.manga.id }
        reorder(if (toTop) selected + others else others + selected)
    }

    fun cancelSeries(download: MangaDownload) {
        cancel(downloadManager.queueState.value.filter { it.manga.id == download.manga.id })
    }

    fun <R : Comparable<R>> reorderQueue(
        selector: (MangaDownloadItem) -> R,
        reverse: Boolean = false,
    ) {
        val adapter = adapter ?: return
        val newDownloads = mutableListOf<MangaDownload>()
        adapter.headerItems.forEach { headerItem ->
            headerItem as MangaDownloadHeaderItem
            headerItem.subItems = headerItem.subItems.sortedBy(selector).toMutableList().apply {
                if (reverse) {
                    reverse()
                }
            }
            newDownloads.addAll(headerItem.subItems.map { it.download })
        }
        reorder(newDownloads)
    }

    /**
     * Called when the status of a download changes.
     *
     * @param download the download whose status has changed.
     */
    fun onStatusChange(download: MangaDownload) {
        when (download.status) {
            MangaDownload.State.DOWNLOADING -> {
                launchProgressJob(download)
                // Initial update of the downloaded pages
                onUpdateDownloadedPages(download)
            }

            MangaDownload.State.DOWNLOADED -> {
                cancelProgressJob(download)
                onUpdateProgress(download)
                onUpdateDownloadedPages(download)
            }

            MangaDownload.State.ERROR -> cancelProgressJob(download)

            else -> {
                /* unused */
            }
        }
    }

    /**
     * Observe the progress of a download and notify the view.
     *
     * @param download the download to observe its progress.
     */
    private fun launchProgressJob(download: MangaDownload) {
        val job = viewModelScope.launch {
            while (download.pages == null) {
                delay(50.milliseconds)
            }

            val progressFlows = download.pages!!.map(Page::progressFlow)
            combine(progressFlows, Array<Int>::sum)
                .distinctUntilChanged()
                .debounce(50.milliseconds)
                .collectLatest {
                    onUpdateProgress(download)
                }
        }

        // Avoid leaking jobs
        progressJobs.remove(download)?.cancel()

        progressJobs[download] = job
    }

    /**
     * Unsubscribes the given download from the progress subscriptions.
     *
     * @param download the download to unsubscribe.
     */
    private fun cancelProgressJob(download: MangaDownload) {
        progressJobs.remove(download)?.cancel()
    }

    /**
     * Called when the progress of a download changes.
     *
     * @param download the download whose progress has changed.
     */
    private fun onUpdateProgress(download: MangaDownload) {
        getHolder(download)?.notifyProgress()
    }

    /**
     * Called when a page of a download is downloaded.
     *
     * @param download the download whose page has been downloaded.
     */
    fun onUpdateDownloadedPages(download: MangaDownload) {
        getHolder(download)?.notifyDownloadedPages()
    }

    /**
     * Returns the holder for the given download.
     *
     * @param download the download to find.
     * @return the holder of the download or null if it's not bound.
     */
    private fun getHolder(download: MangaDownload): MangaDownloadHolder? {
        return controllerBinding.root.findViewHolderForItemId(download.chapter.id) as? MangaDownloadHolder
    }
}

