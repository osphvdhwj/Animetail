package eu.kanade.tachiyomi.ui.more

/**
 * Bounded, deterministic policy for the local media "Recents" list.
 *
 * Fields are URI-encoded by the caller so the pipe delimiter remains safe.
 */
internal object LocalVideoRecentHistoryPolicy {
    const val DEFAULT_LIMIT = 30

    data class Entry(
        val timestampSeconds: Long,
        val encodedUri: String,
        val encodedTitle: String,
    ) {
        fun encode(): String = "$timestampSeconds|$encodedUri|$encodedTitle"
    }

    fun isLocalUri(uri: String): Boolean {
        val scheme = uri.substringBefore(':', "").lowercase()
        return scheme == "content" || scheme == "file"
    }

    fun shouldShowMediaStoreEmptyState(
        videosEmpty: Boolean,
        isRecentPage: Boolean,
        isRecentFolder: Boolean,
        isFilesPage: Boolean,
        isPlaylistsPage: Boolean,
    ): Boolean = videosEmpty && !isRecentPage && !isRecentFolder && !isFilesPage && !isPlaylistsPage

    fun requiresVideoLibraryPermission(
        hasPermission: Boolean,
        isRecentPage: Boolean,
        isRecentFolder: Boolean,
        isFilesPage: Boolean,
        isPlaylistsPage: Boolean,
    ): Boolean = !hasPermission && !isRecentPage && !isRecentFolder && !isFilesPage && !isPlaylistsPage

    fun parse(encoded: String, limit: Int = DEFAULT_LIMIT): List<Entry> {
        if (limit <= 0) return emptyList()
        val seen = HashSet<String>()
        return encoded.lineSequence().mapNotNull { line ->
            val fields = line.split('|', limit = 3)
            if (fields.size != 3) return@mapNotNull null
            val timestamp = fields[0].toLongOrNull()?.takeIf { it >= 0L } ?: return@mapNotNull null
            val uri = fields[1].takeIf { it.isNotBlank() } ?: return@mapNotNull null
            if (!seen.add(uri)) return@mapNotNull null
            Entry(timestamp, uri, fields[2])
        }.take(limit).toList()
    }

    fun record(
        existing: String,
        encodedUri: String,
        encodedTitle: String,
        timestampSeconds: Long,
        limit: Int = DEFAULT_LIMIT,
    ): String {
        if (limit <= 0) return ""
        if (encodedUri.isBlank()) return parse(existing, limit).joinToString("\n") { it.encode() }
        val fresh = Entry(timestampSeconds.coerceAtLeast(0L), encodedUri, encodedTitle)
        return (listOf(fresh) + parse(existing).filterNot { it.encodedUri == encodedUri })
            .take(limit)
            .joinToString("\n") { it.encode() }
    }

    fun remove(existing: String, encodedUri: String, limit: Int = DEFAULT_LIMIT): String =
        parse(existing).filterNot { it.encodedUri == encodedUri }.take(limit.coerceAtLeast(0))
            .joinToString("\n") { it.encode() }

    fun prune(existing: String, availableEncodedUris: Set<String>, limit: Int = DEFAULT_LIMIT): String =
        parse(existing).filter { it.encodedUri in availableEncodedUris }.take(limit.coerceAtLeast(0))
            .joinToString("\n") { it.encode() }

    /**
     * Resolves recent entries against indexed media while retaining SAF-only entries that are
     * not represented in MediaStore. The stored timestamp/title remain the recent-history values.
     */
    fun <T> mergeRecentEntries(
        entries: List<Entry>,
        availableByEncodedUri: Map<String, T>,
        fallback: (Entry) -> T?,
        mergeAvailable: (Entry, T) -> T,
    ): List<T> = entries.mapNotNull { entry ->
        availableByEncodedUri[entry.encodedUri]?.let { mergeAvailable(entry, it) } ?: fallback(entry)
    }
}
