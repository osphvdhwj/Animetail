package eu.kanade.tachiyomi.ui.more

/** Keeps SAF breadcrumb state rooted at the selected tree and free of duplicate IDs. */
internal object LocalMediaBrowserPath {
    fun normalize(rootDocumentId: String, documentIds: List<String>): List<String> {
        if (rootDocumentId.isBlank()) return emptyList()
        val descendants = documentIds.asSequence()
            .filter(String::isNotBlank)
            .dropWhile { it != rootDocumentId }
            .distinct()
            .toList()
        return if (descendants.firstOrNull() == rootDocumentId) descendants else listOf(rootDocumentId)
    }

    fun encode(documentIds: List<String>): String =
        documentIds.filter(String::isNotBlank).joinToString("\n")

    fun decode(rootDocumentId: String, encoded: String): List<String> =
        normalize(rootDocumentId, encoded.lineSequence().toList())
}
