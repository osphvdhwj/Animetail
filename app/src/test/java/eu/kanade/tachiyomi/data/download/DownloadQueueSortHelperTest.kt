package eu.kanade.tachiyomi.data.download

import eu.kanade.tachiyomi.animesource.model.Video
import eu.kanade.tachiyomi.data.download.anime.model.AnimeDownload
import eu.kanade.tachiyomi.data.download.manga.model.MangaDownload
import eu.kanade.tachiyomi.source.model.Page
import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import tachiyomi.domain.download.service.DownloadQueueSort
import tachiyomi.domain.entries.anime.model.Anime
import tachiyomi.domain.entries.manga.model.Manga

class DownloadQueueSortHelperTest {

    private fun animeDownload(
        title: String = "Anime",
        totalBytes: Long = 0L,
        progress: Int = 0,
    ): AnimeDownload {
        val anime = mockk<Anime>()
        every { anime.title } returns title
        return mockk<AnimeDownload>().also {
            every { it.anime } returns anime
            every { it.totalBytes } returns totalBytes
            every { it.progress } returns progress
        }
    }

    private fun mangaDownload(
        title: String = "Manga",
        pageCount: Int? = 0,
        progress: Int = 0,
    ): MangaDownload {
        val manga = mockk<Manga>()
        every { manga.title } returns title
        val pages = pageCount?.let { count -> List(count) { mockk<Page>() } }
        return mockk<MangaDownload>().also {
            every { it.manga } returns manga
            every { it.pages } returns pages
            every { it.progress } returns progress
        }
    }

    @Test
    fun `added time preserves input order for both queue types`() {
        val anime = listOf(animeDownload("third"), animeDownload("first"), animeDownload("second"))
        val manga = listOf(mangaDownload("third"), mangaDownload("first"), mangaDownload("second"))

        assertEquals(anime, DownloadQueueSortHelper.applySort(DownloadQueueSort.ADDED_TIME, anime))
        assertEquals(manga, DownloadQueueSortHelper.applySort(DownloadQueueSort.ADDED_TIME, manga))
    }

    @Test
    fun `title sorts lowercase ascending for mixed case titles`() {
        val anime = listOf(animeDownload("zULU"), animeDownload("alpha"), animeDownload("Bravo"))
        val manga = listOf(mangaDownload("zULU"), mangaDownload("alpha"), mangaDownload("Bravo"))

        assertEquals(
            listOf("alpha", "Bravo", "zULU"),
            DownloadQueueSortHelper.applySort(DownloadQueueSort.TITLE, anime).map { it.anime.title },
        )
        assertEquals(
            listOf("alpha", "Bravo", "zULU"),
            DownloadQueueSortHelper.applySort(DownloadQueueSort.TITLE, manga).map { it.manga.title },
        )
    }

    @Test
    fun `manga size sorts page count descending`() {
        val small = mangaDownload("small", pageCount = 2)
        val large = mangaDownload("large", pageCount = 8)
        val medium = mangaDownload("medium", pageCount = 5)

        assertEquals(
            listOf(large, medium, small),
            DownloadQueueSortHelper.applySort(DownloadQueueSort.SIZE, listOf(small, large, medium)),
        )
    }

    @Test
    fun `manga size treats null page count as zero and places it last`() {
        val missing = mangaDownload("missing", pageCount = null)
        val populated = mangaDownload("populated", pageCount = 3)
        val empty = mangaDownload("empty", pageCount = 0)

        assertEquals(
            listOf(populated, missing, empty),
            DownloadQueueSortHelper.applySort(DownloadQueueSort.SIZE, listOf(missing, populated, empty)),
        )
    }

    @Test
    fun `anime size sorts transfer content length descending`() {
        val small = animeDownload("small", totalBytes = 120L)
        val large = animeDownload("large", totalBytes = 900L)
        val medium = animeDownload("medium", totalBytes = 450L)

        assertEquals(
            listOf(large, medium, small),
            DownloadQueueSortHelper.applySort(DownloadQueueSort.SIZE, listOf(small, large, medium)),
        )
    }

    @Test
    fun `anime size treats missing transfer size as zero and places it last`() {
        val missing = animeDownload("missing", totalBytes = 0L)
        val populated = animeDownload("populated", totalBytes = 256L)

        assertEquals(
            listOf(populated, missing),
            DownloadQueueSortHelper.applySort(DownloadQueueSort.SIZE, listOf(missing, populated)),
        )
    }

    @Test
    fun `progress sorts percentage descending for both queue types`() {
        val animeLow = animeDownload("low", progress = 10)
        val animeHigh = animeDownload("high", progress = 95)
        val animeMid = animeDownload("mid", progress = 50)
        val mangaLow = mangaDownload("low", progress = 10)
        val mangaHigh = mangaDownload("high", progress = 95)
        val mangaMid = mangaDownload("mid", progress = 50)

        assertEquals(
            listOf(animeHigh, animeMid, animeLow),
            DownloadQueueSortHelper.applySort(
                DownloadQueueSort.PROGRESS,
                listOf(animeLow, animeHigh, animeMid),
            ),
        )
        assertEquals(
            listOf(mangaHigh, mangaMid, mangaLow),
            DownloadQueueSortHelper.applySort(
                DownloadQueueSort.PROGRESS,
                listOf(mangaLow, mangaHigh, mangaMid),
            ),
        )
    }

    @Test
    fun `empty single item and equal keys are handled without reordering ties`() {
        val animeA = animeDownload("same", totalBytes = 10L, progress = 50)
        val animeB = animeDownload("same", totalBytes = 10L, progress = 50)
        val mangaA = mangaDownload("same", pageCount = 2, progress = 50)
        val mangaB = mangaDownload("same", pageCount = 2, progress = 50)

        assertEquals(emptyList<AnimeDownload>(), DownloadQueueSortHelper.applySort(DownloadQueueSort.TITLE, emptyList()))
        assertEquals(listOf(animeA), DownloadQueueSortHelper.applySort(DownloadQueueSort.SIZE, listOf(animeA)))
        assertEquals(listOf(animeA, animeB), DownloadQueueSortHelper.applySort(DownloadQueueSort.TITLE, listOf(animeA, animeB)))
        assertEquals(listOf(animeA, animeB), DownloadQueueSortHelper.applySort(DownloadQueueSort.SIZE, listOf(animeA, animeB)))
        assertEquals(listOf(animeA, animeB), DownloadQueueSortHelper.applySort(DownloadQueueSort.PROGRESS, listOf(animeA, animeB)))

        assertEquals(emptyList<MangaDownload>(), DownloadQueueSortHelper.applySort(DownloadQueueSort.TITLE, emptyList()))
        assertEquals(listOf(mangaA), DownloadQueueSortHelper.applySort(DownloadQueueSort.SIZE, listOf(mangaA)))
        assertEquals(listOf(mangaA, mangaB), DownloadQueueSortHelper.applySort(DownloadQueueSort.TITLE, listOf(mangaA, mangaB)))
        assertEquals(listOf(mangaA, mangaB), DownloadQueueSortHelper.applySort(DownloadQueueSort.SIZE, listOf(mangaA, mangaB)))
        assertEquals(listOf(mangaA, mangaB), DownloadQueueSortHelper.applySort(DownloadQueueSort.PROGRESS, listOf(mangaA, mangaB)))
    }
}
