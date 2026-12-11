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
 * Native Rust backend bridge (`animetail_rust`) with deterministic pure-Kotlin fallbacks
 * for host JVM unit tests and unsupported ABIs.
 */
object RustCoreEngine {

    private const val FALLBACK_VERSION = "animetail-kotlin/0.3.0"
    private const val FNV_OFFSET_BASIS = 0xcbf29ce484222325uL
    private const val FNV_PRIME = 0x00000100000001b3uL

    private val ROMAN_NUMERALS = setOf(
        "i",
        "ii",
        "iii",
        "iv",
        "v",
        "vi",
        "vii",
        "viii",
        "ix",
        "x",
    )

    val isNativeActive: Boolean = try {
        System.loadLibrary("animetail_rust")
        true
    } catch (_: Throwable) {
        false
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
    internal fun rankByGenreAffinityKotlin(
        targetGenres: String,
        candidateGenres: List<String>,
    ): IntArray {
        val target = targetGenres.split(",")
            .map { it.trim().lowercase() }
            .filter { it.isNotEmpty() }
            .toSet()
        if (target.isEmpty() || candidateGenres.isEmpty()) return IntArray(0)

        val scored = ArrayList<Pair<Int, Float>>()
        for (idx in candidateGenres.indices) {
            val raw = candidateGenres[idx]
            if (raw.isBlank()) continue
            val cand = raw.split(",")
                .map { it.trim().lowercase() }
                .filter { it.isNotEmpty() }
                .toSet()
            if (cand.isEmpty()) continue
            val overlap = target.count { it in cand }
            if (overlap == 0) continue
            val ochiai = overlap.toFloat() / kotlin.math.sqrt((target.size * cand.size).toFloat())
            scored.add(idx to (overlap.toFloat() + ochiai))
        }
        scored.sortWith { a, b ->
            val cmp = b.second.compareTo(a.second)
            if (cmp != 0) cmp else a.first.compareTo(b.first)
        }
        return IntArray(scored.size) { scored[it].first }
    }

    /**
     * Aggregates comma/slash-delimited tags across the library in Rust and returns the top [topN]
     * `(label, count)` pairs sorted descending by frequency.
     */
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
    internal fun topTagCountsKotlin(rawTagLists: List<String>, topN: Int): List<Pair<String, Int>> {
        if (rawTagLists.isEmpty() || topN <= 0) return emptyList()
        val counts = HashMap<String, Pair<String, Int>>()
        for (raw in rawTagLists) {
            for (part in raw.split(',', '/')) {
                val trimmed = part.trim()
                if (trimmed.isEmpty()) continue
                val key = trimmed.lowercase()
                val existing = counts[key]
                counts[key] = if (existing == null) trimmed to 1 else existing.first to (existing.second + 1)
            }
        }
        return counts.values
            .sortedWith { a, b ->
                val cmp = b.second.compareTo(a.second)
                if (cmp != 0) cmp else a.first.compareTo(b.first)
            }
            .take(topN)
    }

    @VisibleForTesting
    internal fun scoreHistogram10Kotlin(scores: DoubleArray): IntArray {
        val hist = IntArray(10)
        for (s in scores) {
            if (s.isNaN() || s <= 0.0) continue
            val bucket = s.toInt().coerceIn(1, 10)
            hist[bucket - 1]++
        }
        return hist
    }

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
    internal fun pickPreferredTrackIndexKotlin(
        trackNames: List<String>,
        trackLangs: List<String>,
        prefLangSpecs: List<String>,
        whitelist: List<String>,
        blacklist: List<String>,
    ): Int {
        if (trackNames.isEmpty() || prefLangSpecs.isEmpty()) return -1
        val namesLower = trackNames.map { it.lowercase() }
        val langsLower = trackLangs.map { it.lowercase() }
        val blackLower = blacklist.map { it.trim().lowercase() }.filter { it.isNotEmpty() }
        val whiteLower = whitelist.map { it.trim().lowercase() }.filter { it.isNotEmpty() }

        val chosenSpec = prefLangSpecs.firstOrNull { spec ->
            trackNames.indices.any { i ->
                trackMatchesLangKotlin(namesLower[i], langsLower.getOrElse(i) { "" }, spec)
            }
        } ?: return -1

        val matching = trackNames.indices.filter { i ->
            val name = namesLower[i]
            val lang = langsLower.getOrElse(i) { "" }
            blackLower.none { name.contains(it) } && trackMatchesLangKotlin(name, lang, chosenSpec)
        }
        if (matching.isEmpty()) return -1

        return matching.firstOrNull { i ->
            val name = namesLower[i]
            whiteLower.any { name.contains(it) }
        } ?: matching[0]
    }

    private fun trackMatchesLangKotlin(nameLower: String, langLower: String, spec: String): Boolean {
        val parts = spec.split('|')
        val iso3 = parts.getOrElse(0) { "" }.trim()
        val iso2 = parts.getOrElse(1) { "" }.trim()
        val english = parts.getOrElse(2) { "" }.trim()
        val local = parts.getOrElse(3) { "" }.trim()
        if (local.isNotEmpty() && nameLower.contains(local)) return true
        if (english.isNotEmpty() && nameLower.contains(english)) return true
        if (langLower.isNotEmpty()) {
            val tokens = langLower.split(Regex("[^a-z0-9]+"))
            if (tokens.any { (iso3.isNotEmpty() && it == iso3) || (iso2.isNotEmpty() && it == iso2) }) {
                return true
            }
        }
        return false
    }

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
    internal fun classifyMediaKindKotlin(
        title: String,
        genres: String,
        sourceName: String,
        isAnime: Boolean,
    ): Int {
        if (!isAnime) {
            val combined = "$title $genres".lowercase()
            return when {
                combined.contains("manhwa") -> 4
                combined.contains("manhua") -> 5
                combined.contains("webtoon") -> 6
                combined.contains("light novel") || combined.contains("novel") -> 7
                else -> 3
            }
        }
        val t = title.lowercase()
        val g = genres.lowercase()
        val s = sourceName.lowercase()
        val isMovieKeyword = t.contains("película") || t.contains("movie") || t.contains("film") ||
            g.contains("película") || g.contains("movie")
        val isLiveSourceOrTag = isMovieKeyword || s.contains("tmdb") || s.contains("cuevana") ||
            s.contains("pelis") || s.contains("cine") || s.contains("movie") ||
            s.contains("dorama") || s.contains("kdrama") || g.contains("cine")
        if (isLiveSourceOrTag) {
            return if (isMovieKeyword) 1 else 2
        }
        if (t.contains("serie") || s.contains("series") ||
            s.split(Regex("[^a-z0-9]+")).any { it == "tv" } || g.contains("dorama")
        ) {
            return 2
        }
        return 0
    }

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
    ): List<MergedChapterSpec> {
        data class StampEntry(val name: String, val start: Double, val end: Double, val type: Int)
        val stamps = stampStarts.indices.mapNotNull { i ->
            val start = stampStarts[i]
            val rawEnd = stampEnds.getOrElse(i) { start }
            if (!start.isFinite() || !rawEnd.isFinite() || start < 0.0 || rawEnd <= start) {
                return@mapNotNull null
            }
            val end = if (durationSec > 0) minOf(rawEnd, durationSec.toDouble()) else rawEnd
            if (end <= start) return@mapNotNull null
            StampEntry(
                name = stampNames.getOrElse(i) { "" },
                start = start,
                end = end,
                type = stampTypes.getOrElse(i) { 0 },
            )
        }.sortedBy { it.start }

        val extChapters = ArrayList<MergedChapterSpec>(stamps.size * 2)
        val durVal = if (durationSec >= 0) durationSec.toDouble() else -2.0
        stamps.forEachIndexed { i, it ->
            val startTime = if (i == 0 && it.start < 1.0) 0.0 else it.start
            extChapters.add(MergedChapterSpec(-2, startTime.toFloat(), it.type, it.name))
            val nextStart = stamps.getOrNull(i + 1)?.start
            val isNotLast = kotlin.math.abs(it.end - durVal) > 1.0
            val isNotAdjacent = nextStart == null || kotlin.math.abs(it.end - nextStart) > 1.0
            if (isNotLast && isNotAdjacent) {
                extChapters.add(MergedChapterSpec(-1, it.end.toFloat(), 0, ""))
            }
        }

        val playerChapters = playerStarts.indices
            .filter { i ->
                val pStart = playerStarts[i]
                pStart.isFinite() &&
                    pStart >= 0f &&
                    (durationSec <= 0 || pStart <= durationSec.toFloat()) &&
                    extChapters.none { kotlin.math.abs(it.start - pStart) < 1.0f && it.index == -2 }
            }
            .map { i ->
                MergedChapterSpec(
                    index = playerIndices.getOrElse(i) { 0 },
                    start = playerStarts[i],
                    chapterTypeCode = playerTypes.getOrElse(i) { 0 },
                    name = playerNames.getOrElse(i) { "" },
                )
            }
            .sortedBy { it.start }
            .mapIndexed { i, seg ->
                if (i == 0 && seg.start < 1.0f) seg.copy(start = 0f) else seg
            }

        val filteredExt = extChapters.filter { c ->
            playerChapters.none { p -> kotlin.math.abs(c.start - p.start) < 1.0f && c.index != -2 }
        }

        val combined = ArrayList<MergedChapterSpec>(playerChapters.size + filteredExt.size + 1)
        val hasAny = playerChapters.isNotEmpty() || filteredExt.isNotEmpty()
        val hasZero = playerChapters.any { it.start == 0f } || filteredExt.any { it.start == 0f }
        if (hasAny && !hasZero) {
            combined.add(MergedChapterSpec(-1, 0f, 0, ""))
        }
        combined.addAll(playerChapters)
        combined.addAll(filteredExt)
        combined.sortBy { it.start }

        val deduped = ArrayList<MergedChapterSpec>(combined.size)
        for (seg in combined) {
            val prev = deduped.lastOrNull()
            if (prev != null && seg.name.isEmpty() && prev.name.isEmpty()) continue
            deduped.add(seg)
        }
        return deduped
    }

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
    ): IntArray {
        var activeIdx = -1
        var bestStart = Float.NEGATIVE_INFINITY
        for (idx in chapterStarts.indices) {
            val start = chapterStarts[idx]
            if (start <= positionSec && start >= bestStart) {
                bestStart = start
                activeIdx = idx
            }
        }
        var skipMode = 0
        var nextWaiting = waitingSkipIntro
        var seekTarget = -1
        if (introSkipEnabled && activeIdx >= 0) {
            val ctype = chapterTypes.getOrElse(activeIdx) { 0 }
            if (ctype == 0) {
                skipMode = 0
                nextWaiting = defaultWaitingTime
            } else {
                val nextPos = chapterStarts.getOrElse(activeIdx + 1) { positionSec }
                when {
                    netflixStyle -> {
                        if (waitingSkipIntro > 0) {
                            skipMode = if (waitingSkipIntro == defaultWaitingTime) 2 else 3
                        } else if (waitingSkipIntro == 0) {
                            skipMode = 4
                            seekTarget = nextPos.toInt()
                        } else {
                            skipMode = 1
                        }
                        nextWaiting = if (waitingSkipIntro == Int.MIN_VALUE) Int.MIN_VALUE else waitingSkipIntro - 1
                    }
                    autoSkip -> {
                        skipMode = 4
                        seekTarget = nextPos.toInt()
                    }
                    else -> skipMode = 1
                }
            }
        }
        val markWatched = if (durationSec > 0f && positionSec >= durationSec * watchedProgressThreshold) 1 else 0
        val downloadAhead = if (durationSec > 0f && (positionSec / durationSec) > 0.35f) 1 else 0
        return intArrayOf(activeIdx, skipMode, nextWaiting, seekTarget, markWatched, downloadAhead)
    }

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
    internal fun evaluateABLoopToggleKotlin(pointA: Double, pointB: Double, currentPos: Double): DoubleArray {
        if (!currentPos.isFinite() || currentPos < 0.0) return doubleArrayOf(0.0, pointA, pointB)
        val hasA = pointA.isFinite() && pointA >= 0.0
        val hasB = pointB.isFinite() && pointB >= 0.0
        return when {
            !hasA -> doubleArrayOf(1.0, currentPos, -1.0)
            !hasB -> if (currentPos <= pointA) {
                doubleArrayOf(0.0, pointA, -1.0)
            } else {
                doubleArrayOf(2.0, pointA, currentPos)
            }
            else -> doubleArrayOf(3.0, -1.0, -1.0)
        }
    }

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
    internal fun parseMpvConfOptionNamesKotlin(conf: String): Array<String> {
        val seen = LinkedHashSet<String>()
        var inDefaultSection = true
        for (rawLine in conf.lineSequence()) {
            val line = rawLine.trim()
            if (line.isEmpty() || line.startsWith("#")) continue
            if (line.startsWith("[") && line.endsWith("]") && line.length >= 2) {
                val section = line.substring(1, line.length - 1).trim()
                inDefaultSection = section.equals("default", ignoreCase = true)
                continue
            }
            if (!inDefaultSection) continue
            val rest = line.removePrefix("--")
            var len = 0
            while (len < rest.length) {
                val ch = rest[len]
                if (ch in 'a'..'z' || ch in 'A'..'Z' || ch in '0'..'9' || ch == '_' || ch == '-') {
                    len++
                } else {
                    break
                }
            }
            if (len == 0) continue
            val validBoundary = len == rest.length || rest[len] == '=' || rest[len].isWhitespace()
            if (!validBoundary) continue
            seen.add(rest.substring(0, len).removePrefix("no-"))
        }
        return seen.toTypedArray()
    }

    fun computeVideoOutAspect(aspect: Double, rotateDeg: Int): Double {
        if (!isNativeActive) return computeVideoOutAspectKotlin(aspect, rotateDeg)
        return try {
            nativeComputeVideoOutAspect(aspect, rotateDeg)
        } catch (_: UnsatisfiedLinkError) {
            computeVideoOutAspectKotlin(aspect, rotateDeg)
        }
    }

    @VisibleForTesting
    internal fun computeVideoOutAspectKotlin(aspect: Double, rotateDeg: Int): Double {
        if (!aspect.isFinite() || aspect < 0.001) return 0.0
        val mod = ((rotateDeg % 180) + 180) % 180
        return if (mod == 90) 1.0 / aspect else aspect
    }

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
    internal fun computeVideoAspectOverrideKotlin(aspectMode: Int, widthPx: Int, heightPx: Int): DoubleArray {
        return when (aspectMode) {
            1 -> doubleArrayOf(-1.0, 1.0)
            2 -> doubleArrayOf(if (widthPx > 0 && heightPx > 0) widthPx / heightPx.toDouble() else -1.0, 0.0)
            else -> doubleArrayOf(-1.0, 0.0)
        }
    }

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
    ): IntArray {
        if (
            !currentPosSec.isFinite() ||
            !durationSec.isFinite() ||
            !startX.isFinite() ||
            !curX.isFinite() ||
            !dragAmount.isFinite() ||
            durationSec <= 0f
        ) {
            return intArrayOf(0, startPosSec.coerceAtLeast(0), 0)
        }
        if ((currentPosSec <= 0f && dragAmount < 0f) || (currentPosSec >= durationSec && dragAmount > 0f)) {
            return intArrayOf(0, startPosSec.coerceAtLeast(0), 0)
        }

        val sens = 0.15f * (sensPercent / 100f)
        val dragDelta = (curX - startX) * sens
        if (!dragDelta.isFinite()) return intArrayOf(0, startPosSec.coerceAtLeast(0), 0)

        val start = startPosSec.toLong()
        val rawTarget = start + dragDelta.toInt().toLong()
        val maxSec = durationSec.toInt().coerceAtLeast(0).toLong()
        val target = rawTarget.coerceIn(0L, maxSec)

        val deltaMin = -start
        val deltaMax = (durationSec - startPosSec.toFloat()).toInt().toLong()
        val delta = (rawTarget - start)
            .coerceIn(minOf(deltaMin, deltaMax), maxOf(deltaMin, deltaMax))
            .coerceIn(Int.MIN_VALUE.toLong(), Int.MAX_VALUE.toLong())
            .toInt()

        return intArrayOf(1, target.toInt(), delta)
    }

    fun evaluateHoldSpeedDrag(startSpeedIdx: Int, startX: Float, curX: Float, speedsLen: Int): Int {
        if (!isNativeActive) return evaluateHoldSpeedDragKotlin(startSpeedIdx, startX, curX, speedsLen)
        return try {
            nativeEvaluateHoldSpeedDrag(startSpeedIdx, startX, curX, speedsLen)
        } catch (_: UnsatisfiedLinkError) {
            evaluateHoldSpeedDragKotlin(startSpeedIdx, startX, curX, speedsLen)
        }
    }

    @VisibleForTesting
    internal fun evaluateHoldSpeedDragKotlin(startSpeedIdx: Int, startX: Float, curX: Float, speedsLen: Int): Int {
        if (speedsLen <= 0) return 0
        if (!startX.isFinite() || !curX.isFinite()) {
            return startSpeedIdx.coerceIn(0, speedsLen - 1)
        }
        val shift = ((curX - startX) / 100f).toInt()
        val target = startSpeedIdx.toLong() + shift.toLong()
        return target.coerceIn(0L, (speedsLen - 1).toLong()).toInt()
    }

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
    ): FloatArray {
        if (!startY.isFinite() || !mpvStartY.isFinite() || !curY.isFinite() || !deltaY.isFinite()) {
            return if (isBrightness) {
                val current = if (origBrightness.isFinite()) origBrightness.coerceIn(-0.75f, 1f) else 0f
                floatArrayOf(0f, current, 0f, 0f)
            } else {
                floatArrayOf(1f, origVol.coerceIn(0, maxVol.coerceAtLeast(0)).toFloat(), 0f, 0f)
            }
        }

        val vertSens = sensPercent.toDouble() / 100.0
        if (isBrightness) {
            val base = if (origBrightness.isFinite()) origBrightness.toDouble() else 0.0
            val effY = if (startY == 0f) curY else startY
            val brightness = (base + (effY.toDouble() - curY.toDouble()) * 0.001 * vertSens)
                .coerceIn(-0.75, 1.0)
                .toFloat()
            return floatArrayOf(0f, brightness, if (startY == 0f) 1f else 0f, 0f)
        }

        val mpvOffset = curMpvVol.toLong() - 100L
        val incBoost = boostCap > 0 && curVol == maxVol && mpvOffset < boostCap.toLong() && deltaY < 0f
        val decBoost = boostCap > 0 && curVol == maxVol && mpvOffset in 1L..boostCap.toLong() && deltaY > 0f
        return if (incBoost || decBoost) {
            val effY = if (mpvStartY == 0f) curY else mpvStartY
            val change = ((effY.toDouble() - curY.toDouble()) * 0.001 * boostCap.toDouble() * vertSens).toInt()
            val upper = (100L + boostCap.toLong()).coerceAtMost(Int.MAX_VALUE.toLong())
            val mpvV = (origMpvVol.toLong() + change.toLong()).coerceIn(100L, upper).toInt()
            floatArrayOf(2f, mpvV.toFloat(), 0f, if (mpvStartY == 0f) 1f else 0f)
        } else {
            val effY = if (startY == 0f) curY else startY
            val change = ((effY.toDouble() - curY.toDouble()) * 0.001 * maxVol.coerceAtLeast(1).toDouble() * vertSens).toInt()
            val volume = (origVol.toLong() + change.toLong())
                .coerceIn(0L, maxVol.coerceAtLeast(0).toLong())
                .toInt()
            floatArrayOf(1f, volume.toFloat(), if (startY == 0f) 1f else 0f, 0f)
        }
    }

    fun computePinchZoomLog2(currentZoomLog2: Double, zoomFactor: Float): Double {
        if (!isNativeActive) return computePinchZoomLog2Kotlin(currentZoomLog2, zoomFactor)
        return try {
            nativeComputePinchZoomLog2(currentZoomLog2, zoomFactor)
        } catch (_: UnsatisfiedLinkError) {
            computePinchZoomLog2Kotlin(currentZoomLog2, zoomFactor)
        }
    }

    @VisibleForTesting
    internal fun computePinchZoomLog2Kotlin(currentZoomLog2: Double, zoomFactor: Float): Double {
        if (!currentZoomLog2.isFinite() || !zoomFactor.isFinite() || zoomFactor <= 0f) return 0.0
        val currentScale = Math.pow(2.0, currentZoomLog2)
        val newScale = (currentScale * zoomFactor).coerceIn(0.25, 4.0)
        return kotlin.math.log2(newScale)
    }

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
    ): IntArray {
        val safePosition = if (posSec.isFinite()) posSec else 0f
        val safeDuration = if (durationSec.isFinite()) durationSec.coerceAtLeast(0f) else 0f

        return if (isAbsolute) {
            val target = value.coerceIn(0, safeDuration.toInt())
            val nextAccum = (target.toLong() - safePosition.toInt().toLong())
                .coerceIn(Int.MIN_VALUE.toLong(), Int.MAX_VALUE.toLong())
                .toInt()
            intArrayOf(nextAccum, if (target > 0) 1 else 0, target)
        } else {
            val nextPosition = safePosition + value
            val nextAccum = if ((value < 0 && currentAccum < 0) || nextPosition > safeDuration) {
                0
            } else {
                (currentAccum.toLong() + value.toLong())
                    .coerceIn(Int.MIN_VALUE.toLong(), Int.MAX_VALUE.toLong())
                    .toInt()
            }
            intArrayOf(nextAccum, if (value > 0) 1 else 0, value)
        }
    }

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
    internal fun findThumbnailTileIndexKotlin(sortedTimesMs: LongArray, targetMs: Long): Int {
        var lo = 0
        var hi = sortedTimesMs.size
        while (lo < hi) {
            val mid = (lo + hi) ushr 1
            if (sortedTimesMs[mid] <= targetMs) lo = mid + 1 else hi = mid
        }
        return lo - 1
    }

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
    ): IntArray {
        val n = minOf(hosterIndices.size, videoIndices.size, preferred.size, hasUrl.size, states.size)
        for (i in 0 until n) {
            if (preferred[i] != 0 && (states[i] == 0 || states[i] == 2)) {
                return intArrayOf(hosterIndices[i], videoIndices[i])
            }
        }
        for (i in 0 until n) {
            if (hasUrl[i] != 0 && (states[i] == 0 || states[i] == 2)) {
                return intArrayOf(hosterIndices[i], videoIndices[i])
            }
        }
        return intArrayOf(-1, -1)
    }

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
    ): IntArray {
        val n = minOf(episodeIds.size, flagsBitmask.size)
        val kept = ArrayList<Int>(n)
        var hasSelected = false
        var selectedIdx = -1
        fun checkMode(bit: Boolean, mode: Int): Boolean = when (mode) {
            1 -> bit
            2 -> !bit
            else -> true
        }
        for (i in 0 until n) {
            if (episodeIds[i] == selectedEpisodeId) selectedIdx = i
            val f = flagsBitmask[i]
            val keep = checkMode((f and 1) != 0, unseenMode) &&
                checkMode((f and 2) != 0, downloadedMode) &&
                checkMode((f and 4) != 0, bookmarkedMode) &&
                checkMode((f and 8) != 0, fillermarkedMode)
            if (keep) {
                if (episodeIds[i] == selectedEpisodeId) hasSelected = true
                kept.add(i)
            }
        }
        if (!hasSelected && selectedIdx >= 0) kept.add(selectedIdx)
        return kept.toIntArray()
    }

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
    ): IntArray {
        if (isNetworkStream || currentEpIdx !in 0 until playlistLen) {
            return intArrayOf(0, -1, 0, 0)
        }
        val shouldTrack = if (!incognito && hasTrackers && autoUpdateTrack) 1 else 0
        val deleteIdx = if (removeAfterSeenSlots >= 0) {
            val idx = currentEpIdx - removeAfterSeenSlots
            if (idx in 0 until playlistLen) idx else -1
        } else {
            -1
        }
        val dup = if (markDupEnabled) 1 else 0
        val dl = if (downloadAheadAmount > 0 && currentEpIdx + 1 < playlistLen) 1 else 0
        return intArrayOf(shouldTrack, deleteIdx, dup, dl)
    }

    fun computeSkipIntroLength(defaultLen: Int, animeLen: Int, disableSkip: Boolean): Int {
        if (!isNativeActive) return computeSkipIntroLengthKotlin(defaultLen, animeLen, disableSkip)
        return try {
            nativeComputeSkipIntroLength(defaultLen, animeLen, disableSkip)
        } catch (_: UnsatisfiedLinkError) {
            computeSkipIntroLengthKotlin(defaultLen, animeLen, disableSkip)
        }
    }

    @VisibleForTesting
    internal fun computeSkipIntroLengthKotlin(defaultLen: Int, animeLen: Int, disableSkip: Boolean): Int {
        return when {
            disableSkip -> 0
            animeLen <= 0 -> defaultLen.coerceAtLeast(0)
            else -> animeLen
        }
    }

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
    internal fun parseLuaInvocationKotlin(property: String, value: String): Array<String> {
        val data = value.removePrefix("\"").removeSuffix("\"")
        if (data.isEmpty()) return arrayOf("0")
        return when (property.substringAfterLast('/')) {
            "show_text" -> arrayOf("1", data)
            "toggle_ui" -> arrayOf("2", data)
            "show_panel" -> arrayOf("3", data)
            "set_button_title" -> arrayOf("4", data)
            "reset_button_title" -> arrayOf("5")
            "switch_episode" -> arrayOf("6", data)
            "launch_int_picker" -> {
                val p = data.split('|')
                if (p.size == 6 && p[2].toIntOrNull() != null && p[3].toIntOrNull() != null && p[4].toIntOrNull() != null) {
                    arrayOf("7", p[0], p[1], p[2], p[3], p[4], p[5])
                } else {
                    arrayOf("0")
                }
            }
            "pause" -> arrayOf("8", data)
            "seek_to_with_text" -> {
                val p = data.split('|', limit = 2)
                if (p.size == 2 && p[0].trim().toIntOrNull() != null) arrayOf("9", p[0].trim(), p[1]) else arrayOf("0")
            }
            "seek_by_with_text" -> {
                val p = data.split('|', limit = 2)
                if (p.size == 2 && p[0].trim().toIntOrNull() != null) arrayOf("10", p[0].trim(), p[1]) else arrayOf("0")
            }
            "seek_by" -> if (data.trim().toIntOrNull() != null) arrayOf("11", data.trim()) else arrayOf("0")
            "seek_to" -> if (data.trim().toIntOrNull() != null) arrayOf("12", data.trim()) else arrayOf("0")
            "toggle_button" -> arrayOf("13", data)
            "software_keyboard" -> arrayOf("14", data)
            "show_seek_text" -> arrayOf("15", data)
            else -> arrayOf("0")
        }
    }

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
    ): IntArray {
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
    ): IntArray {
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
    internal fun evaluateLibraryUpdateFiltersKotlin(flagsBitmask: IntArray, restrictionsMask: Int): IntArray {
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
        val lower = if (sortType == 3) names.map { it.lowercase() } else emptyList()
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

    @VisibleForTesting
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

    @VisibleForTesting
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
    private external fun nativeEngineVersion(): String

    @Keep
    @JvmStatic
    private external fun nativeFuzzyScore(query: String, candidate: String): Float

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
    private external fun nativeTopTagCounts(
        rawTagLists: Array<String>,
        topN: Int,
    ): Array<String>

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
    internal fun fastHash64Kotlin(input: String): Long {
        var hash = FNV_OFFSET_BASIS
        for (byte in input.encodeToByteArray()) {
            hash = hash xor byte.toUByte().toULong()
            hash *= FNV_PRIME
        }
        hash = hash xor (hash shr 33)
        hash *= 0xff51afd7ed558ccduL
        hash = hash xor (hash shr 33)
        hash *= 0xc4ceb9fe1a85ec53uL
        hash = hash xor (hash shr 33)
        return hash.toLong()
    }

    @VisibleForTesting
    internal fun canonicalTitleKotlin(raw: String): String {
        if (raw.isBlank()) return ""
        val stripped = stripBalancedBrackets(raw)
        val normalized = StringBuilder(stripped.length)
        var prevSpace = true

        for (ch in stripped) {
            if (isApostrophe(ch)) continue
            if (ch.isLetterOrDigit()) {
                normalized.append(ch.lowercaseChar())
                prevSpace = false
            } else if (!prevSpace) {
                normalized.append(' ')
                prevSpace = true
            }
        }

        val trimmed = normalized.toString().trim()
        if (trimmed.isEmpty()) return ""

        val tokens = trimmed.split(' ').filter { it.isNotEmpty() }
        val out = ArrayList<String>(tokens.size)
        var i = 0
        while (i < tokens.size) {
            val tok = tokens[i]
            val next = tokens.getOrNull(i + 1)

            if ((tok == "season" || tok == "part" || tok == "cour") &&
                next != null &&
                isNumberOrRoman(next)
            ) {
                i += 2
                continue
            }
            if (isOrdinalToken(tok) && next == "season") {
                i += 2
                continue
            }
            out.add(tok)
            i++
        }
        return out.joinToString(" ")
    }

    @VisibleForTesting
    internal fun fuzzyScoreKotlin(query: String, candidate: String): Float {
        val trimmed = query.trim()
        if (trimmed.isEmpty() || candidate.isBlank()) return 0f

        val trimmedLower = trimmed.lowercase()
        val posTokens = ArrayList<String>()
        val negTokens = ArrayList<String>()

        var tokenStart = -1
        for (idx in 0..trimmed.length) {
            val isSep = idx == trimmed.length || trimmed[idx].isWhitespace() || trimmed[idx] == ','
            if (isSep) {
                if (tokenStart != -1) {
                    val rawTok = trimmed.substring(tokenStart, idx)
                    if (rawTok != "-") {
                        when {
                            rawTok.startsWith("\\-") -> {
                                val rest = rawTok.substring(2)
                                if (rest.isNotEmpty()) {
                                    posTokens.add("-" + rest.lowercase())
                                } else {
                                    posTokens.add("-")
                                }
                            }
                            rawTok.startsWith('-') -> {
                                val rest = rawTok.substring(1)
                                if (rest.isNotEmpty()) {
                                    negTokens.add(rest.lowercase())
                                }
                            }
                            else -> posTokens.add(rawTok.lowercase())
                        }
                    }
                    tokenStart = -1
                }
            } else if (tokenStart == -1) {
                tokenStart = idx
            }
        }

        if (posTokens.isEmpty()) return 0f

        val candLower = candidate.lowercase()
        for (neg in negTokens) {
            if (candLower.contains(neg)) return 0f
        }

        if (negTokens.isEmpty() && candLower.trim() == trimmedLower) {
            return 1f
        }

        val posJoined = posTokens.joinToString(" ")
        val contiguousNeedle = when {
            negTokens.isEmpty() && candLower.contains(trimmedLower) -> trimmedLower
            posJoined.isNotEmpty() && candLower.contains(posJoined) -> posJoined
            else -> null
        }

        if (contiguousNeedle != null) {
            val matchIdx = candLower.indexOf(contiguousNeedle)
            if (matchIdx >= 0) {
                val atStart = matchIdx == 0
                val atWordBoundary = atStart || !candLower[matchIdx - 1].isLetterOrDigit()
                val coverage = (contiguousNeedle.length.toFloat() / candLower.length.coerceAtLeast(1))
                    .coerceIn(0f, 1f)
                val boundaryBonus = when {
                    atStart -> 0.09f
                    atWordBoundary -> 0.06f
                    else -> 0f
                }
                return (0.85f + boundaryBonus + 0.06f * coverage).coerceAtMost(1f)
            }
        }

        val candWords = ArrayList<String>()
        val candCompactBuilder = StringBuilder(candLower.length)
        var wordStart = -1
        for (idx in 0..candLower.length) {
            val ch = if (idx < candLower.length) candLower[idx] else '\u0000'
            if (idx < candLower.length && ch.isLetterOrDigit()) {
                candCompactBuilder.append(ch)
                if (wordStart == -1) wordStart = idx
            } else if (wordStart != -1) {
                candWords.add(candLower.substring(wordStart, idx))
                wordStart = -1
            }
        }

        var totalTokScore = 0f
        var matchedTokens = 0

        for (tok in posTokens) {
            var bestTok = if (candLower.contains(tok)) 0.78f else 0f
            for (word in candWords) {
                if (word == tok) {
                    bestTok = 1f
                    break
                }
                val ratio = (tok.length.toFloat() / word.length.coerceAtLeast(1)).coerceIn(0f, 1f)
                if (word.startsWith(tok)) {
                    bestTok = max(bestTok, 0.86f + 0.10f * ratio)
                    continue
                }
                if (word.contains(tok)) {
                    bestTok = max(bestTok, 0.72f + 0.08f * ratio)
                    continue
                }
                val mapped = mapJaroWinkler(jaroWinkler(tok, word))
                if (mapped > bestTok) {
                    bestTok = mapped
                }
            }
            if (bestTok >= 0.60f) matchedTokens++
            totalTokScore += bestTok
        }

        val tokCount = posTokens.size.toFloat()
        val avgTok = totalTokScore / tokCount
        val coverage = matchedTokens.toFloat() / tokCount
        val multiTokScore = (avgTok * (0.35f + 0.65f * coverage) * 0.94f).coerceIn(0f, 0.94f)

        val posCompact = buildString {
            for (tok in posTokens) {
                for (ch in tok) {
                    if (ch.isLetterOrDigit()) append(ch)
                }
            }
        }
        val candCompact = candCompactBuilder.toString()
        val compactScore = if (posCompact.isNotEmpty() && candCompact.isNotEmpty()) {
            when {
                candCompact == posCompact -> 0.94f
                candCompact.contains(posCompact) -> {
                    val ratio = (posCompact.length.toFloat() / candCompact.length.coerceAtLeast(1))
                        .coerceIn(0f, 1f)
                    0.84f + 0.08f * ratio
                }
                else -> mapJaroWinkler(jaroWinkler(posCompact, candCompact))
            }
        } else {
            0f
        }

        return max(multiTokScore, compactScore).coerceIn(0f, 1f)
    }

    @VisibleForTesting
    internal fun rankIndicesKotlin(
        query: String,
        candidates: List<String>,
        minScore: Float = 0f,
    ): IntArray {
        if (query.isBlank() || candidates.isEmpty()) return IntArray(0)
        val scored = ArrayList<Pair<Int, Float>>()
        for (idx in candidates.indices) {
            val cand = candidates[idx]
            if (cand.isBlank()) continue
            val score = fuzzyScoreKotlin(query, cand)
            if (score > 0f && score >= minScore) {
                scored.add(idx to score)
            }
        }
        scored.sortWith { a, b ->
            val cmp = b.second.compareTo(a.second)
            if (cmp != 0) cmp else a.first.compareTo(b.first)
        }
        return IntArray(scored.size) { scored[it].first }
    }

    private fun mapJaroWinkler(jw: Float): Float {
        return if (jw >= 0.78f) {
            (0.62f + (jw - 0.78f) * (0.24f / 0.22f)).coerceIn(0f, 0.86f)
        } else {
            (jw * (0.60f / 0.78f)).coerceIn(0f, 0.60f)
        }
    }

    private fun jaroWinkler(a: String, b: String): Float {
        val aLen = a.length
        val bLen = b.length
        if (aLen == 0 || bLen == 0) return 0f
        if (a == b) return 1f

        val matchDistance = max(0, max(aLen, bLen) / 2 - 1)
        val aMatched = BooleanArray(aLen)
        val bMatched = BooleanArray(bLen)
        var matches = 0

        for (i in 0 until aLen) {
            val start = max(0, i - matchDistance)
            val end = min(bLen, i + matchDistance + 1)
            for (j in start until end) {
                if (!bMatched[j] && a[i] == b[j]) {
                    aMatched[i] = true
                    bMatched[j] = true
                    matches++
                    break
                }
            }
        }

        if (matches == 0) return 0f

        var transpositions = 0
        var k = 0
        for (i in 0 until aLen) {
            if (!aMatched[i]) continue
            while (!bMatched[k]) k++
            if (a[i] != b[k]) transpositions++
            k++
        }

        val m = matches.toFloat()
        val jaro = (m / aLen + m / bLen + (m - transpositions * 0.5f) / m) / 3f
        if (jaro < 0.7f) return jaro.coerceIn(0f, 1f)

        val prefixLimit = min(4, min(aLen, bLen))
        var prefix = 0
        while (prefix < prefixLimit && a[prefix] == b[prefix]) {
            prefix++
        }
        return (jaro + prefix * 0.1f * (1f - jaro)).coerceIn(0f, 1f)
    }

    private fun isApostrophe(ch: Char): Boolean {
        return ch == '\'' || ch == '\u2019' || ch == '\u02BC' || ch == '`'
    }

    private fun stripBalancedBrackets(input: String): String {
        val skip = BooleanArray(input.length)
        val stack = ArrayList<Pair<Char, Int>>()

        for (idx in input.indices) {
            when (val ch = input[idx]) {
                '[', '(' -> stack.add(ch to idx)
                ']' -> {
                    val pos = stack.indexOfLast { it.first == '[' }
                    if (pos >= 0) {
                        val start = stack[pos].second
                        while (stack.size > pos) stack.removeAt(stack.lastIndex)
                        for (i in start..idx) skip[i] = true
                    }
                }
                ')' -> {
                    val pos = stack.indexOfLast { it.first == '(' }
                    if (pos >= 0) {
                        val start = stack[pos].second
                        while (stack.size > pos) stack.removeAt(stack.lastIndex)
                        for (i in start..idx) skip[i] = true
                    }
                }
            }
        }

        return buildString(input.length) {
            for (idx in input.indices) {
                if (!skip[idx]) append(input[idx])
            }
        }
    }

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
    internal fun extractMediaNumberKotlin(raw: String): Float {
        if (raw.isBlank()) return -1f
        val cleaned = stripBalancedBrackets(raw)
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

    @VisibleForTesting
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
