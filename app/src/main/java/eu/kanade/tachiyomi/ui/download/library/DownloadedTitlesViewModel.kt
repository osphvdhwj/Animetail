package eu.kanade.tachiyomi.ui.download.library

import android.content.Context
import android.net.Uri
import android.util.LruCache
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hippo.unifile.UniFile
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.binding
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import eu.kanade.domain.items.chapter.interactor.SetReadStatus
import eu.kanade.domain.items.episode.interactor.SetSeenStatus
import eu.kanade.tachiyomi.data.download.anime.AnimeDownloadCache
import eu.kanade.tachiyomi.data.download.anime.AnimeDownloadManager
import eu.kanade.tachiyomi.data.download.anime.AnimeDownloadProvider
import eu.kanade.tachiyomi.data.download.manga.MangaDownloadCache
import eu.kanade.tachiyomi.data.download.manga.MangaDownloadManager
import eu.kanade.tachiyomi.data.download.manga.MangaDownloadProvider
import eu.kanade.tachiyomi.ui.download.library.data.DownloadedAnime
import eu.kanade.tachiyomi.ui.download.library.data.DownloadedMedia
import eu.kanade.tachiyomi.ui.download.library.data.DownloadedManga
import eu.kanade.tachiyomi.ui.download.library.data.DownloadThumbnails
import eu.kanade.tachiyomi.ui.download.library.data.DownloadedVideoMetadata
import eu.kanade.tachiyomi.ui.download.library.data.readVideoDuration
import eu.kanade.tachiyomi.ui.download.library.data.readVideoMetadata
import eu.kanade.tachiyomi.ui.download.library.data.IndexedTitle
import eu.kanade.tachiyomi.ui.download.library.model.DownloadCatalog
import eu.kanade.tachiyomi.ui.download.library.model.DownloadedTitle
import eu.kanade.tachiyomi.ui.download.library.model.DownloadedTitleDetails
import eu.kanade.tachiyomi.ui.download.library.model.DownloadedFile
import eu.kanade.tachiyomi.ui.download.library.model.DownloadedItem
import eu.kanade.tachiyomi.ui.download.library.model.DownloadVolume
import eu.kanade.tachiyomi.ui.download.library.model.DownloadsState
import eu.kanade.tachiyomi.util.storage.DiskUtil
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.job
import kotlinx.coroutines.plus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import logcat.LogPriority
import tachiyomi.core.common.storage.displayablePath
import tachiyomi.core.common.util.system.logcat
import tachiyomi.data.handlers.anime.AnimeDatabaseHandler
import tachiyomi.data.handlers.manga.MangaDatabaseHandler
import tachiyomi.domain.entries.anime.interactor.GetAnime
import tachiyomi.domain.entries.manga.interactor.GetManga
import tachiyomi.domain.items.chapter.repository.ChapterRepository
import tachiyomi.domain.items.episode.repository.EpisodeRepository
import tachiyomi.domain.source.anime.service.AnimeSourceManager
import tachiyomi.domain.source.manga.service.MangaSourceManager
import tachiyomi.domain.storage.service.StorageManager
import java.util.concurrent.ConcurrentHashMap

