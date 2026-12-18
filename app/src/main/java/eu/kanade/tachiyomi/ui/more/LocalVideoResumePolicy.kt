package eu.kanade.tachiyomi.ui.more

/** Safe, deterministic storage policy for local playback resume positions (seconds). */
internal object LocalVideoResumePolicy {
    const val DEFAULT_LIMIT = 100

    fun read(entries: String, encodedUri: String): Long {
        if (encodedUri.isBlank()) return 0L
        val prefix = "$encodedUri|"
        return entries.lineSequence().firstNotNullOfOrNull { line ->
            if (!line.startsWith(prefix)) return@firstNotNullOfOrNull null
            line.removePrefix(prefix).toLongOrNull()?.takeIf { it >= 0L }
        } ?: 0L
    }

    fun upsert(entries: String, encodedUri: String, positionSeconds: Long, limit: Int = DEFAULT_LIMIT): List<String> {
        if (encodedUri.isBlank() || limit <= 0) return normalize(entries).take(limit.coerceAtLeast(0))
        val prefix = "$encodedUri|"
        val updated = "$prefix${positionSeconds.coerceAtLeast(0L)}"
        return (listOf(updated) + entries.lineSequence().filter { it.isNotBlank() && !it.startsWith(prefix) }.toList()).take(limit)
    }

    fun remove(entries: String, encodedUri: String): List<String> {
        if (encodedUri.isBlank()) return normalize(entries)
        val prefix = "$encodedUri|"
        return entries.lineSequence().filter { it.isNotBlank() && !it.startsWith(prefix) }.toList()
    }

    fun lastUpdatedUri(entries: String): android.net.Uri? =
        entries.lineSequence()
            .firstNotNullOfOrNull { line ->
                val encodedUri = line.substringBefore('|').takeIf { it.isNotBlank() } ?: return@firstNotNullOfOrNull null
                val position = line.substringAfter('|', "").toLongOrNull() ?: return@firstNotNullOfOrNull null
                if (position < 0L) return@firstNotNullOfOrNull null
                runCatching { android.net.Uri.parse(android.net.Uri.decode(encodedUri)) }.getOrNull()
            }

    fun normalize(entries: String): List<String> = entries.lineSequence().filter(String::isNotBlank).distinct().toList()

    fun safePosition(positionSeconds: Float, durationSeconds: Float): Long {
        if (!positionSeconds.isFinite() || positionSeconds <= 0f) return 0L
        val bounded = if (durationSeconds.isFinite() && durationSeconds > 0f) positionSeconds.coerceAtMost(durationSeconds) else positionSeconds
        return bounded.toLong().coerceAtLeast(0L)
    }
}
