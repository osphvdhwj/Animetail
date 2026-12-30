package eu.kanade.tachiyomi.ui.download.anime

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.binding
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import eu.kanade.tachiyomi.data.download.anime.AnimeDownloadManager
import eu.kanade.tachiyomi.data.download.anime.model.AnimeDownload
import eu.kanade.tachiyomi.ui.download.DownloadQueueEntry
import eu.kanade.tachiyomi.ui.download.DownloadQueueSection
import eu.kanade.tachiyomi.ui.download.moveToEdge
import eu.kanade.tachiyomi.ui.download.reconcileQueueOrder
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.WhileSubscribed
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import tachiyomi.domain.download.service.DownloadPreferences
import tachiyomi.domain.download.service.DownloadQueueSort
import kotlin.time.Duration.Companion.seconds

@Inject
@ViewModelKey
@ContributesIntoMap(AppScope::class, binding = binding<ViewModel>())
class AnimeDownloadQueueViewModel(
    private val downloadManager: AnimeDownloadManager,
    private val downloadPreferences: DownloadPreferences,
) : ViewModel() {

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

    private val selectedIds = MutableStateFlow<Set<Long>>(emptySet())

    val selectedItems: StateFlow<List<AnimeDownload>> = combine(
        downloadManager.queueState,
        selectedIds,
    ) { downloads, ids ->
        downloads.filter { it.episode.id in ids }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5.seconds), emptyList())

    fun toggleSelection(download: AnimeDownload) {
        selectedIds.update { ids ->
            if (download.episode.id in ids) ids - download.episode.id else ids + download.episode.id
        }
    }

    fun clearSelection() {
        selectedIds.value = emptySet()
    }

    fun deleteSelected() {
        cancel(selectedItems.value)
        clearSelection()
    }

    fun startSelected() {
        val selected = selectedItems.value
        if (selected.isEmpty()) return

        // The downloads are already in the queue; set them back to QUEUE if they are not active.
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

    val isDownloaderRunning = downloadManager.isDownloaderRunning
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5.seconds), false)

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
}
