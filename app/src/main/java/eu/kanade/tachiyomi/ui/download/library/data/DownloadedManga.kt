package eu.kanade.tachiyomi.ui.download.library.data

import com.hippo.unifile.UniFile
import eu.kanade.domain.items.chapter.interactor.SetReadStatus
import eu.kanade.tachiyomi.data.download.manga.MangaDownloadCache
import eu.kanade.tachiyomi.data.download.manga.MangaDownloadManager
import eu.kanade.tachiyomi.data.download.manga.MangaDownloadProvider
import eu.kanade.tachiyomi.ui.download.library.domain.inPlaybackOrder
import eu.kanade.tachiyomi.ui.download.library.domain.visibleDownload
import eu.kanade.tachiyomi.ui.download.library.domain.visibleDownloads
import eu.kanade.tachiyomi.ui.download.library.model.DownloadedFiles
import eu.kanade.tachiyomi.ui.download.library.model.DownloadedItem
import eu.kanade.tachiyomi.ui.download.library.model.DownloadedTitle
import eu.kanade.tachiyomi.ui.download.library.model.DownloadedTitleDetails
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import tachiyomi.data.entries.manga.MangaMapper.mapManga
import tachiyomi.data.handlers.manga.MangaDatabaseHandler
import tachiyomi.domain.entries.manga.interactor.GetManga
import tachiyomi.domain.entries.manga.model.Manga
import tachiyomi.domain.entries.manga.model.asMangaCover
import tachiyomi.domain.items.chapter.model.ChapterUpdate
import tachiyomi.domain.items.chapter.repository.ChapterRepository
import tachiyomi.domain.source.manga.service.MangaSourceManager

