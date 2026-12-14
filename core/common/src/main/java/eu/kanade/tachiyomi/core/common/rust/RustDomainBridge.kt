package eu.kanade.tachiyomi.core.common.rust

import androidx.annotation.Keep

/**
 * Shared JNI boundary for pure domain operations implemented by the Rust core.
 *
 * This lives in core:common so domain modules can use it without depending on app.
 * The Kotlin implementations remain deterministic for JVM tests and unsupported ABIs.
 */
@Keep
object RustDomainBridge {

    private val nativeAvailable: Boolean = try {
        System.loadLibrary("animetail_rust")
        true
    } catch (_: Throwable) {
        false
    }

    /** Returns postfix AST records: kind, field, comparator, value, negated, child count. */
    fun parseLibrarySearchQueryOrNull(query: String): Array<String>? {
        if (!nativeAvailable) return null
        return try {
            nativeParseLibrarySearchQuery(query).takeIf { it.size % 6 == 0 }
        } catch (_: UnsatisfiedLinkError) {
            null
        }
    }

    /** Returns fixed-width Rust lexer records: kind, field, comparator, value. */
    fun tokenizeLibrarySearchQueryOrNull(query: String): Array<String>? {
        if (!nativeAvailable) return null
        return try {
            nativeTokenizeLibrarySearchQuery(query).takeIf { it.size % 4 == 0 }
        } catch (_: UnsatisfiedLinkError) {
            null
        }
    }

    fun parseEpisodeNumberOrNull(animeTitle: String, episodeName: String, existingNumber: Double): Double? {
        if (!nativeAvailable) return null
        return try { nativeParseEpisodeNumber(animeTitle, episodeName, existingNumber) }
        catch (_: UnsatisfiedLinkError) { null }
    }

    fun parseSeasonNumberOrNull(animeTitle: String, seasonName: String, existingNumber: Double): Double? {
        if (!nativeAvailable) return null
        return try { nativeParseSeasonNumber(animeTitle, seasonName, existingNumber) }
        catch (_: UnsatisfiedLinkError) { null }
    }

    fun parseChapterNumberOrNull(mangaTitle: String, chapterName: String, existingNumber: Double): Double? {
        if (!nativeAvailable) return null
        return try {
            nativeParseChapterNumber(mangaTitle, chapterName, existingNumber)
        } catch (_: UnsatisfiedLinkError) {
            null
        }
    }

    /** Selects the next chapter/episode start index without moving database work into Rust. */
    fun nextItemsStartIndex(currentIndex: Int, currentComplete: Boolean, onlyUnread: Boolean, itemCount: Int): Int {
        val count = itemCount.coerceAtLeast(0)
        if (!nativeAvailable) return nextItemsStartIndexKotlin(currentIndex, currentComplete, onlyUnread, count)
        return try { nativeNextItemsStartIndex(currentIndex, currentComplete, onlyUnread, count) }
        catch (_: UnsatisfiedLinkError) { nextItemsStartIndexKotlin(currentIndex, currentComplete, onlyUnread, count) }
    }

    internal fun nextItemsStartIndexKotlin(currentIndex: Int, currentComplete: Boolean, onlyUnread: Boolean, itemCount: Int): Int {
        val count = itemCount.coerceAtLeast(0)
        if (onlyUnread) return currentIndex.coerceAtLeast(0).coerceAtMost(count)
        if (currentIndex < 0) return 1.coerceAtMost(count)
        return (if (currentComplete && currentIndex == Int.MAX_VALUE) Int.MAX_VALUE else currentIndex + if (currentComplete) 1 else 0).coerceIn(0, count)
    }

    fun missingChaptersCount(numbers: List<Double>): Int {
        if (numbers.isEmpty()) return 0
        val values = numbers.toDoubleArray()
        if (!nativeAvailable) return missingChaptersCountKotlin(values)
        return try {
            nativeMissingChaptersCount(values)
        } catch (_: UnsatisfiedLinkError) {
            missingChaptersCountKotlin(values)
        }
    }

    fun missingEpisodesCount(numbers: List<Double>): Int = missingChaptersCount(numbers)

    fun calculateEpisodeGap(higher: Double, lower: Double): Int = calculateChapterGap(higher, lower)

    fun calculateChapterGap(higher: Double, lower: Double): Int {
        if (higher < 0.0 || lower < 0.0) return 0
        if (!nativeAvailable) return calculateChapterGapKotlin(higher, lower)
        return try {
            nativeCalculateChapterGap(higher, lower)
        } catch (_: UnsatisfiedLinkError) {
            calculateChapterGapKotlin(higher, lower)
        }
    }

    internal fun missingChaptersCountKotlin(numbers: DoubleArray): Int {
        val items = numbers.asSequence()
            .filter { it != -1.0 }
            .map { it.toInt() }
            .distinct()
            .sorted()
            .toList()
        var missing = 0
        var previous = 0
        for (current in items) {
            if (current > previous + 1) missing += current - previous - 1
            previous = current
        }
        return missing
    }

    internal fun calculateChapterGapKotlin(higher: Double, lower: Double): Int {
        if (higher < 0.0 || lower < 0.0) return 0
        return kotlin.math.floor(higher).toInt() - kotlin.math.floor(lower).toInt() - 1
    }

    fun shouldDownloadNewItems(
        favorite: Boolean,
        categoryIds: LongArray,
        includedCategoryIds: LongArray,
        excludedCategoryIds: LongArray,
    ): Boolean {
        if (!nativeAvailable) return shouldDownloadNewItemsKotlin(
            favorite, categoryIds, includedCategoryIds, excludedCategoryIds,
        )
        return try {
            nativeShouldDownloadNewItems(favorite, categoryIds, includedCategoryIds, excludedCategoryIds)
        } catch (_: UnsatisfiedLinkError) {
            shouldDownloadNewItemsKotlin(favorite, categoryIds, includedCategoryIds, excludedCategoryIds)
        }
    }

    internal fun shouldDownloadNewItemsKotlin(
        favorite: Boolean,
        categoryIds: LongArray,
        includedCategoryIds: LongArray,
        excludedCategoryIds: LongArray,
    ): Boolean {
        if (!favorite) return false
        val categories = if (categoryIds.isEmpty()) longArrayOf(0L) else categoryIds
        if (categories.any { it in excludedCategoryIds }) return false
        return includedCategoryIds.isEmpty() || categories.any { it in includedCategoryIds }
    }

    private external fun nativeShouldDownloadNewItems(
        favorite: Boolean,
        categoryIds: LongArray,
        includedCategoryIds: LongArray,
        excludedCategoryIds: LongArray,
    ): Boolean

    private external fun nativeParseLibrarySearchQuery(query: String): Array<String>
    private external fun nativeTokenizeLibrarySearchQuery(query: String): Array<String>
    private external fun nativeParseEpisodeNumber(animeTitle: String, episodeName: String, existingNumber: Double): Double
    private external fun nativeParseSeasonNumber(animeTitle: String, seasonName: String, existingNumber: Double): Double
    private external fun nativeParseChapterNumber(mangaTitle: String, chapterName: String, existingNumber: Double): Double
    private external fun nativeNextItemsStartIndex(currentIndex: Int, currentComplete: Boolean, onlyUnread: Boolean, itemCount: Int): Int
    private external fun nativeMissingChaptersCount(numbers: DoubleArray): Int
    private external fun nativeCalculateChapterGap(higher: Double, lower: Double): Int
}