@Inject
@ViewModelKey
@ContributesIntoMap(AppScope::class, binding = binding<ViewModel>())
internal class DownloadedTitlesViewModel(
    animeDb: AnimeDatabaseHandler,
    mangaDb: MangaDatabaseHandler,
    animeCache: AnimeDownloadCache,
    mangaCache: MangaDownloadCache,
    private val animeDownloads: AnimeDownloadManager,
    private val mangaDownloads: MangaDownloadManager,
    animeSources: AnimeSourceManager,
    mangaSources: MangaSourceManager,
    episodes: EpisodeRepository,
    chapters: ChapterRepository,
    getAnime: GetAnime,
    getManga: GetManga,
    animeProvider: AnimeDownloadProvider,
    mangaProvider: MangaDownloadProvider,
    private val storageManager: StorageManager,
    private val context: Context,
    setSeenStatus: SetSeenStatus,
    setReadStatus: SetReadStatus,
) : ViewModel() {

    private val animeMedia = DownloadedAnime(
        animeDb,
        animeCache,
        animeDownloads,
        animeSources,
        episodes,
        getAnime,
        animeProvider,
        setSeenStatus,
    )
    private val mangaMedia = DownloadedManga(
        mangaDb,
        mangaCache,
        mangaDownloads,
        mangaSources,
        chapters,
        getManga,
        mangaProvider,
        setReadStatus,
    )

    val queueSize: Flow<Int> = combine(animeDownloads.queueState, mangaDownloads.queueState) { anime, manga ->
        anime.size + manga.size
    }

    private val videoDurations = LruCache<Pair<Uri, Long>, Long>(256)
    private val videoMetadataCache = LruCache<Pair<Uri, Long>, DownloadedVideoMetadata>(128)
    private val thumbnails = DownloadThumbnails(context)
    private val metadataDispatcher = Dispatchers.IO.limitedParallelism(2)

    private val reloads = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    private val measuredFolders = ConcurrentHashMap<android.net.Uri, MeasuredFolder>()
    private val animeCatalog = animeMedia.catalog().asDownloadsState()
    private val mangaCatalog = mangaMedia.catalog().asDownloadsState()
    private val titleDetails = object : LinkedHashMap<Pair<Boolean, Long>, OpenTitle>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<Pair<Boolean, Long>, OpenTitle>): Boolean {
            if (size <= MAX_OPEN_TITLES) return false
            eldest.value.scope.cancel()
            return true
        }
    }

    private fun media(anime: Boolean): DownloadedMedia = if (anime) animeMedia else mangaMedia

    fun titles(anime: Boolean): StateFlow<DownloadsState<DownloadCatalog>> =
        if (anime) animeCatalog else mangaCatalog

    /**
     * Keep a small LRU of open detail subscriptions. Each remains live while cached so returning from playback
     * preserves the last state, while old detail subscriptions are cancelled when the cache is full.
     */
    fun details(anime: Boolean, id: Long): StateFlow<DownloadsState<DownloadedTitleDetails?>> =
        titleDetails.getOrPut(anime to id) {
            val scope = viewModelScope + SupervisorJob(viewModelScope.coroutineContext.job)
            OpenTitle(scope, media(anime).details(id).asDownloadsState(scope))
        }.state

    /** Re-emits the catalog and detail flows after a recoverable loading error. */
    fun retry() {
        reloads.tryEmit(Unit)
    }

    /** Keeps the previous value while a new source emission is being processed. */
    private fun <T> Flow<T>.asDownloadsState(
        scope: CoroutineScope = viewModelScope,
    ): StateFlow<DownloadsState<T>> = reloads
        .onStart { emit(Unit) }
        .flatMapLatest {
            map<T, DownloadsState<T>> { DownloadsState.Ready(it) }
                .catch { error ->
                    if (error is CancellationException) throw error
                    logcat(LogPriority.ERROR, error)
                    emit(DownloadsState.Failed)
                }
        }
        .flowOn(Dispatchers.IO)
        .stateIn(scope, SharingStarted.Lazily, DownloadsState.Loading)

    /**
     * Measure each title folder once per indexed folder/count. The adapter's readFiles implementation sums
     * standalone supported files and the files inside downloaded episode/chapter directories.
     */
    private fun DownloadedMedia.catalog(): Flow<DownloadCatalog> =
        titles().distinctUntilChanged().transformLatest { entries ->
            val volume = downloadVolume()
            val outdated = entries.filter { entry ->
                entry.folder != null && measuredFolders[entry.folder.uri]?.isCurrent(entry) != true
            }
            val measuring = outdated.isNotEmpty()
            emit(DownloadCatalog(entries.map(::withMeasuredSize), volume, measuring))
            if (outdated.isEmpty()) return@transformLatest

            outdated.distinctBy { it.folder?.uri }.forEach { entry ->
                val folder = entry.folder ?: return@forEach
                val files = try {
                    readFiles(folder, includeDetails = false)
                } catch (error: CancellationException) {
                    throw error
                } catch (error: Exception) {
                    logcat(LogPriority.WARN, error) { "Couldn't measure a Downloads Library title folder" }
                    null
                }
                if (files == null) {
                    measuredFolders.remove(folder.uri)
                } else {
                    measuredFolders[folder.uri] = MeasuredFolder(
                        folder = folder,
                        count = entry.title.count,
                        bytes = files.bytes,
                        latestModifiedAt = files.latestModifiedAt,
                    )
                }
            }
            emit(DownloadCatalog(entries.map(::withMeasuredSize), volume, measuring = false))
        }

    private fun withMeasuredSize(entry: IndexedTitle): DownloadedTitle {
        val folder = entry.folder ?: return entry.title
        val measured = measuredFolders[folder.uri]
        return entry.title.copy(
            bytes = measured?.bytes,
            folderUri = folder.uri,
            latestModifiedAt = measured?.latestModifiedAt ?: 0L,
        )
    }

    private fun downloadVolume(): DownloadVolume? = storageManager.getDownloadsDirectory()?.let { directory ->
        DownloadVolume(
            path = directory.displayablePath,
            availableBytes = DiskUtil.getAvailableStorageSpace(directory).takeIf { it >= 0 },
            totalBytes = DiskUtil.getTotalStorageSpace(directory).takeIf { it > 0 },
        )
    }

    suspend fun videoDuration(file: DownloadedFile): Long? {
        val uri = file.videoUri ?: return null
        val key = uri to file.modifiedAt
        videoDurations.get(key)?.let { return it }
        return withContext(metadataDispatcher) {
            readVideoDuration(context, uri)?.also { videoDurations.put(key, it) }
        }
    }

    suspend fun videoMetadata(file: DownloadedFile): DownloadedVideoMetadata? {
        val uri = file.videoUri ?: return null
        val key = uri to file.modifiedAt
        videoMetadataCache.get(key)?.let { return it }
        return withContext(metadataDispatcher) {
            try {
                readVideoMetadata(context, uri, file.fileName)
                    ?.also { videoMetadataCache.put(key, it) }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                logcat(LogPriority.WARN, error) { "Couldn't read downloaded video metadata" }
                null
            }
        }
    }

    suspend fun downloadedThumbnail(file: DownloadedFile): String? =
        withContext(metadataDispatcher) { thumbnails.getOrCreate(file) }

    fun cachedThumbnail(file: DownloadedFile): String? = thumbnails.cached(file)

    fun indexing(anime: Boolean): StateFlow<Boolean> = media(anime).indexing

    fun refresh(anime: Boolean) = media(anime).refresh()

    suspend fun awaitIndex(anime: Boolean) = media(anime).awaitIndex()

    suspend fun downloadedSelection(anime: Boolean, titleIds: List<Long>): Map<Long, List<Long>> =
        media(anime).downloadedSelection(titleIds)

    suspend fun deleteSelection(anime: Boolean, selection: Map<Long, Set<Long>>) =
        media(anime).deleteSelection(selection)

    suspend fun isOnDisk(anime: Boolean, titleId: Long, itemId: Long): Boolean =
        media(anime).isOnDisk(titleId, itemId)

    suspend fun updateFinished(anime: Boolean, titleId: Long, item: DownloadedItem): Boolean =
        media(anime).updateFinished(titleId, item)

    suspend fun updateBookmark(anime: Boolean, titleId: Long, item: DownloadedItem): Boolean =
        media(anime).updateBookmark(titleId, item)

    suspend fun setFinished(anime: Boolean, selection: Map<Long, List<Long>>, finished: Boolean): Boolean =
        media(anime).setFinished(selection, finished)

    suspend fun setBookmarks(anime: Boolean, titleId: Long, ids: Set<Long>, bookmarked: Boolean) =
        media(anime).setBookmarks(titleId, ids, bookmarked)

    override fun onCleared() {
        titleDetails.values.forEach { it.scope.cancel() }
        titleDetails.clear()
        super.onCleared()
    }
}

private class OpenTitle(
    val scope: CoroutineScope,
    val state: StateFlow<DownloadsState<DownloadedTitleDetails?>>,
)

private const val MAX_OPEN_TITLES = 3

private class MeasuredFolder(
    private val folder: UniFile,
    private val count: Int,
    val bytes: Long?,
    val latestModifiedAt: Long,
) {
    /** The providers create new UniFile wrappers when the download cache indexes the disk again. */
    fun isCurrent(entry: IndexedTitle): Boolean =
        folder.uri == entry.folder?.uri && count == entry.title.count
}
