package eu.kanade.domain.track.store

import kotlinx.coroutines.CancellationException

/**
 * Keeps failed online progress writes durable so the delayed worker can retry them.
 * Cancellation is control flow and must never be converted into a queued retry.
 */
internal suspend fun <T> withDelayedTrackingRetry(
    position: Double,
    setupJobOnFailure: Boolean,
    enqueue: (Double) -> Unit,
    schedule: () -> Unit,
    operation: suspend () -> T,
): T {
    return try {
        operation()
    } catch (error: CancellationException) {
        throw error
    } catch (error: Exception) {
        enqueue(position)
        if (setupJobOnFailure) schedule()
        throw error
    }
}
