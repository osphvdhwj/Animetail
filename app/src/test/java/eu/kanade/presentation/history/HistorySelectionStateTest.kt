package eu.kanade.presentation.history

import eu.kanade.domain.history.HistoryContent
import eu.kanade.domain.history.HistoryEntry
import eu.kanade.domain.history.HistoryMedia
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HistorySelectionStateTest {

    private fun entry(id: Long, titleId: Long = 1L): HistoryEntry = HistoryEntry(
        historyId = id,
        itemId = id,
        titleId = titleId,
        title = "Title $titleId",
        sourceName = "Source",
        number = 1.0,
        itemName = "Episode 1",
        viewedAt = 1L,
        coverData = Any(),
        backdropData = null,
        isInLibrary = true,
        isSeen = false,
        progress = null,
    )

    private fun stateWith(vararg ids: Long): HistorySelectionState {
        val content = HistoryContent.from(ids.map { entry(it) })
        val state = HistorySelectionState()
        state.content = content
        return state
    }

    @Test
    fun beginOnUnselectedAddsAndActivates() {
        val state = stateWith(1L, 2L)
        state.beginDragSelect(listOf(1L), "row-1")
        assertTrue(state.isSelected(listOf(1L)))
        assertTrue(state.isActive)
        assertTrue(state.dragSelecting)
    }

    @Test
    fun beginOnSelectedRemoves() {
        val state = stateWith(1L, 2L)
        state.toggle(listOf(1L))
        assertTrue(state.isSelected(listOf(1L)))
        state.beginDragSelect(listOf(1L), "row-1")
        assertFalse(state.isSelected(listOf(1L)))
        assertFalse(state.dragSelecting == false) // still selecting
    }

    @Test
    fun dragOverAddsNewKeys() {
        val state = stateWith(1L, 2L, 3L)
        state.beginDragSelect(listOf(1L), "row-1")
        state.dragOver(listOf(2L), "row-2")
        assertTrue(state.isSelected(listOf(1L, 2L)))
        state.dragOver(listOf(2L), "row-2") // duplicate key ignored
        state.endDragSelect()
        assertFalse(state.dragSelecting)
    }

    @Test
    fun duplicateKeysIgnored() {
        val state = stateWith(1L)
        state.beginDragSelect(listOf(1L), "k")
        state.dragOver(listOf(1L), "k")
        assertEquals(1, state.entries.size)
    }

    @Test
    fun clearResets() {
        val state = stateWith(1L)
        state.toggle(listOf(1L))
        assertTrue(state.isActive)
        state.clear()
        assertFalse(state.isActive)
        assertFalse(state.dragSelecting)
    }

    @Test
    fun selectAllSelectsAll() {
        val state = stateWith(1L, 2L)
        state.selectAll()
        assertTrue(state.isSelected(listOf(1L, 2L)))
    }

    @Test
    fun dragOverRemovesOnSelectedStart() {
        val state = stateWith(1L, 2L, 3L)
        state.toggle(listOf(1L, 2L, 3L))
        state.beginDragSelect(listOf(1L), "row-1")
        state.dragOver(listOf(2L), "row-2")
        assertFalse(state.isSelected(listOf(1L, 2L)))
        state.endDragSelect()
    }

    @Test
    fun contentChangeDropsStaleSelection() {
        val state = stateWith(1L, 2L)
        state.toggle(listOf(1L))
        state.content = HistoryContent.from(listOf(entry(3L)))
        assertFalse(state.isActive)
        assertEquals(0, state.entries.size)
    }
}
