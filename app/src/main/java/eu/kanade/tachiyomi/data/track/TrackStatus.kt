package eu.kanade.tachiyomi.data.track

import androidx.annotation.StringRes
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.rust.RustCoreEngine

enum class TrackStatus(val int: Long, @StringRes val res: Int) {
    READING(1, R.string.reading),
    WATCHING(11, R.string.watching),
    REPEATING(2, R.string.repeating),
    REWATCHING(17, R.string.repeating_anime),
    PLAN_TO_READ(3, R.string.plan_to_read),
    PLAN_TO_WATCH(16, R.string.plan_to_watch),
    PAUSED(4, R.string.on_hold),
    COMPLETED(5, R.string.completed),
    DROPPED(6, R.string.dropped),
    OTHER(7, R.string.not_tracked),
    ;

    companion object {
        /** Returns the shared status represented by a remote tracker, or null if unsupported. */
        fun parseTrackerStatus(tracker: Long, statusLong: Long): TrackStatus? =
            values().getOrNull(RustCoreEngine.parseTrackerStatus(tracker, statusLong))
    }
}
