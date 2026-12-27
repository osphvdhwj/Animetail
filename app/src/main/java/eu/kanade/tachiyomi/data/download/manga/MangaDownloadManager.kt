package eu.kanade.tachiyomi.data.download.manga

import android.content.Context
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import eu.kanade.tachiyomi.data.download.manga.model.MangaDownload
import eu.kanade.tachiyomi.source.MangaSource
import eu.kanade.tachiyomi.source.model.Page
import eu.kanade.tachiyomi.source.online.HttpSource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.asFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import logcat.LogPriority
import mihon.core.metro.AppCoroutineScope
import tachiyomi.core.common.i18n.stringResource
import tachiyomi.core.common.storage.extension
import tachiyomi.core.common.util.lang.launchIO
import tachiyomi.core.common.util.system.ImageUtil
import tachiyomi.core.common.util.system.logcat
import tachiyomi.domain.category.manga.interactor.GetMangaCategories
import tachiyomi.domain.download.service.DownloadPreferences
import tachiyomi.domain.entries.manga.interactor.GetManga
import tachiyomi.domain.entries.manga.model.Manga
import tachiyomi.domain.items.chapter.interactor.GetChapter
import tachiyomi.domain.items.chapter.model.Chapter
import tachiyomi.domain.source.manga.service.MangaSourceManager
import tachiyomi.i18n.MR

/**
 * This class is used to manage chapter downloads in the application. It must be instantiated once
 * and retrieved through dependency injection. You can use this class to queue new chapters or query
 * downloaded chapters.
 */
