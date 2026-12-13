package eu.kanade.tachiyomi.rust

import androidx.annotation.Keep
import androidx.annotation.VisibleForTesting
import java.nio.ByteBuffer
import java.nio.CharBuffer
import java.nio.charset.CodingErrorAction
import java.security.MessageDigest
import kotlin.math.max
import kotlin.math.min
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/**
 * Native Rust backend bridge (`animetail_rust`). Deterministic Kotlin parity helpers remain
 * available to host JVM unit tests; Android application startup requires the native library.
 */
object RustCoreEngine {

    private const val FALLBACK_VERSION = "animetail-kotlin/0.3.0"
    private var nativeLoadError: Throwable? = null

    val isNativeActive: Boolean = try {
        System.loadLibrary("animetail_rust")
        true
    } catch (error: Throwable) {
        nativeLoadError = error
        false
    }

    /**
     * Enforces the native-engine requirement for a real application process.
     *
     * Host-side JVM tests may still exercise the deterministic Kotlin parity helpers, but the
     * installed Android app must never silently run without the packaged Rust engine.
     */
    fun requireNative() {
        if (!isNativeActive) {
            throw IllegalStateException(
                "Animetail Rust engine failed to load; refusing to start without the native backend.",
                nativeLoadError,
            )
        }
    }

    /** Finds the next unread/unseen item after platform-backed filters have been applied. */
    fun findNextUnseenIndex(seenFlags: IntArray, descending: Boolean): Int {
        if (seenFlags.isEmpty()) return -1
        if (!isNativeActive) return findNextUnseenIndexKotlin(seenFlags, descending)
        return try { nativeFindNextUnseenIndex(seenFlags, descending) }
        catch (_: UnsatisfiedLinkError) { findNextUnseenIndexKotlin(seenFlags, descending) }
    }

    @VisibleForTesting
    internal fun findNextUnseenIndexKotlin(seenFlags: IntArray, descending: Boolean): Int =
        if (descending) seenFlags.indexOfLast { it == 0 } else seenFlags.indexOfFirst { it == 0 }

    /** Parses Anime library query tokens in Rust; returns positive UTF-16 length and exclusions. */
    fun parseLibrarySearchTokens(query: String): Pair<Int, List<String>> {
        if (!isNativeActive) return parseLibrarySearchTokensKotlin(query)
        return try {
            val encoded = nativeParseLibrarySearchTokens(query)
            (encoded.firstOrNull()?.toIntOrNull() ?: 0) to encoded.drop(1)
        } catch (_: UnsatisfiedLinkError) {
            parseLibrarySearchTokensKotlin(query)
        }
    }

    @VisibleForTesting
    internal fun parseLibrarySearchTokensKotlin(query: String): Pair<Int, List<String>> {
        var positiveChars = 0
        val negativeTokens = ArrayList<String>()
        for (raw in query.split(' ', '\\t', '\\n', ',')) {
            if (raw.isEmpty() || raw == "-") continue
            when {
                raw.startsWith("\\-") -> positiveChars += (raw.length - 1).coerceAtLeast(1)
                raw.startsWith('-') -> raw.substring(1).trim().takeIf { it.isNotEmpty() }?.let(negativeTokens::add)
                else -> positiveChars += raw.length
            }
        }
        return positiveChars to negativeTokens
    }

    fun engineVersion(): String {
        if (!isNativeActive) return FALLBACK_VERSION
        return try {
            nativeEngineVersion().ifEmpty { FALLBACK_VERSION }
        } catch (_: UnsatisfiedLinkError) {
            FALLBACK_VERSION
        }
    }

    fun fuzzyScore(query: String, candidate: String): Float {
        if (query.isBlank() || candidate.isBlank()) return 0f
        if (!isNativeActive) return fuzzyScoreKotlin(query, candidate)
        return try {
            nativeFuzzyScore(query, candidate)
        } catch (_: UnsatisfiedLinkError) {
            fuzzyScoreKotlin(query, candidate)
        }
    }

    fun batchFuzzyScores(query: String, candidates: Array<String>): FloatArray {
        if (candidates.isEmpty()) return FloatArray(0)
        if (query.isBlank()) return FloatArray(candidates.size)
        if (!isNativeActive) return candidates.map { fuzzyScoreKotlin(query, it) }.toFloatArray()
        return try {
            nativeBatchFuzzyScores(query, candidates)
        } catch (_: UnsatisfiedLinkError) {
            candidates.map { fuzzyScoreKotlin(query, it) }.toFloatArray()
        }
    }

    fun rankIndices(
        query: String,
        candidates: List<String>,
        minScore: Float = 0f,
    ): IntArray {
        if (query.isBlank() || candidates.isEmpty()) return IntArray(0)
        if (!isNativeActive) return rankIndicesKotlin(query, candidates, minScore)
        return try {
            nativeRankIndices(query, candidates.toTypedArray(), minScore)
        } catch (_: UnsatisfiedLinkError) {
            rankIndicesKotlin(query, candidates, minScore)
        }
    }

    fun rankIndices(
        query: String,
        candidates: Array<String>,
        minScore: Float = 0f,
    ): IntArray {
        if (query.isBlank() || candidates.isEmpty()) return IntArray(0)
        if (!isNativeActive) return rankIndicesKotlin(query, candidates.asList(), minScore)
        return try {
            nativeRankIndices(query, candidates, minScore)
        } catch (_: UnsatisfiedLinkError) {
            rankIndicesKotlin(query, candidates.asList(), minScore)
        }
    }

    fun canonicalTitle(raw: String): String {
        if (raw.isBlank()) return ""
        if (!isNativeActive) return canonicalTitleKotlin(raw)
        return try {
            nativeCanonicalTitle(raw)
        } catch (_: UnsatisfiedLinkError) {
            canonicalTitleKotlin(raw)
        }
    }

    @VisibleForTesting
    internal fun rankByGenreAffinityKotlin(
        targetGenres: String,
        candidateGenres: List<String>,
    ): IntArray = RustTrackerFallback.rankByGenreAffinityKotlin(targetGenres, candidateGenres)

    @VisibleForTesting
    internal fun topTagCountsKotlin(rawTagLists: List<String>, topN: Int): List<Pair<String, Int>> =
        RustTrackerFallback.topTagCountsKotlin(rawTagLists, topN)

    @VisibleForTesting
    internal fun scoreHistogram10Kotlin(scores: DoubleArray): IntArray =
        RustTrackerFallback.scoreHistogram10Kotlin(scores)

    /**
     * Returns a non-blank canonical key for cross-tracker / cross-source title matching,
     * falling back to trimmed lowercase when [canonicalTitle] strips all tokens.
     */
    fun canonicalMatchKey(raw: String): String {
        val canonical = canonicalTitle(raw)
        return canonical.ifBlank { raw.lowercase().trim() }
    }

    fun fastHash64(input: String): Long {
        if (!isNativeActive) return fastHash64Kotlin(input)
        return try {
            nativeFastHash64(input)
        } catch (_: UnsatisfiedLinkError) {
            fastHash64Kotlin(input)
        }
    }

    fun extractMediaNumber(raw: String): Float {
        if (raw.isBlank()) return -1f
        if (!isNativeActive) return extractMediaNumberKotlin(raw)
        return try {
            nativeExtractMediaNumber(raw)
        } catch (_: UnsatisfiedLinkError) {
            extractMediaNumberKotlin(raw)
        }
    }

