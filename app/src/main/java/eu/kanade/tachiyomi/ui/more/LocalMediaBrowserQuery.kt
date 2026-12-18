package eu.kanade.tachiyomi.ui.more

/** Prepared case-insensitive SAF search across display names and MIME metadata. */
internal object LocalMediaBrowserQuery {
    class Prepared internal constructor(private val tokens: List<String>) {
        fun matches(displayName: String, mimeType: String, isDirectory: Boolean): Boolean {
            if (tokens.isEmpty()) return true
            val searchable = if (isDirectory) displayName else "$displayName $mimeType"
            return tokens.all { searchable.contains(it, ignoreCase = true) }
        }
    }

    fun prepare(query: String): Prepared =
        Prepared(query.trim().split(Regex("\\s+")).filter(String::isNotBlank))

    fun matches(query: String, displayName: String, mimeType: String, isDirectory: Boolean): Boolean =
        prepare(query).matches(displayName, mimeType, isDirectory)
}
