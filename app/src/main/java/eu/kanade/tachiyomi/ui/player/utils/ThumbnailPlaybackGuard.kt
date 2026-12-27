package eu.kanade.tachiyomi.ui.player.utils

/**
 * Serializes thumbnail publication with video selection changes.
 *
 * A fetch may finish after its video is replaced. The identity check and publish callback share
 * one lock so a stale completion cannot pass the check and publish after the new selection.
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
