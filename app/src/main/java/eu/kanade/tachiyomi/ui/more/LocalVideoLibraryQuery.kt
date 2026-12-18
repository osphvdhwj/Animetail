package eu.kanade.tachiyomi.ui.more

/** Token-based search across media title and containing folder. */
internal object LocalVideoLibraryQuery {
    fun matches(query: String, title: String, folderName: String?): Boolean {
        val tokens = query.trim().split(Regex("\\s+")).filter(String::isNotBlank)
        if (tokens.isEmpty()) return true
        val searchable = "$title ${folderName.orEmpty()}"
        return tokens.all { searchable.contains(it, ignoreCase = true) }
    }
}
