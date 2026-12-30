package eu.kanade.tachiyomi.rust
import androidx.annotation.Keep
import androidx.annotation.VisibleForTesting
import java.nio.ByteBuffer
import java.nio.CharBuffer
import java.nio.charset.CodingErrorAction
import java.security.MessageDigest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/**
 * Domain-focused Rust engine: player concerns.
 * Delegates native calls to [RustCoreEngine].
 */
object RustPlayerEngine {
    fun mergeTimelineChapters(
        playerNames: List<String>,
        playerStarts: FloatArray,
        playerTypes: IntArray,
        playerIndices: IntArray,
        stampNames: List<String>,
        stampStarts: DoubleArray,
        stampEnds: DoubleArray,
        stampTypes: IntArray,
        durationSec: Int,
    ): List<RustCoreEngine.MergedChapterSpec> {
        return RustCoreEngine.nativeMergeTimelineChapters(
            playerNames.toTypedArray(), playerStarts, playerTypes, playerIndices,
            stampNames.toTypedArray(), stampStarts, stampEnds, stampTypes, durationSec,
        ).mapNotNull { encoded ->
            val parts = encoded.split('\t', limit = 4)
            if (parts.size < 4) return@mapNotNull null
            RustCoreEngine.MergedChapterSpec(
                index = parts[0].toIntOrNull() ?: 0,
                start = parts[1].toFloatOrNull() ?: 0f,
                chapterTypeCode = parts[2].toIntOrNull() ?: 0,
                name = parts[3],
            )
        }
    }

    fun evaluatePlaybackTick(
        positionSec: Float,
        durationSec: Float,
        chapterStarts: FloatArray,
        chapterTypes: IntArray,
        introSkipEnabled: Boolean,
        autoSkip: Boolean,
        netflixStyle: Boolean,
        waitingSkipIntro: Int,
        defaultWaitingTime: Int,
        watchedProgressThreshold: Float,
    ): RustCoreEngine.PlaybackTickResult {
        val arr = RustCoreEngine.nativeEvaluatePlaybackTick(
            positionSec, durationSec, chapterStarts, chapterTypes,
            introSkipEnabled, autoSkip, netflixStyle,
            waitingSkipIntro, defaultWaitingTime, watchedProgressThreshold,
        )
        return RustCoreEngine.PlaybackTickResult(
            activeChapterIndex = arr.getOrElse(0) { -1 },
            skipUiMode = arr.getOrElse(1) { 0 },
            nextWaitingTime = arr.getOrElse(2) { waitingSkipIntro },
            seekTargetSec = arr.getOrElse(3) { -1 },
            shouldMarkWatched = arr.getOrElse(4) { 0 } == 1,
            shouldDownloadAhead = arr.getOrElse(5) { 0 } == 1,
        )
    }

    @VisibleForTesting
    internal fun mergeTimelineChaptersKotlin(
        playerNames: List<String>,
        playerStarts: FloatArray,
        playerTypes: IntArray,
        playerIndices: IntArray,
        stampNames: List<String>,
        stampStarts: DoubleArray,
        stampEnds: DoubleArray,
        stampTypes: IntArray,
        durationSec: Int,
    ): List<RustCoreEngine.MergedChapterSpec> = RustPlaybackFallback.mergeTimelineChaptersKotlin(playerNames, playerStarts, playerTypes, playerIndices, stampNames, stampStarts, stampEnds, stampTypes, durationSec)

    @VisibleForTesting
    internal fun evaluatePlaybackTickKotlin(
        positionSec: Float,
        durationSec: Float,
        chapterStarts: FloatArray,
        chapterTypes: IntArray,
        introSkipEnabled: Boolean,
        autoSkip: Boolean,
        netflixStyle: Boolean,
        waitingSkipIntro: Int,
        defaultWaitingTime: Int,
        watchedProgressThreshold: Float,
    ): IntArray = RustPlaybackFallback.evaluatePlaybackTickKotlin(positionSec, durationSec, chapterStarts, chapterTypes, introSkipEnabled, autoSkip, netflixStyle, waitingSkipIntro, defaultWaitingTime, watchedProgressThreshold)

    fun createPlayerSession(episodeId: Long): Long = RustCoreEngine.nativePlayerCreateSession(episodeId)

    fun destroyPlayerSession(sessionId: Long): Boolean =
        sessionId > 0L && RustCoreEngine.nativePlayerDestroySession(sessionId)

    fun stepPlayerSleepTimer(sessionId: Long, setSeconds: Int): Int =
        if (sessionId <= 0L) setSeconds.coerceAtLeast(0)
        else RustCoreEngine.nativePlayerStepSleepTimer(sessionId, setSeconds)

