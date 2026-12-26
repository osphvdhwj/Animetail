package eu.kanade.domain.track.store

internal data class DelayedTrackingQueueEntry(
    val trackId: Long,
    val position: Float,
)

internal fun parseDelayedTrackingPosition(rawPosition: Any?): Float? {
    return when (rawPosition) {
        is Number -> rawPosition.toFloat()
        is String -> rawPosition.toFloatOrNull()
        else -> null
    }?.takeIf { it.isFinite() && it >= 0f }
}

internal fun parseDelayedTrackingQueueEntries(entries: Map<String, *>): List<DelayedTrackingQueueEntry> {
    return entries.mapNotNull { (key, rawPosition) ->
        val trackId = key.toLongOrNull()?.takeIf { it > 0L } ?: return@mapNotNull null
        val position = parseDelayedTrackingPosition(rawPosition) ?: return@mapNotNull null

        DelayedTrackingQueueEntry(trackId = trackId, position = position)
    }
}
