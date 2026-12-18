package eu.kanade.tachiyomi.ui.more

/** Prepared token search; parse the query once rather than once per library row. */
internal object LocalVideoLibraryQuery {
    class Prepared internal constructor(private val tokens: List<String>) {
        fun matches(title: String, folderName: String?): Boolean {
            if (tokens.isEmpty()) return true
            val searchable = "$title ${folderName.orEmpty()}"
            return tokens.all { searchable.contains(it, ignoreCase = true) }
        }
    }

    fun prepare(query: String): Prepared =
        Prepared(query.trim().split(Regex("\\s+")).filter(String::isNotBlank))

    fun matches(query: String, title: String, folderName: String?): Boolean =
        prepare(query).matches(title, folderName)
}
