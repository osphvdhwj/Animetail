package eu.kanade.tachiyomi.ui.more

/** Normalizes compact metadata labels while preserving the card's chosen order. */
internal object LocalMediaBrowserCardMetadataPolicy {
    fun normalize(items: Iterable<String>, maxItems: Int = Int.MAX_VALUE): List<String> {
        if (maxItems <= 0) return emptyList()
        val result = LinkedHashSet<String>()
        for (item in items) {
            val label = item.trim()
            if (label.isNotEmpty()) result += label
            if (result.size >= maxItems) break
        }
        return result.toList()
    }
}
