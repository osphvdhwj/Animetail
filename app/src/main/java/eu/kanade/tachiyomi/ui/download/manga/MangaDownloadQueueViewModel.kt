package eu.kanade.tachiyomi.ui.download.manga

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.binding
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import eu.kanade.tachiyomi.data.download.manga.MangaDownloadManager
import eu.kanade.tachiyomi.data.download.manga.model.MangaDownload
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
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlin.time.Duration.Companion.seconds

@Inject
@ViewModelKey
@ContributesIntoMap(AppScope::class, binding = binding<ViewModel>())
class MangaDownloadQueueViewModel(
    private val downloadManager: MangaDownloadManager,
) : ViewModel() {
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

                    R.id.pause_download -> item.download.status = MangaDownload.State.ERROR
                    R.id.resume_download -> {
                        item.download.status = MangaDownload.State.QUEUE
                        downloadManager.startDownloads()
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
            if (download.status != MangaDownload.State.DOWNLOADING) {
                download.status = MangaDownload.State.QUEUE
            }
        }
        downloadManager.startDownloads()
        clearSelection()
    }
    
    fun pauseSelected() {
        val selected = selectedItems.value
        if (selected.isEmpty()) return
        
        selected.forEach { download ->
            if (download.status == MangaDownload.State.DOWNLOADING || download.status == MangaDownload.State.QUEUE) {
                download.status = MangaDownload.State.ERROR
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

    fun startDownloads() = downloadManager.startDownloads()

    fun pauseDownloads() = downloadManager.pauseDownloads()

    fun clearQueue() = downloadManager.clearQueue()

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
    }

    fun cancel(downloads: List<MangaDownload>) = downloadManager.cancelQueuedDownloads(downloads)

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

    fun <R : Comparable<R>> reorderComposeQueue(selector: (MangaDownload) -> R, reverse: Boolean = false) {
        reorder(
            composeState.value.flatMap { section ->
                section.downloads.map { (it as DownloadQueueEntry.Manga).download }
                    .sortedBy(selector).let { if (reverse) it.reversed() else it }
            },
        )
    }
}