    fun toggleABLoopSession(sessionId: Long, currentPos: Double): RustCoreEngine.AbLoopDecision? {
        if (sessionId <= 0L) return null
        val raw = RustCoreEngine.nativePlayerToggleABLoopSession(sessionId, currentPos)
        return if (raw.size >= 3) {
            RustCoreEngine.AbLoopDecision(
                action = raw[0].toInt(),
                nextA = raw[1].takeIf { it >= 0.0 },
                nextB = raw[2].takeIf { it >= 0.0 },
            )
        } else {
            null
        }
    }

    fun clearABLoopSession(sessionId: Long) {
        if (sessionId > 0L) RustCoreEngine.nativePlayerClearABLoopSession(sessionId)
    }

    fun evaluateABLoopToggle(pointA: Double?, pointB: Double?, currentPos: Double): RustCoreEngine.AbLoopDecision {
        val raw = RustCoreEngine.nativePlayerEvaluateABLoop(pointA ?: -1.0, pointB ?: -1.0, currentPos)
        val a = raw.getOrElse(1) { -1.0 }.takeIf { it >= 0.0 }
        val b = raw.getOrElse(2) { -1.0 }.takeIf { it >= 0.0 }
        return RustCoreEngine.AbLoopDecision(raw.getOrElse(0) { 0.0 }.toInt(), a, b)
    }

    @VisibleForTesting
    internal fun evaluateABLoopToggleKotlin(pointA: Double, pointB: Double, currentPos: Double): DoubleArray = RustPlaybackFallback.evaluateABLoopToggleKotlin(pointA, pointB, currentPos)

    fun parseMpvConfOptionNames(conf: String): Set<String> {
        val arr = RustCoreEngine.nativeParseMpvConfOptionNames(conf)
        return arr.toSet()
    }

    @VisibleForTesting
    internal fun parseMpvConfOptionNamesKotlin(conf: String): Array<String> = RustPlaybackFallback.parseMpvConfOptionNamesKotlin(conf)

    fun computeVideoOutAspect(aspect: Double, rotateDeg: Int): Double {
        return RustCoreEngine.nativeComputeVideoOutAspect(aspect, rotateDeg)
    }

    @VisibleForTesting
    internal fun computeVideoOutAspectKotlin(aspect: Double, rotateDeg: Int): Double = RustPlaybackFallback.computeVideoOutAspectKotlin(aspect, rotateDeg)

    fun computeVideoAspectOverride(aspectMode: Int, widthPx: Int, heightPx: Int): RustCoreEngine.AspectOverrideResult {
        val raw = RustCoreEngine.nativeComputeVideoAspectOverride(aspectMode, widthPx, heightPx)
        return RustCoreEngine.AspectOverrideResult(
            videoAspectOverride = raw.getOrElse(0) { -1.0 },
            panscan = raw.getOrElse(1) { 0.0 },
        )
    }

    @VisibleForTesting
    internal fun computeVideoAspectOverrideKotlin(aspectMode: Int, widthPx: Int, heightPx: Int): DoubleArray = RustPlaybackFallback.computeVideoAspectOverrideKotlin(aspectMode, widthPx, heightPx)

    fun evaluateHorizontalSeekDrag(
        startPosSec: Int,
        currentPosSec: Float,
        durationSec: Float,
        startX: Float,
        curX: Float,
        dragAmount: Float,
        sensPercent: Int,
    ): RustCoreEngine.HorizontalSeekResult {
        val raw = RustCoreEngine.nativeEvaluateHorizontalSeekDrag(startPosSec, currentPosSec, durationSec, startX, curX, dragAmount, sensPercent)
        return RustCoreEngine.HorizontalSeekResult(
            shouldApply = raw.getOrElse(0) { 0 } == 1,
            targetSec = raw.getOrElse(1) { startPosSec.coerceAtLeast(0) },
            deltaFromStartSec = raw.getOrElse(2) { 0 },
        )
    }

    @VisibleForTesting
    internal fun evaluateHorizontalSeekDragKotlin(
        startPosSec: Int,
        currentPosSec: Float,
        durationSec: Float,
        startX: Float,
        curX: Float,
        dragAmount: Float,
        sensPercent: Int,
    ): IntArray = RustPlaybackGestureFallback.evaluateHorizontalSeekDragKotlin(startPosSec, currentPosSec, durationSec, startX, curX, dragAmount, sensPercent)

