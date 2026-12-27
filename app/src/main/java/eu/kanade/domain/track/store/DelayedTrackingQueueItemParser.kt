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

/**
 * Parses the old shared queue format during the one-time media ownership migration.
 * Older versions wrote numeric key/value entries and, before v93, serialized some rows as
 * "trackId:position" strings. Accept both key and value forms, but never infer ownership here.
 */
internal fun parseLegacyDelayedTrackingQueueEntries(entries: Map<String, *>): List<DelayedTrackingQueueEntry> {
    val positions = linkedMapOf<Long, Float>()
    entries.forEach { (rawKey, rawValue) ->
        val keyParts = rawKey.split(':', limit = 2)
        val trackId = keyParts.firstOrNull()?.toLongOrNull()?.takeIf { it > 0L } ?: return@forEach
        val legacyKeyPosition = keyParts.getOrNull(1)?.let(::parseDelayedTrackingPosition)
        val valuePosition = when (rawValue) {
            is Number -> parseDelayedTrackingPosition(rawValue)
            is String -> {
                val valueParts = rawValue.split(':', limit = 2)
                if (valueParts.size == 2 && valueParts[0].toLongOrNull() == trackId) {
                    parseDelayedTrackingPosition(valueParts[1])
                } else {
                    parseDelayedTrackingPosition(rawValue)
                }
            }
            else -> null
        }
        val position = valuePosition ?: legacyKeyPosition ?: return@forEach
        positions[trackId] = maxOf(positions[trackId] ?: 0f, position)
    }
    return positions.map { (trackId, position) ->
        DelayedTrackingQueueEntry(trackId = trackId, position = position)
    }
}
