package eu.kanade.tachiyomi.rust
import androidx.annotation.Keep
import androidx.annotation.VisibleForTesting
import java.nio.ByteBuffer
import java.nio.CharBuffer
import java.nio.charset.CodingErrorAction
import java.security.MessageDigest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/**
 * Domain-focused Rust engine: library concerns.
 * Delegates native calls to [RustCoreEngine].
 */
object RustLibraryEngine {
    /** Finds the next unread/unseen item after platform-backed filters have been applied. */
    fun findNextUnseenIndex(seenFlags: IntArray, descending: Boolean): Int {
        if (seenFlags.isEmpty()) return -1
        return RustCoreEngine.nativeFindNextUnseenIndex(seenFlags, descending)
    }

    @VisibleForTesting
    internal fun findNextUnseenIndexKotlin(seenFlags: IntArray, descending: Boolean): Int =
        if (descending) seenFlags.indexOfLast { it == 0 } else seenFlags.indexOfFirst { it == 0 }

    /** Parses Anime library query tokens in Rust; returns positive UTF-16 length and exclusions. */
    fun parseLibrarySearchTokens(query: String): Pair<Int, List<String>> {
        val encoded = RustCoreEngine.nativeParseLibrarySearchTokens(query)
        return (encoded.firstOrNull()?.toIntOrNull() ?: 0) to encoded.drop(1)
    }

    @VisibleForTesting
    internal fun parseLibrarySearchTokensKotlin(query: String): Pair<Int, List<String>> {
        var positiveChars = 0
        val negativeTokens = ArrayList<String>()
        for (raw in query.split(' ', '\t', '\n', ',')) {
            if (raw.isEmpty() || raw == "-") continue
            when {
                raw.startsWith("\\-") -> positiveChars += (raw.length - 1).coerceAtLeast(1)
                raw.startsWith('-') -> raw.substring(1).trim().takeIf { it.isNotEmpty() }?.let(negativeTokens::add)
                else -> positiveChars += raw.length
            }
        }
        return positiveChars to negativeTokens
    }

    fun engineVersion(): String = RustCoreEngine.nativeEngineVersion()

    fun fuzzyScore(query: String, candidate: String): Float {
        if (query.isBlank() || candidate.isBlank()) return 0f
        return RustCoreEngine.nativeFuzzyScore(query, candidate)
    }

    fun batchFuzzyScores(query: String, candidates: Array<String>): FloatArray {
        if (candidates.isEmpty()) return FloatArray(0)
        if (query.isBlank()) return FloatArray(candidates.size)
        return RustCoreEngine.nativeBatchFuzzyScores(query, candidates)
    }

    fun rankIndices(
        query: String,
        candidates: List<String>,
        minScore: Float = 0f,
    ): IntArray {
        if (query.isBlank() || candidates.isEmpty()) return IntArray(0)
        return RustCoreEngine.nativeRankIndices(query, candidates.toTypedArray(), minScore)
    }

    fun rankIndices(
        query: String,
        candidates: Array<String>,
        minScore: Float = 0f,
    ): IntArray {
        if (query.isBlank() || candidates.isEmpty()) return IntArray(0)
        return RustCoreEngine.nativeRankIndices(query, candidates, minScore)
    }

    fun canonicalTitle(raw: String): String {
        if (raw.isBlank()) return ""
        return RustCoreEngine.nativeCanonicalTitle(raw)
    }

    @VisibleForTesting
    internal fun topTagCountsKotlin(rawTagLists: List<String>, topN: Int): List<Pair<String, Int>> =
        RustTrackerFallback.topTagCountsKotlin(rawTagLists, topN)

    @VisibleForTesting
    internal fun scoreHistogram10Kotlin(scores: DoubleArray): IntArray =
        RustTrackerFallback.scoreHistogram10Kotlin(scores)

    fun naturalSortIndices(items: List<String>): IntArray {
        if (items.isEmpty()) return IntArray(0)
        return RustCoreEngine.nativeNaturalSortIndices(items.toTypedArray())
    }

    /**
     * Sorts [items] using Rust natural alphanumeric order on [titleSelector], breaking ties
     * by [secondaryNumberSelector] (e.g. episode or chapter number).
     */
    fun <T> naturalSortedBy(
        items: List<T>,
        titleSelector: (T) -> String,
        secondaryNumberSelector: (T) -> Double = { 0.0 },
    ): List<T> {
        if (items.size <= 1) return items
        val titles = items.map(titleSelector)
        val sortedIndices = naturalSortIndices(titles)
        val rankByIndex = IntArray(items.size)
        for (pos in sortedIndices.indices) {
            val origIdx = sortedIndices[pos]
            if (origIdx in rankByIndex.indices) {
                rankByIndex[origIdx] = pos
            }
        }
        return items.indices
            .sortedWith { a, b ->
                val titleCmp = if (titles[a].equals(titles[b], ignoreCase = true)) {
                    0
                } else {
                    rankByIndex[a].compareTo(rankByIndex[b])
                }
                if (titleCmp != 0) titleCmp else secondaryNumberSelector(items[a]).compareTo(secondaryNumberSelector(items[b]))
            }
            .map { items[it] }
    }

    /**
     * Deduplicates [items] by [remoteIdSelector] and orders them by Rust fuzzy relevance to
     * [query] on [titleSelector] when [query] is non-blank, appending remaining items in
     * their original API order so no remote result is dropped.
     */
    fun <T> dedupeAndRankRemoteResults(
        query: String,
        items: List<T>,
        remoteIdSelector: (T) -> Long,
        titleSelector: (T) -> String,
    ): List<T> {
        if (items.isEmpty()) return items
        val seenIds = HashSet<Long>(items.size)
        val deduped = ArrayList<T>(items.size)
        for (item in items) {
            if (seenIds.add(remoteIdSelector(item))) {
                deduped.add(item)
            }
        }
        if (query.isBlank() || deduped.size <= 1) return deduped

        val titles = deduped.map(titleSelector)
        val rankedIndices = rankIndices(query, titles, minScore = 0.0f)
        if (rankedIndices.isEmpty()) return deduped

        val picked = BooleanArray(deduped.size)
        val result = ArrayList<T>(deduped.size)
        for (idx in rankedIndices) {
            if (idx in deduped.indices && !picked[idx]) {
                picked[idx] = true
                result.add(deduped[idx])
            }
        }
        for (idx in deduped.indices) {
            if (!picked[idx]) {
                result.add(deduped[idx])
            }
        }
        return result
    }

