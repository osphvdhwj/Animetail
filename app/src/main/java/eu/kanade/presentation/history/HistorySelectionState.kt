package eu.kanade.presentation.history

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import eu.kanade.domain.history.HistoryContent
import eu.kanade.domain.history.HistoryEntry
import eu.kanade.domain.history.allEntries
import eu.kanade.domain.history.selectedEntries
import eu.kanade.domain.history.toggled

/** Rows picked in the history. Entries that leave [content] stop counting, so it never acts on something not shown. */
@Stable
class HistorySelectionState {
    private var ids by mutableStateOf(emptySet<Long>())
    internal var content by mutableStateOf<HistoryContent?>(null)

    /** Drag-paint selection state: when active, crossing rows applies [dragSelectTarget]. */
    var dragSelecting by mutableStateOf(false)
        private set
    private var dragSelectTarget by mutableStateOf(true)
    private val dragVisited = mutableSetOf<String>()

    val entries: List<HistoryEntry> get() = content?.selectedEntries(ids).orEmpty()
    val isActive: Boolean get() = ids.isNotEmpty() && entries.isNotEmpty()

    fun isSelected(historyIds: List<Long>): Boolean = isActive && ids.containsAll(historyIds)

    fun toggle(historyIds: List<Long>) {
        ids = ids.toggled(historyIds)
    }

    /** Start a paint-select gesture on [historyIds]. Decides add/remove from the row's current state. */
    fun beginDragSelect(historyIds: List<Long>, key: String) {
        // A long-press on an already-selected row must not turn into a deselect-paint gesture.
        // Only an unselected row can start drag-paint selection; this keeps hold + vertical
        // scrolling from unexpectedly clearing an existing selection.
        if (ids.containsAll(historyIds)) {
            endDragSelect()
            return
        }

        ids = ids + historyIds
        dragSelectTarget = true
        dragVisited.clear()
        dragVisited.add(key)
        dragSelecting = true
    }

    /** Apply the current paint-select action to [historyIds] when crossing during drag. */
    fun dragOver(historyIds: List<Long>, key: String) {
        if (!dragSelecting || !dragVisited.add(key)) return
        ids = if (dragSelectTarget) ids + historyIds else ids - historyIds.toSet()
    }

    fun endDragSelect() {
        dragSelecting = false
        dragVisited.clear()
    }

    fun selectAll() {
        ids = content?.allEntries().orEmpty().mapTo(mutableSetOf()) { it.historyId }
    }

    fun clear() {
        ids = emptySet()
        dragSelecting = false
        dragVisited.clear()
    }
}

@Composable
fun rememberHistorySelection(content: HistoryContent?): HistorySelectionState {
    val selection = remember { HistorySelectionState() }
    selection.content = content
    return selection
}
