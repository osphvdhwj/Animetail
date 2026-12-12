package eu.kanade.tachiyomi.rust

/** JVM fallback implementations for episode/chapter title parsing and ordering. */
internal object RustEpisodeFallback {
internal fun extractMediaNumberKotlin(raw: String): Float {
    if (raw.isBlank()) return -1f
    val cleaned = RustTextNormalization.stripBalancedBrackets(raw)
    val lower = cleaned.lowercase()

    // 1. SxxExx
    val sxeMatch = Regex("""s\d+e(\d+(?:\.\d+)?)""").find(lower)
    if (sxeMatch != null) {
        return sxeMatch.groupValues[1].toFloatOrNull()?.takeIf { it.isFinite() } ?: -1f
    }

    // 2. Explicit episode/chapter markers
    val prefixed = Regex("""(?:episode|ep|chapter|ch|part|#)\s*[.:]?\s*(\d+(?:\.\d+)?)""")
        .findAll(lower)
        .lastOrNull()
    if (prefixed != null) {
        return prefixed.groupValues[1].toFloatOrNull()?.takeIf { it.isFinite() } ?: -1f
    }

    // 3. Fallback standalone number (ignoring resolutions like 1080p)
    val standalone = Regex("""(?<![a-z0-9])(\d+(?:\.\d+)?)(?![a-z])""")
        .findAll(lower)
        .lastOrNull()
    return standalone?.groupValues?.get(1)?.toFloatOrNull()?.takeIf { it.isFinite() } ?: -1f
}

internal fun naturalSortIndicesKotlin(items: List<String>): IntArray {
    val indices = items.indices.toMutableList()
    indices.sortWith { a, b ->
        val cmp = naturalCompareKotlin(items[a], items[b])
        if (cmp != 0) cmp else a.compareTo(b)
    }
    return indices.toIntArray()
}

private fun naturalCompareKotlin(a: String, b: String): Int {
    var ia = 0
    var ib = 0
    while (ia < a.length && ib < b.length) {
        if (a[ia].isDigit() && b[ib].isDigit()) {
            var ea = ia
            while (ea < a.length && a[ea].isDigit()) ea++
            var eb = ib
            while (eb < b.length && b[eb].isDigit()) eb++
            val sa = a.substring(ia, ea).trimStart('0')
            val sb = b.substring(ib, eb).trimStart('0')
            if (sa.length != sb.length) return sa.length.compareTo(sb.length)
            val cmp = sa.compareTo(sb)
            if (cmp != 0) return cmp
            val lenCmp = (ea - ia).compareTo(eb - ib)
            if (lenCmp != 0) return lenCmp
            ia = ea
            ib = eb
        } else {
            val cmp = a[ia].lowercaseChar().compareTo(b[ib].lowercaseChar())
            if (cmp != 0) return cmp
            ia++
            ib++
        }
    }
    return a.length.compareTo(b.length)
}
}
