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
class MangaDownloadQueueViewModel(
    private val downloadManager: MangaDownloadManager,
    private val downloadPreferences: DownloadPreferences,
) : ViewModel() {

    val composeState: StateFlow<List<DownloadQueueSection>> = downloadManager.queueState
        .map { downloads ->
            downloads.groupBy { it.source }.map { (source, entries) ->
                DownloadQueueSection(source.id, source.name, entries.map(DownloadQueueEntry::Manga))
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5.seconds), emptyList())

    private val selectedIds = MutableStateFlow<Set<Long>>(emptySet())

    val selectedItems: StateFlow<List<MangaDownload>> = combine(
        downloadManager.queueState,
        selectedIds,
    ) { downloads, ids ->
        downloads.filter { it.chapter.id in ids }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5.seconds), emptyList())

    fun toggleSelection(download: MangaDownload) {
        selectedIds.update { ids ->
            if (download.chapter.id in ids) ids - download.chapter.id else ids + download.chapter.id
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

        selected.forEach { download ->
            if (download.isPaused) {
                resumeDownload(download)
            } else if (download.status != MangaDownload.State.DOWNLOADING) {
                download.status = MangaDownload.State.QUEUE
            }
        }
        downloadManager.startDownloads()
        clearSelection()
    }

    fun pauseSelected() {
        val selected = selectedItems.value
        if (selected.isEmpty()) return

        selected.forEach(::pauseDownload)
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
}
