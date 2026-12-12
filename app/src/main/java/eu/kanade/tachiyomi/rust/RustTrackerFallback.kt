package eu.kanade.tachiyomi.rust

import androidx.annotation.VisibleForTesting
import kotlin.math.sqrt

/** JVM fallback algorithms for tracker genre ranking and library score/tag analytics. */
internal object RustTrackerFallback {

    internal fun parseTrackerStatusKotlin(trackerId: Long, status: Long): Int = when (trackerId) {
        1L -> when (status) { 1L -> 0; 11L -> 1; 2L -> 7; 3L -> 6; 6L -> 4; 16L -> 5; 4L -> 8; 7L -> 2; 17L -> 3; else -> -1 }
        2L -> when (status) { 1L -> 0; 11L -> 1; 2L -> 7; 3L -> 6; 5L -> 4; 15L -> 5; 4L -> 8; 6L -> 2; 16L -> 3; else -> -1 }
        3L -> when (status) { 1L -> 0; 11L -> 1; 2L -> 7; 3L -> 6; 5L -> 4; 15L -> 5; 4L -> 8; else -> -1 }
        4L -> when (status) { 1L -> 0; 2L -> 7; 3L -> 6; 5L -> 4; 4L -> 8; 6L -> 2; else -> -1 }
        5L -> when (status) { 3L -> 0; 2L -> 7; 4L -> 6; 1L -> 4; 5L -> 8; else -> -1 }
        6L -> when (status) { 2L -> 0; 3L -> 7; else -> -1 }
        7L -> when (status) { 0L -> 0; 2L -> 7; 4L -> 6; 1L -> 4; 3L -> 8; else -> -1 }
        101L -> when (status) { 1L -> 1; 2L -> 7; 3L -> 6; 5L -> 5; 4L -> 8; else -> -1 }
        200L -> when (status) { 11L -> 1; 2L -> 7; 15L -> 5; 4L -> 8; 3L -> 6; else -> -1 }
        else -> -1
    }


    internal fun topValueCountsKotlin(values: List<String>, topN: Int): List<Pair<String, Int>> {
        if (values.isEmpty() || topN <= 0) return emptyList()
        return values.asSequence().map(String::trim).filter(String::isNotEmpty)
            .groupingBy { it }.eachCount()
            .entries.sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
            .take(topN).map { it.key to it.value }
    }

    internal fun scoreHistogram10Kotlin(scores: DoubleArray): IntArray {
        val hist = IntArray(10)
        for (s in scores) {
            if (s.isNaN() || s <= 0.0) continue
            val bucket = s.toInt().coerceIn(1, 10)
            hist[bucket - 1]++
        }
        return hist
    }

    internal fun topTagCountsKotlin(rawTagLists: List<String>, topN: Int): List<Pair<String, Int>> {
        if (rawTagLists.isEmpty() || topN <= 0) return emptyList()
        val counts = HashMap<String, Pair<String, Int>>()
        for (raw in rawTagLists) {
            for (part in raw.split(',', '/')) {
                val trimmed = part.trim()
                if (trimmed.isEmpty()) continue
                val key = trimmed.lowercase()
                val existing = counts[key]
                counts[key] = if (existing == null) trimmed to 1 else existing.first to (existing.second + 1)
            }
        }
        return counts.values
            .sortedWith { a, b ->
                val cmp = b.second.compareTo(a.second)
                if (cmp != 0) cmp else a.first.compareTo(b.first)
            }
            .take(topN)
    }

    internal fun rankByGenreAffinityKotlin(
        targetGenres: String,
        candidateGenres: List<String>,
    ): IntArray {
        val target = targetGenres.split(",")
            .map { it.trim().lowercase() }
            .filter { it.isNotEmpty() }
            .toSet()
        if (target.isEmpty() || candidateGenres.isEmpty()) return IntArray(0)

        val scored = ArrayList<Pair<Int, Float>>()
        for (idx in candidateGenres.indices) {
            val raw = candidateGenres[idx]
            if (raw.isBlank()) continue
            val cand = raw.split(",")
                .map { it.trim().lowercase() }
                .filter { it.isNotEmpty() }
                .toSet()
            if (cand.isEmpty()) continue
            val overlap = target.count { it in cand }
            if (overlap == 0) continue
            val ochiai = overlap.toFloat() / kotlin.math.sqrt((target.size * cand.size).toFloat())
            scored.add(idx to (overlap.toFloat() + ochiai))
        }
        scored.sortWith { a, b ->
            val cmp = b.second.compareTo(a.second)
            if (cmp != 0) cmp else a.first.compareTo(b.first)
        }
        return IntArray(scored.size) { scored[it].first }
    }
}