    /** Batch-parses episode or chapter numbers in one Rust JNI call. */
    fun batchParseEntryNumbers(
        mediaTitle: String,
        entryNames: List<String>,
        existingNumbers: DoubleArray,
        isAnime: Boolean,
    ): DoubleArray {
        if (entryNames.isEmpty()) return DoubleArray(0)
        return RustCoreEngine.nativeBatchParseEntryNumbers(
            mediaTitle = mediaTitle,
            entryNames = entryNames.toTypedArray(),
            existingNumbers = existingNumbers,
            isAnime = isAnime,
        )
    }


    /** Parses a season number through Rust. */
    fun parseSeasonNumber(animeTitle: String, seasonName: String, seasonNumber: Double? = null): Double {
        if (seasonNumber != null && (seasonNumber == -2.0 || seasonNumber > -1.0)) return seasonNumber
        return RustCoreEngine.nativeParseSeasonNumber(animeTitle, seasonName, seasonNumber ?: -1.0)
    }

    @VisibleForTesting
    internal fun parseSeasonNumberKotlin(animeTitle: String, seasonName: String, seasonNumber: Double? = null): Double =
        tachiyomi.domain.items.season.service.SeasonRecognition.parseSeasonNumber(animeTitle, seasonName, seasonNumber)

    @VisibleForTesting
    internal fun batchParseEntryNumbersKotlin(
        mediaTitle: String,
        entryNames: List<String>,
        existingNumbers: DoubleArray,
        isAnime: Boolean,
    ): DoubleArray {
        return DoubleArray(entryNames.size) { idx ->
            val existing = existingNumbers.getOrElse(idx) { -1.0 }
                .takeIf { it.isFinite() } ?: -1.0
            if (isAnime) {
                tachiyomi.domain.items.episode.service.EpisodeRecognition.parseEpisodeNumber(
                    mediaTitle,
                    entryNames[idx],
                    existing,
                )
            } else {
                tachiyomi.domain.items.chapter.service.ChapterRecognition.parseChapterNumber(
                    mediaTitle,
                    entryNames[idx],
                    existing,
                )
            }
        }
    }


    /** Batch-parses season numbers in one Rust JNI call. */
    fun batchParseSeasonNumbers(
        animeTitle: String,
        seasonNames: List<String>,
        existingNumbers: DoubleArray,
    ): DoubleArray {
        if (seasonNames.isEmpty()) return DoubleArray(0)
        return RustCoreEngine.nativeBatchParseSeasonNumbers(animeTitle, seasonNames.toTypedArray(), existingNumbers)
    }

    @VisibleForTesting
    internal fun batchParseSeasonNumbersKotlin(
        animeTitle: String,
        seasonNames: List<String>,
        existingNumbers: DoubleArray,
    ): DoubleArray = DoubleArray(seasonNames.size) { index ->
        val existing = existingNumbers.getOrElse(index) { -1.0 }
            .takeIf { it.isFinite() } ?: -1.0
        parseSeasonNumberKotlin(animeTitle, seasonNames[index], existing)
    }

    @VisibleForTesting


    /**
     * Aggregates comma/slash-delimited tags across the library in Rust and returns the top [topN]
     * `(label, count)` pairs sorted descending by frequency.
     */
    fun classifyLibraryFormats(values: Array<String>, isAnime: Boolean): IntArray {
        if (values.isEmpty()) return IntArray(0)
        return RustCoreEngine.nativeClassifyLibraryFormats(values, if (isAnime) 0 else 1)
    }

    @VisibleForTesting
    internal fun classifyLibraryFormatKotlin(value: String, isAnime: Boolean): Int {
        val text = value.lowercase()
        return if (isAnime) when {
            text.contains("movie") || text.contains("película") || text.contains("film") -> 0
            text.contains("ova") -> 1
            text.contains("ona") || text.contains("web") -> 2
            text.contains("special") || text.contains("especial") -> 3
            else -> 4
        } else when {
            text.contains("manhwa") || text.contains("webtoon") -> 5
            text.contains("manhua") -> 6
            text.contains("novel") || text.contains("light novel") -> 7
            text.contains("oneshot") || text.contains("one-shot") -> 8
            else -> 9
        }
    }

    fun topTagCounts(rawTagLists: List<String>, topN: Int): List<Pair<String, Int>> {
        if (rawTagLists.isEmpty() || topN <= 0) return emptyList()
        return RustCoreEngine.nativeTopTagCounts(rawTagLists.toTypedArray(), topN).mapNotNull { encoded ->
            val tabIdx = encoded.lastIndexOf('\t')
            if (tabIdx <= 0) return@mapNotNull null
            val label = encoded.substring(0, tabIdx)
            val count = encoded.substring(tabIdx + 1).toIntOrNull() ?: return@mapNotNull null
            label to count
        }
    }

    /**
     * Computes a 1..10 score distribution map from raw 10-point tracker scores.
     */

    /** Counts exact author/studio values without splitting genre delimiters. */
    fun topValueCounts(values: List<String>, topN: Int): List<Pair<String, Int>> {
        if (values.isEmpty() || topN <= 0) return emptyList()
        return RustCoreEngine.nativeTopValueCounts(values.toTypedArray(), topN).mapNotNull { encoded ->
            val tabIdx = encoded.lastIndexOf('\t')
            if (tabIdx <= 0) return@mapNotNull null
            val count = encoded.substring(tabIdx + 1).toIntOrNull() ?: return@mapNotNull null
            encoded.substring(0, tabIdx) to count
        }
    }

