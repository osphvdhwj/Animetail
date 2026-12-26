package eu.kanade.presentation.history.components

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class HistoryContinueWatchingRowTest {

    private val item = HistoryContinueWatchingItem(
        key = "1",
        title = "Entry",
        subtitle = "Episode 1",
        coverData = null,
        progress = null,
        onClick = {},
    )

    @Test
    fun `row is hidden during selection and when empty`() {
        assertFalse(shouldShowHistoryContinueRow(selectionMode = true, items = listOf(item)))
        assertFalse(shouldShowHistoryContinueRow(selectionMode = false, items = emptyList()))
    }

    @Test
    fun `row is shown when there are items outside selection mode`() {
        assertTrue(shouldShowHistoryContinueRow(selectionMode = false, items = listOf(item)))
    }
}