    fun evaluateHoldSpeedDrag(startSpeedIdx: Int, startX: Float, curX: Float, speedsLen: Int): Int {
        return RustCoreEngine.nativeEvaluateHoldSpeedDrag(startSpeedIdx, startX, curX, speedsLen)
    }

    @VisibleForTesting
    internal fun evaluateHoldSpeedDragKotlin(startSpeedIdx: Int, startX: Float, curX: Float, speedsLen: Int): Int = RustPlaybackGestureFallback.evaluateHoldSpeedDragKotlin(startSpeedIdx, startX, curX, speedsLen)

    fun evaluateVerticalDrag(
        isBrightness: Boolean,
        origBrightness: Float,
        origVol: Int,
        origMpvVol: Int,
        curVol: Int,
        curMpvVol: Int,
        maxVol: Int,
        boostCap: Int,
        startY: Float,
        mpvStartY: Float,
        curY: Float,
        deltaY: Float,
        sensPercent: Int,
    ): RustCoreEngine.VerticalDragResult {
        val raw = RustCoreEngine.nativeEvaluateVerticalDrag(
            isBrightness, origBrightness, origVol, origMpvVol, curVol, curMpvVol,
            maxVol, boostCap, startY, mpvStartY, curY, deltaY, sensPercent,
        )
        return RustCoreEngine.VerticalDragResult(
            mode = raw.getOrElse(0) { 0f }.toInt(),
            value = raw.getOrElse(1) { 0f },
            initStartY = raw.getOrElse(2) { 0f } == 1f,
            initMpvStartY = raw.getOrElse(3) { 0f } == 1f,
        )
    }

    @VisibleForTesting
    internal fun evaluateVerticalDragKotlin(
        isBrightness: Boolean,
        origBrightness: Float,
        origVol: Int,
        origMpvVol: Int,
        curVol: Int,
        curMpvVol: Int,
        maxVol: Int,
        boostCap: Int,
        startY: Float,
        mpvStartY: Float,
        curY: Float,
        deltaY: Float,
        sensPercent: Int,
    ): FloatArray = RustPlaybackGestureFallback.evaluateVerticalDragKotlin(isBrightness, origBrightness, origVol, origMpvVol, curVol, curMpvVol, maxVol, boostCap, startY, mpvStartY, curY, deltaY, sensPercent)

    fun computePinchZoomLog2(currentZoomLog2: Double, zoomFactor: Float): Double {
        return RustCoreEngine.nativeComputePinchZoomLog2(currentZoomLog2, zoomFactor)
    }

    @VisibleForTesting
    internal fun computePinchZoomLog2Kotlin(currentZoomLog2: Double, zoomFactor: Float): Double = RustPlaybackInteractionFallback.computePinchZoomLog2Kotlin(currentZoomLog2, zoomFactor)

    fun evaluateSeekAccumulation(
        posSec: Float,
        durationSec: Float,
        currentAccum: Int,
        value: Int,
        isAbsolute: Boolean,
    ): RustCoreEngine.SeekAccumResult {
        val raw = RustCoreEngine.nativeEvaluateSeekAccumulation(posSec, durationSec, currentAccum, value, isAbsolute)
        return RustCoreEngine.SeekAccumResult(
            nextAccum = raw.getOrElse(0) { 0 },
            isForward = raw.getOrElse(1) { 0 } == 1,
            effectiveValue = raw.getOrElse(2) { value },
        )
    }

    @VisibleForTesting
    internal fun evaluateSeekAccumulationKotlin(
        posSec: Float,
        durationSec: Float,
        currentAccum: Int,
        value: Int,
        isAbsolute: Boolean,
    ): IntArray = RustPlaybackInteractionFallback.evaluateSeekAccumulationKotlin(posSec, durationSec, currentAccum, value, isAbsolute)

    fun findThumbnailTileIndex(sortedTimesMs: LongArray, targetMs: Long): Int {
        if (sortedTimesMs.isEmpty()) return -1
        return RustCoreEngine.nativeFindThumbnailTileIndex(sortedTimesMs, targetMs)
    }

    @VisibleForTesting
    internal fun findThumbnailTileIndexKotlin(sortedTimesMs: LongArray, targetMs: Long): Int = RustPlaybackInteractionFallback.findThumbnailTileIndexKotlin(sortedTimesMs, targetMs)