    fun scoreHistogram10(scores: DoubleArray): Map<Int, Int> {
        if (scores.isEmpty()) return emptyMap()
        val buckets = RustCoreEngine.nativeScoreHistogram10(scores)
        val out = LinkedHashMap<Int, Int>()
        for (i in buckets.indices) {
            if (buckets[i] > 0) {
                out[i + 1] = buckets[i]
            }
        }
        return out
    }
    @VisibleForTesting
    /**
     * Batch-classifies embedded video chapter titles into ordinal codes:
     * `1` Opening, `2` Ending, `3` Recap, `4` MixedOp, `0` Other.
     */
    fun classifyChapterTypes(titles: List<String>): IntArray {
        if (titles.isEmpty()) return IntArray(0)
        return RustCoreEngine.nativeClassifyChapterTypes(titles.toTypedArray())
    }

    @VisibleForTesting
    internal fun classifyChapterTypesKotlin(titles: List<String>): IntArray {
        return IntArray(titles.size) { idx ->
            val lower = titles[idx].trim().lowercase()
            when {
                lower.isEmpty() -> 0
                lower.contains("mixed op") || lower.contains("mixed-op") || lower.contains("mixed opening") || lower == "mixedop" -> 4
                hasChapterKeyword(lower, "opening") || hasChapterKeyword(lower, "intro") || isNumberedTag(lower, "op") -> 1
                hasChapterKeyword(lower, "ending") || hasChapterKeyword(lower, "outro") || hasChapterKeyword(lower, "credits") || isNumberedTag(lower, "ed") -> 2
                hasChapterKeyword(lower, "recap") || lower.contains("previously on") || hasChapterKeyword(lower, "summary") -> 3
                else -> 0
            }
        }
    }

    private fun hasChapterKeyword(s: String, keyword: String): Boolean {
        return s.split(Regex("[^a-z0-9]+")).any { it == keyword }
    }

    private fun isNumberedTag(s: String, tag: String): Boolean {
        return s.split(Regex("[^a-z0-9]+")).any { tok ->
            tok == tag || (tok.startsWith(tag) && tok.length > tag.length && tok.substring(tag.length).all { it in '0'..'9' })
        }
    }

    @VisibleForTesting

    @VisibleForTesting


    data class MergedChapterSpec(
        val index: Int,
        val start: Float,
        val chapterTypeCode: Int,
        val name: String,
    )

    data class PlaybackTickResult(
        val activeChapterIndex: Int,
        val skipUiMode: Int,
        val nextWaitingTime: Int,
        val seekTargetSec: Int,
        val shouldMarkWatched: Boolean,
        val shouldDownloadAhead: Boolean,
    )

    data class AbLoopDecision(
        val action: Int,
        val nextA: Double?,
        val nextB: Double?,
    )

    data class HorizontalSeekResult(
        val shouldApply: Boolean,
        val targetSec: Int,
        val deltaFromStartSec: Int,
    )

    data class VerticalDragResult(
        val mode: Int,
        val value: Float,
        val initStartY: Boolean,
        val initMpvStartY: Boolean,
    )

    data class SeekAccumResult(
        val nextAccum: Int,
        val isForward: Boolean,
        val effectiveValue: Int,
    )

    data class PostCompleteDecision(
        val shouldUpdateTrack: Boolean,
        val deleteTargetIndex: Int,
        val shouldMarkDuplicates: Boolean,
        val canDownloadAhead: Boolean,
    )

    data class LuaInvocationCommand(
        val opCode: Int,
        val args: List<String>,
    )

    fun parseLuaInvocation(property: String, value: String): LuaInvocationCommand {
        val raw = RustCoreEngine.nativeParseLuaInvocation(property, value)
        val op = raw.firstOrNull()?.toIntOrNull() ?: 0
        return LuaInvocationCommand(opCode = op, args = raw.drop(1))
    }

    @VisibleForTesting
    internal fun parseLuaInvocationKotlin(property: String, value: String): Array<String> = RustLuaInvocationFallback.parseLuaInvocationKotlin(property, value)

    data class ReaderPageTickDecision(
        val shouldSaveProgress: Boolean,
        val markComplete: Boolean,
        val shouldUpdateTrack: Boolean,
        val deleteTargetIndex: Int,
        val shouldMarkDuplicates: Boolean,
        val shouldDownloadAhead: Boolean,
    )

    data class ShiftSelectionResult(
        val newStartPos: Int,
        val newEndPos: Int,
        val selectedIds: Set<Long>,
    )

    fun filterLibraryIndices(
        flagsBitmask: IntArray,
        filterModes: IntArray,
        itemTrackMasks: LongArray,
        includedTrackMask: Long,
        excludedTrackMask: Long,
    ): IntArray {
        if (flagsBitmask.isEmpty()) return IntArray(0)
        return RustCoreEngine.nativeFilterLibraryIndices(
            flagsBitmask, filterModes, itemTrackMasks, includedTrackMask, excludedTrackMask,
        )
    }

    @VisibleForTesting
    internal fun filterLibraryIndicesKotlin(
        flagsBitmask: IntArray,
        filterModes: IntArray,
        itemTrackMasks: LongArray,
        includedTrackMask: Long,
        excludedTrackMask: Long,
    ): IntArray = RustLibraryFallback.filterLibraryIndicesKotlin(flagsBitmask, filterModes, itemTrackMasks, includedTrackMask, excludedTrackMask)

    fun sortLibraryIndices(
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
    ): IntArray {
        if (titles.isEmpty()) return IntArray(0)
        return RustCoreEngine.nativeSortLibraryIndices(
            titles.toTypedArray(), lastViewed, lastUpdate, unviewedCount, totalCount,
            latestUpload, fetchedAt, dateAdded, trackerScore, airingAt, sortType, ascending,
        )
    }

