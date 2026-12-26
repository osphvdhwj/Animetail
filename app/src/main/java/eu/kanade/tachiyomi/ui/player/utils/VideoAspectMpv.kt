package eu.kanade.tachiyomi.ui.player.utils

import eu.kanade.tachiyomi.ui.player.VideoAspect
import `is`.xyz.mpv.MPV

/**
 * Applies [aspect] to mpv's video output.
 *
 * @param surfaceAspect width / height of the surface mpv renders into. Only [VideoAspect.Stretch]
 *   depends on it, so it must be re-applied whenever the surface is resized (fold, rotation, tabletop).
 */
fun MPV.applyVideoAspect(aspect: VideoAspect, surfaceAspect: Double) {
    val panscan = if (aspect == VideoAspect.Crop) 1.0 else 0.0
    setPropertyDouble("panscan", panscan)
    // mpv deprecated -1 for "keep the video's own aspect" in favor of "no"
    if (aspect == VideoAspect.Stretch) {
        setPropertyDouble("video-aspect-override", surfaceAspect)
    } else {
        setPropertyString("video-aspect-override", "no")
    }
}

/**
 * Returns a video's display aspect ratio after applying its rotation metadata.
 */
fun displayedAspect(aspect: Double?, rotation: Int): Double? {
    if (aspect == null || !aspect.isFinite() || aspect <= 0.0) return null
    return if (rotation % 180 == 0) aspect else 1.0 / aspect
}

/**
 * Returns a video's display aspect ratio from its frame dimensions and rotation metadata.
 */
fun displayedAspect(width: Int?, height: Int?, rotation: Int): Double? {
    if (width == null || height == null || width <= 0 || height <= 0) return null
    return displayedAspect(width.toDouble() / height.toDouble(), rotation)
}

/** True when a video's display aspect ratio is portrait. */
fun isVerticalVideo(videoAspect: Double?): Boolean = videoAspect != null && videoAspect < 1.0

/** Uses remembered per-anime/source shape only when automatic portrait is enabled and the user has not overridden it. */
fun shouldStartInPortrait(
    autoPortraitEnabled: Boolean,
    orientationChosenInPlayer: Boolean,
    animeVertical: Boolean?,
    sourceVertical: Boolean?,
): Boolean = autoPortraitEnabled && !orientationChosenInPlayer && (animeVertical ?: sourceVertical ?: false)