internal class DownloadedManga(
    private val db: MangaDatabaseHandler,
    private val cache: MangaDownloadCache,
    private val downloads: MangaDownloadManager,
    private val sources: MangaSourceManager,
    private val chapters: ChapterRepository,
    private val getManga: GetManga,
    private val provider: MangaDownloadProvider,
    private val setReadStatus: SetReadStatus,
) : DownloadedMedia {

    private val hiddenIds = db.hiddenMangaIds()

    override val indexing: StateFlow<Boolean> = cache.isInitializing

    override fun titles(): Flow<List<IndexedTitle>> = visibleDownloads(
        titles = db.subscribeToList { mangasQueries.getAllManga(::mapManga) },
        changes = cache.changes,
        secretIds = hiddenIds,
        id = Manga::id,
        parentId = { null },
    ).map { titles ->
        val sourceNames = mutableMapOf<Long, String>()
        titles.mapNotNull { title ->
            val count = cache.getDownloadCount(title)
            if (count == 0) return@mapNotNull null
            val source = sourceNames.getOrPut(title.source) { sources.getOrStub(title.source).name }
            IndexedTitle(title.downloadedTitle(count, source), provider.findMangaDir(title.title, sources.getOrStub(title.source)))
        }
    }

    override fun details(id: Long): Flow<DownloadedTitleDetails?> {
        val visibleTitle = visibleDownload(
            title = db.subscribeToOneOrNull { mangasQueries.getMangaById(id, ::mapManga) }.distinctUntilChanged(),
            changes = cache.changes,
            secretIds = hiddenIds,
            id = Manga::id,
            parentId = { null },
        )
        val files = visibleTitle.map { title ->
            title ?: return@map null
            val source = sources.getOrStub(title.source)
            val indexed = title.downloadedTitle(cache.getDownloadCount(title), source.name)
            val files = readDownloadedFiles(provider.findMangaDir(title.title, sources.getOrStub(title.source)), anime = false, includeDetails = true)
            TitleFiles(title, indexed.copy(bytes = files?.bytes), files)
        }
        val chapterItems = flow { emitAll(chapters.getChapterByMangaIdAsFlow(id)) }
        return combine(files, chapterItems) { entry, items ->
            entry?.let { (title, card, files) ->
                val downloaded = items.inPlaybackOrder { it.sourceOrder }.mapNotNull { chapter ->
                    if (!cache.isChapterDownloaded(
                            chapter.name,
                            chapter.scanlator,
                            chapter.url,
                            title.title,
                            title.source,
                            false,
                        )
                    ) {
                        return@mapNotNull null
                    }
                    val names = provider.getValidChapterDirNames(chapter.name, chapter.scanlator, chapter.url)
                    DownloadedItem(
                        id = chapter.id,
                        sourceOrder = chapter.sourceOrder,
                        name = chapter.name,
                        scanlator = chapter.scanlator,
                        finished = chapter.read,
                        bookmarked = chapter.bookmark,
                        position = chapter.lastPageRead,
                        number = chapter.chapterNumber.takeIf { it.isFinite() && it >= 0 },
                        file = names.firstNotNullOfOrNull { files?.byName?.get(it) },
                    )
                }
                DownloadedTitleDetails(card, downloaded, title.description, title.genre.orEmpty())
            }
        }
    }

    override suspend fun readFiles(folder: UniFile, includeDetails: Boolean): DownloadedFiles? =
        readDownloadedFiles(folder, anime = false, includeDetails = includeDetails)

    override suspend fun isOnDisk(titleId: Long, itemId: Long): Boolean {
        val title = getManga.await(titleId) ?: return false
        val item = chapters.getChapterById(itemId)?.takeIf { it.mangaId == titleId } ?: return false
        return downloads.isChapterDownloaded(item.name, item.scanlator, item.url, title.title, title.source, skipCache = true)
    }

    override suspend fun downloadedSelection(titleIds: List<Long>): Map<Long, List<Long>> =
        titleIds.associateWith { id ->
            val title = getManga.await(id) ?: return@associateWith emptyList()
            chapters.getChapterByMangaId(id).filter { chapter ->
                downloads.isChapterDownloaded(
                    chapter.name,
                    chapter.scanlator,
                    chapter.url,
                    title.title,
                    title.source,
                    skipCache = true,
                )
            }.map { it.id }
        }

    override suspend fun setFinished(selection: Map<Long, List<Long>>, finished: Boolean): Boolean {
        val selected = selection.mapValues { (_, items) -> items.toSet() }.flatMap { (title, items) ->
            chapters.getChapterByMangaId(title).filter { it.id in items }
        }
        return setReadStatus.await(finished, *selected.toTypedArray()) !is SetReadStatus.Result.InternalError
    }

    override suspend fun setBookmarks(titleId: Long, ids: Set<Long>, bookmarked: Boolean) {
        val updates = chapters.getChapterByMangaId(titleId).filter { it.id in ids }
            .map { ChapterUpdate(id = it.id, bookmark = bookmarked) }
        chapters.updateAllChapters(updates)
    }

    override suspend fun updateFinished(titleId: Long, item: DownloadedItem): Boolean {
        val chapter = chapters.getChapterById(item.id)?.takeIf { it.mangaId == titleId } ?: return false
        return setReadStatus.await(!item.finished, chapter) !is SetReadStatus.Result.InternalError
    }

    override suspend fun updateBookmark(titleId: Long, item: DownloadedItem): Boolean {
        val chapter = chapters.getChapterById(item.id)?.takeIf { it.mangaId == titleId } ?: return false
        chapters.updateChapter(ChapterUpdate(id = chapter.id, bookmark = !item.bookmarked))
        return true
    }

    override suspend fun deleteSelection(selection: Map<Long, Set<Long>>) {
        for ((titleId, ids) in selection) {
            if (ids.isEmpty()) continue
            val title = getManga.await(titleId) ?: continue
            val items = chapters.getChapterByMangaId(titleId).filter { it.id in ids }
            downloads.deleteChapters(items, title, sources.getOrStub(title.source))
        }
    }

    override fun refresh() {
        cache.invalidateCache()
    }

    override suspend fun awaitIndex() = kotlinx.coroutines.coroutineScope {
        val completed = async(start = kotlinx.coroutines.CoroutineStart.UNDISPATCHED) {
            cache.changes.drop(2).first()
        }
        cache.invalidateCache()
        completed.await()
    }
}

private fun Manga.downloadedTitle(count: Int, sourceName: String) =
    DownloadedTitle(id, title, source, sourceName, favorite, asMangaCover(), count)