    fun naturalSortIndices(items: List<String>): IntArray {
        if (items.isEmpty()) return IntArray(0)
        if (!isNativeActive) return naturalSortIndicesKotlin(items)
        return try {
            nativeNaturalSortIndices(items.toTypedArray())
        } catch (_: UnsatisfiedLinkError) {
            naturalSortIndicesKotlin(items)
        }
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

    /**
     * Batch-parses episode (`isAnime = true`) or chapter (`isAnime = false`) numbers in a single
     * Rust JNI pass, falling back to [EpisodeRecognition] / [ChapterRecognition] on JVM/unsupported ABIs.
     */
    fun batchParseEntryNumbers(
        mediaTitle: String,
        entryNames: List<String>,
        existingNumbers: DoubleArray,
        isAnime: Boolean,
    ): DoubleArray {
        if (entryNames.isEmpty()) return DoubleArray(0)
        if (!isNativeActive) {
            return batchParseEntryNumbersKotlin(mediaTitle, entryNames, existingNumbers, isAnime)
        }
        return try {
            nativeBatchParseEntryNumbers(
                mediaTitle = mediaTitle,
                entryNames = entryNames.toTypedArray(),
                existingNumbers = existingNumbers,
                isAnime = isAnime,
            )
        } catch (_: UnsatisfiedLinkError) {
            batchParseEntryNumbersKotlin(mediaTitle, entryNames, existingNumbers, isAnime)
        }
    }


    /** Parses a season number through Rust, retaining the existing domain parser as JVM fallback. */
    fun parseSeasonNumber(animeTitle: String, seasonName: String, seasonNumber: Double? = null): Double {
        if (seasonNumber != null && (seasonNumber == -2.0 || seasonNumber > -1.0)) return seasonNumber
        if (!isNativeActive) return parseSeasonNumberKotlin(animeTitle, seasonName, seasonNumber)
        return try {
            nativeParseSeasonNumber(animeTitle, seasonName, seasonNumber ?: -1.0)
        } catch (_: UnsatisfiedLinkError) {
            parseSeasonNumberKotlin(animeTitle, seasonName, seasonNumber)
        }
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


    /** Batch-parses season numbers in one Rust JNI call, with the domain parser as fallback. */
    fun batchParseSeasonNumbers(
        animeTitle: String,
        seasonNames: List<String>,
        existingNumbers: DoubleArray,
    ): DoubleArray {
        if (seasonNames.isEmpty()) return DoubleArray(0)
        if (!isNativeActive) return batchParseSeasonNumbersKotlin(animeTitle, seasonNames, existingNumbers)
        return try {
            nativeBatchParseSeasonNumbers(animeTitle, seasonNames.toTypedArray(), existingNumbers)
        } catch (_: UnsatisfiedLinkError) {
            batchParseSeasonNumbersKotlin(animeTitle, seasonNames, existingNumbers)
        }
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

    /**
     * Ranks [items] by normalized genre affinity against [targetGenres] (comma-separated)
     * using Rust Ochiai + overlap scoring.
     */
    fun <T> rankByGenreAffinity(
        targetGenres: String,
        items: List<T>,
        genreSelector: (T) -> String,
    ): List<T> {
        if (targetGenres.isBlank() || items.isEmpty()) return emptyList()
        val candidateGenres = items.map(genreSelector)
        val rankedIndices = if (!isNativeActive) {
            rankByGenreAffinityKotlin(targetGenres, candidateGenres)
        } else {
            try {
                nativeRankByGenreAffinity(targetGenres, candidateGenres.toTypedArray())
            } catch (_: UnsatisfiedLinkError) {
                rankByGenreAffinityKotlin(targetGenres, candidateGenres)
            }
        }
        return buildList(rankedIndices.size) {
            for (idx in rankedIndices) {
                items.getOrNull(idx)?.let(::add)
            }
        }
    }

    @VisibleForTesting


    /**
     * Aggregates comma/slash-delimited tags across the library in Rust and returns the top [topN]
     * `(label, count)` pairs sorted descending by frequency.
     */
    fun classifyLibraryFormats(values: Array<String>, isAnime: Boolean): IntArray {
        if (values.isEmpty()) return IntArray(0)
        if (!isNativeActive) return IntArray(values.size) { classifyLibraryFormatKotlin(values[it], isAnime) }
        return try {
            nativeClassifyLibraryFormats(values, if (isAnime) 0 else 1)
        } catch (_: UnsatisfiedLinkError) {
            IntArray(values.size) { classifyLibraryFormatKotlin(values[it], isAnime) }
        }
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
        if (!isNativeActive) return topTagCountsKotlin(rawTagLists, topN)
        return try {
            nativeTopTagCounts(rawTagLists.toTypedArray(), topN).mapNotNull { encoded ->
                val tabIdx = encoded.lastIndexOf('\t')
                if (tabIdx <= 0) return@mapNotNull null
                val label = encoded.substring(0, tabIdx)
                val count = encoded.substring(tabIdx + 1).toIntOrNull() ?: return@mapNotNull null
                label to count
            }
        } catch (_: UnsatisfiedLinkError) {
            topTagCountsKotlin(rawTagLists, topN)
        }
    }

    /**
     * Computes a 1..10 score distribution map from raw 10-point tracker scores.
     */

    /** Counts exact author/studio values without splitting genre delimiters. */
    fun topValueCounts(values: List<String>, topN: Int): List<Pair<String, Int>> {
        if (values.isEmpty() || topN <= 0) return emptyList()
        if (!isNativeActive) return RustTrackerFallback.topValueCountsKotlin(values, topN)
        return try {
            nativeTopValueCounts(values.toTypedArray(), topN).mapNotNull { encoded ->
                val tabIdx = encoded.lastIndexOf('\t')
                if (tabIdx <= 0) return@mapNotNull null
                val count = encoded.substring(tabIdx + 1).toIntOrNull() ?: return@mapNotNull null
                encoded.substring(0, tabIdx) to count
            }
        } catch (_: UnsatisfiedLinkError) {
            RustTrackerFallback.topValueCountsKotlin(values, topN)
        }
    }

    fun scoreHistogram10(scores: DoubleArray): Map<Int, Int> {
        if (scores.isEmpty()) return emptyMap()
        val buckets = if (!isNativeActive) {
            scoreHistogram10Kotlin(scores)
        } else {
            try {
                nativeScoreHistogram10(scores)
            } catch (_: UnsatisfiedLinkError) {
                scoreHistogram10Kotlin(scores)
            }
        }
        val out = LinkedHashMap<Int, Int>()
        for (i in buckets.indices) {
            if (buckets[i] > 0) {
                out[i + 1] = buckets[i]
            }
        }
        return out
    }

    @VisibleForTesting


    @VisibleForTesting


    /**
     * Batch-classifies embedded video chapter titles into ordinal codes:
     * `1` Opening, `2` Ending, `3` Recap, `4` MixedOp, `0` Other.
     */
    fun classifyChapterTypes(titles: List<String>): IntArray {
        if (titles.isEmpty()) return IntArray(0)
        if (!isNativeActive) return classifyChapterTypesKotlin(titles)
        return try {
            nativeClassifyChapterTypes(titles.toTypedArray())
        } catch (_: UnsatisfiedLinkError) {
            classifyChapterTypesKotlin(titles)
        }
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
    internal fun pickPreferredTrackIndexKotlin(
        trackNames: List<String>,
        trackLangs: List<String>,
        prefLangSpecs: List<String>,
        whitelist: List<String>,
        blacklist: List<String>,
    ): Int = RustMediaTrackFallback.pickPreferredTrackIndexKotlin(
        trackNames, trackLangs, prefLangSpecs, whitelist, blacklist,
    )

    @VisibleForTesting
    internal fun classifyMediaKindKotlin(
        title: String,
        genres: String,
        sourceName: String,
        isAnime: Boolean,
    ): Int = RustMediaKindFallback.classifyMediaKindKotlin(title, genres, sourceName, isAnime)

    /**
     * Selects the preferred video/audio/subtitle track index via Rust using preferred language
     * specs (`"iso3|iso2|english|local"`), whitelist, and blacklist. Returns `-1` when none match.
     */
    fun pickPreferredTrackIndex(
        trackNames: List<String>,
        trackLangs: List<String>,
        prefLangSpecs: List<String>,
        whitelist: List<String>,
        blacklist: List<String>,
    ): Int {
        if (trackNames.isEmpty() || prefLangSpecs.isEmpty()) return -1
        if (!isNativeActive) {
            return pickPreferredTrackIndexKotlin(trackNames, trackLangs, prefLangSpecs, whitelist, blacklist)
        }
        return try {
            nativePickPreferredTrackIndex(
                trackNames = trackNames.toTypedArray(),
                trackLangs = trackLangs.toTypedArray(),
                prefLangSpecs = prefLangSpecs.toTypedArray(),
                whitelist = whitelist.toTypedArray(),
                blacklist = blacklist.toTypedArray(),
            )
        } catch (_: UnsatisfiedLinkError) {
            pickPreferredTrackIndexKotlin(trackNames, trackLangs, prefLangSpecs, whitelist, blacklist)
        }
    }

    @VisibleForTesting




    /**
     * Classifies media into ordinal type codes via Rust:
     * `0` ANIME, `1` MOVIES, `2` SERIES, `3` MANGA, `4` MANHWA, `5` MANHUA, `6` WEBTOON, `7` NOVEL.
     */
    fun classifyMediaKind(
        title: String,
        genres: String,
        sourceName: String = "",
        isAnime: Boolean,
    ): Int {
        if (!isNativeActive) return classifyMediaKindKotlin(title, genres, sourceName, isAnime)
        return try {
            nativeClassifyMediaKind(title, genres, sourceName, isAnime)
        } catch (_: UnsatisfiedLinkError) {
            classifyMediaKindKotlin(title, genres, sourceName, isAnime)
        }
    }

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

    fun mergeTimelineChapters(
        playerNames: List<String>,
        playerStarts: FloatArray,
        playerTypes: IntArray,
        playerIndices: IntArray,
        stampNames: List<String>,
        stampStarts: DoubleArray,
        stampEnds: DoubleArray,
        stampTypes: IntArray,
        durationSec: Int,
    ): List<MergedChapterSpec> {
        val raw = if (!isNativeActive) {
            mergeTimelineChaptersKotlin(
                playerNames, playerStarts, playerTypes, playerIndices,
                stampNames, stampStarts, stampEnds, stampTypes, durationSec,
            )
        } else {
            try {
                nativeMergeTimelineChapters(
                    playerNames.toTypedArray(), playerStarts, playerTypes, playerIndices,
                    stampNames.toTypedArray(), stampStarts, stampEnds, stampTypes, durationSec,
                ).mapNotNull { encoded ->
                    val parts = encoded.split('\t', limit = 4)
                    if (parts.size < 4) return@mapNotNull null
                    MergedChapterSpec(
                        index = parts[0].toIntOrNull() ?: 0,
                        start = parts[1].toFloatOrNull() ?: 0f,
                        chapterTypeCode = parts[2].toIntOrNull() ?: 0,
                        name = parts[3],
                    )
                }
            } catch (_: UnsatisfiedLinkError) {
                mergeTimelineChaptersKotlin(
                    playerNames, playerStarts, playerTypes, playerIndices,
                    stampNames, stampStarts, stampEnds, stampTypes, durationSec,
                )
            }
        }
        return raw
    }

    fun evaluatePlaybackTick(
        positionSec: Float,
        durationSec: Float,
        chapterStarts: FloatArray,
        chapterTypes: IntArray,
        introSkipEnabled: Boolean,
        autoSkip: Boolean,
        netflixStyle: Boolean,
        waitingSkipIntro: Int,
        defaultWaitingTime: Int,
        watchedProgressThreshold: Float,
    ): PlaybackTickResult {
        val arr = if (!isNativeActive) {
            evaluatePlaybackTickKotlin(
                positionSec, durationSec, chapterStarts, chapterTypes,
                introSkipEnabled, autoSkip, netflixStyle,
                waitingSkipIntro, defaultWaitingTime, watchedProgressThreshold,
            )
        } else {
            try {
                nativeEvaluatePlaybackTick(
                    positionSec, durationSec, chapterStarts, chapterTypes,
                    introSkipEnabled, autoSkip, netflixStyle,
                    waitingSkipIntro, defaultWaitingTime, watchedProgressThreshold,
                )
            } catch (_: UnsatisfiedLinkError) {
                evaluatePlaybackTickKotlin(
                    positionSec, durationSec, chapterStarts, chapterTypes,
                    introSkipEnabled, autoSkip, netflixStyle,
                    waitingSkipIntro, defaultWaitingTime, watchedProgressThreshold,
                )
            }
        }
        return PlaybackTickResult(
            activeChapterIndex = arr.getOrElse(0) { -1 },
            skipUiMode = arr.getOrElse(1) { 0 },
            nextWaitingTime = arr.getOrElse(2) { waitingSkipIntro },
            seekTargetSec = arr.getOrElse(3) { -1 },
            shouldMarkWatched = arr.getOrElse(4) { 0 } == 1,
            shouldDownloadAhead = arr.getOrElse(5) { 0 } == 1,
        )
    }

    @VisibleForTesting
    internal fun mergeTimelineChaptersKotlin(
        playerNames: List<String>,
        playerStarts: FloatArray,
        playerTypes: IntArray,
        playerIndices: IntArray,
        stampNames: List<String>,
        stampStarts: DoubleArray,
        stampEnds: DoubleArray,
        stampTypes: IntArray,
        durationSec: Int,
    ): List<MergedChapterSpec> = RustPlaybackFallback.mergeTimelineChaptersKotlin(playerNames, playerStarts, playerTypes, playerIndices, stampNames, stampStarts, stampEnds, stampTypes, durationSec)

    @VisibleForTesting
    internal fun evaluatePlaybackTickKotlin(
        positionSec: Float,
        durationSec: Float,
        chapterStarts: FloatArray,
        chapterTypes: IntArray,
        introSkipEnabled: Boolean,
        autoSkip: Boolean,
        netflixStyle: Boolean,
        waitingSkipIntro: Int,
        defaultWaitingTime: Int,
        watchedProgressThreshold: Float,
    ): IntArray = RustPlaybackFallback.evaluatePlaybackTickKotlin(positionSec, durationSec, chapterStarts, chapterTypes, introSkipEnabled, autoSkip, netflixStyle, waitingSkipIntro, defaultWaitingTime, watchedProgressThreshold)

    data class AbLoopDecision(
        val action: Int,
        val nextA: Double?,
        val nextB: Double?,
    )

    data class AspectOverrideResult(
        val videoAspectOverride: Double,
        val panscan: Double,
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

    fun createPlayerSession(episodeId: Long): Long {
        if (!isNativeActive) return -1L
        return try {
            nativePlayerCreateSession(episodeId)
        } catch (_: UnsatisfiedLinkError) {
            -1L
        }
    }

    fun destroyPlayerSession(sessionId: Long): Boolean {
        if (sessionId <= 0L || !isNativeActive) return false
        return try {
            nativePlayerDestroySession(sessionId)
        } catch (_: UnsatisfiedLinkError) {
            false
        }
    }

    fun stepPlayerSleepTimer(sessionId: Long, setSeconds: Int): Int {
        if (sessionId <= 0L || !isNativeActive) return setSeconds.coerceAtLeast(0)
        return try {
            nativePlayerStepSleepTimer(sessionId, setSeconds)
        } catch (_: UnsatisfiedLinkError) {
            setSeconds.coerceAtLeast(0)
        }
    }

    fun toggleABLoopSession(sessionId: Long, currentPos: Double): AbLoopDecision? {
        if (sessionId <= 0L || !isNativeActive) return null
        return try {
            val raw = nativePlayerToggleABLoopSession(sessionId, currentPos)
            if (raw.size >= 3) {
                AbLoopDecision(
                    action = raw[0].toInt(),
                    nextA = raw[1].takeIf { it >= 0.0 },
                    nextB = raw[2].takeIf { it >= 0.0 },
                )
            } else {
                null
            }
        } catch (_: UnsatisfiedLinkError) {
            null
        }
    }

    fun clearABLoopSession(sessionId: Long) {
        if (sessionId <= 0L || !isNativeActive) return
        runCatching { nativePlayerClearABLoopSession(sessionId) }
    }

    fun evaluateABLoopToggle(pointA: Double?, pointB: Double?, currentPos: Double): AbLoopDecision {
        val raw = if (!isNativeActive) {
            evaluateABLoopToggleKotlin(pointA ?: -1.0, pointB ?: -1.0, currentPos)
        } else {
            try {
                nativePlayerEvaluateABLoop(pointA ?: -1.0, pointB ?: -1.0, currentPos)
            } catch (_: UnsatisfiedLinkError) {
                evaluateABLoopToggleKotlin(pointA ?: -1.0, pointB ?: -1.0, currentPos)
            }
        }
        val a = raw.getOrElse(1) { -1.0 }.takeIf { it >= 0.0 }
        val b = raw.getOrElse(2) { -1.0 }.takeIf { it >= 0.0 }
        return AbLoopDecision(raw.getOrElse(0) { 0.0 }.toInt(), a, b)
    }

    @VisibleForTesting
    internal fun evaluateABLoopToggleKotlin(pointA: Double, pointB: Double, currentPos: Double): DoubleArray = RustPlaybackFallback.evaluateABLoopToggleKotlin(pointA, pointB, currentPos)

    fun parseMpvConfOptionNames(conf: String): Set<String> {
        val arr = if (!isNativeActive) {
            parseMpvConfOptionNamesKotlin(conf)
        } else {
            try {
                nativeParseMpvConfOptionNames(conf)
            } catch (_: UnsatisfiedLinkError) {
                parseMpvConfOptionNamesKotlin(conf)
            }
        }
        return arr.toSet()
    }

    @VisibleForTesting
    internal fun parseMpvConfOptionNamesKotlin(conf: String): Array<String> = RustPlaybackFallback.parseMpvConfOptionNamesKotlin(conf)

    fun computeVideoOutAspect(aspect: Double, rotateDeg: Int): Double {
        if (!isNativeActive) return computeVideoOutAspectKotlin(aspect, rotateDeg)
        return try {
            nativeComputeVideoOutAspect(aspect, rotateDeg)
        } catch (_: UnsatisfiedLinkError) {
            computeVideoOutAspectKotlin(aspect, rotateDeg)
        }
    }

    @VisibleForTesting
    internal fun computeVideoOutAspectKotlin(aspect: Double, rotateDeg: Int): Double = RustPlaybackFallback.computeVideoOutAspectKotlin(aspect, rotateDeg)

    fun computeVideoAspectOverride(aspectMode: Int, widthPx: Int, heightPx: Int): AspectOverrideResult {
        val raw = if (!isNativeActive) {
            computeVideoAspectOverrideKotlin(aspectMode, widthPx, heightPx)
        } else {
            try {
                nativeComputeVideoAspectOverride(aspectMode, widthPx, heightPx)
            } catch (_: UnsatisfiedLinkError) {
                computeVideoAspectOverrideKotlin(aspectMode, widthPx, heightPx)
            }
        }
        return AspectOverrideResult(
            videoAspectOverride = raw.getOrElse(0) { -1.0 },
            panscan = raw.getOrElse(1) { 0.0 },
        )
    }

    @VisibleForTesting
    internal fun computeVideoAspectOverrideKotlin(aspectMode: Int, widthPx: Int, heightPx: Int): DoubleArray = RustPlaybackFallback.computeVideoAspectOverrideKotlin(aspectMode, widthPx, heightPx)

    fun evaluateHorizontalSeekDrag(
        startPosSec: Int,
        currentPosSec: Float,
        durationSec: Float,
        startX: Float,
        curX: Float,
        dragAmount: Float,
        sensPercent: Int,
    ): HorizontalSeekResult {
        val raw = if (!isNativeActive) {
            evaluateHorizontalSeekDragKotlin(startPosSec, currentPosSec, durationSec, startX, curX, dragAmount, sensPercent)
        } else {
            try {
                nativeEvaluateHorizontalSeekDrag(startPosSec, currentPosSec, durationSec, startX, curX, dragAmount, sensPercent)
            } catch (_: UnsatisfiedLinkError) {
                evaluateHorizontalSeekDragKotlin(startPosSec, currentPosSec, durationSec, startX, curX, dragAmount, sensPercent)
            }
        }
        return HorizontalSeekResult(
            shouldApply = raw.getOrElse(0) { 0 } == 1,
            targetSec = raw.getOrElse(1) { startPosSec.coerceAtLeast(0) },
            deltaFromStartSec = raw.getOrElse(2) { 0 },
        )
    }

    @VisibleForTesting
    internal fun evaluateHorizontalSeekDragKotlin(
        startPosSec: Int,
        currentPosSec: Float,
        durationSec: Float,
        startX: Float,
        curX: Float,
        dragAmount: Float,
        sensPercent: Int,
    ): IntArray = RustPlaybackGestureFallback.evaluateHorizontalSeekDragKotlin(startPosSec, currentPosSec, durationSec, startX, curX, dragAmount, sensPercent)

    fun evaluateHoldSpeedDrag(startSpeedIdx: Int, startX: Float, curX: Float, speedsLen: Int): Int {
        if (!isNativeActive) return evaluateHoldSpeedDragKotlin(startSpeedIdx, startX, curX, speedsLen)
        return try {
            nativeEvaluateHoldSpeedDrag(startSpeedIdx, startX, curX, speedsLen)
        } catch (_: UnsatisfiedLinkError) {
            evaluateHoldSpeedDragKotlin(startSpeedIdx, startX, curX, speedsLen)
        }
    }

    @VisibleForTesting
    internal fun evaluateHoldSpeedDragKotlin(startSpeedIdx: Int, startX: Float, curX: Float, speedsLen: Int): Int = RustPlaybackGestureFallback.evaluateHoldSpeedDragKotlin(startSpeedIdx, startX, curX, speedsLen)

    fun evaluateVerticalDrag(
        isBrightness: Boolean,
        origBrightness: Float,
        origVol: Int,
        origMpvVol: Int,
        curVol: Int,
        curMpvVol: Int,
        maxVol: Int,
        boostCap: Int,
        startY: Float,
        mpvStartY: Float,
        curY: Float,
        deltaY: Float,
        sensPercent: Int,
    ): VerticalDragResult {
        val raw = if (!isNativeActive) {
            evaluateVerticalDragKotlin(
                isBrightness, origBrightness, origVol, origMpvVol, curVol, curMpvVol,
                maxVol, boostCap, startY, mpvStartY, curY, deltaY, sensPercent,
            )
        } else {
            try {
                nativeEvaluateVerticalDrag(
                    isBrightness, origBrightness, origVol, origMpvVol, curVol, curMpvVol,
                    maxVol, boostCap, startY, mpvStartY, curY, deltaY, sensPercent,
                )
            } catch (_: UnsatisfiedLinkError) {
                evaluateVerticalDragKotlin(
                    isBrightness, origBrightness, origVol, origMpvVol, curVol, curMpvVol,
                    maxVol, boostCap, startY, mpvStartY, curY, deltaY, sensPercent,
                )
            }
        }
        return VerticalDragResult(
            mode = raw.getOrElse(0) { 0f }.toInt(),
            value = raw.getOrElse(1) { 0f },
            initStartY = raw.getOrElse(2) { 0f } == 1f,
            initMpvStartY = raw.getOrElse(3) { 0f } == 1f,
        )
    }

    @VisibleForTesting
    internal fun evaluateVerticalDragKotlin(
        isBrightness: Boolean,
        origBrightness: Float,
        origVol: Int,
        origMpvVol: Int,
        curVol: Int,
        curMpvVol: Int,
        maxVol: Int,
        boostCap: Int,
        startY: Float,
        mpvStartY: Float,
        curY: Float,
        deltaY: Float,
        sensPercent: Int,
    ): FloatArray = RustPlaybackGestureFallback.evaluateVerticalDragKotlin(isBrightness, origBrightness, origVol, origMpvVol, curVol, curMpvVol, maxVol, boostCap, startY, mpvStartY, curY, deltaY, sensPercent)

    fun computePinchZoomLog2(currentZoomLog2: Double, zoomFactor: Float): Double {
        if (!isNativeActive) return computePinchZoomLog2Kotlin(currentZoomLog2, zoomFactor)
        return try {
            nativeComputePinchZoomLog2(currentZoomLog2, zoomFactor)
        } catch (_: UnsatisfiedLinkError) {
            computePinchZoomLog2Kotlin(currentZoomLog2, zoomFactor)
        }
    }

    @VisibleForTesting
    internal fun computePinchZoomLog2Kotlin(currentZoomLog2: Double, zoomFactor: Float): Double = RustPlaybackInteractionFallback.computePinchZoomLog2Kotlin(currentZoomLog2, zoomFactor)

    fun evaluateSeekAccumulation(
        posSec: Float,
        durationSec: Float,
        currentAccum: Int,
        value: Int,
        isAbsolute: Boolean,
    ): SeekAccumResult {
        val raw = if (!isNativeActive) {
            evaluateSeekAccumulationKotlin(posSec, durationSec, currentAccum, value, isAbsolute)
        } else {
            try {
                nativeEvaluateSeekAccumulation(posSec, durationSec, currentAccum, value, isAbsolute)
            } catch (_: UnsatisfiedLinkError) {
                evaluateSeekAccumulationKotlin(posSec, durationSec, currentAccum, value, isAbsolute)
            }
        }
        return SeekAccumResult(
            nextAccum = raw.getOrElse(0) { 0 },
            isForward = raw.getOrElse(1) { 0 } == 1,
            effectiveValue = raw.getOrElse(2) { value },
        )
    }

    @VisibleForTesting
    internal fun evaluateSeekAccumulationKotlin(
        posSec: Float,
        durationSec: Float,
        currentAccum: Int,
        value: Int,
        isAbsolute: Boolean,
    ): IntArray = RustPlaybackInteractionFallback.evaluateSeekAccumulationKotlin(posSec, durationSec, currentAccum, value, isAbsolute)

    fun findThumbnailTileIndex(sortedTimesMs: LongArray, targetMs: Long): Int {
        if (sortedTimesMs.isEmpty()) return -1
        if (!isNativeActive) return findThumbnailTileIndexKotlin(sortedTimesMs, targetMs)
        return try {
            nativeFindThumbnailTileIndex(sortedTimesMs, targetMs)
        } catch (_: UnsatisfiedLinkError) {
            findThumbnailTileIndexKotlin(sortedTimesMs, targetMs)
        }
    }

    @VisibleForTesting
    internal fun findThumbnailTileIndexKotlin(sortedTimesMs: LongArray, targetMs: Long): Int = RustPlaybackInteractionFallback.findThumbnailTileIndexKotlin(sortedTimesMs, targetMs)

    fun selectBestHosterVideo(
        hosterIndices: IntArray,
        videoIndices: IntArray,
        preferred: IntArray,
        hasUrl: IntArray,
        states: IntArray,
    ): Pair<Int, Int> {
        if (hosterIndices.isEmpty()) return Pair(-1, -1)
        val raw = if (!isNativeActive) {
            selectBestHosterVideoKotlin(hosterIndices, videoIndices, preferred, hasUrl, states)
        } else {
            try {
                nativeSelectBestHosterVideo(hosterIndices, videoIndices, preferred, hasUrl, states)
            } catch (_: UnsatisfiedLinkError) {
                selectBestHosterVideoKotlin(hosterIndices, videoIndices, preferred, hasUrl, states)
            }
        }
        return Pair(raw.getOrElse(0) { -1 }, raw.getOrElse(1) { -1 })
    }

    @VisibleForTesting
    internal fun selectBestHosterVideoKotlin(
        hosterIndices: IntArray,
        videoIndices: IntArray,
        preferred: IntArray,
        hasUrl: IntArray,
        states: IntArray,
    ): IntArray = RustPlaybackInteractionFallback.selectBestHosterVideoKotlin(hosterIndices, videoIndices, preferred, hasUrl, states)

    fun filterPlaylistIndices(
        episodeIds: LongArray,
        flagsBitmask: IntArray,
        selectedEpisodeId: Long,
        unseenMode: Int,
        downloadedMode: Int,
        bookmarkedMode: Int,
        fillermarkedMode: Int,
    ): IntArray {
        if (episodeIds.isEmpty()) return IntArray(0)
        if (!isNativeActive) {
            return filterPlaylistIndicesKotlin(
                episodeIds, flagsBitmask, selectedEpisodeId,
                unseenMode, downloadedMode, bookmarkedMode, fillermarkedMode,
            )
        }
        return try {
            nativeFilterPlaylistIndices(
                episodeIds, flagsBitmask, selectedEpisodeId,
                unseenMode, downloadedMode, bookmarkedMode, fillermarkedMode,
            )
        } catch (_: UnsatisfiedLinkError) {
            filterPlaylistIndicesKotlin(
                episodeIds, flagsBitmask, selectedEpisodeId,
                unseenMode, downloadedMode, bookmarkedMode, fillermarkedMode,
            )
        }
    }

    @VisibleForTesting
    internal fun filterPlaylistIndicesKotlin(
        episodeIds: LongArray,
        flagsBitmask: IntArray,
        selectedEpisodeId: Long,
        unseenMode: Int,
        downloadedMode: Int,
        bookmarkedMode: Int,
        fillermarkedMode: Int,
    ): IntArray = RustPlaybackInteractionFallback.filterPlaylistIndicesKotlin(episodeIds, flagsBitmask, selectedEpisodeId, unseenMode, downloadedMode, bookmarkedMode, fillermarkedMode)

    fun evaluatePostCompleteDecisions(
        currentEpIdx: Int,
        playlistLen: Int,
        removeAfterSeenSlots: Int,
        downloadAheadAmount: Int,
        incognito: Boolean,
        hasTrackers: Boolean,
        autoUpdateTrack: Boolean,
        markDupEnabled: Boolean,
        isNetworkStream: Boolean,
    ): PostCompleteDecision {
        val raw = if (!isNativeActive) {
            evaluatePostCompleteDecisionsKotlin(
                currentEpIdx, playlistLen, removeAfterSeenSlots, downloadAheadAmount,
                incognito, hasTrackers, autoUpdateTrack, markDupEnabled, isNetworkStream,
            )
        } else {
            try {
                nativeEvaluatePostCompleteDecisions(
                    currentEpIdx, playlistLen, removeAfterSeenSlots, downloadAheadAmount,
                    incognito, hasTrackers, autoUpdateTrack, markDupEnabled, isNetworkStream,
                )
            } catch (_: UnsatisfiedLinkError) {
                evaluatePostCompleteDecisionsKotlin(
                    currentEpIdx, playlistLen, removeAfterSeenSlots, downloadAheadAmount,
                    incognito, hasTrackers, autoUpdateTrack, markDupEnabled, isNetworkStream,
                )
            }
        }
        return PostCompleteDecision(
            shouldUpdateTrack = raw.getOrElse(0) { 0 } == 1,
            deleteTargetIndex = raw.getOrElse(1) { -1 },
            shouldMarkDuplicates = raw.getOrElse(2) { 0 } == 1,
            canDownloadAhead = raw.getOrElse(3) { 0 } == 1,
        )
    }

    @VisibleForTesting
    internal fun evaluatePostCompleteDecisionsKotlin(
        currentEpIdx: Int,
        playlistLen: Int,
        removeAfterSeenSlots: Int,
        downloadAheadAmount: Int,
        incognito: Boolean,
        hasTrackers: Boolean,
        autoUpdateTrack: Boolean,
        markDupEnabled: Boolean,
        isNetworkStream: Boolean,
    ): IntArray = RustPlaybackInteractionFallback.evaluatePostCompleteDecisionsKotlin(currentEpIdx, playlistLen, removeAfterSeenSlots, downloadAheadAmount, incognito, hasTrackers, autoUpdateTrack, markDupEnabled, isNetworkStream)

    fun computeSkipIntroLength(defaultLen: Int, animeLen: Int, disableSkip: Boolean): Int {
        if (!isNativeActive) return computeSkipIntroLengthKotlin(defaultLen, animeLen, disableSkip)
        return try {
            nativeComputeSkipIntroLength(defaultLen, animeLen, disableSkip)
        } catch (_: UnsatisfiedLinkError) {
            computeSkipIntroLengthKotlin(defaultLen, animeLen, disableSkip)
        }
    }

    @VisibleForTesting
    internal fun computeSkipIntroLengthKotlin(defaultLen: Int, animeLen: Int, disableSkip: Boolean): Int = RustPlaybackInteractionFallback.computeSkipIntroLengthKotlin(defaultLen, animeLen, disableSkip)

    fun parseLuaInvocation(property: String, value: String): LuaInvocationCommand {
        val raw = if (!isNativeActive) {
            parseLuaInvocationKotlin(property, value)
        } else {
            try {
                nativeParseLuaInvocation(property, value)
            } catch (_: UnsatisfiedLinkError) {
                parseLuaInvocationKotlin(property, value)
            }
        }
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
        if (!isNativeActive) {
            return filterLibraryIndicesKotlin(
                flagsBitmask, filterModes, itemTrackMasks, includedTrackMask, excludedTrackMask,
            )
        }
        return try {
            nativeFilterLibraryIndices(
                flagsBitmask, filterModes, itemTrackMasks, includedTrackMask, excludedTrackMask,
            )
        } catch (_: UnsatisfiedLinkError) {
            filterLibraryIndicesKotlin(
                flagsBitmask, filterModes, itemTrackMasks, includedTrackMask, excludedTrackMask,
            )
        }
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
        if (!isNativeActive) {
            return sortLibraryIndicesKotlin(
                titles, lastViewed, lastUpdate, unviewedCount, totalCount,
                latestUpload, fetchedAt, dateAdded, trackerScore, airingAt, sortType, ascending,
            )
        }
        return try {
            nativeSortLibraryIndices(
                titles.toTypedArray(), lastViewed, lastUpdate, unviewedCount, totalCount,
                latestUpload, fetchedAt, dateAdded, trackerScore, airingAt, sortType, ascending,
            )
        } catch (_: UnsatisfiedLinkError) {
            sortLibraryIndicesKotlin(
                titles, lastViewed, lastUpdate, unviewedCount, totalCount,
                latestUpload, fetchedAt, dateAdded, trackerScore, airingAt, sortType, ascending,
            )
        }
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

    /**
     * Orders backup entries with new records first and newest modified records first.
     * Database access remains in Kotlin; Rust receives only primitive arrays.
     */
    fun sortBackupEntryIndices(
        backupSourceIds: LongArray,
        backupUrls: Array<String>,
        backupModifiedAt: LongArray,
        localSourceIds: LongArray,
        localUrls: Array<String>,
    ): IntArray {
        if (backupSourceIds.isEmpty() || backupUrls.isEmpty()) return IntArray(0)
        if (!isNativeActive) return sortBackupEntryIndicesKotlin(
            backupSourceIds, backupUrls, backupModifiedAt, localSourceIds, localUrls,
        )
        return try {
            nativeSortBackupEntryIndices(
                backupSourceIds, backupUrls, backupModifiedAt, localSourceIds, localUrls,
            )
        } catch (_: UnsatisfiedLinkError) {
            sortBackupEntryIndicesKotlin(
                backupSourceIds, backupUrls, backupModifiedAt, localSourceIds, localUrls,
            )
        }
    }

    @VisibleForTesting
    internal fun sortBackupEntryIndicesKotlin(
        backupSourceIds: LongArray,
        backupUrls: Array<String>,
        backupModifiedAt: LongArray,
        localSourceIds: LongArray,
        localUrls: Array<String>,
    ): IntArray {
        val localKeys = localSourceIds.indices
            .mapNotNull { index -> localUrls.getOrNull(index)?.let { localSourceIds[index] to it } }
            .toHashSet()
        return backupSourceIds.indices
            .filter { it < backupUrls.size }
            .sortedWith(
                compareBy<Int> { (backupSourceIds[it] to backupUrls[it]) in localKeys }
                    .thenByDescending { backupModifiedAt.getOrElse(it) { 0L } },
            )
            .toIntArray()
    }

    fun filterLibraryCategoryIndices(
        categoryIds: LongArray,
        selectedCategoryId: Long,
        includedCategoryIds: LongArray,
        excludedCategoryIds: LongArray,
    ): IntArray {
        if (categoryIds.isEmpty()) return IntArray(0)
        if (!isNativeActive) {
            return filterLibraryCategoryIndicesKotlin(
                categoryIds, selectedCategoryId, includedCategoryIds, excludedCategoryIds,
            )
        }
        return try {
            nativeFilterLibraryCategoryIndices(
                categoryIds, selectedCategoryId, includedCategoryIds, excludedCategoryIds,
            )
        } catch (_: UnsatisfiedLinkError) {
            filterLibraryCategoryIndicesKotlin(
                categoryIds, selectedCategoryId, includedCategoryIds, excludedCategoryIds,
            )
        }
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
        if (!isNativeActive) return filterLibraryValueIndicesKotlin(values, selectedValue)
        return try {
            nativeFilterLibraryValueIndices(values, selectedValue)
        } catch (_: UnsatisfiedLinkError) {
            filterLibraryValueIndicesKotlin(values, selectedValue)
        }
    }

    @VisibleForTesting
    internal fun filterLibraryValueIndicesKotlin(values: LongArray, selectedValue: Long): IntArray =
        RustLibraryFallback.filterLibraryValueIndicesKotlin(values, selectedValue)

    /** Returns the last contiguous seen/read number from ascending recognized entries. */
    fun continuousProgress(entryNumbers: DoubleArray, seenFlags: IntArray): Double {
        if (entryNumbers.isEmpty() || seenFlags.isEmpty()) return 0.0
        if (!isNativeActive) return continuousProgressKotlin(entryNumbers, seenFlags)
        return try {
            nativeContinuousProgress(entryNumbers, seenFlags)
        } catch (_: UnsatisfiedLinkError) {
            continuousProgressKotlin(entryNumbers, seenFlags)
        }
    }

    @VisibleForTesting
    internal fun continuousProgressKotlin(entryNumbers: DoubleArray, seenFlags: IntArray): Double {
        var progress = 0.0
        for (index in 0 until minOf(entryNumbers.size, seenFlags.size)) {
            if ((seenFlags[index] and 1) == 0) break
            progress = entryNumbers[index]
        }
        return progress
    }

    /** Selects logged-in tracker rows whose progress is behind the requested entry. */
    fun planEligibleTrackerIndices(loggedInFlags: IntArray, currentProgress: DoubleArray, targetProgress: Double): IntArray {
        if (loggedInFlags.isEmpty() || currentProgress.isEmpty()) return IntArray(0)
        if (!isNativeActive) return planEligibleTrackerIndicesKotlin(loggedInFlags, currentProgress, targetProgress)
        return try { nativePlanEligibleTrackerIndices(loggedInFlags, currentProgress, targetProgress) }
        catch (_: UnsatisfiedLinkError) { planEligibleTrackerIndicesKotlin(loggedInFlags, currentProgress, targetProgress) }
    }

    @VisibleForTesting
    internal fun planEligibleTrackerIndicesKotlin(loggedInFlags: IntArray, currentProgress: DoubleArray, targetProgress: Double): IntArray {
        val length = minOf(loggedInFlags.size, currentProgress.size)
        return (0 until length).filter { loggedInFlags[it] != 0 && !(targetProgress <= currentProgress[it]) }.toIntArray()
    }

    /** Plans local entries to mark seen/read from remote tracker progress. */
    fun planTrackProgressUpdateIndices(entryNumbers: DoubleArray, seenFlags: IntArray, remoteProgress: Double): IntArray {
        if (entryNumbers.isEmpty() || seenFlags.isEmpty()) return IntArray(0)
        if (!isNativeActive) return planTrackProgressUpdateIndicesKotlin(entryNumbers, seenFlags, remoteProgress)
        return try {
            nativePlanTrackProgressUpdates(entryNumbers, seenFlags, remoteProgress)
        } catch (_: UnsatisfiedLinkError) {
            planTrackProgressUpdateIndicesKotlin(entryNumbers, seenFlags, remoteProgress)
        }
    }

    @VisibleForTesting
    internal fun planTrackProgressUpdateIndicesKotlin(entryNumbers: DoubleArray, seenFlags: IntArray, remoteProgress: Double): IntArray {
        if (!remoteProgress.isFinite()) return IntArray(0)
        val length = minOf(entryNumbers.size, seenFlags.size)
        return (0 until length).filter { index ->
            entryNumbers[index].isFinite() && entryNumbers[index] <= remoteProgress && (seenFlags[index] and 1) == 0
        }.toIntArray()
    }

    /** Converts AniList's stored 100-point score using Rust, with JVM parity fallback. */
    fun anilistScoreToApi(score: Double, scoreType: String): String {
        val fallback = {
            when (scoreType) {
                "POINT_10" -> (score.toInt() / 10).toString()
                "POINT_100" -> score.toInt().toString()
                "POINT_5" -> when {
                    score == 0.0 -> "0"
                    score < 30.0 -> "1"
                    score < 50.0 -> "2"
                    score < 70.0 -> "3"
                    score < 90.0 -> "4"
                    else -> "5"
                }
                "POINT_3" -> when {
                    score == 0.0 -> "0"
                    score <= 35.0 -> "1"
                    score <= 60.0 -> "2"
                    else -> "3"
                }
                "POINT_10_DECIMAL" -> (score / 10.0).toString()
                else -> throw IllegalArgumentException("Unknown score type: $scoreType")
            }
        }
        if (!isNativeActive) return fallback()
        return try {
            nativeAnilistScoreToApi(score, scoreType).ifEmpty { fallback() }
        } catch (_: UnsatisfiedLinkError) {
            fallback()
        }
    }


    /** Converts Kitsu's selected rating index to its native 2-20 score. */
    fun kitsuIndexToScore(index: Int, ratingType: String): Int {
        val fallback = {
            when (ratingType) {
                "simple" -> listOf(2, 8, 14, 20).getOrNull(index - 1)
                "regular" -> if (index in 1..10) index * 2 else null
                "advanced" -> if (index in 1..19) index + 1 else null
                else -> null
            } ?: if (index == 0) 0 else throw IndexOutOfBoundsException("Invalid Kitsu score index: $index")
        }
        if (!isNativeActive) return fallback()
        return try {
            nativeKitsuIndexToScore(index, ratingType).takeIf { it >= 0 } ?: fallback()
        } catch (_: UnsatisfiedLinkError) {
            fallback()
        }
    }

    /** Returns the Kitsu score-list index after rounding a stored score down to its scale. */
    fun kitsuDisplayScoreIndex(score: Double, ratingType: String): Int {
        val fallback = {
            val values = when (ratingType) {
                "simple" -> listOf(2, 8, 14, 20)
                "regular" -> (1..10).map { it * 2 }
                "advanced" -> (2..20).toList()
                else -> throw IllegalArgumentException("Unknown Kitsu score type: $ratingType")
            }
            values.indexOfLast { it <= score } + 1
        }
        if (!isNativeActive) return fallback()
        return try {
            nativeKitsuDisplayScoreIndex(score, ratingType).takeIf { it >= 0 } ?: fallback()
        } catch (_: UnsatisfiedLinkError) {
            fallback()
        }
    }


    fun anilistIndexToScore(index: Int, scoreType: String): Double {
        val fallback = {
            when (scoreType) {
                "POINT_10" -> index * 10.0
                "POINT_100", "POINT_10_DECIMAL" -> index.toDouble()
                "POINT_5" -> if (index == 0) 0.0 else index * 20.0 - 10.0
                "POINT_3" -> if (index == 0) 0.0 else index * 25.0 + 10.0
                else -> throw IllegalArgumentException("Unknown score type: $scoreType")
            }
        }
        if (!isNativeActive) return fallback()
        return try { nativeAnilistIndexToScore(index, scoreType).takeIf { it.isFinite() } ?: fallback() }
        catch (_: UnsatisfiedLinkError) { fallback() }
    }

    fun anilistDisplayScore(score: Double, scoreType: String): String? {
        if (scoreType != "POINT_5" && scoreType != "POINT_3") return null
        if (!isNativeActive) return anilistDisplayScoreKotlin(score, scoreType)
        return try { nativeAnilistDisplayScore(score, scoreType) }
        catch (_: UnsatisfiedLinkError) { anilistDisplayScoreKotlin(score, scoreType) }
    }

    @VisibleForTesting
    internal fun anilistDisplayScoreKotlin(score: Double, scoreType: String): String =
        when (scoreType) {
            "POINT_5" -> if (score == 0.0) "0 ★" else "${((score + 10) / 20).toInt()} ★"
            "POINT_3" -> when { score == 0.0 -> "0"; score <= 35 -> "😦"; score <= 60 -> "😐"; else -> "😊" }
            else -> throw IllegalArgumentException("Unsupported custom score type: $scoreType")
        }

    fun formatIntegerTrackerScore(score: Double): String {
        if (!isNativeActive) return score.toInt().toString()
        return try { nativeFormatIntegerTrackerScore(score) }
        catch (_: UnsatisfiedLinkError) { score.toInt().toString() }
    }

    /** Maps a remote tracker status to the shared TrackStatus enum ordinal, or -1. */
    fun parseTrackerStatus(trackerId: Long, status: Long): Int {
        if (!isNativeActive) return parseTrackerStatusKotlin(trackerId, status)
        return try {
            nativeParseTrackerStatus(trackerId, status)
        } catch (_: UnsatisfiedLinkError) {
            parseTrackerStatusKotlin(trackerId, status)
        }
    }

    @VisibleForTesting
    internal fun parseTrackerStatusKotlin(trackerId: Long, status: Long): Int =
        RustTrackerFallback.parseTrackerStatusKotlin(trackerId, status)

    fun filterLibraryStringIndices(values: List<String>, selectedValue: String): IntArray {
        if (values.isEmpty()) return IntArray(0)
        if (!isNativeActive) return filterLibraryStringIndicesKotlin(values, selectedValue)
        return try {
            nativeFilterLibraryStringIndices(values.toTypedArray(), selectedValue)
        } catch (_: UnsatisfiedLinkError) {
            filterLibraryStringIndicesKotlin(values, selectedValue)
        }
    }

    @VisibleForTesting
    internal fun filterLibraryStringIndicesKotlin(values: List<String>, selectedValue: String): IntArray =
        RustLibraryFallback.filterLibraryStringIndicesKotlin(values, selectedValue)

    fun evaluateLibraryUpdateFilters(flagsBitmask: IntArray, restrictionsMask: Int): IntArray {
        if (flagsBitmask.isEmpty()) return IntArray(0)
        if (!isNativeActive) return evaluateLibraryUpdateFiltersKotlin(flagsBitmask, restrictionsMask)
        return try {
            nativeEvaluateLibraryUpdateFilters(flagsBitmask, restrictionsMask)
        } catch (_: UnsatisfiedLinkError) {
            evaluateLibraryUpdateFiltersKotlin(flagsBitmask, restrictionsMask)
        }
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
        if (!isNativeActive) {
            return filterReaderChapterIndicesKotlin(
                chapterIds, flagsBitmask, selectedChapterId,
                skipRead, skipFiltered, downloadedOnly, unreadMode, downloadedMode, bookmarkedMode,
            )
        }
        return try {
            nativeFilterReaderChapterIndices(
                chapterIds, flagsBitmask, selectedChapterId,
                skipRead, skipFiltered, downloadedOnly, unreadMode, downloadedMode, bookmarkedMode,
            )
        } catch (_: UnsatisfiedLinkError) {
            filterReaderChapterIndicesKotlin(
                chapterIds, flagsBitmask, selectedChapterId,
                skipRead, skipFiltered, downloadedOnly, unreadMode, downloadedMode, bookmarkedMode,
            )
        }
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
        if (!isNativeActive) {
            return selectActiveDownloadIndicesKotlin(sourceIds, statuses, maxActiveStatus, maxSources, maxPerSource)
        }
        return try {
            nativeSelectActiveDownloadIndices(sourceIds, statuses, maxActiveStatus, maxSources, maxPerSource)
        } catch (_: UnsatisfiedLinkError) {
            selectActiveDownloadIndicesKotlin(sourceIds, statuses, maxActiveStatus, maxSources, maxPerSource)
        }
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
        val raw = if (!isNativeActive) {
            computeShiftSelectionRangeKotlin(itemIds, selectedIds, selectedIndex, selected, fromLongPress, startPos, endPos)
        } else {
            try {
                nativeComputeShiftSelectionRange(itemIds, selectedIds, selectedIndex, selected, fromLongPress, startPos, endPos)
            } catch (_: UnsatisfiedLinkError) {
                computeShiftSelectionRangeKotlin(itemIds, selectedIds, selectedIndex, selected, fromLongPress, startPos, endPos)
            }
        }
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

    fun filterAndSortMediaItems(
        flagsBitmask: IntArray,
        filterModes: IntArray,
        sortType: Int,
        sortDescending: Boolean,
        sourceOrders: LongArray,
        numbers: DoubleArray,
        uploadDates: LongArray,
        names: List<String>,
    ): IntArray {
        if (flagsBitmask.isEmpty()) return IntArray(0)
        if (!isNativeActive) {
            return filterAndSortMediaItemsKotlin(
                flagsBitmask, filterModes, sortType, sortDescending, sourceOrders, numbers, uploadDates, names,
            )
        }
        return try {
            nativeFilterAndSortMediaItems(
                flagsBitmask, filterModes, sortType, sortDescending, sourceOrders, numbers, uploadDates, names.toTypedArray(),
            )
        } catch (_: UnsatisfiedLinkError) {
            filterAndSortMediaItemsKotlin(
                flagsBitmask, filterModes, sortType, sortDescending, sourceOrders, numbers, uploadDates, names,
            )
        }
    }

    @VisibleForTesting
    internal fun filterAndSortMediaItemsKotlin(
        flagsBitmask: IntArray,
        filterModes: IntArray,
        sortType: Int,
        sortDescending: Boolean,
        sourceOrders: LongArray,
        numbers: DoubleArray,
        uploadDates: LongArray,
        names: List<String>,
    ): IntArray = RustMediaCatalogFallback.filterAndSortMediaItemsKotlin(flagsBitmask, filterModes, sortType, sortDescending, sourceOrders, numbers, uploadDates, names)

    fun removeDuplicateChapterIndices(
        chapterNumbers: DoubleArray,
        chapterIds: LongArray,
        scanlators: List<String>,
        currentChapterId: Long,
        currentScanlator: String,
    ): IntArray {
        if (chapterNumbers.isEmpty()) return IntArray(0)
        if (!isNativeActive) {
            return removeDuplicateChapterIndicesKotlin(
                chapterNumbers, chapterIds, scanlators, currentChapterId, currentScanlator,
            )
        }
        return try {
            nativeRemoveDuplicateChapterIndices(
                chapterNumbers, chapterIds, scanlators.toTypedArray(), currentChapterId, currentScanlator,
            )
        } catch (_: UnsatisfiedLinkError) {
            removeDuplicateChapterIndicesKotlin(
                chapterNumbers, chapterIds, scanlators, currentChapterId, currentScanlator,
            )
        }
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
        if (!isNativeActive) {
            return filterAndSortFeedSourcesKotlin(sourceIds, names, langs, enabledLangs, disabledIds, pinnedIds)
        }
        return try {
            nativeFilterAndSortFeedSources(
                sourceIds,
                names.toTypedArray(),
                langs.toTypedArray(),
                enabledLangs.toTypedArray(),
                disabledIds.toLongArray(),
                pinnedIds.toLongArray(),
            )
        } catch (_: UnsatisfiedLinkError) {
            filterAndSortFeedSourcesKotlin(sourceIds, names, langs, enabledLangs, disabledIds, pinnedIds)
        }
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

    /**
     * Returns source-to-database indices followed by a removal flag for each DB row.
     * Native work is pure planning; repository and download side effects remain in Kotlin.
     */
    fun planChapterSync(
        matchSourceUrls: List<String>,
        retainedSourceUrls: List<String>,
        dbUrls: List<String>,
    ): IntArray {
        if (!isNativeActive) return planChapterSyncKotlin(matchSourceUrls, retainedSourceUrls, dbUrls)
        return try {
            nativePlanChapterSync(
                matchSourceUrls.toTypedArray(), retainedSourceUrls.toTypedArray(), dbUrls.toTypedArray(),
            )
        } catch (_: UnsatisfiedLinkError) {
            planChapterSyncKotlin(matchSourceUrls, retainedSourceUrls, dbUrls)
        }
    }

    @VisibleForTesting
    internal fun planChapterSyncKotlin(
        matchSourceUrls: List<String>,
        retainedSourceUrls: List<String>,
        dbUrls: List<String>,
    ): IntArray {
        val dbByUrl = HashMap<String, Int>(dbUrls.size)
        dbUrls.forEachIndexed { index, url -> dbByUrl.putIfAbsent(url, index) }
        val retainedSet = retainedSourceUrls.toHashSet()
        return IntArray(matchSourceUrls.size + dbUrls.size).also { plan ->
            matchSourceUrls.forEachIndexed { index, url -> plan[index] = dbByUrl[url] ?: -1 }
            dbUrls.forEachIndexed { index, url -> plan[matchSourceUrls.size + index] = if (url in retainedSet) 0 else 1 }
        }
    }

    /**
     * Returns source-to-database season indices followed by a removal flag for each DB row.
     * Database and source operations remain owned by the Kotlin domain layer.
     */
    fun planSeasonSync(sourceUrls: List<String>, dbUrls: List<String>): IntArray {
        if (!isNativeActive) return planSeasonSyncKotlin(sourceUrls, dbUrls)
        return try {
            nativePlanSeasonSync(sourceUrls.toTypedArray(), dbUrls.toTypedArray())
        } catch (_: UnsatisfiedLinkError) {
            planSeasonSyncKotlin(sourceUrls, dbUrls)
        }
    }

    @VisibleForTesting
    internal fun planSeasonSyncKotlin(sourceUrls: List<String>, dbUrls: List<String>): IntArray {
        val dbByUrl = HashMap<String, Int>(dbUrls.size)
        dbUrls.forEachIndexed { index, url -> dbByUrl.putIfAbsent(url, index) }
        val sourceSet = sourceUrls.toHashSet()
        return IntArray(sourceUrls.size + dbUrls.size).also { plan ->
            sourceUrls.forEachIndexed { index, url -> plan[index] = dbByUrl[url] ?: -1 }
            dbUrls.forEachIndexed { index, url -> plan[sourceUrls.size + index] = if (url in sourceSet) 0 else 1 }
        }
    }

    fun planRelatedAnimeGroups(
        groupSizes: IntArray,
        urls: List<String>,
        currentUrl: String,
        maxPerGroup: Int,
    ): IntArray {
        if (!isNativeActive) return planRelatedAnimeGroupsKotlin(groupSizes, urls, currentUrl, maxPerGroup)
        return try {
            nativePlanRelatedAnimeGroups(groupSizes, urls.toTypedArray(), currentUrl, maxPerGroup)
        } catch (_: UnsatisfiedLinkError) {
            planRelatedAnimeGroupsKotlin(groupSizes, urls, currentUrl, maxPerGroup)
        }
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
        val raw = if (!isNativeActive) {
            mergeVersionedKeyPairsKotlin(localKeys, localVersions, remoteKeys, remoteVersions, strictGt)
        } else {
            try {
                nativeMergeVersionedKeyPairs(
                    localKeys.toTypedArray(), localVersions, remoteKeys.toTypedArray(), remoteVersions, strictGt,
                )
            } catch (_: UnsatisfiedLinkError) {
                mergeVersionedKeyPairsKotlin(localKeys, localVersions, remoteKeys, remoteVersions, strictGt)
            }
        }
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

    fun resolveRestoreItemStates(
        localUrls: List<String>,
        localFlags: IntArray,
        localCompHashes: LongArray,
        remoteUrls: List<String>,
        remoteFlags: IntArray,
        remoteCompHashes: LongArray,
        isSync: Boolean,
    ): List<RestoreMergeDecision> {
        val raw = if (!isNativeActive) {
            resolveRestoreItemStatesKotlin(
                localUrls, localFlags, localCompHashes, remoteUrls, remoteFlags, remoteCompHashes, isSync,
            )
        } else {
            try {
                nativeResolveRestoreItemStates(
                    localUrls.toTypedArray(), localFlags, localCompHashes,
                    remoteUrls.toTypedArray(), remoteFlags, remoteCompHashes, isSync,
                )
            } catch (_: UnsatisfiedLinkError) {
                resolveRestoreItemStatesKotlin(
                    localUrls, localFlags, localCompHashes, remoteUrls, remoteFlags, remoteCompHashes, isSync,
                )
            }
        }
        val out = ArrayList<RestoreMergeDecision>(raw.size / 5)
        var i = 0
        while (i + 4 < raw.size) {
            val bmFl = raw[i + 3]
            out.add(
                RestoreMergeDecision(
                    action = raw[i],
                    localIndex = raw[i + 1],
                    nextSeenOrRead = raw[i + 2] == 1,
                    bookmark = (bmFl and 1) != 0,
                    fillermark = (bmFl and 2) != 0,
                    useLocalPos = raw[i + 4] == 1,
                ),
            )
            i += 5
        }
        return out
    }

    @VisibleForTesting
    internal fun resolveRestoreItemStatesKotlin(
        localUrls: List<String>,
        localFlags: IntArray,
        localCompHashes: LongArray,
        remoteUrls: List<String>,
        remoteFlags: IntArray,
        remoteCompHashes: LongArray,
        isSync: Boolean,
    ): IntArray {
        val lByUrl = HashMap<String, Int>(localUrls.size).apply { localUrls.forEachIndexed { i, u -> put(u, i) } }
        val out = IntArray(remoteUrls.size * 5)
        var p = 0
        for (i in remoteUrls.indices) {
            val li = lByUrl[remoteUrls[i]]
            if (li == null) {
                out[p++] = 1; out[p++] = -1; out[p++] = 0; out[p++] = 0; out[p++] = 0
                continue
            }
            val lh = localCompHashes.getOrElse(li) { 0L }
            val rh = remoteCompHashes.getOrElse(i) { 0L }
            if (lh != 0L && lh == rh) {
                out[p++] = 0; out[p++] = li; out[p++] = 0; out[p++] = 0; out[p++] = 0
                continue
            }
            val lf = localFlags.getOrElse(li) { 0 }
            val rf = remoteFlags.getOrElse(i) { 0 }
            val bm = if (((lf or rf) and 2) != 0) 1 else 0
            val fl = if (((lf or rf) and 4) != 0) 2 else 0
            val lSeen = (lf and 1) != 0
            val rSeen = (rf and 1) != 0
            val lPosNz = (lf and 8) != 0
            val rPosNz = (rf and 8) != 0
            val (nextSeen, useLocalPos) = when {
                isSync -> (if (rSeen) 1 else 0) to 0
                lSeen && !rSeen -> 1 to 1
                !rPosNz && lPosNz -> (if (rSeen) 1 else 0) to 1
                else -> (if (rSeen) 1 else 0) to 0
            }
            out[p++] = 2; out[p++] = li; out[p++] = nextSeen; out[p++] = bm or fl; out[p++] = useLocalPos
        }
        return out
    }

    fun parseAniSkipResponse(jsonBody: String): List<ParsedAniSkipStamp> {
        val raw = if (!isNativeActive) {
            parseAniSkipResponseKotlin(jsonBody)
        } else {
            try {
                nativeParseAniSkipResponse(jsonBody)
            } catch (_: UnsatisfiedLinkError) {
                parseAniSkipResponseKotlin(jsonBody)
            }
        }
        val out = ArrayList<ParsedAniSkipStamp>(raw.size / 3)
        var i = 0
        while (i + 2 < raw.size) {
            val code = raw[i].toIntOrNull()
            val start = raw[i + 1].toDoubleOrNull()
            val end = raw[i + 2].toDoubleOrNull()
            if (code != null && start != null && end != null) {
                out.add(ParsedAniSkipStamp(code, start, end))
            }
            i += 3
        }
        return out
    }

    @VisibleForTesting
    internal fun parseAniSkipResponseKotlin(jsonBody: String): Array<String> {
        val root = runCatching { Json.parseToJsonElement(jsonBody) }.getOrNull() as? JsonObject
            ?: return emptyArray()
        val found = root["found"] as? JsonPrimitive
        if (found == null || found.isString || found.content != "true") return emptyArray()

        val results = root["results"] as? JsonArray ?: return emptyArray()
        val out = ArrayList<String>(results.size * 3)
        for (entry in results) {
            val stamp = entry as? JsonObject ?: continue
            val interval = stamp["interval"] as? JsonObject ?: continue
            val startPrimitive = interval["startTime"] as? JsonPrimitive ?: continue
            val endPrimitive = interval["endTime"] as? JsonPrimitive ?: continue
            val skipTypePrimitive = stamp["skipType"] as? JsonPrimitive ?: continue
            if (startPrimitive.isString || endPrimitive.isString || !skipTypePrimitive.isString) continue

            val start = startPrimitive.content.toDoubleOrNull() ?: continue
            val end = endPrimitive.content.toDoubleOrNull() ?: continue
            if (!start.isFinite() || !end.isFinite() || start < 0.0 || end <= start) continue

            val code = when (skipTypePrimitive.content) {
                "op" -> "0"
                "ed" -> "1"
                "recap" -> "2"
                "mixed-op" -> "3"
                else -> null
            } ?: continue
            out.add(code)
            out.add(startPrimitive.content)
            out.add(endPrimitive.content)
        }
        return out.toTypedArray()
    }

    fun extractAnilistMalId(jsonBody: String): Long {
        if (!isNativeActive) return extractAnilistMalIdKotlin(jsonBody)
        return try {
            nativeExtractAnilistMalId(jsonBody)
        } catch (_: UnsatisfiedLinkError) {
            extractAnilistMalIdKotlin(jsonBody)
        }
    }

    @VisibleForTesting
    internal fun extractAnilistMalIdKotlin(jsonBody: String): Long {
        val root = runCatching { Json.parseToJsonElement(jsonBody) }.getOrNull() ?: return 0L
        return findJsonLongValue(root, "idMal") ?: 0L
    }

    private fun findJsonLongValue(element: JsonElement, key: String): Long? {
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

    fun evaluateStartupPlan(
        sdkInt: Int,
        packageName: String,
        processName: String,
        isDebugBuild: Boolean,
        verboseLogging: Boolean,
        syncEnabled: Boolean,
        syncOnAppStart: Boolean,
    ): StartupPlan {
        val raw = if (!isNativeActive) {
            evaluateStartupPlanKotlin(
                sdkInt, packageName, processName, isDebugBuild, verboseLogging, syncEnabled, syncOnAppStart,
            )
        } else {
            try {
                nativeEvaluateStartupPlan(
                    sdkInt, packageName, processName, isDebugBuild, verboseLogging, syncEnabled, syncOnAppStart,
                )
            } catch (_: UnsatisfiedLinkError) {
                evaluateStartupPlanKotlin(
                    sdkInt, packageName, processName, isDebugBuild, verboseLogging, syncEnabled, syncOnAppStart,
                )
            }
        }
        return StartupPlan(
            useWebviewSuffix = raw.getOrElse(0) { 0 } == 1,
            installConscrypt = raw.getOrElse(1) { 0 } == 1,
            logPriorityCode = raw.getOrElse(2) { 2 },
            shouldSyncOnStart = raw.getOrElse(3) { 0 } == 1,
        )
    }

    @VisibleForTesting
    internal fun evaluateStartupPlanKotlin(
        sdkInt: Int,
        packageName: String,
        processName: String,
        isDebugBuild: Boolean,
        verboseLogging: Boolean,
        syncEnabled: Boolean,
        syncOnAppStart: Boolean,
    ): IntArray {
        val webview = if (sdkInt >= 28 && processName.isNotEmpty() && packageName != processName) 1 else 0
        val conscrypt = if (sdkInt < 29) 1 else 0
        val prio = when {
            verboseLogging -> 0
            isDebugBuild -> 1
            else -> 2
        }
        val sync = if (syncEnabled && syncOnAppStart) 1 else 0
        return intArrayOf(webview, conscrypt, prio, sync)
    }

    fun evaluateImageLoaderConfig(
        animatorDurationScale: Float,
        isLowRam: Boolean,
        verboseLogging: Boolean,
    ): ImageLoaderStartupConfig {
        val raw = if (!isNativeActive) {
            evaluateImageLoaderConfigKotlin(animatorDurationScale, isLowRam, verboseLogging)
        } else {
            try {
                nativeEvaluateImageLoaderConfig(animatorDurationScale, isLowRam, verboseLogging)
            } catch (_: UnsatisfiedLinkError) {
                evaluateImageLoaderConfigKotlin(animatorDurationScale, isLowRam, verboseLogging)
            }
        }
        return ImageLoaderStartupConfig(
            crossfadeMs = raw.getOrElse(0) { 300 },
            allowRgb565 = raw.getOrElse(1) { 0 } == 1,
            enableDebugLogger = raw.getOrElse(2) { 0 } == 1,
            fetcherParallelism = raw.getOrElse(3) { 8 },
            decoderParallelism = raw.getOrElse(4) { 3 },
        )
    }

    @VisibleForTesting
    internal fun evaluateImageLoaderConfigKotlin(
        animatorDurationScale: Float,
        isLowRam: Boolean,
        verboseLogging: Boolean,
    ): IntArray {
        val scale = if (animatorDurationScale.isFinite()) animatorDurationScale.coerceAtLeast(0f) else 1f
        return intArrayOf(
            (300f * scale).toInt(),
            if (isLowRam) 1 else 0,
            if (verboseLogging) 1 else 0,
            8,
            3,
        )
    }

    fun shouldSpoofChromiumPackageName(classNames: List<String>, methodNames: List<String>): Boolean {
        if (classNames.isEmpty() || methodNames.isEmpty()) return false
        if (!isNativeActive) return shouldSpoofChromiumPackageNameKotlin(classNames, methodNames)
        return try {
            nativeShouldSpoofChromiumPackageName(classNames.toTypedArray(), methodNames.toTypedArray())
        } catch (_: UnsatisfiedLinkError) {
            shouldSpoofChromiumPackageNameKotlin(classNames, methodNames)
        }
    }

    @VisibleForTesting
    internal fun shouldSpoofChromiumPackageNameKotlin(
        classNames: List<String>,
        methodNames: List<String>,
    ): Boolean {
        val n = minOf(classNames.size, methodNames.size)
        for (i in 0 until n) {
            if (classNames[i].equals("org.chromium.base.BuildInfo", ignoreCase = true)) {
                val m = methodNames[i]
                if (m.equals("getAll", ignoreCase = true) ||
                    m.equals("getPackageName", ignoreCase = true) ||
                    m.equals("<init>", ignoreCase = true)
                ) {
                    return true
                }
            }
        }
        return false
    }

    fun evaluateLifecycleSyncTrigger(
        isStart: Boolean,
        syncEnabled: Boolean,
        syncOnAppResume: Boolean,
        syncOnAppStart: Boolean,
    ): Boolean {
        if (!isNativeActive) {
            return evaluateLifecycleSyncTriggerKotlin(isStart, syncEnabled, syncOnAppResume, syncOnAppStart)
        }
        return try {
            nativeEvaluateLifecycleSyncTrigger(isStart, syncEnabled, syncOnAppResume, syncOnAppStart)
        } catch (_: UnsatisfiedLinkError) {
            evaluateLifecycleSyncTriggerKotlin(isStart, syncEnabled, syncOnAppResume, syncOnAppStart)
        }
    }

    @VisibleForTesting
    internal fun evaluateLifecycleSyncTriggerKotlin(
        isStart: Boolean,
        syncEnabled: Boolean,
        syncOnAppResume: Boolean,
        syncOnAppStart: Boolean,
    ): Boolean {
        if (!syncEnabled) return false
        return if (isStart) syncOnAppResume else syncOnAppStart
    }

    data class MainIntentResolution(
        val opCode: Int,
        val args: List<String>,
    )

    fun evaluateSplashKeepOnScreen(elapsedMs: Long, ready: Boolean): Boolean {
        if (!isNativeActive) return evaluateSplashKeepOnScreenKotlin(elapsedMs, ready)
        return try {
            nativeEvaluateSplashKeepOnScreen(elapsedMs, ready)
        } catch (_: UnsatisfiedLinkError) {
            evaluateSplashKeepOnScreenKotlin(elapsedMs, ready)
        }
    }

    @VisibleForTesting
    internal fun evaluateSplashKeepOnScreenKotlin(elapsedMs: Long, ready: Boolean): Boolean {
        return !ready && elapsedMs <= 2500L
    }

    fun shouldShowChangelog(didMigration: Boolean, isDebug: Boolean): Boolean {
        if (!isNativeActive) return didMigration && !isDebug
        return try {
            nativeShouldShowChangelog(didMigration, isDebug)
        } catch (_: UnsatisfiedLinkError) {
            didMigration && !isDebug
        }
    }

    fun buildValidFilename(
        origName: String,
        maxBytes: Int = 240,
        disallowNonAscii: Boolean = false,
    ): String {
        if (!isNativeActive) return buildValidFilenameKotlin(origName, maxBytes, disallowNonAscii)
        return try {
            nativeBuildValidFilename(origName, maxBytes, disallowNonAscii)
        } catch (_: UnsatisfiedLinkError) {
            buildValidFilenameKotlin(origName, maxBytes, disallowNonAscii)
        }
    }

    fun getMediaItemDirName(
        itemName: String,
        scanlator: String?,
        itemUrl: String,
        isManga: Boolean,
        includeHash: Boolean,
        disallowNonAscii: Boolean,
    ): String {
        val hasScanlator = scanlator != null
        val sc = scanlator ?: ""
        if (!isNativeActive) {
            return getMediaItemDirNameKotlin(
                itemName,
                hasScanlator,
                sc,
                itemUrl,
                isManga,
                includeHash,
                disallowNonAscii,
            )
        }
        return try {
            nativeGetMediaItemDirName(
                itemName,
                hasScanlator,
                sc,
                itemUrl,
                isManga,
                includeHash,
                disallowNonAscii,
            )
        } catch (_: UnsatisfiedLinkError) {
            getMediaItemDirNameKotlin(
                itemName,
                hasScanlator,
                sc,
                itemUrl,
                isManga,
                includeHash,
                disallowNonAscii,
            )
        }
    }

    fun getValidMediaDirNames(
        itemName: String,
        scanlator: String?,
        itemUrl: String,
        isManga: Boolean,
        includeHash: Boolean,
        disallowNonAscii: Boolean,
    ): List<String> {
        val hasScanlator = scanlator != null
        val sc = scanlator ?: ""
        if (!isNativeActive) {
            return getValidMediaDirNamesKotlin(
                itemName,
                hasScanlator,
                sc,
                itemUrl,
                isManga,
                includeHash,
                disallowNonAscii,
            )
        }
        return try {
            nativeGetValidMediaDirNames(
                itemName,
                hasScanlator,
                sc,
                itemUrl,
                isManga,
                includeHash,
                disallowNonAscii,
            ).toList()
        } catch (_: UnsatisfiedLinkError) {
            getValidMediaDirNamesKotlin(
                itemName,
                hasScanlator,
                sc,
                itemUrl,
                isManga,
                includeHash,
                disallowNonAscii,
            )
        }
    }

    @VisibleForTesting
    internal fun cleanDeepSearchTitleKotlin(title: String): String =
        RustDeepSearchFallback.cleanDeepSearchTitleKotlin(title)

    @VisibleForTesting
    internal fun buildDeepSearchQueriesKotlin(cleanedTitle: String): List<String> =
        RustDeepSearchFallback.buildDeepSearchQueriesKotlin(cleanedTitle)

    fun cleanDeepSearchTitle(title: String): String {
        if (title.isEmpty()) return ""
        if (!isNativeActive) return cleanDeepSearchTitleKotlin(title)
        return try {
            nativeCleanDeepSearchTitle(title)
        } catch (_: UnsatisfiedLinkError) {
            cleanDeepSearchTitleKotlin(title)
        }
    }

    fun buildDeepSearchQueries(cleanedTitle: String): List<String> {
        if (!isNativeActive) return buildDeepSearchQueriesKotlin(cleanedTitle)
        return try {
            nativeBuildDeepSearchQueries(cleanedTitle).toList()
        } catch (_: UnsatisfiedLinkError) {
            buildDeepSearchQueriesKotlin(cleanedTitle)
        }
    }

    fun batchCanonicalHashes(titles: List<String>): LongArray {
        if (titles.isEmpty()) return LongArray(0)
        if (!isNativeActive) return batchCanonicalHashesKotlin(titles)
        return try {
            nativeBatchCanonicalHashes(titles.toTypedArray())
        } catch (_: UnsatisfiedLinkError) {
            batchCanonicalHashesKotlin(titles)
        }
    }

    fun filterHistoryIndices(headerEpochDays: LongArray, minEpochDay: Long): IntArray {
        if (headerEpochDays.isEmpty()) return IntArray(0)
        if (!isNativeActive) return filterHistoryIndicesKotlin(headerEpochDays, minEpochDay)
        return try {
            nativeFilterHistoryIndices(headerEpochDays, minEpochDay)
        } catch (_: UnsatisfiedLinkError) {
            filterHistoryIndicesKotlin(headerEpochDays, minEpochDay)
        }
    }

    private fun md5HexPrefix6Kotlin(input: String): String {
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

    private fun getMediaItemDirNameKotlin(
        itemName: String,
        hasScanlator: Boolean,
        scanlator: String,
        itemUrl: String,
        isManga: Boolean,
        includeHash: Boolean,
        disallowNonAscii: Boolean,
    ): String {
        val fallback = if (isManga) "Chapter" else "Episode"
        val sanitized = itemName.ifBlank { fallback }
        val combined = if (hasScanlator && scanlator.isNotBlank()) "${scanlator}_$sanitized" else sanitized
        var dirName = buildValidFilenameKotlin(combined, 240 - 11, disallowNonAscii)
        if (includeHash) {
            dirName += "_" + md5HexPrefix6Kotlin(itemUrl)
        }
        return dirName
    }

    private fun getValidMediaDirNamesKotlin(
        itemName: String,
        hasScanlator: Boolean,
        scanlator: String,
        itemUrl: String,
        isManga: Boolean,
        includeHash: Boolean,
        disallowNonAscii: Boolean,
    ): List<String> {
        val primary = getMediaItemDirNameKotlin(
            itemName,
            hasScanlator,
            scanlator,
            itemUrl,
            isManga,
            includeHash,
            disallowNonAscii,
        )
        val fallback = if (isManga) "Chapter" else "Episode"
        val sanitized = itemName.ifBlank { fallback }
        val v1Input = if (hasScanlator && scanlator.isNotBlank()) "${scanlator}_$sanitized" else sanitized
        val nameV1 = buildValidFilenameKotlin(v1Input, 240, false)
        val otherDir = getMediaItemDirNameKotlin(
            itemName,
            hasScanlator,
            scanlator,
            itemUrl,
            isManga,
            includeHash,
            !disallowNonAscii,
        )
        val otherHash = getMediaItemDirNameKotlin(
            itemName,
            hasScanlator,
            scanlator,
            itemUrl,
            isManga,
            !includeHash,
            disallowNonAscii,
        )
        val otherBoth = getMediaItemDirNameKotlin(
            itemName,
            hasScanlator,
            scanlator,
            itemUrl,
            isManga,
            !includeHash,
            !disallowNonAscii,
        )
        return if (isManga) {
            val legacy = listOf(nameV1, otherDir, otherHash, otherBoth)
            buildList(2 + legacy.size * 2) {
                add(primary)
                add("$primary.cbz")
                legacy.forEach {
                    add(it)
                    add("$it.cbz")
                }
            }
        } else {
            val oldInput = if (hasScanlator) "${scanlator}_$itemName" else itemName
            val oldName = buildValidFilenameKotlin(oldInput, 240, false)
            listOf(primary, nameV1, oldName, otherDir, otherHash, otherBoth)
        }
    }



    @VisibleForTesting


    @VisibleForTesting


    fun resolveMainIntent(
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
    ): MainIntentResolution {
        val raw = if (!isNativeActive) {
            resolveMainIntentKotlin(
                action, mimeType, dataScheme, dataHost, dataUri, hasVideoExt,
                shortcutKind, hasMangaExtra, hasAnimeExtra, searchQuery, searchFilter, searchType,
            )
        } else {
            try {
                nativeResolveMainIntent(
                    action, mimeType, dataScheme, dataHost, dataUri, hasVideoExt,
                    shortcutKind, hasMangaExtra, hasAnimeExtra, searchQuery, searchFilter, searchType,
                )
            } catch (_: UnsatisfiedLinkError) {
                resolveMainIntentKotlin(
                    action, mimeType, dataScheme, dataHost, dataUri, hasVideoExt,
                    shortcutKind, hasMangaExtra, hasAnimeExtra, searchQuery, searchFilter, searchType,
                )
            }
        }
        val op = raw.firstOrNull()?.toIntOrNull() ?: 0
        return MainIntentResolution(opCode = op, args = raw.drop(1))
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

    @Keep
    @JvmStatic
    private external fun nativeContinuousProgress(entryNumbers: DoubleArray, seenFlags: IntArray): Double

    @Keep
    @JvmStatic
    private external fun nativePlanEligibleTrackerIndices(loggedInFlags: IntArray, currentProgress: DoubleArray, targetProgress: Double): IntArray

    @Keep
    @JvmStatic
    private external fun nativePlanTrackProgressUpdates(entryNumbers: DoubleArray, seenFlags: IntArray, remoteProgress: Double): IntArray

    @Keep
    @JvmStatic
    private external fun nativeParseTrackerStatus(trackerId: Long, status: Long): Int

    @Keep
    @JvmStatic
    private external fun nativeEngineVersion(): String

    @Keep
    @JvmStatic
    private external fun nativeFuzzyScore(query: String, candidate: String): Float

    @Keep
    @JvmStatic
    private external fun nativeBatchFuzzyScores(query: String, candidates: Array<String>): FloatArray

    @Keep
    @JvmStatic
    private external fun nativeRankIndices(
        query: String,
        candidates: Array<String>,
        minScore: Float,
    ): IntArray

    @Keep
    @JvmStatic
    private external fun nativeCanonicalTitle(raw: String): String

    @Keep
    @JvmStatic
    private external fun nativeFastHash64(input: String): Long

    @Keep
    @JvmStatic
    private external fun nativeExtractMediaNumber(raw: String): Float

    @Keep
    @JvmStatic
    private external fun nativeNaturalSortIndices(items: Array<String>): IntArray

    @Keep
    @JvmStatic
    private external fun nativeParseSeasonNumber(animeTitle: String, seasonName: String, existingNumber: Double): Double

    @Keep
    @JvmStatic
    private external fun nativeBatchParseSeasonNumbers(
        animeTitle: String,
        seasonNames: Array<String>,
        existingNumbers: DoubleArray,
    ): DoubleArray

    @Keep
    @JvmStatic
    private external fun nativeBatchParseEntryNumbers(
        mediaTitle: String,
        entryNames: Array<String>,
        existingNumbers: DoubleArray,
        isAnime: Boolean,
    ): DoubleArray

    @Keep
    @JvmStatic
    private external fun nativeRankByGenreAffinity(
        targetGenres: String,
        candidateGenres: Array<String>,
    ): IntArray

    @Keep
    @JvmStatic
    private external fun nativeClassifyLibraryFormats(values: Array<String>, mediaType: Int): IntArray

    @Keep
    @JvmStatic
    private external fun nativeTopTagCounts(
        rawTagLists: Array<String>,
        topN: Int,
    ): Array<String>


    @Keep
    @JvmStatic
    private external fun nativeTopValueCounts(values: Array<String>, topN: Int): Array<String>

    @Keep
    @JvmStatic
    private external fun nativeScoreHistogram10(
        scores: DoubleArray,
    ): IntArray

    @Keep
    @JvmStatic
    private external fun nativeClassifyChapterTypes(
        titles: Array<String>,
    ): IntArray

    @Keep
    @JvmStatic
    private external fun nativePickPreferredTrackIndex(
        trackNames: Array<String>,
        trackLangs: Array<String>,
        prefLangSpecs: Array<String>,
        whitelist: Array<String>,
        blacklist: Array<String>,
    ): Int

    @Keep
    @JvmStatic
    private external fun nativeClassifyMediaKind(
        title: String,
        genres: String,
        sourceName: String,
        isAnime: Boolean,
    ): Int

    @Keep
    @JvmStatic
    private external fun nativeMergeTimelineChapters(
        playerNames: Array<String>,
        playerStarts: FloatArray,
        playerTypes: IntArray,
        playerIndices: IntArray,
        stampNames: Array<String>,
        stampStarts: DoubleArray,
        stampEnds: DoubleArray,
        stampTypes: IntArray,
        durationSec: Int,
    ): Array<String>

    @Keep
    @JvmStatic
    private external fun nativeEvaluatePlaybackTick(
        positionSec: Float,
        durationSec: Float,
        chapterStarts: FloatArray,
        chapterTypes: IntArray,
        introSkipEnabled: Boolean,
        autoSkip: Boolean,
        netflixStyle: Boolean,
        waitingSkipIntro: Int,
        defaultWaitingTime: Int,
        watchedProgressThreshold: Float,
    ): IntArray

    @Keep
    @JvmStatic
    private external fun nativePlayerCreateSession(episodeId: Long): Long

    @Keep
    @JvmStatic
    private external fun nativePlayerDestroySession(sessionId: Long): Boolean

    @Keep
    @JvmStatic
    private external fun nativePlayerStepSleepTimer(sessionId: Long, setSeconds: Int): Int

    @Keep
    @JvmStatic
    private external fun nativePlayerToggleABLoopSession(sessionId: Long, currentPos: Double): DoubleArray

    @Keep
    @JvmStatic
    private external fun nativePlayerClearABLoopSession(sessionId: Long)

    @Keep
    @JvmStatic
    private external fun nativePlayerEvaluateABLoop(pointA: Double, pointB: Double, currentPos: Double): DoubleArray

    @Keep
    @JvmStatic
    private external fun nativeParseMpvConfOptionNames(conf: String): Array<String>

    @Keep
    @JvmStatic
    private external fun nativeComputeVideoOutAspect(aspect: Double, rotateDeg: Int): Double

    @Keep
    @JvmStatic
    private external fun nativeComputeVideoAspectOverride(aspectMode: Int, widthPx: Int, heightPx: Int): DoubleArray

    @Keep
    @JvmStatic
    private external fun nativeEvaluateHorizontalSeekDrag(
        startPosSec: Int,
        currentPosSec: Float,
        durationSec: Float,
        startX: Float,
        curX: Float,
        dragAmount: Float,
        sensPercent: Int,
    ): IntArray

    @Keep
    @JvmStatic
    private external fun nativeEvaluateHoldSpeedDrag(
        startSpeedIdx: Int,
        startX: Float,
        curX: Float,
        speedsLen: Int,
    ): Int

    @Keep
    @JvmStatic
    private external fun nativeEvaluateVerticalDrag(
        isBrightness: Boolean,
        origBrightness: Float,
        origVol: Int,
        origMpvVol: Int,
        curVol: Int,
        curMpvVol: Int,
        maxVol: Int,
        boostCap: Int,
        startY: Float,
        mpvStartY: Float,
        curY: Float,
        deltaY: Float,
        sensPercent: Int,
    ): FloatArray

    @Keep
    @JvmStatic
    private external fun nativeComputePinchZoomLog2(currentZoomLog2: Double, zoomFactor: Float): Double

    @Keep
    @JvmStatic
    private external fun nativeEvaluateSeekAccumulation(
        posSec: Float,
        durationSec: Float,
        currentAccum: Int,
        value: Int,
        isAbsolute: Boolean,
    ): IntArray

    @Keep
    @JvmStatic
    private external fun nativeFindThumbnailTileIndex(sortedTimesMs: LongArray, targetMs: Long): Int

    @Keep
    @JvmStatic
    private external fun nativeSelectBestHosterVideo(
        hosterIndices: IntArray,
        videoIndices: IntArray,
        preferred: IntArray,
        hasUrl: IntArray,
        states: IntArray,
    ): IntArray

    @Keep
    @JvmStatic
    private external fun nativeFilterPlaylistIndices(
        episodeIds: LongArray,
        flagsBitmask: IntArray,
        selectedEpisodeId: Long,
        unseenMode: Int,
        downloadedMode: Int,
        bookmarkedMode: Int,
        fillermarkedMode: Int,
    ): IntArray

    @Keep
    @JvmStatic
    private external fun nativeEvaluatePostCompleteDecisions(
        currentEpIdx: Int,
        playlistLen: Int,
        removeAfterSeenSlots: Int,
        downloadAheadAmount: Int,
        incognito: Boolean,
        hasTrackers: Boolean,
        autoUpdateTrack: Boolean,
        markDupEnabled: Boolean,
        isNetworkStream: Boolean,
    ): IntArray

    @Keep
    @JvmStatic
    private external fun nativeComputeSkipIntroLength(
        defaultLen: Int,
        animeLen: Int,
        disableSkip: Boolean,
    ): Int

    @Keep
    @JvmStatic
    private external fun nativeParseLuaInvocation(property: String, value: String): Array<String>

    @Keep
    @JvmStatic
    private external fun nativeSortBackupEntryIndices(
        backupSourceIds: LongArray,
        backupUrls: Array<String>,
        backupModifiedAt: LongArray,
        localSourceIds: LongArray,
        localUrls: Array<String>,
    ): IntArray

    @Keep
    @JvmStatic
    private external fun nativeFilterLibraryStringIndices(values: Array<String>, selectedValue: String): IntArray

    @Keep
    @JvmStatic
    private external fun nativeFilterLibraryValueIndices(values: LongArray, selectedValue: Long): IntArray

    @Keep
    @JvmStatic
    private external fun nativeFilterLibraryCategoryIndices(
        categoryIds: LongArray,
        selectedCategoryId: Long,
        includedCategoryIds: LongArray,
        excludedCategoryIds: LongArray,
    ): IntArray

    @Keep
    @JvmStatic
    private external fun nativeFilterLibraryIndices(
        flagsBitmask: IntArray,
        filterModes: IntArray,
        itemTrackMasks: LongArray,
        includedTrackMask: Long,
        excludedTrackMask: Long,
    ): IntArray

    @Keep
    @JvmStatic
    private external fun nativeSortLibraryIndices(
        titles: Array<String>,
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
    ): IntArray

    @Keep
    @JvmStatic
    private external fun nativeEvaluateLibraryUpdateFilters(
        flagsBitmask: IntArray,
        restrictionsMask: Int,
    ): IntArray

    @Keep
    @JvmStatic
    private external fun nativeFilterReaderChapterIndices(
        chapterIds: LongArray,
        flagsBitmask: IntArray,
        selectedChapterId: Long,
        skipRead: Boolean,
        skipFiltered: Boolean,
        downloadedOnly: Boolean,
        unreadMode: Int,
        downloadedMode: Int,
        bookmarkedMode: Int,
    ): IntArray

    @Keep
    @JvmStatic
    private external fun nativeEvaluateReaderPageTick(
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
    ): IntArray

    @Keep
    @JvmStatic
    private external fun nativeAnilistScoreToApi(score: Double, scoreType: String): String

    @Keep
    @JvmStatic
    private external fun nativeFormatIntegerTrackerScore(score: Double): String

    @Keep
    @JvmStatic
    private external fun nativeAnilistIndexToScore(index: Int, scoreType: String): Double

    @Keep
    @JvmStatic
    private external fun nativeAnilistDisplayScore(score: Double, scoreType: String): String?

    @Keep
    @JvmStatic
    private external fun nativeKitsuIndexToScore(index: Int, ratingType: String): Int

    @Keep
    @JvmStatic
    private external fun nativeKitsuDisplayScoreIndex(score: Double, ratingType: String): Int

    @Keep
    @JvmStatic
    private external fun nativeParseLibrarySearchTokens(query: String): Array<String>


    @Keep
    @JvmStatic
    private external fun nativeFindNextUnseenIndex(seenFlags: IntArray, descending: Boolean): Int

    @Keep
    @JvmStatic
    private external fun nativeSelectActiveDownloadIndices(
        sourceIds: LongArray,
        statuses: IntArray,
        maxActiveStatus: Int,
        maxSources: Int,
        maxPerSource: Int,
    ): IntArray

    @Keep
    @JvmStatic
    private external fun nativeComputeShiftSelectionRange(
        itemIds: LongArray,
        selectedIds: LongArray,
        selectedIndex: Int,
        selected: Boolean,
        fromLongPress: Boolean,
        startPos: Int,
        endPos: Int,
    ): LongArray

    @Keep
    @JvmStatic
    private external fun nativeFilterAndSortMediaItems(
        flagsBitmask: IntArray,
        filterModes: IntArray,
        sortType: Int,
        sortDescending: Boolean,
        sourceOrders: LongArray,
        numbers: DoubleArray,
        uploadDates: LongArray,
        names: Array<String>,
    ): IntArray

    @Keep
    @JvmStatic
    private external fun nativeRemoveDuplicateChapterIndices(
        chapterNumbers: DoubleArray,
        chapterIds: LongArray,
        scanlators: Array<String>,
        currentChapterId: Long,
        currentScanlator: String,
    ): IntArray

    @Keep
    @JvmStatic
    private external fun nativeFilterAndSortFeedSources(
        sourceIds: LongArray,
        names: Array<String>,
        langs: Array<String>,
        enabledLangs: Array<String>,
        disabledIds: LongArray,
        pinnedIds: LongArray,
    ): IntArray

    @Keep
    @JvmStatic
    private external fun nativePlanRelatedAnimeGroups(
        groupSizes: IntArray,
        urls: Array<String>,
        currentUrl: String,
        maxPerGroup: Int,
    ): IntArray

    @Keep
    @JvmStatic
    private external fun nativePlanChapterSync(
        matchSourceUrls: Array<String>,
        retainedSourceUrls: Array<String>,
        dbUrls: Array<String>,
    ): IntArray

    @Keep
    @JvmStatic
    private external fun nativePlanSeasonSync(
        sourceUrls: Array<String>,
        dbUrls: Array<String>,
    ): IntArray

    @Keep
    @JvmStatic
    private external fun nativeMergeVersionedKeyPairs(
        localKeys: Array<String>,
        localVersions: LongArray,
        remoteKeys: Array<String>,
        remoteVersions: LongArray,
        strictGt: Boolean,
    ): IntArray

    @Keep
    @JvmStatic
    private external fun nativeResolveRestoreItemStates(
        localUrls: Array<String>,
        localFlags: IntArray,
        localCompHashes: LongArray,
        remoteUrls: Array<String>,
        remoteFlags: IntArray,
        remoteCompHashes: LongArray,
        isSync: Boolean,
    ): IntArray

    @Keep
    @JvmStatic
    private external fun nativeParseAniSkipResponse(jsonBody: String): Array<String>

    @Keep
    @JvmStatic
    private external fun nativeExtractAnilistMalId(jsonBody: String): Long

    @Keep
    @JvmStatic
    private external fun nativeEvaluateStartupPlan(
        sdkInt: Int,
        packageName: String,
        processName: String,
        isDebugBuild: Boolean,
        verboseLogging: Boolean,
        syncEnabled: Boolean,
        syncOnAppStart: Boolean,
    ): IntArray

    @Keep
    @JvmStatic
    private external fun nativeEvaluateImageLoaderConfig(
        animatorDurationScale: Float,
        isLowRam: Boolean,
        verboseLogging: Boolean,
    ): IntArray

    @Keep
    @JvmStatic
    private external fun nativeShouldSpoofChromiumPackageName(
        classNames: Array<String>,
        methodNames: Array<String>,
    ): Boolean

    @Keep
    @JvmStatic
    private external fun nativeEvaluateLifecycleSyncTrigger(
        isStart: Boolean,
        syncEnabled: Boolean,
        syncOnAppResume: Boolean,
        syncOnAppStart: Boolean,
    ): Boolean

    @Keep
    @JvmStatic
    private external fun nativeEvaluateSplashKeepOnScreen(
        elapsedMs: Long,
        ready: Boolean,
    ): Boolean

    @Keep
    @JvmStatic
    private external fun nativeResolveMainIntent(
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
    ): Array<String>

    @Keep
    @JvmStatic
    private external fun nativeShouldShowChangelog(
        didMigration: Boolean,
        isDebug: Boolean,
    ): Boolean

    @Keep
    @JvmStatic
    private external fun nativeBuildValidFilename(
        origName: String,
        maxBytes: Int,
        disallowNonAscii: Boolean,
    ): String

    @Keep
    @JvmStatic
    private external fun nativeGetMediaItemDirName(
        itemName: String,
        hasScanlator: Boolean,
        scanlator: String,
        itemUrl: String,
        isManga: Boolean,
        includeHash: Boolean,
        disallowNonAscii: Boolean,
    ): String

    @Keep
    @JvmStatic
    private external fun nativeGetValidMediaDirNames(
        itemName: String,
        hasScanlator: Boolean,
        scanlator: String,
        itemUrl: String,
        isManga: Boolean,
        includeHash: Boolean,
        disallowNonAscii: Boolean,
    ): Array<String>

    @Keep
    @JvmStatic
    private external fun nativeCleanDeepSearchTitle(title: String): String

    @Keep
    @JvmStatic
    private external fun nativeBuildDeepSearchQueries(cleanedTitle: String): Array<String>

    @Keep
    @JvmStatic
    private external fun nativeBatchCanonicalHashes(titles: Array<String>): LongArray

    @Keep
    @JvmStatic
    private external fun nativeFilterHistoryIndices(headerEpochDays: LongArray, minEpochDay: Long): IntArray

    private fun batchCanonicalHashesKotlin(titles: List<String>): LongArray {
        return LongArray(titles.size) { idx ->
            fastHash64Kotlin(canonicalTitleKotlin(titles[idx]))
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
    internal fun fastHash64Kotlin(input: String): Long =
        RustSearchFallback.fastHash64Kotlin(input)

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
        return token in ROMAN_NUMERALS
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
    @VisibleForTesting
    internal fun extractMediaNumberKotlin(raw: String): Float =
        RustEpisodeFallback.extractMediaNumberKotlin(raw)

    @VisibleForTesting
    @VisibleForTesting
    internal fun naturalSortIndicesKotlin(items: List<String>): IntArray =
        RustEpisodeFallback.naturalSortIndicesKotlin(items)


}
