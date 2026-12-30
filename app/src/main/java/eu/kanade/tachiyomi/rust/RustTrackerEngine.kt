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
 * Domain-focused Rust engine: tracker concerns.
 * Delegates native calls to [RustCoreEngine].
 */
object RustTrackerEngine {
    @VisibleForTesting
    internal fun rankByGenreAffinityKotlin(
        targetGenres: String,
        candidateGenres: List<String>,
    ): IntArray = RustTrackerFallback.rankByGenreAffinityKotlin(targetGenres, candidateGenres)

    /**
     * Ranks [items] by normalized genre affinity against [targetGenres] (comma-separated)
     * using Rust Ochiai + overlap scoring.
     */
    fun <T> rankByGenreAffinity(
        targetGenres: String,
        items: List<T>,
        genreSelector: (T) -> String,
    ): List<T> {
        if (targetGenres.isBlank() || items.isEmpty()) return emptyList()
        val candidateGenres = items.map(genreSelector)
        val rankedIndices = RustCoreEngine.nativeRankByGenreAffinity(targetGenres, candidateGenres.toTypedArray())
        return buildList(rankedIndices.size) {
            for (idx in rankedIndices) {
                items.getOrNull(idx)?.let(::add)
            }
        }
    }

    /** Selects logged-in tracker rows whose progress is behind the requested entry. */
    fun planEligibleTrackerIndices(loggedInFlags: IntArray, currentProgress: DoubleArray, targetProgress: Double): IntArray {
        if (loggedInFlags.isEmpty() || currentProgress.isEmpty()) return IntArray(0)
        return RustCoreEngine.nativePlanEligibleTrackerIndices(loggedInFlags, currentProgress, targetProgress)
    }

    @VisibleForTesting
    internal fun planEligibleTrackerIndicesKotlin(loggedInFlags: IntArray, currentProgress: DoubleArray, targetProgress: Double): IntArray {
        val length = minOf(loggedInFlags.size, currentProgress.size)
        return (0 until length).filter { loggedInFlags[it] != 0 && !(targetProgress <= currentProgress[it]) }.toIntArray()
    }

    /** Plans local entries to mark seen/read from remote tracker progress. */
    fun planTrackProgressUpdateIndices(entryNumbers: DoubleArray, seenFlags: IntArray, remoteProgress: Double): IntArray {
        if (entryNumbers.isEmpty() || seenFlags.isEmpty()) return IntArray(0)
        return RustCoreEngine.nativePlanTrackProgressUpdates(entryNumbers, seenFlags, remoteProgress)
    }

    @VisibleForTesting
    internal fun planTrackProgressUpdateIndicesKotlin(entryNumbers: DoubleArray, seenFlags: IntArray, remoteProgress: Double): IntArray {
        if (!remoteProgress.isFinite()) return IntArray(0)
        val length = minOf(entryNumbers.size, seenFlags.size)
        return (0 until length).filter { index ->
            entryNumbers[index].isFinite() && entryNumbers[index] <= remoteProgress && (seenFlags[index] and 1) == 0
        }.toIntArray()
    }

    /** Converts AniList's stored score to the selected API scale using Rust. */
    fun anilistScoreToApi(score: Double, scoreType: String): String =
        RustCoreEngine.nativeAnilistScoreToApi(score, scoreType).takeIf { it.isNotEmpty() }
            ?: throw IllegalArgumentException("Invalid AniList score or unsupported score type: $score / $scoreType")


    fun anilistIndexToScore(index: Int, scoreType: String): Double =
        RustCoreEngine.nativeAnilistIndexToScore(index, scoreType).takeIf { it.isFinite() }
            ?: throw IllegalArgumentException("Invalid AniList score index or unsupported score type: $index / $scoreType")

    fun anilistDisplayScore(score: Double, scoreType: String): String? {
        if (scoreType != "POINT_5" && scoreType != "POINT_3") return null
        return RustCoreEngine.nativeAnilistDisplayScore(score, scoreType)
    }

