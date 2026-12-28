package eu.kanade.tachiyomi.ui.more

import kotlin.math.abs

/** Safe, deterministic storage policy for local playback resume positions (seconds). */
internal object LocalVideoResumePolicy {
    const val DEFAULT_LIMIT = 100
    const val MIN_PROGRESS_DELTA_SECONDS = 5L
    const val END_POSITION_BUFFER_SECONDS = 1.0

    fun shouldRestore(enabled: Boolean, isLocalUri: Boolean, savedPositionSeconds: Long): Boolean =
        enabled && isLocalUri && savedPositionSeconds > 0L

    fun shouldPersist(
        enabled: Boolean,
        isLocalUri: Boolean,
        playbackStarted: Boolean,
        force: Boolean,
        previousUri: String?,
        currentUri: String,
        previousPositionSeconds: Long,
        currentPositionSeconds: Long,
    ): Boolean {
        if (!enabled || !isLocalUri || !playbackStarted || currentUri.isBlank()) return false
        return force || currentUri != previousUri ||
            abs(currentPositionSeconds - previousPositionSeconds) >= MIN_PROGRESS_DELTA_SECONDS
    }

    fun isAtEnd(positionSeconds: Long, durationSeconds: Float): Boolean =
        durationSeconds.isFinite() && durationSeconds > 0f &&
            positionSeconds.toDouble() >= durationSeconds.toDouble() - END_POSITION_BUFFER_SECONDS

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
