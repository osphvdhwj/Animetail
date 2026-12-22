package eu.kanade.tachiyomi.ui.download.anime

import android.content.Context
import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.binding
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import eu.kanade.tachiyomi.animesource.model.Video
import eu.kanade.tachiyomi.data.download.anime.AnimeDownloadManager
import eu.kanade.tachiyomi.data.download.anime.model.AnimeDownload
import eu.kanade.tachiyomi.data.download.anime.videoLabel
import eu.kanade.tachiyomi.ui.download.DownloadQueueEntry
import eu.kanade.tachiyomi.ui.download.DownloadQueueSection
import eu.kanade.tachiyomi.ui.download.moveToEdge
import eu.kanade.tachiyomi.ui.download.reconcileQueueOrder
import eu.kanade.tachiyomi.ui.player.controls.components.sheets.HosterState
import eu.kanade.tachiyomi.ui.player.loader.EpisodeLoader
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.WhileSubscribed
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import logcat.LogPriority
import tachiyomi.core.common.util.lang.launchIO
import tachiyomi.core.common.util.system.logcat
import kotlin.time.Duration.Companion.seconds

@Inject
@ViewModelKey
@ContributesIntoMap(AppScope::class, binding = binding<ViewModel>())
class AnimeDownloadQueueViewModel(
    private val context: Context,
    private val downloadManager: AnimeDownloadManager,
) : ViewModel() {
    val composeState: StateFlow<List<DownloadQueueSection>> = downloadManager.queueState
        .map { downloads ->
            downloads.groupBy { it.source }.map { (source, entries) ->
                DownloadQueueSection(source.id, source.name, entries.map(DownloadQueueEntry::Anime))
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5.seconds), emptyList())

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

    /** Smoothed rates of the downloads transferring, by episode id; only touched by [queueProgress]. */
    private val estimates = HashMap<Long, TransferEstimate>()

    private data class QueueItem(
        val download: AnimeDownload,
        val status: AnimeDownload.State,
        val failure: AnimeDownload.Failure?,
        val active: Boolean,
        val transfer: AnimeDownload.Transfer?,
    )

    private val queueItems = downloadManager.queueState.flatMapLatest { downloads ->
        if (downloads.isEmpty()) {
            flowOf(emptyList())
        } else {
            combine(
                downloads.map { download ->
                    combine(
                        download.statusFlow,
                        download.failureFlow,
                        download.activeFlow,
                        download.transferFlow,
                    ) { s, f, a, t ->
                        QueueItem(download, status = s, failure = f, active = a, transfer = t)
                    }
                },
            ) { it.toList() }
        }
    }

    /** Ticks so a download that stops reporting shows as stalled. */
    private val clock = flow {
        while (true) {
            emit(SystemClock.elapsedRealtime())
            delay(1.seconds)
        }
    }

    /** What each row and the header of the queue show; recomputed on every progress report. */
    val queueProgress: StateFlow<QueueProgress> = combine(
        queueItems,
        downloadManager.isDownloaderRunning,
        clock,
    ) { items, running, now ->
        val states = items.associate { item ->
            val id = item.download.episode.id
            val estimate = item.transfer?.let { sample ->
                val previous = estimates[id]
                if (previous?.sample == sample) previous else TransferEstimator.update(previous, sample)
            }
            if (estimate == null) estimates.remove(id) else estimates[id] = estimate
            id to AnimeDownloadItemState.of(
                status = item.status,
                failure = item.failure,
                active = item.active,
                estimate = estimate,
                downloaderRunning = running,
                nowMs = now,
            )
        }
        estimates.keys.retainAll(states.keys)
        QueueProgress(states, AnimeDownloadQueueSummary.of(states.values, running))
    }
        .distinctUntilChanged()
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5.seconds), QueueProgress())

    data class QueueProgress(
        val items: Map<Long, AnimeDownloadItemState> = emptyMap(),
        val summary: AnimeDownloadQueueSummary? = null,
    )

    /** Continue: failed downloads are retried too. */
    fun startDownloads() = downloadManager.retryFailedAndStartDownloads()

    fun retry(download: AnimeDownload) = downloadManager.retryDownloads(listOf(download))

    private val _otherVideos = MutableStateFlow<OtherVideos?>(null)

    /** The "Retry with another video" dialog, while it's open. */
    val otherVideos: StateFlow<OtherVideos?> = _otherVideos.asStateFlow()
    private var otherVideosJob: Job? = null

    /**
     * Lists the episode's videos for the "Retry with another video" dialog, loading every hoster,
     * lazy ones too. The videos that already failed for this download are left out.
     */
    fun showOtherVideos(download: AnimeDownload) {
        _otherVideos.value = OtherVideos(download, videos = null)
        otherVideosJob?.cancel()
        otherVideosJob = viewModelScope.launchIO {
            val result = try {
                val failed = download.failure?.failedVideos.orEmpty()
                val hosters = EpisodeLoader.getHosters(context, download.episode, download.anime, download.source)
                val videos = hosters
                    .map { async { EpisodeLoader.loadHosterVideos(context, download.source, it, force = true) } }
                    .awaitAll()
                    .filterIsInstance<HosterState.Ready>()
                    .flatMap { hoster ->
                        hoster.videoList.map { OtherVideo(videoLabel(hoster.name, it.videoTitle), it) }
                    }
                    .filterNot { it.label in failed }
                OtherVideos(download, videos = videos)
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                logcat(LogPriority.WARN, e) { "Could not list the videos of ${download.episode.name}" }
                OtherVideos(download, videos = emptyList(), error = e.message ?: e.javaClass.simpleName)
            }
            _otherVideos.update { current -> if (current?.download == download) result else current }
        }
    }

    fun retryWithVideo(video: OtherVideo) {
        val download = _otherVideos.value?.download ?: return
        dismissOtherVideos()
        // A copy: the download updates its video, which is shared with the hoster cache
        downloadManager.retryDownloads(listOf(download), video.video.copy(), video.label)
    }

    fun dismissOtherVideos() {
        otherVideosJob?.cancel()
        _otherVideos.value = null
    }

    data class OtherVideos(
        val download: AnimeDownload,
        /** Null while loading. */
        val videos: List<OtherVideo>?,
        val error: String? = null,
    )

    data class OtherVideo(val label: String, val video: Video)

    fun pauseDownloads() = downloadManager.pauseDownloads()

    fun clearQueue() = downloadManager.clearQueue()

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
    }

    fun cancel(downloads: List<AnimeDownload>) = downloadManager.cancelQueuedDownloads(downloads)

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

    fun <R : Comparable<R>> reorderComposeQueue(selector: (AnimeDownload) -> R, reverse: Boolean = false) {
        reorder(
            composeState.value.flatMap { section ->
                section.downloads.map { (it as DownloadQueueEntry.Anime).download }
                    .sortedBy(selector).let { if (reverse) it.reversed() else it }
            },
        )
    }
}