    @VisibleForTesting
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
    ): IntArray = RustLibraryFallback.sortLibraryIndicesKotlin(titles, lastViewed, lastUpdate, unviewedCount, totalCount, latestUpload, fetchedAt, dateAdded, trackerScore, airingAt, sortType, ascending)

    fun filterLibraryCategoryIndices(
        categoryIds: LongArray,
        selectedCategoryId: Long,
        includedCategoryIds: LongArray,
        excludedCategoryIds: LongArray,
    ): IntArray {
        if (categoryIds.isEmpty()) return IntArray(0)
        return RustCoreEngine.nativeFilterLibraryCategoryIndices(
            categoryIds, selectedCategoryId, includedCategoryIds, excludedCategoryIds,
        )
    }

    @VisibleForTesting
    internal fun filterLibraryCategoryIndicesKotlin(
        categoryIds: LongArray,
        selectedCategoryId: Long,
        includedCategoryIds: LongArray,
        excludedCategoryIds: LongArray,
    ): IntArray = RustLibraryFallback.filterLibraryCategoryIndicesKotlin(
        categoryIds, selectedCategoryId, includedCategoryIds, excludedCategoryIds,
    )

    fun filterLibraryValueIndices(values: LongArray, selectedValue: Long): IntArray {
        if (values.isEmpty()) return IntArray(0)
        return RustCoreEngine.nativeFilterLibraryValueIndices(values, selectedValue)
    }

    @VisibleForTesting
    internal fun filterLibraryValueIndicesKotlin(values: LongArray, selectedValue: Long): IntArray =
        RustLibraryFallback.filterLibraryValueIndicesKotlin(values, selectedValue)

    /** Returns the last contiguous seen/read number from ascending recognized entries. */
    fun continuousProgress(entryNumbers: DoubleArray, seenFlags: IntArray): Double {
        if (entryNumbers.isEmpty() || seenFlags.isEmpty()) return 0.0
        return RustCoreEngine.nativeContinuousProgress(entryNumbers, seenFlags)
    }

    @VisibleForTesting
    internal fun continuousProgressKotlin(entryNumbers: DoubleArray, seenFlags: IntArray): Double {
        var progress = 0.0
        for (index in 0 until minOf(entryNumbers.size, seenFlags.size)) {
            val number = entryNumbers[index]
            if ((seenFlags[index] and 1) == 0 || !number.isFinite()) break
            progress = number
        }
        return progress
    }


    /** Converts Kitsu's selected rating index to its native 2-20 score. */
    fun kitsuIndexToScore(index: Int, ratingType: String): Int =
        RustCoreEngine.nativeKitsuIndexToScore(index, ratingType).takeIf { it >= 0 }
            ?: throw IndexOutOfBoundsException("Invalid Kitsu score index or rating type: $index / $ratingType")

    /** Returns the Kitsu score-list index after rounding a stored score down to its scale. */
    fun kitsuDisplayScoreIndex(score: Double, ratingType: String): Int =
        RustCoreEngine.nativeKitsuDisplayScoreIndex(score, ratingType).takeIf { it >= 0 }
            ?: throw IllegalArgumentException("Unknown Kitsu score type: $ratingType")

    fun filterLibraryStringIndices(values: List<String>, selectedValue: String): IntArray {
        if (values.isEmpty()) return IntArray(0)
        return RustCoreEngine.nativeFilterLibraryStringIndices(values.toTypedArray(), selectedValue)
    }

    @VisibleForTesting
    internal fun filterLibraryStringIndicesKotlin(values: List<String>, selectedValue: String): IntArray =
        RustLibraryFallback.filterLibraryStringIndicesKotlin(values, selectedValue)

    fun evaluateLibraryUpdateFilters(flagsBitmask: IntArray, restrictionsMask: Int): IntArray {
        if (flagsBitmask.isEmpty()) return IntArray(0)
        return RustCoreEngine.nativeEvaluateLibraryUpdateFilters(flagsBitmask, restrictionsMask)
    }

    @VisibleForTesting
    internal fun evaluateLibraryUpdateFiltersKotlin(flagsBitmask: IntArray, restrictionsMask: Int): IntArray = RustLibraryFallback.evaluateLibraryUpdateFiltersKotlin(flagsBitmask, restrictionsMask)

    fun filterReaderChapterIndices(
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
        if (chapterIds.isEmpty()) return IntArray(0)
        return RustCoreEngine.nativeFilterReaderChapterIndices(
            chapterIds, flagsBitmask, selectedChapterId,
            skipRead, skipFiltered, downloadedOnly, unreadMode, downloadedMode, bookmarkedMode,
        )
    }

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
    ): IntArray = RustReaderFallback.filterReaderChapterIndicesKotlin(
        chapterIds, flagsBitmask, selectedChapterId, skipRead, skipFiltered,
        downloadedOnly, unreadMode, downloadedMode, bookmarkedMode,
    )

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
        val result = RustCoreEngine.nativeEvaluateReaderPageTick(
            pageIndex, pageNumber, totalPages, pageHasError, incognito, removeAfterReadSlots,
            downloadAheadAmount, currentChapIdx, totalChapters, isDownloadedLoader, markDupEnabled,
        )
        return ReaderPageTickDecision(
            shouldSaveProgress = result.getOrElse(0) { 0 } != 0,
            markComplete = result.getOrElse(1) { 0 } != 0,
            shouldUpdateTrack = result.getOrElse(2) { 0 } != 0,
            deleteTargetIndex = result.getOrElse(3) { -1 },
            shouldMarkDuplicates = result.getOrElse(4) { 0 } != 0,
            shouldDownloadAhead = result.getOrElse(5) { 0 } != 0,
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
    ): IntArray = RustReaderFallback.evaluateReaderPageTickKotlin(
        pageIndex, pageNumber, totalPages, pageHasError, incognito, removeAfterReadSlots,
        downloadAheadAmount, currentChapIdx, totalChapters, isDownloadedLoader, markDupEnabled,
    )

    fun selectActiveDownloadIndices(
        sourceIds: LongArray,
        statuses: IntArray,
        maxActiveStatus: Int,
        maxSources: Int,
        maxPerSource: Int,
    ): IntArray {
        if (sourceIds.isEmpty()) return IntArray(0)
        return RustCoreEngine.nativeSelectActiveDownloadIndices(sourceIds, statuses, maxActiveStatus, maxSources, maxPerSource)
    }

    @VisibleForTesting
    internal fun selectActiveDownloadIndicesKotlin(
        sourceIds: LongArray,
        statuses: IntArray,
        maxActiveStatus: Int,
        maxSources: Int,
        maxPerSource: Int,
    ): IntArray {
        if (maxSources <= 0 || maxPerSource <= 0) return IntArray(0)
        val n = minOf(sourceIds.size, statuses.size)
        val buckets = LinkedHashMap<Long, MutableList<Int>>()
        for (i in 0 until n) {
            if (statuses[i] > maxActiveStatus) continue
            val sid = sourceIds[i]
            val list = buckets[sid]
            if (list != null) {
                if (list.size < maxPerSource) list.add(i)
            } else if (buckets.size < maxSources) {
                buckets[sid] = mutableListOf(i)
            }
        }
        val out = ArrayList<Int>()
        for (list in buckets.values) out.addAll(list)
        return out.toIntArray()
    }

    fun computeShiftSelectionRange(
        itemIds: LongArray,
        selectedIds: LongArray,
        selectedIndex: Int,
        selected: Boolean,
        fromLongPress: Boolean,
        startPos: Int,
        endPos: Int,
    ): ShiftSelectionResult {
        val raw = RustCoreEngine.nativeComputeShiftSelectionRange(itemIds, selectedIds, selectedIndex, selected, fromLongPress, startPos, endPos)
        if (raw.size < 2) {
            return ShiftSelectionResult(startPos, endPos, selectedIds.toHashSet())
        }
        val set = HashSet<Long>(raw.size)
        for (i in 2 until raw.size) set.add(raw[i])
        return ShiftSelectionResult(raw[0].toInt(), raw[1].toInt(), set)
    }

    @VisibleForTesting
    internal fun computeShiftSelectionRangeKotlin(
        itemIds: LongArray,
        selectedIds: LongArray,
        selectedIndex: Int,
        selected: Boolean,
        fromLongPress: Boolean,
        startPos: Int,
        endPos: Int,
    ): LongArray {
        if (selectedIndex !in itemIds.indices) {
            return longArrayOf(startPos.toLong(), endPos.toLong()) + selectedIds
        }
        val targetId = itemIds[selectedIndex]
        val set = selectedIds.toHashSet()
        if ((targetId in set) == selected) {
            return longArrayOf(startPos.toLong(), endPos.toLong()) + selectedIds
        }
        val firstSel = itemIds.none { it in set }
        if (selected) set.add(targetId) else set.remove(targetId)
        var ns = startPos
        var ne = endPos
        if (selected && fromLongPress) {
            if (firstSel) {
                ns = selectedIndex
                ne = selectedIndex
            } else if (selectedIndex < startPos) {
                for (i in (selectedIndex + 1) until startPos) set.add(itemIds[i])
                ns = selectedIndex
            } else if (selectedIndex > endPos) {
                for (i in (endPos + 1) until selectedIndex) set.add(itemIds[i])
                ne = selectedIndex
            }
        } else if (!fromLongPress) {
            if (!selected) {
                if (selectedIndex == startPos) {
                    ns = itemIds.indexOfFirst { it in set }
                } else if (selectedIndex == endPos) {
                    ne = itemIds.indexOfLast { it in set }
                }
            } else {
                if (startPos < 0 || selectedIndex < startPos) ns = selectedIndex
                if (selectedIndex > endPos) ne = selectedIndex
            }
        }
        val out = LongArray(2 + set.size)
        out[0] = ns.toLong()
        out[1] = ne.toLong()
        var idx = 2
        for (id in set) out[idx++] = id
        return out
    }

    data class VersionMergeDecision(
        val choice: Int, // 0=local only, 1=remote only, 2=both keep local, 3=both take remote
        val localIndex: Int,
        val remoteIndex: Int,
    )

    data class RestoreMergeDecision(
        val action: Int, // 0=skip, 1=insert new, 2=update existing
        val localIndex: Int,
        val nextSeenOrRead: Boolean,
        val bookmark: Boolean,
        val fillermark: Boolean,
        val useLocalPos: Boolean,
    )

    data class ParsedAniSkipStamp(
        val skipTypeCode: Int, // 0=op, 1=ed, 2=recap, 3=mixed-op
        val startTime: Double,
        val endTime: Double,
    )

    fun removeDuplicateChapterIndices(
        chapterNumbers: DoubleArray,
        chapterIds: LongArray,
        scanlators: List<String>,
        currentChapterId: Long,
        currentScanlator: String,
    ): IntArray {
        if (chapterNumbers.isEmpty()) return IntArray(0)
        return RustCoreEngine.nativeRemoveDuplicateChapterIndices(
            chapterNumbers, chapterIds, scanlators.toTypedArray(), currentChapterId, currentScanlator,
        )
    }

    @VisibleForTesting
    internal fun removeDuplicateChapterIndicesKotlin(
        chapterNumbers: DoubleArray,
        chapterIds: LongArray,
        scanlators: List<String>,
        currentChapterId: Long,
        currentScanlator: String,
    ): IntArray = RustMediaCatalogFallback.removeDuplicateChapterIndicesKotlin(chapterNumbers, chapterIds, scanlators, currentChapterId, currentScanlator)

    fun filterAndSortFeedSources(
        sourceIds: LongArray,
        names: List<String>,
        langs: List<String>,
        enabledLangs: Set<String>,
        disabledIds: Set<Long>,
        pinnedIds: Set<Long>,
    ): IntArray {
        if (sourceIds.isEmpty()) return IntArray(0)
        return RustCoreEngine.nativeFilterAndSortFeedSources(
            sourceIds,
            names.toTypedArray(),
            langs.toTypedArray(),
            enabledLangs.toTypedArray(),
            disabledIds.toLongArray(),
            pinnedIds.toLongArray(),
        )
    }

    @VisibleForTesting
    internal fun filterAndSortFeedSourcesKotlin(
        sourceIds: LongArray,
        names: List<String>,
        langs: List<String>,
        enabledLangs: Set<String>,
        disabledIds: Set<Long>,
        pinnedIds: Set<Long>,
    ): IntArray = RustMediaCatalogFallback.filterAndSortFeedSourcesKotlin(sourceIds, names, langs, enabledLangs, disabledIds, pinnedIds)

    fun planRelatedAnimeGroups(
        groupSizes: IntArray,
        urls: List<String>,
        currentUrl: String,
        maxPerGroup: Int,
    ): IntArray {
        return RustCoreEngine.nativePlanRelatedAnimeGroups(groupSizes, urls.toTypedArray(), currentUrl, maxPerGroup)
    }

    @VisibleForTesting
    internal fun planRelatedAnimeGroupsKotlin(
        groupSizes: IntArray,
        urls: List<String>,
        currentUrl: String,
        maxPerGroup: Int,
    ): IntArray {
        if (maxPerGroup <= 0) return intArrayOf(0)
        val groups = mutableListOf<Pair<Int, List<Int>>>()
        var offset = 0
        groupSizes.forEachIndexed { groupIndex, rawSize ->
            val end = (offset + rawSize.coerceAtLeast(0)).coerceAtMost(urls.size)
            val selected = linkedSetOf<Int>()
            for (index in offset until end) {
                if (urls[index] != currentUrl) selected.add(index)
                if (selected.size >= maxPerGroup.coerceAtLeast(0)) break
            }
            if (selected.isNotEmpty()) groups += groupIndex to selected.toList()
            offset = end
        }
        return buildList {
            add(groups.size)
            groups.forEach { (groupIndex, indices) ->
                add(groupIndex)
                add(indices.size)
                addAll(indices)
            }
        }.toIntArray()
    }

    fun mergeVersionedKeyPairs(
        localKeys: List<String>,
        localVersions: LongArray,
        remoteKeys: List<String>,
        remoteVersions: LongArray,
        strictGt: Boolean = false,
    ): List<VersionMergeDecision> {
        val raw = RustCoreEngine.nativeMergeVersionedKeyPairs(
            localKeys.toTypedArray(), localVersions, remoteKeys.toTypedArray(), remoteVersions, strictGt,
        )
        val out = ArrayList<VersionMergeDecision>(raw.size / 3)
        var i = 0
        while (i + 2 < raw.size) {
            out.add(VersionMergeDecision(raw[i], raw[i + 1], raw[i + 2]))
            i += 3
        }
        return out
    }

    @VisibleForTesting
    internal fun mergeVersionedKeyPairsKotlin(
        localKeys: List<String>,
        localVersions: LongArray,
        remoteKeys: List<String>,
        remoteVersions: LongArray,
        strictGt: Boolean,
    ): IntArray {
        val lMap = HashMap<String, Int>(localKeys.size).apply { localKeys.forEachIndexed { i, k -> put(k, i) } }
        val rMap = HashMap<String, Int>(remoteKeys.size).apply { remoteKeys.forEachIndexed { i, k -> put(k, i) } }
        val keys = (localKeys + remoteKeys).distinct()
        val out = IntArray(keys.size * 3)
        var p = 0
        for (k in keys) {
            val l = lMap[k]
            val r = rMap[k]
            when {
                l != null && r == null -> {
                    out[p++] = 0; out[p++] = l; out[p++] = -1
                }
                l == null && r != null -> {
                    out[p++] = 1; out[p++] = -1; out[p++] = r
                }
                l != null && r != null -> {
                    val lv = localVersions.getOrElse(l) { 0L }
                    val rv = remoteVersions.getOrElse(r) { 0L }
                    val localWins = if (strictGt) lv > rv else lv >= rv
                    out[p++] = if (localWins) 2 else 3; out[p++] = l; out[p++] = r
                }
            }
        }
        return out
    }

    internal fun findJsonLongValue(element: JsonElement, key: String): Long? {
        return when (element) {
            is JsonObject -> {
                val value = element[key] as? JsonPrimitive
                val direct = value?.takeIf { !it.isString }?.content?.toLongOrNull()
                direct ?: element.values.firstNotNullOfOrNull { child -> findJsonLongValue(child, key) }
            }
            is JsonArray -> element.firstNotNullOfOrNull { child -> findJsonLongValue(child, key) }
            else -> null
        }
    }

    data class StartupPlan(
        val useWebviewSuffix: Boolean,
        val installConscrypt: Boolean,
        val logPriorityCode: Int, // 0=VERBOSE, 1=DEBUG, 2=INFO
        val shouldSyncOnStart: Boolean,
    )

    data class ImageLoaderStartupConfig(
        val crossfadeMs: Int,
        val allowRgb565: Boolean,
        val enableDebugLogger: Boolean,
        val fetcherParallelism: Int,
        val decoderParallelism: Int,
    )

    data class MainIntentResolution(
        val opCode: Int,
        val args: List<String>,
    )

    fun evaluateSplashKeepOnScreen(elapsedMs: Long, ready: Boolean): Boolean {
        return RustCoreEngine.nativeEvaluateSplashKeepOnScreen(elapsedMs, ready)
    }

    @VisibleForTesting
    internal fun evaluateSplashKeepOnScreenKotlin(elapsedMs: Long, ready: Boolean): Boolean {
        return !ready && elapsedMs <= 2500L
    }

    fun shouldShowChangelog(didMigration: Boolean, isDebug: Boolean): Boolean {
        return RustCoreEngine.nativeShouldShowChangelog(didMigration, isDebug)
    }

    fun buildValidFilename(
        origName: String,
        maxBytes: Int = 240,
        disallowNonAscii: Boolean = false,
    ): String {
        return RustCoreEngine.nativeBuildValidFilename(origName, maxBytes, disallowNonAscii)
    }

    @VisibleForTesting
    internal fun cleanDeepSearchTitleKotlin(title: String): String =
        RustDeepSearchFallback.cleanDeepSearchTitleKotlin(title)

    @VisibleForTesting
    internal fun buildDeepSearchQueriesKotlin(cleanedTitle: String): List<String> =
        RustDeepSearchFallback.buildDeepSearchQueriesKotlin(cleanedTitle)

    fun cleanDeepSearchTitle(title: String): String {
        if (title.isEmpty()) return ""
        return RustCoreEngine.nativeCleanDeepSearchTitle(title)
    }

    fun buildDeepSearchQueries(cleanedTitle: String): List<String> {
        return RustCoreEngine.nativeBuildDeepSearchQueries(cleanedTitle).toList()
    }

    fun batchCanonicalHashes(titles: List<String>): LongArray {
        if (titles.isEmpty()) return LongArray(0)
        return RustCoreEngine.nativeBatchCanonicalHashes(titles.toTypedArray())
    }

    fun filterHistoryIndices(headerEpochDays: LongArray, minEpochDay: Long): IntArray {
        if (headerEpochDays.isEmpty()) return IntArray(0)
        return RustCoreEngine.nativeFilterHistoryIndices(headerEpochDays, minEpochDay)
    }

    internal fun md5HexPrefix6Kotlin(input: String): String {
        val digest = MessageDigest.getInstance("MD5").digest(input.toByteArray(Charsets.UTF_8))
        val hex = StringBuilder(6)
        for (i in 0 until 3) {
            val b = digest[i].toInt() and 0xFF
            hex.append(Character.forDigit((b ushr 4) and 0xF, 16))
            hex.append(Character.forDigit(b and 0xF, 16))
        }
        return hex.toString()
    }

    private fun isValidFatFilenameCharKotlin(c: Char): Boolean {
        if (c.code <= 0x1F || c.code == 0x7F) return false
        return when (c) {
            '"', '*', '/', ':', '<', '>', '?', '\\', '|' -> false
            else -> true
        }
    }

    private fun truncateUtf8Kotlin(s: String, maxBytes: Int): String {
        if (maxBytes <= 0) return ""
        val sba = s.toByteArray(Charsets.UTF_8)
        if (sba.size <= maxBytes) return s
        val bb = ByteBuffer.wrap(sba, 0, maxBytes)
        val cb = CharBuffer.allocate(maxBytes)
        val decoder = Charsets.UTF_8.newDecoder()
        decoder.onMalformedInput(CodingErrorAction.IGNORE)
        decoder.decode(bb, cb, true)
        decoder.flush(cb)
        return String(cb.array(), 0, cb.position())
    }

    @VisibleForTesting
    internal fun buildValidFilenameKotlin(
        origName: String,
        maxBytes: Int = 240,
        disallowNonAscii: Boolean = false,
    ): String {
        val name = origName.trim('.', ' ')
        if (name.isEmpty()) return "(invalid)"
        val sb = StringBuilder(name.length)
        for (c in name) {
            if (disallowNonAscii && c.code >= 0x80) {
                for (byte in c.toString().toByteArray(Charsets.UTF_8)) {
                    val v = byte.toInt() and 0xFF
                    sb.append(Character.forDigit((v ushr 4) and 0xF, 16))
                    sb.append(Character.forDigit(v and 0xF, 16))
                }
            } else if (isValidFatFilenameCharKotlin(c)) {
                sb.append(c)
            } else {
                sb.append('_')
            }
        }
        return truncateUtf8Kotlin(sb.toString(), maxBytes)
    }

    @VisibleForTesting
    internal fun resolveMainIntentKotlin(
        action: String,
        mimeType: String,
        dataScheme: String,
        dataHost: String,
        dataUri: String,
        hasVideoExt: Boolean,
        shortcutKind: Int,
        hasMangaExtra: Boolean,
        hasAnimeExtra: Boolean,
        searchQuery: String,
        searchFilter: String,
        searchType: String,
    ): Array<String> {
        val isVideo = mimeType.startsWith("video/") ||
            ((dataScheme == "content" || dataScheme == "file") && hasVideoExt)
        if (isVideo) return arrayOf("1")

        when (shortcutKind) {
            1 -> return arrayOf("2", "0")
            2 -> return arrayOf("3")
            3 -> return arrayOf("4", "0")
            4 -> return if (hasMangaExtra) arrayOf("4", "1") else arrayOf("0")
            5 -> return if (hasAnimeExtra) arrayOf("2", "1") else arrayOf("0")
            6 -> return arrayOf("5")
            7 -> return arrayOf("6")
            8 -> return arrayOf("7", "0", "0")
            9 -> return arrayOf("7", "1", "1")
            10 -> return arrayOf("7", "1", "0")
            11, 12 -> return arrayOf("8")
        }

        return when (action) {
            "android.intent.action.SEARCH",
            "android.intent.action.SEND",
            "com.google.android.gms.actions.SEARCH_ACTION",
            -> {
                if (searchQuery.isNotEmpty()) {
                    val stype = if (searchType.trim().equals("MANGA", ignoreCase = true)) "MANGA" else "ANIME"
                    arrayOf("9", stype, searchQuery)
                } else {
                    arrayOf("15")
                }
            }
            "eu.kanade.tachiyomi.SEARCH" -> {
                if (searchQuery.isNotEmpty()) arrayOf("10", searchQuery, searchFilter) else arrayOf("15")
            }
            "eu.kanade.tachiyomi.ANIMESEARCH" -> {
                if (searchQuery.isNotEmpty()) arrayOf("11", searchQuery, searchFilter) else arrayOf("15")
            }
            "android.intent.action.VIEW" -> when {
                dataUri.endsWith(".tachibk") -> arrayOf("12", dataUri)
                (dataScheme == "tachiyomi" && dataHost == "add-repo") ||
                    (dataScheme == "mihon" && dataHost == "extension-store") -> arrayOf("13")
                dataScheme == "animetail" &&
                    (dataHost == "add-repo" || dataHost == "extension-store") -> arrayOf("14")
                else -> arrayOf("15")
            }
            else -> arrayOf("0")
        }
    }

    /**
     * Evaluates comma-separated subqueries against extension/source names, URLs, and numeric IDs,
     * falling back to Rust fuzzy similarity ([fuzzyScore] >= [minFuzzyScore]) for typo tolerance.
     */
    fun matchesExtensionQuery(
        query: String,
        names: List<String>,
        urls: List<String> = emptyList(),
        ids: List<Long> = emptyList(),
        minFuzzyScore: Float = 0.68f,
    ): Boolean {
        val subqueries = query.split(",")
            .map { it.trim() }
            .filterNot { it.isBlank() }
        if (subqueries.isEmpty()) return true

        return subqueries.any { subquery ->
            val numericId = subquery.toLongOrNull()
            if (numericId != null && ids.any { it == numericId }) return@any true
            if (urls.any { it.contains(subquery, ignoreCase = true) }) return@any true
            names.any { name ->
                name.contains(subquery, ignoreCase = true) ||
                    fuzzyScore(subquery, name) >= minFuzzyScore
            }
        }
    }

    private class RankedMatch<T>(
        val originalIndex: Int,
        val item: T,
        val exactTitleMatch: Boolean,
        val fuzzyRank: Int,
    )

    /**
     * Filters and orders [items] using [exactMatchPredicate] OR Rust batch fuzzy ranking on
     * [titleSelector] (when [negativeExclusionPredicate] passes), preserving original order
     * for non-title matches and tied scores.
     */
    fun <T> filterAndRankByRelevance(
        query: String,
        items: List<T>,
        minScore: Float = 0.62f,
        titleSelector: (T) -> String,
        exactMatchPredicate: (T) -> Boolean,
        exactTitlePredicate: (T) -> Boolean,
        negativeExclusionPredicate: (T) -> Boolean,
    ): List<T> {
        if (items.isEmpty()) return items
        val titles = items.map(titleSelector)
        val ranked = rankIndices(query, titles, minScore)
        val fuzzyRankByIndex = IntArray(items.size) { -1 }.also { ranks ->
            for (rankPos in ranked.indices) {
                val idx = ranked[rankPos]
                if (idx in ranks.indices) {
                    ranks[idx] = rankPos
                }
            }
        }

        val matched = ArrayList<RankedMatch<T>>()
        for (idx in items.indices) {
            val item = items[idx]
            val exactMatch = exactMatchPredicate(item)
            val fuzzyRank = fuzzyRankByIndex[idx]
            val fuzzyMatch = fuzzyRank >= 0 && negativeExclusionPredicate(item)
            if (exactMatch || fuzzyMatch) {
                matched.add(
                    RankedMatch(
                        originalIndex = idx,
                        item = item,
                        exactTitleMatch = exactTitlePredicate(item),
                        fuzzyRank = fuzzyRank,
                    ),
                )
            }
        }

        if (matched.size <= 1) return matched.map { it.item }

        matched.sortWith { a, b ->
            val tierA = relevanceTier(a.exactTitleMatch, a.fuzzyRank)
            val tierB = relevanceTier(b.exactTitleMatch, b.fuzzyRank)
            if (tierA != tierB) return@sortWith tierA.compareTo(tierB)

            if (a.fuzzyRank >= 0 && b.fuzzyRank >= 0) {
                val rankCmp = a.fuzzyRank.compareTo(b.fuzzyRank)
                if (rankCmp != 0) return@sortWith rankCmp
            }

            a.originalIndex.compareTo(b.originalIndex)
        }
        return matched.map { it.item }
    }

    private fun relevanceTier(exactTitleMatch: Boolean, fuzzyRank: Int): Int {
        return when {
            exactTitleMatch -> 0
            fuzzyRank >= 0 -> 1
            else -> 2
        }
    }

    fun parseEpubMetadata(packageDocumentXml: String): String? =
        RustCoreEngine.nativeParseEpubMetadata(packageDocumentXml)

    fun classifyLocalFormat(isDirectory: Boolean, extension: String?, magicPrefix: ByteArray?): Int =
        RustCoreEngine.nativeClassifyLocalFormat(isDirectory, extension, magicPrefix)

    private fun batchCanonicalHashesKotlin(titles: List<String>): LongArray {
        return LongArray(titles.size) { idx ->
            RustMediaEngine.fastHash64Kotlin(canonicalTitleKotlin(titles[idx]))
        }
    }

    private fun filterHistoryIndicesKotlin(headerEpochDays: LongArray, minEpochDay: Long): IntArray {
        val kept = ArrayList<Int>(headerEpochDays.size)
        var includeGroup = false
        for (i in headerEpochDays.indices) {
            val day = headerEpochDays[i]
            if (day != Long.MIN_VALUE) {
                includeGroup = day >= minEpochDay
                if (includeGroup) kept.add(i)
            } else if (includeGroup) {
                kept.add(i)
            }
        }
        return kept.toIntArray()
    }

    @VisibleForTesting
    internal fun canonicalTitleKotlin(raw: String): String =
        RustSearchFallback.canonicalTitleKotlin(raw)

    @VisibleForTesting
    internal fun fuzzyScoreKotlin(query: String, candidate: String): Float =
        RustSearchFallback.fuzzyScoreKotlin(query, candidate)

    @VisibleForTesting
    internal fun rankIndicesKotlin(
        query: String,
        candidates: List<String>,
        minScore: Float = 0f,
    ): IntArray = RustSearchFallback.rankIndicesKotlin(query, candidates, minScore)

    private fun stripBalancedBrackets(input: String): String =
        RustTextNormalization.stripBalancedBrackets(input)

    private fun isNumberOrRoman(token: String): Boolean {
        if (token.isNotEmpty() && token.all { it in '0'..'9' }) return true
        return token in setOf("i", "ii", "iii", "iv", "v", "vi", "vii", "viii", "ix", "x")
    }

    private fun isOrdinalToken(token: String): Boolean {
        if (token.length < 3) return false
        val split = token.length - 2
        val digits = token.substring(0, split)
        val suffix = token.substring(split)
        return digits.all { it in '0'..'9' } &&
            (suffix == "st" || suffix == "nd" || suffix == "rd" || suffix == "th")
    }

    @VisibleForTesting
    internal fun naturalSortIndicesKotlin(items: List<String>): IntArray =
        RustEpisodeFallback.naturalSortIndicesKotlin(items)

}
