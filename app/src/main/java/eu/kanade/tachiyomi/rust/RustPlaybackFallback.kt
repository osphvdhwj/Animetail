package eu.kanade.tachiyomi.rust

import androidx.annotation.VisibleForTesting

/** Deterministic JVM fallbacks for playback timeline, skip, loop, and video aspect decisions. */
internal object RustPlaybackFallback {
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
    ): List<RustCoreEngine.MergedChapterSpec> {
        data class StampEntry(val name: String, val start: Double, val end: Double, val type: Int)
        val stamps = stampStarts.indices.mapNotNull { i ->
            val start = stampStarts[i]
            val rawEnd = stampEnds.getOrElse(i) { start }
            if (!start.isFinite() || !rawEnd.isFinite() || start < 0.0 || rawEnd <= start) {
                return@mapNotNull null
            }
            val end = if (durationSec > 0) minOf(rawEnd, durationSec.toDouble()) else rawEnd
            if (end <= start) return@mapNotNull null
            StampEntry(
                name = stampNames.getOrElse(i) { "" },
                start = start,
                end = end,
                type = stampTypes.getOrElse(i) { 0 },
            )
        }.sortedBy { it.start }

        val extChapters = ArrayList<RustCoreEngine.MergedChapterSpec>(stamps.size * 2)
        val durVal = if (durationSec >= 0) durationSec.toDouble() else -2.0
        stamps.forEachIndexed { i, it ->
            val startTime = if (i == 0 && it.start < 1.0) 0.0 else it.start
            extChapters.add(RustCoreEngine.MergedChapterSpec(-2, startTime.toFloat(), it.type, it.name))
            val nextStart = stamps.getOrNull(i + 1)?.start
            val isNotLast = kotlin.math.abs(it.end - durVal) > 1.0
            val isNotAdjacent = nextStart == null || kotlin.math.abs(it.end - nextStart) > 1.0
            if (isNotLast && isNotAdjacent) {
                extChapters.add(RustCoreEngine.MergedChapterSpec(-1, it.end.toFloat(), 0, ""))
            }
        }

        val playerChapters = playerStarts.indices
            .filter { i ->
                val pStart = playerStarts[i]
                pStart.isFinite() &&
                    pStart >= 0f &&
                    (durationSec <= 0 || pStart <= durationSec.toFloat()) &&
                    extChapters.none { kotlin.math.abs(it.start - pStart) < 1.0f && it.index == -2 }
            }
            .map { i ->
                RustCoreEngine.MergedChapterSpec(
                    index = playerIndices.getOrElse(i) { 0 },
                    start = playerStarts[i],
                    chapterTypeCode = playerTypes.getOrElse(i) { 0 },
                    name = playerNames.getOrElse(i) { "" },
                )
            }
            .sortedBy { it.start }
            .mapIndexed { i, seg ->
                if (i == 0 && seg.start < 1.0f) seg.copy(start = 0f) else seg
            }

        val filteredExt = extChapters.filter { c ->
            playerChapters.none { p -> kotlin.math.abs(c.start - p.start) < 1.0f && c.index != -2 }
        }

        val combined = ArrayList<RustCoreEngine.MergedChapterSpec>(playerChapters.size + filteredExt.size + 1)
        val hasAny = playerChapters.isNotEmpty() || filteredExt.isNotEmpty()
        val hasZero = playerChapters.any { it.start == 0f } || filteredExt.any { it.start == 0f }
        if (hasAny && !hasZero) {
            combined.add(RustCoreEngine.MergedChapterSpec(-1, 0f, 0, ""))
        }
        combined.addAll(playerChapters)
        combined.addAll(filteredExt)
        combined.sortBy { it.start }

        val deduped = ArrayList<RustCoreEngine.MergedChapterSpec>(combined.size)
        for (seg in combined) {
            val prev = deduped.lastOrNull()
            if (prev != null && seg.name.isEmpty() && prev.name.isEmpty()) continue
            deduped.add(seg)
        }
        return deduped
    }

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
    ): IntArray {
        var activeIdx = -1
        var bestStart = Float.NEGATIVE_INFINITY
        for (idx in chapterStarts.indices) {
            val start = chapterStarts[idx]
            if (start <= positionSec && start >= bestStart) {
                bestStart = start
                activeIdx = idx
            }
        }
        var skipMode = 0
        var nextWaiting = waitingSkipIntro
        var seekTarget = -1
        if (introSkipEnabled && activeIdx >= 0) {
            val ctype = chapterTypes.getOrElse(activeIdx) { 0 }
            if (ctype == 0) {
                skipMode = 0
                nextWaiting = defaultWaitingTime
            } else {
                val nextPos = chapterStarts.getOrElse(activeIdx + 1) { positionSec }
                when {
                    netflixStyle -> {
                        if (waitingSkipIntro > 0) {
                            skipMode = if (waitingSkipIntro == defaultWaitingTime) 2 else 3
                        } else if (waitingSkipIntro == 0) {
                            skipMode = 4
                            seekTarget = nextPos.toInt()
                        } else {
                            skipMode = 1
                        }
                        nextWaiting = if (waitingSkipIntro == Int.MIN_VALUE) Int.MIN_VALUE else waitingSkipIntro - 1
                    }
                    autoSkip -> {
                        skipMode = 4
                        seekTarget = nextPos.toInt()
                    }
                    else -> skipMode = 1
                }
            }
        }
        val markWatched = if (durationSec > 0f && positionSec >= durationSec * watchedProgressThreshold) 1 else 0
        val downloadAhead = if (durationSec > 0f && (positionSec / durationSec) > 0.35f) 1 else 0
        return intArrayOf(activeIdx, skipMode, nextWaiting, seekTarget, markWatched, downloadAhead)
    }

    internal fun evaluateABLoopToggleKotlin(pointA: Double, pointB: Double, currentPos: Double): DoubleArray {
        if (!currentPos.isFinite() || currentPos < 0.0) return doubleArrayOf(0.0, pointA, pointB)
        val hasA = pointA.isFinite() && pointA >= 0.0
        val hasB = pointB.isFinite() && pointB >= 0.0
        return when {
            !hasA -> doubleArrayOf(1.0, currentPos, -1.0)
            !hasB -> if (currentPos <= pointA) {
                doubleArrayOf(0.0, pointA, -1.0)
            } else {
                doubleArrayOf(2.0, pointA, currentPos)
            }
            else -> doubleArrayOf(3.0, -1.0, -1.0)
        }
    }

    internal fun parseMpvConfOptionNamesKotlin(conf: String): Array<String> {
        val seen = LinkedHashSet<String>()
        var inDefaultSection = true
        for (rawLine in conf.lineSequence()) {
            val line = rawLine.trim()
            if (line.isEmpty() || line.startsWith("#")) continue
            if (line.startsWith("[") && line.endsWith("]") && line.length >= 2) {
                val section = line.substring(1, line.length - 1).trim()
                inDefaultSection = section.equals("default", ignoreCase = true)
                continue
            }
            if (!inDefaultSection) continue
            val rest = line.removePrefix("--")
            var len = 0
            while (len < rest.length) {
                val ch = rest[len]
                if (ch in 'a'..'z' || ch in 'A'..'Z' || ch in '0'..'9' || ch == '_' || ch == '-') {
                    len++
                } else {
                    break
                }
            }
            if (len == 0) continue
            val validBoundary = len == rest.length || rest[len] == '=' || rest[len].isWhitespace()
            if (!validBoundary) continue
            seen.add(rest.substring(0, len).removePrefix("no-"))
        }
        return seen.toTypedArray()
    }

    internal fun computeVideoOutAspectKotlin(aspect: Double, rotateDeg: Int): Double {
        if (!aspect.isFinite() || aspect < 0.001) return 0.0
        val mod = ((rotateDeg % 180) + 180) % 180
        return if (mod == 90) 1.0 / aspect else aspect
    }

    internal fun computeVideoAspectOverrideKotlin(aspectMode: Int, widthPx: Int, heightPx: Int): DoubleArray {
        return when (aspectMode) {
            1 -> doubleArrayOf(-1.0, 1.0)
            2 -> doubleArrayOf(if (widthPx > 0 && heightPx > 0) widthPx / heightPx.toDouble() else -1.0, 0.0)
            else -> doubleArrayOf(-1.0, 0.0)
        }
    }
}
