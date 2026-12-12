package mihon.feature.migration.list.search

import eu.kanade.tachiyomi.rust.RustCoreEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.supervisorScope

typealias SearchAction<T> = suspend (String) -> List<T>

abstract class BaseSmartSearchEngine<T>(
    private val extraSearchParams: String? = null,
    private val eligibleThreshold: Double = MIN_ELIGIBLE_THRESHOLD,
) {
    protected abstract fun getTitle(result: T): String

    protected suspend fun regularSearch(searchAction: SearchAction<T>, title: String): T? {
        return baseSearch(searchAction, listOf(title)) { _, candidates ->
            RustCoreEngine.batchFuzzyScores(title, candidates.map { getTitle(it) }.toTypedArray())
        }
    }

    protected suspend fun deepSearch(searchAction: SearchAction<T>, title: String): T? {
        val canonical = RustCoreEngine.canonicalMatchKey(title)
        val cleanedTitle = if (canonical.length > 5) canonical else cleanDeepSearchTitle(title)

        val queries = getDeepSearchQueries(cleanedTitle)

        return baseSearch(searchAction, queries) { _, candidates ->
            val candidateTitles = candidates.map { candidate ->
                val candidateTitle = getTitle(candidate)
                val candidateCanonical = RustCoreEngine.canonicalMatchKey(candidateTitle)
                if (candidateCanonical.length > 5) candidateCanonical else cleanDeepSearchTitle(candidateTitle)
            }
            RustCoreEngine.batchFuzzyScores(cleanedTitle, candidateTitles.toTypedArray())
        }
    }

    private suspend fun baseSearch(
        searchAction: SearchAction<T>,
        queries: List<String>,
        calculateDistances: (String, List<T>) -> FloatArray,
    ): T? {
        val eligibleEntries = supervisorScope {
            queries.map { query ->
                async(Dispatchers.Default) {
                    val builtQuery = if (!extraSearchParams.isNullOrBlank()) {
                        "$query $extraSearchParams"
                    } else {
                        query
                    }

                    val candidates = searchAction(builtQuery)
                    val distances = if (queries.size > 1 || candidates.size > 1) {
                        calculateDistances(query, candidates)
                    } else {
                        FloatArray(candidates.size) { 1f }
                    }
                    candidates.mapIndexedNotNull { index, candidate ->
                        val distance = distances.getOrElse(index) { 0f }.toDouble()
                        if (distance >= eligibleThreshold) SearchEntry(candidate, distance) else null
                    }
                }
            }
                .flatMap { it.await() }
        }

        return eligibleEntries.maxByOrNull { it.distance }?.entry
    }

    private fun cleanDeepSearchTitle(title: String): String =
        RustCoreEngine.cleanDeepSearchTitle(title)

    private fun getDeepSearchQueries(cleanedTitle: String): List<String> =
        RustCoreEngine.buildDeepSearchQueries(cleanedTitle)

    companion object {
        const val MIN_ELIGIBLE_THRESHOLD = 0.4
    }
}

data class SearchEntry<T>(val entry: T, val distance: Double)
