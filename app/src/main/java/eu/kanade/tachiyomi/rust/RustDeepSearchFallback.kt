package eu.kanade.tachiyomi.rust

import androidx.annotation.VisibleForTesting

/** JVM fallback logic for deep-search title cleanup and query expansion. */
internal object RustDeepSearchFallback {
    private fun removeBracketsDirectionalKotlin(text: String, readForward: Boolean): String {
        val openChars = if (readForward) "([<{" else ")]}>"
        val closeChars = if (readForward) ")]}>" else "([<{"
        var depth = 0
        return buildString {
            val chars = if (readForward) text.toCharArray() else text.reversed().toCharArray()
            for (c in chars) {
                when (c) {
                    in openChars -> depth++
                    in closeChars -> if (depth > 0) depth--
                    else -> if (depth == 0) {
                        if (readForward) append(c) else insert(0, c)
                    }
                }
            }
        }
    }

    internal fun cleanDeepSearchTitleKotlin(title: String): String {
        val preTitle = title.lowercase()
        var cleaned = removeBracketsDirectionalKotlin(preTitle, true)
        if (cleaned.length <= 5) {
            cleaned = removeBracketsDirectionalKotlin(preTitle, false)
        }
        cleaned = cleaned.replace(Regex("""((- parte|- глава) \d*)"""), " ").trim()
        val eng = cleaned.replace(Regex("[^a-zA-Z0-9- ]"), " ")
        cleaned = if (eng.length <= 5) {
            cleaned.replace(Regex("[^\\p{L}0-9- ]"), " ")
        } else {
            eng
        }
        return cleaned.trim().replace(" - ", " ").replace(Regex(" +"), " ").trim()
    }

    internal fun buildDeepSearchQueriesKotlin(cleanedTitle: String): List<String> {
        val split = cleanedTitle.split(" ")
        if (split.isEmpty()) return emptyList()
        val sortedByLargest = split.sortedByDescending { it.length }
        return listOf(
            listOf(cleanedTitle),
            sortedByLargest.take(2),
            sortedByLargest.take(1),
            split.take(2),
            split.take(1),
        )
            .map { it.joinToString(" ").trim() }
            .distinct()
    }
}
