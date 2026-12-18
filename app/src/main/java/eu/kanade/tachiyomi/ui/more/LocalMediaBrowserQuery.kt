package eu.kanade.tachiyomi.ui.more

/** Case-insensitive SAF search across display names and MIME metadata. */
internal object LocalMediaBrowserQuery {
    fun matches(query: String, displayName: String, mimeType: String, isDirectory: Boolean): Boolean {
        val needle = query.trim()
        if (needle.isEmpty()) return true
        return displayName.contains(needle, ignoreCase = true) ||
            (!isDirectory && mimeType.contains(needle, ignoreCase = true))
    }
}
