package eu.kanade.tachiyomi.rust

/** Pure Kotlin library filtering/sorting fallbacks for the Rust JNI engine. */
internal object RustLibraryFallback {

    internal fun filterLibraryIndicesKotlin(
        flagsBitmask: IntArray,
        filterModes: IntArray,
        itemTrackMasks: LongArray,
        includedTrackMask: Long,
        excludedTrackMask: Long,
    ): IntArray{
        fun check(bit: Boolean, mode: Int): Boolean = when (mode) {
            1 -> bit
            2 -> !bit
            else -> true
        }
        val fDl = filterModes.getOrElse(0) { 0 }
        val fUn = filterModes.getOrElse(1) { 0 }
        val fSt = filterModes.getOrElse(2) { 0 }
        val fBk = filterModes.getOrElse(3) { 0 }
        val fCp = filterModes.getOrElse(4) { 0 }
        val fIv = filterModes.getOrElse(5) { 0 }
        val checkIv = filterModes.getOrElse(6) { 0 } != 0
        val checkTracks = includedTrackMask != 0L || excludedTrackMask != 0L
        val kept = ArrayList<Int>(flagsBitmask.size)
        for (i in flagsBitmask.indices) {
            val f = flagsBitmask[i]
            val ok = check((f and 1) != 0, fDl) &&
                check((f and 2) != 0, fUn) &&
                check((f and 4) != 0, fSt) &&
                check((f and 8) != 0, fBk) &&
                check((f and 16) != 0, fCp) &&
                (!checkIv || check((f and 32) != 0, fIv))
            if (!ok) continue
            if (checkTracks) {
                val mask = itemTrackMasks.getOrElse(i) { 0L }
                if (excludedTrackMask != 0L && (mask and excludedTrackMask) != 0L) continue
                if (includedTrackMask != 0L && (mask and includedTrackMask) == 0L) continue
            }
            kept.add(i)
        }
        return kept.toIntArray()
    }

    internal fun sortLibraryIndicesKotlin(
        titles: List<String>,
        lastViewed: LongArray,
        lastUpdate: LongArray,
        unviewedCount: LongArray,
        totalCount: LongArray,
        latestUpload: LongArray,
        fetchedAt: LongArray,
        dateAdded: LongArray,
        trackerScore: DoubleArray,
        airingAt: LongArray,
        sortType: Int,
        ascending: Boolean,
    ): IntArray{
        val lower = titles.map { it.lowercase() }
        val idxList = titles.indices.toMutableList()
        fun flip(c: Int): Int = if (ascending) c else -c
        idxList.sortWith { a, b ->
            val primary = when (sortType) {
                0 -> flip(lower[a].compareTo(lower[b]))
                1 -> flip(lastViewed.getOrElse(a) { 0L }.compareTo(lastViewed.getOrElse(b) { 0L }))
                2 -> flip(lastUpdate.getOrElse(a) { 0L }.compareTo(lastUpdate.getOrElse(b) { 0L }))
                3 -> {
                    val ua = unviewedCount.getOrElse(a) { 0L }
                    val ub = unviewedCount.getOrElse(b) { 0L }
                    when {
                        ua == ub -> 0
                        ua == 0L -> 1
                        ub == 0L -> -1
                        else -> flip(ua.compareTo(ub))
                    }
                }
                4 -> flip(totalCount.getOrElse(a) { 0L }.compareTo(totalCount.getOrElse(b) { 0L }))
                5 -> flip(latestUpload.getOrElse(a) { 0L }.compareTo(latestUpload.getOrElse(b) { 0L }))
                6 -> flip(fetchedAt.getOrElse(a) { 0L }.compareTo(fetchedAt.getOrElse(b) { 0L }))
                7 -> flip(dateAdded.getOrElse(a) { 0L }.compareTo(dateAdded.getOrElse(b) { 0L }))
                8 -> flip(trackerScore.getOrElse(a) { -1.0 }.compareTo(trackerScore.getOrElse(b) { -1.0 }))
                9 -> {
                    val ua = unviewedCount.getOrElse(a) { 0L }
                    val ub = unviewedCount.getOrElse(b) { 0L }
                    if (ua != ub) {
                        flip(ua.compareTo(ub))
                    } else {
                        val aa = airingAt.getOrElse(a) { 0L }
                        val ab = airingAt.getOrElse(b) { 0L }
                        when {
                            aa == ab -> 0
                            aa == 0L -> 1
                            ab == 0L -> -1
                            else -> flip(aa.compareTo(ab))
                        }
                    }
                }
                else -> flip(lower[a].compareTo(lower[b]))
            }
            if (primary != 0) primary else lower[a].compareTo(lower[b]).let { if (it != 0) it else a.compareTo(b) }
        }
        return idxList.toIntArray()
    }

    internal fun filterLibraryCategoryIndicesKotlin(
        categoryIds: LongArray,
        selectedCategoryId: Long,
        includedCategoryIds: LongArray,
        excludedCategoryIds: LongArray,
    ): IntArray {
        if (selectedCategoryId != -1L) {
            return categoryIds.indices.filter { categoryIds[it] == selectedCategoryId }.toIntArray()
        }
        val included = includedCategoryIds.toHashSet()
        val excluded = excludedCategoryIds.toHashSet()
        val filterIncluded = included.isNotEmpty()
        return categoryIds.indices.filter { index ->
            val id = categoryIds[index]
            (!filterIncluded || id in included) && id !in excluded
        }.toIntArray()
    }

    internal fun filterLibraryValueIndicesKotlin(values: LongArray, selectedValue: Long): IntArray =
        values.indices.filter { values[it] == selectedValue }.toIntArray()

    internal fun filterLibraryStringIndicesKotlin(values: List<String>, selectedValue: String): IntArray =
        values.indices.filter { values[it] == selectedValue }.toIntArray()

    internal fun evaluateLibraryUpdateFiltersKotlin(flagsBitmask: IntArray, restrictionsMask: Int): IntArray{
        return IntArray(flagsBitmask.size) { i ->
            val f = flagsBitmask[i]
            when {
                (f and 1) == 0 -> 1
                (restrictionsMask and 1) != 0 && (f and 2) != 0 -> 2
                (restrictionsMask and 2) != 0 && (f and 4) != 0 -> 3
                (restrictionsMask and 4) != 0 && (f and 8) != 0 -> 4
                (restrictionsMask and 8) != 0 && (f and 16) != 0 -> 5
                else -> 0
            }
        }
    }

}
