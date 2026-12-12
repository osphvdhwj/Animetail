package eu.kanade.tachiyomi.rust

import androidx.annotation.VisibleForTesting
import kotlin.math.sqrt

/** JVM fallback algorithms for tracker genre ranking and library score/tag analytics. */
internal object RustTrackerFallback {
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
