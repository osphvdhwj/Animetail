package eu.kanade.tachiyomi.rust

/** Pure Kotlin media and feed catalog fallbacks for the Rust JNI engine. */
internal object RustMediaCatalogFallback {

    internal fun filterAndSortMediaItemsKotlin(
        flagsBitmask: IntArray,
        filterModes: IntArray,
        sortType: Int,
        sortDescending: Boolean,
        sourceOrders: LongArray,
        numbers: DoubleArray,
        uploadDates: LongArray,
        names: List<String>,
    ): IntArray {
        fun check(bit: Boolean, mode: Int): Boolean = when (mode) {
            1 -> bit
            2 -> !bit
            else -> true
        }
        val fUn = filterModes.getOrElse(0) { 0 }
        val fBm = filterModes.getOrElse(1) { 0 }
        val fFl = filterModes.getOrElse(2) { 0 }
        val fDl = filterModes.getOrElse(3) { 0 }
        val kept = ArrayList<Int>(flagsBitmask.size)
        for (i in flagsBitmask.indices) {
            val f = flagsBitmask[i]
            if (check((f and 1) != 0, fUn) && check((f and 2) != 0, fBm) && check((f and 4) != 0, fFl) && check((f and 8) != 0, fDl)) {
                kept.add(i)
            }
        }
        // Keep one key per item, matching Rust's empty-string fallback for missing names.
        val lower = if (sortType == 3) {
            List(flagsBitmask.size) { index -> names.getOrNull(index)?.lowercase().orEmpty() }
        } else {
            emptyList()
        }
        kept.sortWith { a, b ->
            val cmp = when (sortType) {
                0 -> {
                    val c = sourceOrders.getOrElse(a) { 0L }.compareTo(sourceOrders.getOrElse(b) { 0L })
                    if (sortDescending) c else -c
                }
                1 -> {
                    val c = numbers.getOrElse(a) { 0.0 }.compareTo(numbers.getOrElse(b) { 0.0 })
                    if (sortDescending) -c else c
                }
                2 -> {
                    val c = uploadDates.getOrElse(a) { 0L }.compareTo(uploadDates.getOrElse(b) { 0L })
                    if (sortDescending) -c else c
                }
                3 -> {
                    val c = lower[a].compareTo(lower[b])
                    if (sortDescending) -c else c
                }
                else -> 0
            }
            if (cmp != 0) cmp else a.compareTo(b)
        }
        return kept.toIntArray()
    }

    internal fun removeDuplicateChapterIndicesKotlin(
        chapterNumbers: DoubleArray,
        chapterIds: LongArray,
        scanlators: List<String>,
        currentChapterId: Long,
        currentScanlator: String,
    ): IntArray {
        val n = minOf(chapterNumbers.size, chapterIds.size, scanlators.size)
        val groups = LinkedHashMap<Long, MutableList<Int>>()
        for (i in 0 until n) {
            groups.getOrPut(chapterNumbers[i].toBits()) { mutableListOf() }.add(i)
        }
        val out = IntArray(groups.size)
        var k = 0
        for (indices in groups.values) {
            out[k++] = indices.firstOrNull { chapterIds[it] == currentChapterId }
                ?: indices.firstOrNull { scanlators[it] == currentScanlator }
                ?: indices[0]
        }
        return out
    }

    internal fun filterAndSortFeedSourcesKotlin(
        sourceIds: LongArray,
        names: List<String>,
        langs: List<String>,
        enabledLangs: Set<String>,
        disabledIds: Set<Long>,
        pinnedIds: Set<Long>,
    ): IntArray {
        val n = minOf(sourceIds.size, names.size, langs.size)
        val kept = ArrayList<Int>(n)
        for (i in 0 until n) {
            if (sourceIds[i] !in disabledIds && langs[i] in enabledLangs) kept.add(i)
        }
        val labels = List(n) { "(${langs[it]}) ${names[it]}".lowercase() }
        kept.sortWith { a, b ->
            val pCmp = (sourceIds[a] !in pinnedIds).compareTo(sourceIds[b] !in pinnedIds)
            if (pCmp != 0) pCmp else labels[a].compareTo(labels[b]).let { if (it != 0) it else a.compareTo(b) }
        }
        return kept.toIntArray()
    }

}
