package eu.kanade.tachiyomi.rust

import androidx.annotation.VisibleForTesting

/** Pure Kotlin fallbacks for playback gestures, playlist selection, and completion decisions. */
internal object RustPlaybackInteractionFallback {
    internal fun computePinchZoomLog2Kotlin(currentZoomLog2: Double, zoomFactor: Float): Double {
        if (!currentZoomLog2.isFinite() || !zoomFactor.isFinite() || zoomFactor <= 0f) return 0.0
        val currentScale = Math.pow(2.0, currentZoomLog2)
        val newScale = (currentScale * zoomFactor).coerceIn(0.25, 4.0)
        return kotlin.math.log2(newScale)
    }

    internal fun evaluateSeekAccumulationKotlin(
        posSec: Float,
        durationSec: Float,
        currentAccum: Int,
        value: Int,
        isAbsolute: Boolean,
    ): IntArray {
        val safePosition = if (posSec.isFinite()) posSec else 0f
        val safeDuration = if (durationSec.isFinite()) durationSec.coerceAtLeast(0f) else 0f

        return if (isAbsolute) {
            val target = value.coerceIn(0, safeDuration.toInt())
            val nextAccum = (target.toLong() - safePosition.toInt().toLong())
                .coerceIn(Int.MIN_VALUE.toLong(), Int.MAX_VALUE.toLong())
                .toInt()
            intArrayOf(nextAccum, if (target > 0) 1 else 0, target)
        } else {
            val nextPosition = safePosition + value
            val nextAccum = if ((value < 0 && currentAccum < 0) || nextPosition > safeDuration) {
                0
            } else {
                (currentAccum.toLong() + value.toLong())
                    .coerceIn(Int.MIN_VALUE.toLong(), Int.MAX_VALUE.toLong())
                    .toInt()
            }
            intArrayOf(nextAccum, if (value > 0) 1 else 0, value)
        }
    }

    internal fun findThumbnailTileIndexKotlin(sortedTimesMs: LongArray, targetMs: Long): Int {
        var lo = 0
        var hi = sortedTimesMs.size
        while (lo < hi) {
            val mid = (lo + hi) ushr 1
            if (sortedTimesMs[mid] <= targetMs) lo = mid + 1 else hi = mid
        }
        return lo - 1
    }

    internal fun selectBestHosterVideoKotlin(
        hosterIndices: IntArray,
        videoIndices: IntArray,
        preferred: IntArray,
        hasUrl: IntArray,
        states: IntArray,
    ): IntArray {
        val n = minOf(hosterIndices.size, videoIndices.size, preferred.size, hasUrl.size, states.size)
        for (i in 0 until n) {
            if (preferred[i] != 0 && (states[i] == 0 || states[i] == 2)) {
                return intArrayOf(hosterIndices[i], videoIndices[i])
            }
        }
        for (i in 0 until n) {
            if (hasUrl[i] != 0 && (states[i] == 0 || states[i] == 2)) {
                return intArrayOf(hosterIndices[i], videoIndices[i])
            }
        }
        return intArrayOf(-1, -1)
    }

    internal fun filterPlaylistIndicesKotlin(
        episodeIds: LongArray,
        flagsBitmask: IntArray,
        selectedEpisodeId: Long,
        unseenMode: Int,
        downloadedMode: Int,
        bookmarkedMode: Int,
        fillermarkedMode: Int,
    ): IntArray {
        val n = minOf(episodeIds.size, flagsBitmask.size)
        val kept = ArrayList<Int>(n)
        var hasSelected = false
        var selectedIdx = -1
        fun checkMode(bit: Boolean, mode: Int): Boolean = when (mode) {
            1 -> bit
            2 -> !bit
            else -> true
        }
        for (i in 0 until n) {
            if (episodeIds[i] == selectedEpisodeId) selectedIdx = i
            val f = flagsBitmask[i]
            val keep = checkMode((f and 1) != 0, unseenMode) &&
                checkMode((f and 2) != 0, downloadedMode) &&
                checkMode((f and 4) != 0, bookmarkedMode) &&
                checkMode((f and 8) != 0, fillermarkedMode)
            if (keep) {
                if (episodeIds[i] == selectedEpisodeId) hasSelected = true
                kept.add(i)
            }
        }
        if (!hasSelected && selectedIdx >= 0) kept.add(selectedIdx)
        return kept.toIntArray()
    }

    internal fun evaluatePostCompleteDecisionsKotlin(
        currentEpIdx: Int,
        playlistLen: Int,
        removeAfterSeenSlots: Int,
        downloadAheadAmount: Int,
        incognito: Boolean,
        hasTrackers: Boolean,
        autoUpdateTrack: Boolean,
        markDupEnabled: Boolean,
        isNetworkStream: Boolean,
    ): IntArray {
        if (isNetworkStream || currentEpIdx !in 0 until playlistLen) {
            return intArrayOf(0, -1, 0, 0)
        }
        val shouldTrack = if (!incognito && hasTrackers && autoUpdateTrack) 1 else 0
        val deleteIdx = if (removeAfterSeenSlots >= 0) {
            val idx = currentEpIdx - removeAfterSeenSlots
            if (idx in 0 until playlistLen) idx else -1
        } else {
            -1
        }
        val dup = if (markDupEnabled) 1 else 0
        val dl = if (downloadAheadAmount > 0 && currentEpIdx + 1 < playlistLen) 1 else 0
        return intArrayOf(shouldTrack, deleteIdx, dup, dl)
    }

    internal fun computeSkipIntroLengthKotlin(defaultLen: Int, animeLen: Int, disableSkip: Boolean): Int {
        return when {
            disableSkip -> 0
            animeLen <= 0 -> defaultLen.coerceAtLeast(0)
            else -> animeLen
        }
    }
}
