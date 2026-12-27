package eu.kanade.tachiyomi.ui.player.utils

/**
 * Serializes thumbnail publication with video selection changes.
 *
 * A fetch may finish after its playback selection is replaced. Callers use a fresh token for every
 * selection, even when the same Video instance is selected again. The identity check and publish
 * callback share one lock so stale completions cannot pass an ABA selection cycle.
 */
internal class ThumbnailPlaybackGuard {
    private val lock = Any()
    private var currentIdentity: Any? = null

    fun select(identity: Any?) {
        synchronized(lock) {
            currentIdentity = identity
        }
    }

    fun isCurrent(identity: Any): Boolean = synchronized(lock) {
        currentIdentity === identity
    }

    fun publishIfCurrent(identity: Any, publish: () -> Unit): Boolean = synchronized(lock) {
        if (currentIdentity !== identity) {
            false
        } else {
            publish()
            true
        }
    }
}