@Inject
@SingleIn(AppScope::class)
class MangaDownloadManager(
    @AppCoroutineScope private val scope: CoroutineScope,
    private val context: Context,
    private val provider: MangaDownloadProvider,
    private val cache: MangaDownloadCache,
    private val getCategories: GetMangaCategories,
    private val getManga: GetManga,
    private val getChapter: GetChapter,
    private val sourceManager: MangaSourceManager,
    private val downloadPreferences: DownloadPreferences,
    private val downloader: MangaDownloader,
    private val pendingDeleter: MangaDownloadPendingDeleter,
) {

    val isRunning: Boolean
        get() = downloader.isRunning
    val queueState
        get() = downloader.queueState

    fun downloaderStart() = downloader.start()
    fun downloaderStop(reason: String? = null) = downloader.stop(reason)

    val isDownloaderRunning
        get() = MangaDownloadJob.isRunningFlow(context)

    /**
     * Starts the download worker, which runs the downloader.
     */
    fun startDownloads() {
        if (downloader.isRunning) return

        MangaDownloadJob.start(context, downloader)
    }

    fun pauseDownloads() {
        downloader.pause()
    }

    fun pauseDownload(download: MangaDownload) = downloader.pauseDownload(download)

    fun resumeDownload(download: MangaDownload) {
        downloader.resumeDownload(download)
        startDownloads()
    }

    /**
     * Empties the download queue.
     */
    fun clearQueue() {
        downloader.clearQueue()
        downloader.stop()
    }

    /**
     * Clears downloaded chapters from the queue.
     */
    fun clearCompletedDownloads() {
        downloader.clearCompletedDownloads()
    }

    /**
     * Clears error chapters from the queue.
     */
    fun clearErrorDownloads() {
        downloader.clearErrorDownloads()
    }

    fun getQueuedDownloadOrNull(chapterId: Long): MangaDownload? {
        return queueState.value.find { it.chapter.id == chapterId }
    }

    fun startDownloadNow(chapterId: Long) {
        scope.launch {
            // Resolve database/source data off the UI thread instead of blocking the caller.
            val existingDownload = getQueuedDownloadOrNull(chapterId)
            val toAdd = existingDownload ?: downloadFromChapterId(chapterId) ?: return@launch

            // Queue state is owned by the main thread; re-check there to avoid inserting a
            // duplicate if another action queued this chapter while its data was loading.
            withContext(Dispatchers.Main.immediate) {
                val currentDownload = getQueuedDownloadOrNull(chapterId)
                val download = currentDownload ?: toAdd
                queueState.value.toMutableList().apply {
                    currentDownload?.let { remove(it) }
                    add(0, download)
                    reorderQueue(this)
                }
                startDownloads()
            }
        }
    }

    private suspend fun downloadFromChapterId(chapterId: Long): MangaDownload? {
        val chapter = getChapter.await(chapterId) ?: return null
        val manga = getManga.await(chapter.mangaId) ?: return null
        val source = sourceManager.get(manga.source) as? HttpSource ?: return null

        return MangaDownload(source, manga, chapter)
    }

    /**
     * Reorders the download queue.
     *
     * @param downloads value to set the download queue to
     */
    fun reorderQueue(downloads: List<MangaDownload>) {
        downloader.updateQueue(downloads)
    }

    /**
     * Tells the downloader to enqueue the given list of chapters.
     *
     * @param manga the manga of the chapters.
     * @param chapters the list of chapters to enqueue.
     * @param autoStart whether to start the downloader after enqueing the chapters.
     */
    suspend fun downloadChapters(manga: Manga, chapters: List<Chapter>, autoStart: Boolean = true) {
        if (downloader.queueChapters(manga, chapters, autoStart)) {
            startDownloads()
        }
    }

    fun addDownloadsToStartOfQueue(downloads: List<MangaDownload>) {
        if (downloads.isEmpty()) return
        queueState.value.toMutableList().apply {
            addAll(0, downloads)
            reorderQueue(this)
        }
        startDownloads()
    }

    fun buildPageList(source: MangaSource, manga: Manga, chapter: Chapter): List<Page> {
        val chapterDir = provider.findChapterDir(
            chapterName = chapter.name,
            chapterScanlator = chapter.scanlator,
            chapterUrl = chapter.url,
            mangaTitle = manga.title,
            source = source,
        )
        val files = chapterDir?.listFiles().orEmpty()
            .filter { it.isFile && ImageUtil.isImage(it.name) { it.openInputStream() } }

        if (files.isEmpty()) {
            throw Exception(context.stringResource(MR.strings.page_list_empty_error))
        }

        return files.sortedBy { it.name }
            .mapIndexed { i, file ->
                Page(i, uri = file.uri).apply { status = Page.State.READY }
            }
    }

    /**
     * Returns true if the chapter is downloaded.
     *
     * @param chapterName the name of the chapter to query.
     * @param chapterScanlator scanlator of the chapter to query
     * @param mangaTitle the title of the manga to query.
     * @param sourceId the id of the source of the chapter.
     */
    fun isChapterDownloaded(
        chapterName: String,
        chapterScanlator: String?,
        chapterUrl: String,
        mangaTitle: String,
        sourceId: Long,
    ): Boolean {
        return cache.isChapterDownloaded(chapterName, chapterScanlator, chapterUrl, mangaTitle, sourceId)
    }

    /**
     * Returns true if the chapter is present on disk, bypassing the directory cache.
     *
     * @param chapterName the name of the chapter to query.
     * @param chapterScanlator scanlator of the chapter to query
     * @param mangaTitle the title of the manga to query.
     * @param source the source of the chapter.
     */
    fun isChapterDownloadedOnDisk(
        chapterName: String,
        chapterScanlator: String?,
        chapterUrl: String,
        mangaTitle: String,
        source: MangaSource,
    ): Boolean {
        return provider.findChapterDir(chapterName, chapterScanlator, chapterUrl, mangaTitle, source) != null
    }

    fun getDownloadCount(): Int {
        return cache.getTotalDownloadCount()
    }

    fun getDownloadCount(manga: Manga): Int {
        return cache.getDownloadCount(manga)
    }

    fun getDownloadSize(): Long {
        return cache.getTotalDownloadSize()
    }

    fun getDownloadSize(manga: Manga): Long {
        return cache.getDownloadSize(manga)
    }

    fun cancelQueuedDownloads(downloads: List<MangaDownload>) {
        removeFromDownloadQueue(downloads.map { it.chapter })
    }

    fun deleteChapters(chapters: List<Chapter>, manga: Manga, source: MangaSource) {
        scope.launchIO { deleteChaptersNow(chapters, manga, source) }
    }

    private suspend fun deleteChaptersNow(
        chapters: List<Chapter>,
        manga: Manga,
        source: MangaSource,
        alreadyPending: Boolean = false,
    ): Boolean {
        val filteredChapters = if (alreadyPending) chapters else getChaptersToDelete(chapters, manga)
        if (filteredChapters.isEmpty()) return false
        removeFromDownloadQueue(filteredChapters)
        return downloader.withSourceFolderLock(source.id) {
            val (deleted, mangaDirectoryIsEmpty) = downloader.withChapterLocks(filteredChapters.map { it.id }) {
                val (mangaDir, chapterDirs) = provider.findChapterDirs(filteredChapters, manga, source)
                val allDeleted = chapterDirs.all { it.delete() }
                if (allDeleted) cache.removeChapters(filteredChapters, manga)
                allDeleted to (allDeleted && mangaDir?.listFiles()?.isEmpty() == true)
            }
            if (deleted && mangaDirectoryIsEmpty) deleteMangaDirectoryNow(manga, source)
            deleted
        }
    }

    fun deleteManga(manga: Manga, source: MangaSource, removeQueued: Boolean = true) {
        scope.launchIO { deleteMangaNow(manga, source, removeQueued) }
    }

    private suspend fun deleteMangaNow(manga: Manga, source: MangaSource, removeQueued: Boolean = true) {
        val chapterIds = if (removeQueued) queueState.value.filter { it.manga.id == manga.id }.map { it.chapter.id } else emptyList()
        if (removeQueued) downloader.removeFromQueue(manga)
        downloader.withSourceFolderLock(source.id) {
            downloader.withChapterLocks(chapterIds) {
                deleteMangaDirectoryNow(manga, source)
            }
        }
    }

    private suspend fun deleteMangaDirectoryNow(manga: Manga, source: MangaSource) {
        val mangaDir = provider.findMangaDir(manga.title, source)
        if (mangaDir == null || mangaDir.delete()) {
            cache.removeManga(manga)
        } else {
            logcat(LogPriority.ERROR) { "Failed to delete manga download folder: ${mangaDir.name}" }
        }
        val sourceDir = provider.findSourceDir(source)
        if (sourceDir?.listFiles()?.isEmpty() == true) {
            if (sourceDir.delete()) {
                cache.removeSource(source)
            } else {
                logcat(LogPriority.ERROR) { "Failed to delete source download folder: ${sourceDir.name}" }
            }
        }
    }

    /**
     * Removes [chapters] from the queue. Only their downloads are canceled: the others keep running.
     */
    private fun removeFromDownloadQueue(chapters: List<Chapter>) {
        downloader.removeFromQueue(chapters)

        if (downloader.isRunning && queueState.value.isEmpty()) {
            downloader.stop()
        }
    }

    suspend fun enqueueChaptersToDelete(chapters: List<Chapter>, manga: Manga) {
        pendingDeleter.addChapters(getChaptersToDelete(chapters, manga), manga)
    }

    /**
     * Triggers the execution of the deletion of pending chapters.
     */
    suspend fun deletePendingChapters() {
        for ((manga, chapters) in pendingDeleter.getPendingChapters()) {
            val source = sourceManager.get(manga.source) ?: continue
            if (deleteChaptersNow(chapters, manga, source, alreadyPending = true)) {
                pendingDeleter.acknowledgeDeleted(manga.id, chapters.map { it.id }.toSet())
            }
        }
    }

    suspend fun renameSource(oldSource: MangaSource, newSource: MangaSource) {
        var refreshCache = false
        downloader.withSourceFolderLock(oldSource.id) {
            val oldFolder = provider.findSourceDir(oldSource) ?: return@withSourceFolderLock
            val newName = provider.getSourceDirName(newSource)

            if (oldFolder.name == newName) return@withSourceFolderLock

            val capitalizationChanged = oldFolder.name.equals(newName, ignoreCase = true)
            if (capitalizationChanged) {
                val tempName = newName + MangaDownloader.TMP_DIR_SUFFIX
                if (!oldFolder.renameTo(tempName)) {
                    logcat(LogPriority.ERROR) { "Failed to rename source download folder: ${oldFolder.name}" }
                    return@withSourceFolderLock
                }
                refreshCache = true
            }

            if (!oldFolder.renameTo(newName)) {
                logcat(LogPriority.ERROR) { "Failed to rename source download folder: ${oldFolder.name}" }
            } else {
                refreshCache = true
            }

            // Keep same-source downloads out until the new UniFile paths have been indexed.
            if (refreshCache) {
                cache.invalidateCache()
                cache.awaitIndex()
            }
        }
    }

    suspend fun renameManga(manga: Manga, newTitle: String) {
        val source = sourceManager.getOrStub(manga.source)
        downloader.withSourceFolderLock(source.id) {
        val oldFolder = provider.findMangaDir(manga.title, source) ?: return@withSourceFolderLock
        val newName = provider.getMangaDirName(newTitle)

        if (oldFolder.name == newName) return@withSourceFolderLock

        val chapterIds = queueState.value.filter { it.manga.id == manga.id }.map { it.chapter.id }
        downloader.removeFromQueue(manga)

        downloader.withChapterLocks(chapterIds) {
            val capitalizationChanged = oldFolder.name.equals(newName, ignoreCase = true)
            if (capitalizationChanged) {
                val tempName = newName + MangaDownloader.TMP_DIR_SUFFIX
                if (!oldFolder.renameTo(tempName)) {
                    logcat(LogPriority.ERROR) { "Failed to rename manga download folder: ${oldFolder.name}" }
                    return@withChapterLocks
                }
            }

            if (oldFolder.renameTo(newName)) {
                cache.renameManga(manga, oldFolder, newTitle)
            } else {
                logcat(LogPriority.ERROR) { "Failed to rename manga download folder: ${oldFolder.name}" }
            }
        }
        }
    }

    suspend fun renameChapter(source: MangaSource, manga: Manga, oldChapter: Chapter, newChapter: Chapter) =
        downloader.withSourceFolderLock(source.id) {
        downloader.withChapterLocks(listOf(oldChapter.id)) chapterLock@{
        val oldNames = provider.getValidChapterDirNames(oldChapter.name, oldChapter.scanlator, oldChapter.url)
        val mangaDir = try {
            provider.getMangaDir(manga.title, source)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logcat(LogPriority.ERROR, e) { "Manga download folder doesn't exist. Skipping renaming after source sync" }
            return@chapterLock
        }

        val oldDownload = oldNames.asSequence()
            .mapNotNull { mangaDir.findFile(it) }
            .firstOrNull()
            ?: return@chapterLock

        var newName = provider.getChapterDirName(newChapter.name, newChapter.scanlator, newChapter.url)
        if (oldDownload.isFile && oldDownload.extension == "cbz") {
            newName += ".cbz"
        }

        if (oldDownload.name == newName) return@chapterLock

        if (oldDownload.renameTo(newName)) {
            cache.removeChapter(oldChapter, manga)
            cache.addChapter(newName, mangaDir, manga)
        } else {
            logcat(LogPriority.ERROR) { "Could not rename downloaded chapter: ${oldNames.joinToString()}" }
        }
        }

    }

    private suspend fun getChaptersToDelete(chapters: List<Chapter>, manga: Manga): List<Chapter> {
        val categoriesToExclude = downloadPreferences.removeExcludeCategories.get().map(String::toLong)

        val categoriesForManga = getCategories.await(manga.id)
            .map { it.id }
            .ifEmpty { listOf(0) }
        val filteredCategoryManga = if (categoriesForManga.intersect(categoriesToExclude).isNotEmpty()) {
            chapters.filterNot { it.read }
        } else {
            chapters
        }

        return if (!downloadPreferences.removeBookmarkedChapters.get()) {
            filteredCategoryManga.filterNot { it.bookmark }
        } else {
            filteredCategoryManga
        }
    }

    fun statusFlow(): Flow<MangaDownload> = queueState
        .flatMapLatest { downloads ->
            downloads
                .map { download ->
                    download.statusFlow.drop(1).map { download }
                }
                .merge()
        }
        .onStart {
            emitAll(
                queueState.value.filter { download -> download.status == MangaDownload.State.DOWNLOADING }.asFlow(),
            )
        }

    fun progressFlow(): Flow<MangaDownload> = queueState
        .flatMapLatest { downloads ->
            downloads
                .map { download ->
                    download.progressFlow.drop(1).map { download }
                }
                .merge()
        }
        .onStart {
            emitAll(
                queueState.value.filter { download -> download.status == MangaDownload.State.DOWNLOADING }
                    .asFlow(),
            )
        }
}
