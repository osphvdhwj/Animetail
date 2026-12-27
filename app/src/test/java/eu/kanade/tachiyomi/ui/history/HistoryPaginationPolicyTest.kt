package eu.kanade.tachiyomi.ui.history

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class HistoryPaginationPolicyTest {

    @Test
    fun `page response applies only to the exact active query sort and generation`() {
        val active = HistoryPageRequest(query = "needle", sortMode = 1, generation = 8L)

        assertTrue(isCurrentHistoryPageRequest(active, active))
        assertFalse(isCurrentHistoryPageRequest(
            HistoryPageRequest(query = "old", sortMode = 1, generation = 7L),
            active,
        ))
        assertFalse(isCurrentHistoryPageRequest(
            HistoryPageRequest(query = "needle", sortMode = 0, generation = 8L),
            active,
        ))
        assertFalse(isCurrentHistoryPageRequest(
            HistoryPageRequest(query = "needle", sortMode = 1, generation = 7L),
            active,
        ))
    }
}
