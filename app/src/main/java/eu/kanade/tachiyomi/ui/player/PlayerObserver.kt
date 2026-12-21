package eu.kanade.tachiyomi.ui.player

import `is`.xyz.mpv.MPV
import `is`.xyz.mpv.MPVNode
import logcat.LogPriority
import java.lang.ref.WeakReference

/**
 * Bridges libmpv property/log callbacks to [PlayerActivity] without retaining a destroyed Activity.
 */
class PlayerObserver(activity: PlayerActivity) :
    MPV.EventObserver,
    MPV.LogObserver {

    private val activityRef = WeakReference(activity)

    private inline fun dispatchToActivity(crossinline block: (PlayerActivity) -> Unit) {
        val act = activityRef.get() ?: return
        if (act.isFinishing || act.isDestroyed) return
        act.runOnUiThread {
            if (!act.isFinishing && !act.isDestroyed) {
                block(act)
            }
        }
    }

    override fun eventProperty(property: String) {
        dispatchToActivity { it.onObserverEvent(property) }
    }

    override fun eventProperty(property: String, value: Long) {
        dispatchToActivity { it.onObserverEvent(property, value) }
    }

    override fun eventProperty(property: String, value: Boolean) {
        dispatchToActivity { it.onObserverEvent(property, value) }
    }

    override fun eventProperty(property: String, value: String) {
        dispatchToActivity { it.onObserverEvent(property, value) }
    }

    override fun eventProperty(property: String, value: Double) {
        dispatchToActivity { it.onObserverEvent(property, value) }
    }

    @Suppress("unused")
    override fun eventProperty(property: String, value: MPVNode) {
        dispatchToActivity { it.onObserverEvent(property, value) }
    }

    override fun event(eventId: Int, data: MPVNode) {
        dispatchToActivity { it.event(eventId, data) }
    }

    var httpError: String? = null

    override fun logMessage(prefix: String, level: Int, text: String) {
        if (level == MPV.mpvLogLevel.MPV_LOG_LEVEL_ERROR) {
            if (text.startsWith(TRACK_LOAD_FAILURE)) {
                val url = text.removePrefix(TRACK_LOAD_FAILURE).substringBeforeLast(".")
                dispatchToActivity { it.onTrackLoadedFailure(url) }
            }
        }

        val logPriority = when (level) {
            MPV.mpvLogLevel.MPV_LOG_LEVEL_FATAL, MPV.mpvLogLevel.MPV_LOG_LEVEL_ERROR -> LogPriority.ERROR
            MPV.mpvLogLevel.MPV_LOG_LEVEL_WARN -> LogPriority.WARN
            MPV.mpvLogLevel.MPV_LOG_LEVEL_INFO -> LogPriority.INFO
            else -> LogPriority.VERBOSE
        }
        if (text.contains("HTTP error")) httpError = text.removePrefix("http: ")
        if (prefix == "ffmpeg/demuxer" && text.startsWith("hls: ")) viewModel.onLoadingProgress()
        logcat.logcat("mpv/$prefix", logPriority) { text }
    }

    companion object {
        const val TRACK_LOAD_FAILURE = "Can not open external file "
    }
}
