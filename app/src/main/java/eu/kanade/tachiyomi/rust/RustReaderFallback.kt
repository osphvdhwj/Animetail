package eu.kanade.tachiyomi.rust

import androidx.annotation.VisibleForTesting

/** JVM fallback logic for reader filtering and page-progress decisions. */
internal object RustReaderFallback {
    @VisibleForTesting
    internal fun filterReaderChapterIndicesKotlin(
        chapterIds: LongArray,
        flagsBitmask: IntArray,
        selectedChapterId: Long,
        skipRead: Boolean,
        skipFiltered: Boolean,
        downloadedOnly: Boolean,
        unreadMode: Int,
        downloadedMode: Int,
        bookmarkedMode: Int,
    ): IntArray {
        fun check(bit: Boolean, mode: Int): Boolean = when (mode) {
            1 -> bit
            2 -> !bit
            else -> true
        }
        val n = minOf(chapterIds.size, flagsBitmask.size)
        var selIdx = -1
        val intermediate = ArrayList<Int>(n)
        for (i in 0 until n) {
            if (chapterIds[i] == selectedChapterId) selIdx = i
            val f = flagsBitmask[i]
            val read = (f and 1) != 0
            val dl = (f and 2) != 0
            val bm = (f and 4) != 0
            val exclude = when {
                skipRead && read -> true
                skipFiltered -> !check(read, unreadMode) || !check(dl, downloadedMode) || !check(bm, bookmarkedMode)
                else -> false
            }
            if (!exclude) intermediate.add(i)
        }
        if ((skipRead || skipFiltered) && selIdx >= 0 && selIdx !in intermediate) {
            intermediate.add(selIdx)
        }
        val finalList = if (downloadedOnly) intermediate.filter { (flagsBitmask[it] and 2) != 0 } else intermediate
        return finalList.toIntArray()
    }

    fun evaluateReaderPageTick(
        pageIndex: Int,
        pageNumber: Int,
        totalPages: Int,
        pageHasError: Boolean,
        incognito: Boolean,
        removeAfterReadSlots: Int,
        downloadAheadAmount: Int,
        currentChapIdx: Int,
        totalChapters: Int,
        isDownloadedLoader: Boolean,
        markDupEnabled: Boolean,
    ): ReaderPageTickDecision {
        val raw = if (!isNativeActive) {
            evaluateReaderPageTickKotlin(
                pageIndex, pageNumber, totalPages, pageHasError, incognito,
                removeAfterReadSlots, downloadAheadAmount, currentChapIdx, totalChapters,
                isDownloadedLoader, markDupEnabled,
            )
        } else {
            try {
                nativeEvaluateReaderPageTick(
                    pageIndex, pageNumber, totalPages, pageHasError, incognito,
                    removeAfterReadSlots, downloadAheadAmount, currentChapIdx, totalChapters,
                    isDownloadedLoader, markDupEnabled,
                )
            } catch (_: UnsatisfiedLinkError) {
                evaluateReaderPageTickKotlin(
                    pageIndex, pageNumber, totalPages, pageHasError, incognito,
                    removeAfterReadSlots, downloadAheadAmount, currentChapIdx, totalChapters,
                    isDownloadedLoader, markDupEnabled,
                )
            }
        }
        return ReaderPageTickDecision(
            shouldSaveProgress = raw.getOrElse(0) { 0 } == 1,
            markComplete = raw.getOrElse(1) { 0 } == 1,
            shouldUpdateTrack = raw.getOrElse(2) { 0 } == 1,
            deleteTargetIndex = raw.getOrElse(3) { -1 },
            shouldMarkDuplicates = raw.getOrElse(4) { 0 } == 1,
            shouldDownloadAhead = raw.getOrElse(5) { 0 } == 1,
        )
    }

    @VisibleForTesting
    internal fun evaluateReaderPageTickKotlin(
        pageIndex: Int,
        pageNumber: Int,
        totalPages: Int,
        pageHasError: Boolean,
        incognito: Boolean,
        removeAfterReadSlots: Int,
        downloadAheadAmount: Int,
        currentChapIdx: Int,
        totalChapters: Int,
        isDownloadedLoader: Boolean,
        markDupEnabled: Boolean,
    ): IntArray {
        val save = if (!incognito && !pageHasError) 1 else 0
        val complete = if (save == 1 && totalPages > 0 && pageIndex == totalPages - 1) 1 else 0
        val delIdx = if (complete == 1 && removeAfterReadSlots >= 0) {
            val t = currentChapIdx.toLong() - removeAfterReadSlots.toLong()
            if (t >= 0L && t < totalChapters.toLong()) t.toInt() else -1
        } else {
            -1
        }
        val dup = if (complete == 1 && markDupEnabled) 1 else 0
        val dl = if (downloadAheadAmount > 0 && isDownloadedLoader && totalPages > 0 && pageNumber.toDouble() / totalPages > 0.25) 1 else 0
        return intArrayOf(save, complete, complete, delIdx, dup, dl)
    }
}
