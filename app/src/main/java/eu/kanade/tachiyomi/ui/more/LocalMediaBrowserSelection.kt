package eu.kanade.tachiyomi.ui.more

/** Immutable selection operations for the SAF file list. */
internal object LocalMediaBrowserSelection {
    fun toggle(selected: Set<String>, documentId: String): Set<String> =
        if (documentId in selected) selected - documentId else selected + documentId

    fun selectAll(documentIds: Iterable<String>): Set<String> = documentIds.toSet()

    fun retainVisible(selected: Set<String>, visibleIds: Set<String>): Set<String> =
        selected.intersect(visibleIds)
}
