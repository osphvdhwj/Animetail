package eu.kanade.tachiyomi.ui.more

/** Case-insensitive SAF search across display names and MIME metadata. */
internal object LocalMediaBrowserQuery {
    fun matches(query: String, displayName: String, mimeType: String, isDirectory: Boolean): Boolean {
        val tokens = query.trim().split(Regex("\\s+")).filter(String::isNotBlank)
        if (tokens.isEmpty()) return true
        val searchable = if (isDirectory) displayName else "$displayName $mimeType"
        return tokens.all { searchable.contains(it, ignoreCase = true) }
    }
}
