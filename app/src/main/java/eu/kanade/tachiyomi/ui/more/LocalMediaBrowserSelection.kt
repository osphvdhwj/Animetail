package eu.kanade.tachiyomi.ui.more

/** Immutable selection operations used by the SAF file list and MediaStore browser. */
internal object LocalMediaBrowserSelection {
    fun toggle(selected: Set<String>, documentId: String): Set<String> =
        if (documentId in selected) selected - documentId else selected + documentId

    fun selectAll(documentIds: Iterable<String>): Set<String> = documentIds.toSet()

    fun invertSelection(selected: Set<String>, visibleIds: Iterable<String>): Set<String> {
        val visible = visibleIds.toSet()
        return (selected - visible) + (visible - selected)
    }

    fun isAllSelected(selected: Set<String>, visibleIds: Iterable<String>): Boolean {
        val visible = visibleIds.toSet()
        return visible.isNotEmpty() && visible.all { it in selected }
    }

    fun retainVisible(selected: Set<String>, visibleIds: Set<String>): Set<String> =
        selected.intersect(visibleIds)
}
