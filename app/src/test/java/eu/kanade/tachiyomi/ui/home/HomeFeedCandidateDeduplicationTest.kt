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
}
