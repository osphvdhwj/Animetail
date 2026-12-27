package eu.kanade.tachiyomi.ui.home

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class HomeFeedCandidateDeduplicationTest {

    @Test
    fun `precomputed canonical keys keep the first candidate in stable order`() {
        val keys = listOf(
            HomeCandidateKey(MediaType.ANIME, 1L, 100L),
            HomeCandidateKey(MediaType.ANIME, 1L, 100L),
            HomeCandidateKey(MediaType.MOVIES, 1L, 100L),
            HomeCandidateKey(MediaType.ANIME, 2L, 100L),
            HomeCandidateKey(MediaType.ANIME, 1L, 200L),
        )

        assertEquals(
            listOf(0, 2, 3, 4),
            distinctIndicesByKey(keys.size) { keys[it] },
        )
    }
    @Test
    fun `manga history index preserves first match and supports constant-time lookup`() {
        data class Entry(val id: Long, val title: String)

        val indexed = indexFirstByKey(
            listOf(
                Entry(1L, "first"),
                Entry(2L, "second"),
                Entry(1L, "duplicate"),
            ),
        ) { it.id }

        assertEquals(2, indexed.size)
        assertEquals("first", indexed[1L]?.title)
        assertEquals("second", indexed[2L]?.title)
    }

    @Test
    fun `candidate pools preserve source ordering without truncating entries`() {
        val remoteAnime = listOf("remote-anime")
        val remoteManga = listOf("remote-manga")
        val remoteMovies = listOf("remote-movie")
        val libraryAnime = listOf("library-anime")
        val libraryManga = listOf("library-manga")

        assertEquals(
            listOf("library-anime", "library-manga"),
            buildHomeCandidatePool(HeroSource.LIBRARY_ONLY, remoteAnime, remoteManga, remoteMovies, libraryAnime, libraryManga),
        )
        assertEquals(
            listOf("remote-anime", "remote-manga", "remote-movie"),
            buildHomeCandidatePool(HeroSource.TRACKERS_ONLY, remoteAnime, remoteManga, remoteMovies, libraryAnime, libraryManga),
        )
        assertEquals(
            listOf("remote-anime", "remote-manga", "remote-movie", "library-anime", "library-manga"),
            buildHomeCandidatePool(HeroSource.BOTH, remoteAnime, remoteManga, remoteMovies, libraryAnime, libraryManga),
        )
    }

    @Test
    fun `top genres counts in one pass and preserves stable ties`() {
        assertEquals(
            "action,drama",
            topLibraryGenres(
                sequenceOf("Action, Drama", "action, Comedy", "Drama"),
                limit = 2,
            ),
        )
    }

}
