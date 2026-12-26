package eu.kanade.tachiyomi.ui.player

import `is`.xyz.mpv.MPV
import `is`.xyz.mpv.MPVNode
import eu.kanade.tachiyomi.ui.player.network.redactUriUserInfo
import eu.kanade.tachiyomi.ui.player.utils.isCurrentPlaybackEvent
import logcat.LogPriority

// Takes the view model directly: mpv calls back on its own thread, and the activity's lazy
// view model property isn't safe to initialize from there.
class PlayerObserver(val activity: PlayerActivity, private val viewModel: PlayerViewModel) :
    MPV.EventObserver,
    MPV.LogObserver {

    private fun runForCurrentPlayback(block: () -> Unit) {
        val playbackId = viewModel.playbackId
        activity.runOnUiThread {
            if (isCurrentPlaybackEvent(playbackId, viewModel.playbackId)) block()
        }
    }

    override fun eventProperty(property: String) {
        runForCurrentPlayback { activity.onObserverEvent(property) }
    }

    override fun eventProperty(property: String, value: Long) {
        runForCurrentPlayback { activity.onObserverEvent(property, value) }
    }

    override fun eventProperty(property: String, value: Boolean) {
        runForCurrentPlayback { activity.onObserverEvent(property, value) }
    }

    override fun eventProperty(property: String, value: String) {
        runForCurrentPlayback { activity.onObserverEvent(property, value) }
    }

    override fun eventProperty(property: String, value: Double) {
        runForCurrentPlayback { activity.onObserverEvent(property, value) }
    }

    @Suppress("unused")
    override fun eventProperty(property: String, value: MPVNode) {
        runForCurrentPlayback { activity.onObserverEvent(property, value) }
    }

    override fun event(eventId: Int, data: MPVNode) {
        // Read on mpv's thread: by the time the UI thread runs, a newer video may have been loaded.
        val playbackId = viewModel.playbackId
        activity.runOnUiThread { activity.event(eventId, data, playbackId) }
    }

    var httpError: String? = null

    override fun logMessage(prefix: String, level: Int, text: String) {
        val safeText = redactUriUserInfo(text)
        if (level == MPV.mpvLogLevel.MPV_LOG_LEVEL_ERROR && safeText.startsWith(TRACK_LOAD_FAILURE)) {
            val url = safeText.removePrefix(TRACK_LOAD_FAILURE).substringBeforeLast(".")
            activity.onTrackLoadedFailure(url)
        }

        val logPriority = when (level) {
            MPV.mpvLogLevel.MPV_LOG_LEVEL_FATAL, MPV.mpvLogLevel.MPV_LOG_LEVEL_ERROR -> LogPriority.ERROR
            MPV.mpvLogLevel.MPV_LOG_LEVEL_WARN -> LogPriority.WARN
            MPV.mpvLogLevel.MPV_LOG_LEVEL_INFO -> LogPriority.INFO
            else -> LogPriority.VERBOSE
        }
        if (safeText.contains("HTTP error")) httpError = safeText.removePrefix("http: ")
        if (prefix == "ffmpeg/demuxer" && safeText.startsWith("hls: ")) viewModel.onLoadingProgress()
        logcat.logcat("mpv/$prefix", logPriority) { safeText }
    }

    companion object {
        const val TRACK_LOAD_FAILURE = "Can not open external file "
    }
}