    fun selectBestHosterVideo(
        hosterIndices: IntArray,
        videoIndices: IntArray,
        preferred: IntArray,
        hasUrl: IntArray,
        states: IntArray,
    ): Pair<Int, Int> {
        if (hosterIndices.isEmpty()) return Pair(-1, -1)
        val raw = RustCoreEngine.nativeSelectBestHosterVideo(hosterIndices, videoIndices, preferred, hasUrl, states)
        return Pair(raw.getOrElse(0) { -1 }, raw.getOrElse(1) { -1 })
    }

    @VisibleForTesting
    internal fun selectBestHosterVideoKotlin(
        hosterIndices: IntArray,
        videoIndices: IntArray,
        preferred: IntArray,
        hasUrl: IntArray,
        states: IntArray,
    ): IntArray = RustPlaybackInteractionFallback.selectBestHosterVideoKotlin(hosterIndices, videoIndices, preferred, hasUrl, states)

    fun filterPlaylistIndices(
        episodeIds: LongArray,
        flagsBitmask: IntArray,
        selectedEpisodeId: Long,
        unseenMode: Int,
        downloadedMode: Int,
        bookmarkedMode: Int,
        fillermarkedMode: Int,
    ): IntArray {
        if (episodeIds.isEmpty()) return IntArray(0)
        return RustCoreEngine.nativeFilterPlaylistIndices(
            episodeIds, flagsBitmask, selectedEpisodeId,
            unseenMode, downloadedMode, bookmarkedMode, fillermarkedMode,
        )
    }

    @VisibleForTesting
    internal fun filterPlaylistIndicesKotlin(
        episodeIds: LongArray,
        flagsBitmask: IntArray,
        selectedEpisodeId: Long,
        unseenMode: Int,
        downloadedMode: Int,
        bookmarkedMode: Int,
        fillermarkedMode: Int,
    ): IntArray = RustPlaybackInteractionFallback.filterPlaylistIndicesKotlin(episodeIds, flagsBitmask, selectedEpisodeId, unseenMode, downloadedMode, bookmarkedMode, fillermarkedMode)

    fun evaluatePostCompleteDecisions(
        currentEpIdx: Int,
        playlistLen: Int,
        removeAfterSeenSlots: Int,
        downloadAheadAmount: Int,
        incognito: Boolean,
        hasTrackers: Boolean,
        autoUpdateTrack: Boolean,
        markDupEnabled: Boolean,
        isNetworkStream: Boolean,
    ): RustCoreEngine.PostCompleteDecision {
        val raw = RustCoreEngine.nativeEvaluatePostCompleteDecisions(
            currentEpIdx, playlistLen, removeAfterSeenSlots, downloadAheadAmount,
            incognito, hasTrackers, autoUpdateTrack, markDupEnabled, isNetworkStream,
        )
        return RustCoreEngine.PostCompleteDecision(
            shouldUpdateTrack = raw.getOrElse(0) { 0 } == 1,
            deleteTargetIndex = raw.getOrElse(1) { -1 },
            shouldMarkDuplicates = raw.getOrElse(2) { 0 } == 1,
            canDownloadAhead = raw.getOrElse(3) { 0 } == 1,
        )
    }

    @VisibleForTesting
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
    ): IntArray = RustPlaybackInteractionFallback.evaluatePostCompleteDecisionsKotlin(currentEpIdx, playlistLen, removeAfterSeenSlots, downloadAheadAmount, incognito, hasTrackers, autoUpdateTrack, markDupEnabled, isNetworkStream)

    fun computeSkipIntroLength(defaultLen: Int, animeLen: Int, disableSkip: Boolean): Int {
        return RustCoreEngine.nativeComputeSkipIntroLength(defaultLen, animeLen, disableSkip)
    }

    @VisibleForTesting
    internal fun computeSkipIntroLengthKotlin(defaultLen: Int, animeLen: Int, disableSkip: Boolean): Int = RustPlaybackInteractionFallback.computeSkipIntroLengthKotlin(defaultLen, animeLen, disableSkip)

    @Keep
    @JvmStatic
    /** Canonicalizes persisted local playlist records in Rust (limits, malformed rows, duplicates). */
    fun normalizeLocalMediaPlaylists(encoded: String): String = RustCoreEngine.nativeNormalizeLocalMediaPlaylists(encoded)

    /** Sanitizes and bounds local playlist names in Rust. */
    fun normalizeLocalMediaPlaylistName(name: String): String = RustCoreEngine.nativeNormalizeLocalMediaPlaylistName(name)

    /** Builds a stable, de-duplicated local playback queue in Rust. */
    fun orderLocalMediaPlaylistUris(uris: List<String>): List<String> =
        RustCoreEngine.nativeOrderLocalMediaPlaylistUris(uris.toTypedArray()).toList()

}
