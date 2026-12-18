package eu.kanade.tachiyomi.ui.more

/** Pure path-stack operations for SAF navigation, including defensive cycle handling. */
internal object LocalMediaBrowserNavigation {
    fun normalize(rootId: String, path: List<String>): List<String> {
        if (rootId.isBlank()) return emptyList()
        val result = mutableListOf(rootId)
        path.dropWhile { it != rootId }.drop(1).forEach { id ->
            if (id.isNotBlank() && id !in result) result += id
        }
        return result
    }

    fun enter(path: List<String>, documentId: String): List<String> {
        if (documentId.isBlank() || path.isEmpty()) return path
        val existing = path.indexOf(documentId)
        return if (existing >= 0) path.take(existing + 1) else path + documentId
    }

    fun up(path: List<String>): List<String> =
        if (path.size > 1) path.dropLast(1) else path

    fun toBreadcrumb(path: List<String>, index: Int): List<String> =
        if (index in path.indices) path.take(index + 1) else path
}