    @VisibleForTesting
    internal fun anilistDisplayScoreKotlin(score: Double, scoreType: String): String =
        when (scoreType) {
            "POINT_5" -> if (score == 0.0) "0 ★" else "${((score + 10) / 20).toInt()} ★"
            "POINT_3" -> when { score == 0.0 -> "0"; score <= 35 -> "😦"; score <= 60 -> "😐"; else -> "😊" }
            else -> throw IllegalArgumentException("Unsupported custom score type: $scoreType")
        }

    fun formatIntegerTrackerScore(score: Double): String {
        return RustCoreEngine.nativeFormatIntegerTrackerScore(score)
    }

    /** Maps a remote tracker status to the shared TrackStatus enum ordinal, or -1. */
    fun parseTrackerStatus(trackerId: Long, status: Long): Int {
        return RustCoreEngine.nativeParseTrackerStatus(trackerId, status)
    }

    @VisibleForTesting
    internal fun parseTrackerStatusKotlin(trackerId: Long, status: Long): Int =
        RustTrackerFallback.parseTrackerStatusKotlin(trackerId, status)

    fun parseAniSkipResponse(jsonBody: String): List<RustCoreEngine.ParsedAniSkipStamp> {
        val raw = RustCoreEngine.nativeParseAniSkipResponse(jsonBody)
        val out = ArrayList<RustCoreEngine.ParsedAniSkipStamp>(raw.size / 3)
        var i = 0
        while (i + 2 < raw.size) {
            val code = raw[i].toIntOrNull()
            val start = raw[i + 1].toDoubleOrNull()
            val end = raw[i + 2].toDoubleOrNull()
            if (code != null && start != null && end != null) {
                out.add(RustCoreEngine.ParsedAniSkipStamp(code, start, end))
            }
            i += 3
        }
        return out
    }

    @VisibleForTesting
    internal fun parseAniSkipResponseKotlin(jsonBody: String): Array<String> {
        val root = runCatching { Json.parseToJsonElement(jsonBody) }.getOrNull() as? JsonObject
            ?: return emptyArray()
        val found = root["found"] as? JsonPrimitive
        if (found == null || found.isString || found.content != "true") return emptyArray()

        val results = root["results"] as? JsonArray ?: return emptyArray()
        val out = ArrayList<String>(results.size * 3)
        for (entry in results) {
            val stamp = entry as? JsonObject ?: continue
            val interval = stamp["interval"] as? JsonObject ?: continue
            val startPrimitive = interval["startTime"] as? JsonPrimitive ?: continue
            val endPrimitive = interval["endTime"] as? JsonPrimitive ?: continue
            val skipTypePrimitive = stamp["skipType"] as? JsonPrimitive ?: continue
            if (startPrimitive.isString || endPrimitive.isString || !skipTypePrimitive.isString) continue

            val start = startPrimitive.content.toDoubleOrNull() ?: continue
            val end = endPrimitive.content.toDoubleOrNull() ?: continue
            if (!start.isFinite() || !end.isFinite() || start < 0.0 || end <= start) continue

            val code = when (skipTypePrimitive.content) {
                "op" -> "0"
                "ed" -> "1"
                "recap" -> "2"
                "mixed-op" -> "3"
                else -> null
            } ?: continue
            out.add(code)
            out.add(startPrimitive.content)
            out.add(endPrimitive.content)
        }
        return out.toTypedArray()
    }

    fun extractAnilistMalId(jsonBody: String): Long {
        return RustCoreEngine.nativeExtractAnilistMalId(jsonBody)
    }

    @VisibleForTesting
    internal fun extractAnilistMalIdKotlin(jsonBody: String): Long {
        val root = runCatching { Json.parseToJsonElement(jsonBody) }.getOrNull() ?: return 0L
        return RustLibraryEngine.findJsonLongValue(root, "idMal") ?: 0L
    }

}
