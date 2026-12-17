package eu.kanade.tachiyomi.util.chapter

import eu.kanade.domain.items.chapter.model.applyFilters
import eu.kanade.tachiyomi.data.download.manga.MangaDownloadManager
import eu.kanade.tachiyomi.ui.entries.manga.ChapterList
import tachiyomi.domain.entries.manga.model.Manga
import tachiyomi.domain.items.chapter.model.Chapter

/** Gets next unread chapter with filters and sorting applied. */
fun List<Chapter>.getNextUnread(manga: Manga, downloadManager: MangaDownloadManager): Chapter? =
    applyFilters(manga, downloadManager).toList().let { chapters ->
        val index = eu.kanade.tachiyomi.rust.RustCoreEngine.findNextUnseenIndex(
            IntArray(chapters.size) { if (chapters[it].read) 1 else 0 }, manga.sortDescending(),
        )
        chapters.getOrNull(index)
    }

/** Gets next unread chapter with filters and sorting applied. */
fun List<ChapterList.Item>.getNextUnread(manga: Manga): Chapter? =
    applyFilters(manga).toList().let { chapters ->
        val index = eu.kanade.tachiyomi.rust.RustCoreEngine.findNextUnseenIndex(
            IntArray(chapters.size) { if (chapters[it].chapter.read) 1 else 0 }, manga.sortDescending(),
        )
        chapters.getOrNull(index)?.chapter
    }
