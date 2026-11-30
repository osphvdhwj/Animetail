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
        return baseSearch(searchAction, listOf(title)) {
            RustCoreEngine.fuzzyScore(title, getTitle(it)).toDouble()
        }
    }

    protected suspend fun deepSearch(searchAction: SearchAction<T>, title: String): T? {
        val canonical = RustCoreEngine.canonicalMatchKey(title)
        val cleanedTitle = if (canonical.length > 5) canonical else cleanDeepSearchTitle(title)

        val queries = getDeepSearchQueries(cleanedTitle)

        return baseSearch(searchAction, queries) {
            val candidateTitle = getTitle(it)
            val candidateCanonical = RustCoreEngine.canonicalMatchKey(candidateTitle)
            val cleanedTitle2 = if (candidateCanonical.length > 5) candidateCanonical else cleanDeepSearchTitle(candidateTitle)
            RustCoreEngine.fuzzyScore(cleanedTitle, cleanedTitle2).toDouble()
        }
    }

    private suspend fun baseSearch(
        searchAction: SearchAction<T>,
        queries: List<String>,
        calculateDistance: (T) -> Double,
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
                    candidates
                        .map {
                            val distance = if (queries.size > 1 || candidates.size > 1) {
                                calculateDistance(it)
                            } else {
                                1.0
                            }
                            SearchEntry(it, distance)
                        }
                        .filter { it.distance >= eligibleThreshold }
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
