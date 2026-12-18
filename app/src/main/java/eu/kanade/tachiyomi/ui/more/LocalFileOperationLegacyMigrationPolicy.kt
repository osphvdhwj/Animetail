package eu.kanade.tachiyomi.ui.more

/**
 * Validates the legacy preference journal before migrating a pending move into SQLite.
 *
 * A move may request deletion of its originals only when every original has a matching
 * completed-copy marker. Malformed or partial legacy records must never be treated as ready.
 */
internal object LocalFileOperationLegacyMigrationPolicy {
    fun completedSources(sourceUris: String?, completedUris: String?): List<String>? {
        if (sourceUris.isNullOrBlank() || completedUris.isNullOrBlank()) return null

        val sources = sourceUris.split('\n')
        val completed = completedUris.split('\n')
        if (sources.any { it.isBlank() } || completed.any { it.isBlank() }) return null
        if (sources.any { !it.startsWith("content://") } || completed.any { !it.startsWith("content://") }) return null
        if (sources.distinct().size != sources.size || completed.distinct().size != completed.size) return null
        if (sources.size != completed.size || sources.toSet() != completed.toSet()) return null

        return sources
    }
}
