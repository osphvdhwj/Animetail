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
 * Native Rust backend bridge (`animetail_rust`). Deterministic Kotlin parity helpers remain
 * available to host JVM unit tests; Android application startup requires the native library.
 */
object RustCoreEngine {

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

    @Keep
    @JvmStatic
    internal external fun nativeContinuousProgress(entryNumbers: DoubleArray, seenFlags: IntArray): Double

    @Keep
    @JvmStatic
    internal external fun nativePlanEligibleTrackerIndices(loggedInFlags: IntArray, currentProgress: DoubleArray, targetProgress: Double): IntArray

    @Keep
    @JvmStatic
    internal external fun nativePlanTrackProgressUpdates(entryNumbers: DoubleArray, seenFlags: IntArray, remoteProgress: Double): IntArray

    @Keep
    @JvmStatic
    internal external fun nativeParseTrackerStatus(trackerId: Long, status: Long): Int

    @Keep
    @JvmStatic
    internal external fun nativeNormalizeLocalMediaPlaylistName(name: String): String

    @Keep
    @JvmStatic
    internal external fun nativeRemoveLocalMediaQueueItem(uris: Array<String>, index: Int): Array<String>

    @Keep
    @JvmStatic
    internal external fun nativeMoveLocalMediaQueueItem(uris: Array<String>, from: Int, to: Int): Array<String>

    @Keep
    @JvmStatic
    internal external fun nativeParseEpubMetadata(packageDocumentXml: String): String?

    @Keep
    @JvmStatic
    internal external fun nativeClassifyLocalFormat(
        isDirectory: Boolean,
        extension: String?,
        magicPrefix: ByteArray?,
    ): Int

    internal external fun nativeEngineVersion(): String

    @Keep
    @JvmStatic
    internal external fun nativeFuzzyScore(query: String, candidate: String): Float

    @Keep
    @JvmStatic
    internal external fun nativeBatchFuzzyScores(query: String, candidates: Array<String>): FloatArray

    @Keep
    @JvmStatic
    internal external fun nativeRankIndices(
        query: String,
        candidates: Array<String>,
        minScore: Float,
    ): IntArray

    @Keep
    @JvmStatic
    internal external fun nativeCanonicalTitle(raw: String): String

    @Keep
    @JvmStatic
    internal external fun nativeFastHash64(input: String): Long

    @Keep
    @JvmStatic
    internal external fun nativeExtractMediaNumber(raw: String): Float

    @Keep
    @JvmStatic
    internal external fun nativeNaturalSortIndices(items: Array<String>): IntArray

    @Keep
    @JvmStatic
    internal external fun nativeParseSeasonNumber(animeTitle: String, seasonName: String, existingNumber: Double): Double

    @Keep
    @JvmStatic
    internal external fun nativeBatchParseSeasonNumbers(
        animeTitle: String,
        seasonNames: Array<String>,
        existingNumbers: DoubleArray,
    ): DoubleArray

    @Keep
    @JvmStatic
    internal external fun nativeBatchParseEntryNumbers(
        mediaTitle: String,
        entryNames: Array<String>,
        existingNumbers: DoubleArray,
        isAnime: Boolean,
    ): DoubleArray

    @Keep
    @JvmStatic
    internal external fun nativeRankByGenreAffinity(
        targetGenres: String,
        candidateGenres: Array<String>,
    ): IntArray

    @Keep
    @JvmStatic
    internal external fun nativeClassifyLibraryFormats(values: Array<String>, mediaType: Int): IntArray

    @Keep
    @JvmStatic
    internal external fun nativeTopTagCounts(
        rawTagLists: Array<String>,
        topN: Int,
    ): Array<String>


    @Keep
    @JvmStatic
    internal external fun nativeTopValueCounts(values: Array<String>, topN: Int): Array<String>

    @Keep
    @JvmStatic
    internal external fun nativeScoreHistogram10(
        scores: DoubleArray,
    ): IntArray

    @Keep
    @JvmStatic
    internal external fun nativeClassifyChapterTypes(
        titles: Array<String>,
    ): IntArray

    @Keep
    @JvmStatic
    internal external fun nativePickPreferredTrackIndex(
        trackNames: Array<String>,
        trackLangs: Array<String>,
        prefLangSpecs: Array<String>,
        whitelist: Array<String>,
        blacklist: Array<String>,
    ): Int

    @Keep
    @JvmStatic
    internal external fun nativeClassifyMediaKind(
        title: String,
        genres: String,
        sourceName: String,
        isAnime: Boolean,
    ): Int

    @Keep
    @JvmStatic
    internal external fun nativeMergeTimelineChapters(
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
    internal external fun nativeEvaluatePlaybackTick(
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
    internal external fun nativePlayerCreateSession(episodeId: Long): Long

    @Keep
    @JvmStatic
    internal external fun nativePlayerDestroySession(sessionId: Long): Boolean

    @Keep
    @JvmStatic
    internal external fun nativePlayerStepSleepTimer(sessionId: Long, setSeconds: Int): Int

    @Keep
    @JvmStatic
    internal external fun nativePlayerToggleABLoopSession(sessionId: Long, currentPos: Double): DoubleArray

    @Keep
    @JvmStatic
    internal external fun nativePlayerClearABLoopSession(sessionId: Long)

    @Keep
    @JvmStatic
    internal external fun nativePlayerEvaluateABLoop(pointA: Double, pointB: Double, currentPos: Double): DoubleArray

    @Keep
    @JvmStatic
    internal external fun nativeParseMpvConfOptionNames(conf: String): Array<String>

    @Keep
    @JvmStatic
    internal external fun nativeComputeVideoOutAspect(aspect: Double, rotateDeg: Int): Double

    @Keep
    @JvmStatic
    internal external fun nativeComputeVideoAspectOverride(aspectMode: Int, widthPx: Int, heightPx: Int): DoubleArray

    @Keep
    @JvmStatic
    internal external fun nativeEvaluateHorizontalSeekDrag(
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
    internal external fun nativeEvaluateHoldSpeedDrag(
        startSpeedIdx: Int,
        startX: Float,
        curX: Float,
        speedsLen: Int,
    ): Int

    @Keep
    @JvmStatic
    internal external fun nativeEvaluateVerticalDrag(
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
    internal external fun nativeComputePinchZoomLog2(currentZoomLog2: Double, zoomFactor: Float): Double

    @Keep
    @JvmStatic
    internal external fun nativeEvaluateSeekAccumulation(
        posSec: Float,
        durationSec: Float,
        currentAccum: Int,
        value: Int,
        isAbsolute: Boolean,
    ): IntArray

    @Keep
    @JvmStatic
    internal external fun nativeFindThumbnailTileIndex(sortedTimesMs: LongArray, targetMs: Long): Int

    @Keep
    @JvmStatic
    internal external fun nativeSelectBestHosterVideo(
        hosterIndices: IntArray,
        videoIndices: IntArray,
        preferred: IntArray,
        hasUrl: IntArray,
        states: IntArray,
    ): IntArray

    @Keep
    @JvmStatic
    internal external fun nativeFilterPlaylistIndices(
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
    internal external fun nativeEvaluatePostCompleteDecisions(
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
    internal external fun nativeComputeSkipIntroLength(
        defaultLen: Int,
        animeLen: Int,
        disableSkip: Boolean,
    ): Int

    @Keep
    @JvmStatic
    internal external fun nativeParseLuaInvocation(property: String, value: String): Array<String>

    @Keep
    @JvmStatic
    internal external fun nativeSortBackupEntryIndices(
        backupSourceIds: LongArray,
        backupUrls: Array<String>,
        backupModifiedAt: LongArray,
        localSourceIds: LongArray,
        localUrls: Array<String>,
    ): IntArray

    @Keep
    @JvmStatic
    internal external fun nativeFilterLibraryStringIndices(values: Array<String>, selectedValue: String): IntArray

    @Keep
    @JvmStatic
    internal external fun nativeFilterLibraryValueIndices(values: LongArray, selectedValue: Long): IntArray

    @Keep
    @JvmStatic
    internal external fun nativeFilterLibraryCategoryIndices(
        categoryIds: LongArray,
        selectedCategoryId: Long,
        includedCategoryIds: LongArray,
        excludedCategoryIds: LongArray,
    ): IntArray

    @Keep
    @JvmStatic
    internal external fun nativeFilterLibraryIndices(
        flagsBitmask: IntArray,
        filterModes: IntArray,
        itemTrackMasks: LongArray,
        includedTrackMask: Long,
        excludedTrackMask: Long,
    ): IntArray

    @Keep
    @JvmStatic
    internal external fun nativeSortLibraryIndices(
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
    internal external fun nativeEvaluateLibraryUpdateFilters(
        flagsBitmask: IntArray,
        restrictionsMask: Int,
    ): IntArray

    @Keep
    @JvmStatic
    internal external fun nativeFilterReaderChapterIndices(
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
    internal external fun nativeEvaluateReaderPageTick(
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
    internal external fun nativeAnilistScoreToApi(score: Double, scoreType: String): String

    @Keep
    @JvmStatic
    internal external fun nativeFormatIntegerTrackerScore(score: Double): String

    @Keep
    @JvmStatic
    internal external fun nativeAnilistIndexToScore(index: Int, scoreType: String): Double

    @Keep
    @JvmStatic
    internal external fun nativeAnilistDisplayScore(score: Double, scoreType: String): String?

    @Keep
    @JvmStatic
    internal external fun nativeKitsuIndexToScore(index: Int, ratingType: String): Int

    @Keep
    @JvmStatic
    internal external fun nativeKitsuDisplayScoreIndex(score: Double, ratingType: String): Int

    @Keep
    @JvmStatic
    internal external fun nativeParseLibrarySearchTokens(query: String): Array<String>


    @Keep
    @JvmStatic
    internal external fun nativeFindNextUnseenIndex(seenFlags: IntArray, descending: Boolean): Int

    @Keep
    @JvmStatic
    internal external fun nativeSelectActiveDownloadIndices(
        sourceIds: LongArray,
        statuses: IntArray,
        maxActiveStatus: Int,
        maxSources: Int,
        maxPerSource: Int,
    ): IntArray

    @Keep
    @JvmStatic
    internal external fun nativeComputeShiftSelectionRange(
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
    internal external fun nativeFilterAndSortMediaItems(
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
    internal external fun nativeRemoveDuplicateChapterIndices(
        chapterNumbers: DoubleArray,
        chapterIds: LongArray,
        scanlators: Array<String>,
        currentChapterId: Long,
        currentScanlator: String,
    ): IntArray

    @Keep
    @JvmStatic
    internal external fun nativeFilterAndSortFeedSources(
        sourceIds: LongArray,
        names: Array<String>,
        langs: Array<String>,
        enabledLangs: Array<String>,
        disabledIds: LongArray,
        pinnedIds: LongArray,
    ): IntArray

    @Keep
    @JvmStatic
    internal external fun nativePlanRelatedAnimeGroups(
        groupSizes: IntArray,
        urls: Array<String>,
        currentUrl: String,
        maxPerGroup: Int,
    ): IntArray

    @Keep
    @JvmStatic
    internal external fun nativePlanChapterSync(
        matchSourceUrls: Array<String>,
        retainedSourceUrls: Array<String>,
        dbUrls: Array<String>,
    ): IntArray

    @Keep
    @JvmStatic
    internal external fun nativePlanSeasonSync(
        sourceUrls: Array<String>,
        dbUrls: Array<String>,
    ): IntArray

    @Keep
    @JvmStatic
    internal external fun nativeMergeVersionedKeyPairs(
        localKeys: Array<String>,
        localVersions: LongArray,
        remoteKeys: Array<String>,
        remoteVersions: LongArray,
        strictGt: Boolean,
    ): IntArray

    @Keep
    @JvmStatic
    internal external fun nativeResolveRestoreItemStates(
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
    internal external fun nativeParseAniSkipResponse(jsonBody: String): Array<String>

    @Keep
    @JvmStatic
    internal external fun nativeExtractAnilistMalId(jsonBody: String): Long

    @Keep
    @JvmStatic
    internal external fun nativeEvaluateStartupPlan(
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
    internal external fun nativeEvaluateImageLoaderConfig(
        animatorDurationScale: Float,
        isLowRam: Boolean,
        verboseLogging: Boolean,
    ): IntArray

    @Keep
    @JvmStatic
    internal external fun nativeShouldSpoofChromiumPackageName(
        classNames: Array<String>,
        methodNames: Array<String>,
    ): Boolean

    @Keep
    @JvmStatic
    internal external fun nativeEvaluateLifecycleSyncTrigger(
        isStart: Boolean,
        syncEnabled: Boolean,
        syncOnAppResume: Boolean,
        syncOnAppStart: Boolean,
    ): Boolean

    @Keep
    @JvmStatic
    internal external fun nativeEvaluateSplashKeepOnScreen(
        elapsedMs: Long,
        ready: Boolean,
    ): Boolean

    @Keep
    @JvmStatic
    internal external fun nativeResolveMainIntent(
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
    internal external fun nativeShouldShowChangelog(
        didMigration: Boolean,
        isDebug: Boolean,
    ): Boolean

    @Keep
    @JvmStatic
    internal external fun nativeBuildValidFilename(
        origName: String,
        maxBytes: Int,
        disallowNonAscii: Boolean,
    ): String

    @Keep
    @JvmStatic
    internal external fun nativeGetMediaItemDirName(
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
    internal external fun nativeGetValidMediaDirNames(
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
    internal external fun nativeCleanDeepSearchTitle(title: String): String

    @Keep
    @JvmStatic
    internal external fun nativeBuildDeepSearchQueries(cleanedTitle: String): Array<String>

    @Keep
    @JvmStatic
    internal external fun nativeBatchCanonicalHashes(titles: Array<String>): LongArray

    @Keep
    @JvmStatic
    internal external fun nativeFilterHistoryIndices(headerEpochDays: LongArray, minEpochDay: Long): IntArray


    internal external fun nativeNormalizeLocalMediaPlaylists(encoded: String): String
    internal external fun nativeOrderLocalMediaPlaylistUris(uris: Array<String>): Array<String>

    /** Finds the next unread/unseen item after platform-backed filters have been applied. */
    fun findNextUnseenIndex(seenFlags: IntArray, descending: Boolean): Int = RustLibraryEngine.findNextUnseenIndex(seenFlags, descending)
    @VisibleForTesting
    internal fun findNextUnseenIndexKotlin(seenFlags: IntArray, descending: Boolean): Int = RustLibraryEngine.findNextUnseenIndexKotlin(seenFlags, descending)
    /** Parses Anime library query tokens in Rust; returns positive UTF-16 length and exclusions. */
    fun parseLibrarySearchTokens(query: String): Pair<Int, List<String>> = RustLibraryEngine.parseLibrarySearchTokens(query)
    @VisibleForTesting
    internal fun parseLibrarySearchTokensKotlin(query: String): Pair<Int, List<String>> = RustLibraryEngine.parseLibrarySearchTokensKotlin(query)
    fun engineVersion(): String = RustLibraryEngine.engineVersion()
    fun fuzzyScore(query: String, candidate: String): Float = RustLibraryEngine.fuzzyScore(query, candidate)
    fun batchFuzzyScores(query: String, candidates: Array<String>): FloatArray = RustLibraryEngine.batchFuzzyScores(query, candidates)
    fun rankIndices(
        query: String,
        candidates: List<String>,
        minScore: Float = 0f,
    ): IntArray = RustLibraryEngine.rankIndices(query, candidates, minScore)
    fun rankIndices(
        query: String,
        candidates: Array<String>,
        minScore: Float = 0f,
    ): IntArray = RustLibraryEngine.rankIndices(query, candidates, minScore)
    fun canonicalTitle(raw: String): String = RustLibraryEngine.canonicalTitle(raw)
    @VisibleForTesting
    internal fun rankByGenreAffinityKotlin(
        targetGenres: String,
        candidateGenres: List<String>,
    ): IntArray = RustTrackerEngine.rankByGenreAffinityKotlin(targetGenres, candidateGenres)
    @VisibleForTesting
    internal fun topTagCountsKotlin(rawTagLists: List<String>, topN: Int): List<Pair<String, Int>> = RustLibraryEngine.topTagCountsKotlin(rawTagLists, topN)
    @VisibleForTesting
    internal fun scoreHistogram10Kotlin(scores: DoubleArray): IntArray = RustLibraryEngine.scoreHistogram10Kotlin(scores)
    /**
     * Returns a non-blank canonical key for cross-tracker / cross-source title matching,
     * falling back to trimmed lowercase when [canonicalTitle] strips all tokens.
     */
    fun canonicalMatchKey(raw: String): String = RustMediaEngine.canonicalMatchKey(raw)
    fun fastHash64(input: String): Long = RustMediaEngine.fastHash64(input)
    fun extractMediaNumber(raw: String): Float = RustMediaEngine.extractMediaNumber(raw)
    fun naturalSortIndices(items: List<String>): IntArray = RustLibraryEngine.naturalSortIndices(items)
    /**
     * Sorts [items] using Rust natural alphanumeric order on [titleSelector], breaking ties
     * by [secondaryNumberSelector] (e.g. episode or chapter number).
     */
    fun <T> naturalSortedBy(
        items: List<T>,
        titleSelector: (T) -> String,
        secondaryNumberSelector: (T) -> Double = { 0.0 },
    ): List<T> = RustLibraryEngine.naturalSortedBy(items, titleSelector, secondaryNumberSelector)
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
    ): List<T> = RustLibraryEngine.dedupeAndRankRemoteResults(query, items, remoteIdSelector, titleSelector)
    /** Batch-parses episode or chapter numbers in one Rust JNI call. */
    fun batchParseEntryNumbers(
        mediaTitle: String,
        entryNames: List<String>,
        existingNumbers: DoubleArray,
        isAnime: Boolean,
    ): DoubleArray = RustLibraryEngine.batchParseEntryNumbers(mediaTitle, entryNames, existingNumbers, isAnime)

    /** Parses a season number through Rust. */
    fun parseSeasonNumber(animeTitle: String, seasonName: String, seasonNumber: Double? = null): Double = RustLibraryEngine.parseSeasonNumber(animeTitle, seasonName, seasonNumber)
    @VisibleForTesting
    internal fun parseSeasonNumberKotlin(animeTitle: String, seasonName: String, seasonNumber: Double? = null): Double = RustLibraryEngine.parseSeasonNumberKotlin(animeTitle, seasonName, seasonNumber)
    @VisibleForTesting
    internal fun batchParseEntryNumbersKotlin(
        mediaTitle: String,
        entryNames: List<String>,
        existingNumbers: DoubleArray,
        isAnime: Boolean,
    ): DoubleArray = RustLibraryEngine.batchParseEntryNumbersKotlin(mediaTitle, entryNames, existingNumbers, isAnime)

    /** Batch-parses season numbers in one Rust JNI call. */
    fun batchParseSeasonNumbers(
        animeTitle: String,
        seasonNames: List<String>,
        existingNumbers: DoubleArray,
    ): DoubleArray = RustLibraryEngine.batchParseSeasonNumbers(animeTitle, seasonNames, existingNumbers)
    @VisibleForTesting
    internal fun batchParseSeasonNumbersKotlin(
        animeTitle: String,
        seasonNames: List<String>,
        existingNumbers: DoubleArray,
    ): DoubleArray = RustLibraryEngine.batchParseSeasonNumbersKotlin(animeTitle, seasonNames, existingNumbers)
    /**
     * Ranks [items] by normalized genre affinity against [targetGenres] (comma-separated)
     * using Rust Ochiai + overlap scoring.
     */
    fun <T> rankByGenreAffinity(
        targetGenres: String,
        items: List<T>,
        genreSelector: (T) -> String,
    ): List<T> = RustTrackerEngine.rankByGenreAffinity(targetGenres, items, genreSelector)

    /**
     * Aggregates comma/slash-delimited tags across the library in Rust and returns the top [topN]
     * `(label, count)` pairs sorted descending by frequency.
     */
    fun classifyLibraryFormats(values: Array<String>, isAnime: Boolean): IntArray = RustLibraryEngine.classifyLibraryFormats(values, isAnime)
    @VisibleForTesting
    internal fun classifyLibraryFormatKotlin(value: String, isAnime: Boolean): Int = RustLibraryEngine.classifyLibraryFormatKotlin(value, isAnime)
    fun topTagCounts(rawTagLists: List<String>, topN: Int): List<Pair<String, Int>> = RustLibraryEngine.topTagCounts(rawTagLists, topN)
    /** Counts exact author/studio values without splitting genre delimiters. */
    fun topValueCounts(values: List<String>, topN: Int): List<Pair<String, Int>> = RustLibraryEngine.topValueCounts(values, topN)
    fun scoreHistogram10(scores: DoubleArray): Map<Int, Int> = RustLibraryEngine.scoreHistogram10(scores)
    fun classifyChapterTypes(titles: List<String>): IntArray = RustLibraryEngine.classifyChapterTypes(titles)
    @VisibleForTesting
    internal fun classifyChapterTypesKotlin(titles: List<String>): IntArray = RustLibraryEngine.classifyChapterTypesKotlin(titles)
    @VisibleForTesting
    internal fun pickPreferredTrackIndexKotlin(
        trackNames: List<String>,
        trackLangs: List<String>,
        prefLangSpecs: List<String>,
        whitelist: List<String>,
        blacklist: List<String>,
    ): Int = RustMediaEngine.pickPreferredTrackIndexKotlin(trackNames, trackLangs, prefLangSpecs, whitelist, blacklist)
    @VisibleForTesting
    internal fun classifyMediaKindKotlin(
        title: String,
        genres: String,
        sourceName: String,
        isAnime: Boolean,
    ): Int = RustMediaEngine.classifyMediaKindKotlin(title, genres, sourceName, isAnime)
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
    ): Int = RustMediaEngine.pickPreferredTrackIndex(trackNames, trackLangs, prefLangSpecs, whitelist, blacklist)



    /**
     * Classifies media into ordinal type codes via Rust:
     * `0` ANIME, `1` MOVIES, `2` SERIES, `3` MANGA, `4` MANHWA, `5` MANHUA, `6` WEBTOON, `7` NOVEL.
     */
    fun classifyMediaKind(
        title: String,
        genres: String,
        sourceName: String = "",
        isAnime: Boolean,
    ): Int = RustMediaEngine.classifyMediaKind(title, genres, sourceName, isAnime)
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
    ): List<MergedChapterSpec> = RustPlayerEngine.mergeTimelineChapters(playerNames, playerStarts, playerTypes, playerIndices, stampNames, stampStarts, stampEnds, stampTypes, durationSec)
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
    ): PlaybackTickResult = RustPlayerEngine.evaluatePlaybackTick(positionSec, durationSec, chapterStarts, chapterTypes, introSkipEnabled, autoSkip, netflixStyle, waitingSkipIntro, defaultWaitingTime, watchedProgressThreshold)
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
    ): List<MergedChapterSpec> = RustPlayerEngine.mergeTimelineChaptersKotlin(playerNames, playerStarts, playerTypes, playerIndices, stampNames, stampStarts, stampEnds, stampTypes, durationSec)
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
    ): IntArray = RustPlayerEngine.evaluatePlaybackTickKotlin(positionSec, durationSec, chapterStarts, chapterTypes, introSkipEnabled, autoSkip, netflixStyle, waitingSkipIntro, defaultWaitingTime, watchedProgressThreshold)
    fun createPlayerSession(episodeId: Long): Long = RustPlayerEngine.createPlayerSession(episodeId)
    fun destroyPlayerSession(sessionId: Long): Boolean = RustPlayerEngine.destroyPlayerSession(sessionId)
    fun stepPlayerSleepTimer(sessionId: Long, setSeconds: Int): Int = RustPlayerEngine.stepPlayerSleepTimer(sessionId, setSeconds)
    fun toggleABLoopSession(sessionId: Long, currentPos: Double): AbLoopDecision? = RustPlayerEngine.toggleABLoopSession(sessionId, currentPos)
    fun clearABLoopSession(sessionId: Long) = RustPlayerEngine.clearABLoopSession(sessionId)
    fun evaluateABLoopToggle(pointA: Double?, pointB: Double?, currentPos: Double): AbLoopDecision = RustPlayerEngine.evaluateABLoopToggle(pointA, pointB, currentPos)
    @VisibleForTesting
    internal fun evaluateABLoopToggleKotlin(pointA: Double, pointB: Double, currentPos: Double): DoubleArray = RustPlayerEngine.evaluateABLoopToggleKotlin(pointA, pointB, currentPos)
    fun parseMpvConfOptionNames(conf: String): Set<String> = RustPlayerEngine.parseMpvConfOptionNames(conf)
    @VisibleForTesting
    internal fun parseMpvConfOptionNamesKotlin(conf: String): Array<String> = RustPlayerEngine.parseMpvConfOptionNamesKotlin(conf)
    fun computeVideoOutAspect(aspect: Double, rotateDeg: Int): Double = RustPlayerEngine.computeVideoOutAspect(aspect, rotateDeg)
    @VisibleForTesting
    internal fun computeVideoOutAspectKotlin(aspect: Double, rotateDeg: Int): Double = RustPlayerEngine.computeVideoOutAspectKotlin(aspect, rotateDeg)
    fun computeVideoAspectOverride(aspectMode: Int, widthPx: Int, heightPx: Int): AspectOverrideResult = RustPlayerEngine.computeVideoAspectOverride(aspectMode, widthPx, heightPx)
    @VisibleForTesting
    internal fun computeVideoAspectOverrideKotlin(aspectMode: Int, widthPx: Int, heightPx: Int): DoubleArray = RustPlayerEngine.computeVideoAspectOverrideKotlin(aspectMode, widthPx, heightPx)
    fun evaluateHorizontalSeekDrag(
        startPosSec: Int,
        currentPosSec: Float,
        durationSec: Float,
        startX: Float,
        curX: Float,
        dragAmount: Float,
        sensPercent: Int,
    ): HorizontalSeekResult = RustPlayerEngine.evaluateHorizontalSeekDrag(startPosSec, currentPosSec, durationSec, startX, curX, dragAmount, sensPercent)
    @VisibleForTesting
    internal fun evaluateHorizontalSeekDragKotlin(
        startPosSec: Int,
        currentPosSec: Float,
        durationSec: Float,
        startX: Float,
        curX: Float,
        dragAmount: Float,
        sensPercent: Int,
    ): IntArray = RustPlayerEngine.evaluateHorizontalSeekDragKotlin(startPosSec, currentPosSec, durationSec, startX, curX, dragAmount, sensPercent)
    fun evaluateHoldSpeedDrag(startSpeedIdx: Int, startX: Float, curX: Float, speedsLen: Int): Int = RustPlayerEngine.evaluateHoldSpeedDrag(startSpeedIdx, startX, curX, speedsLen)
    @VisibleForTesting
    internal fun evaluateHoldSpeedDragKotlin(startSpeedIdx: Int, startX: Float, curX: Float, speedsLen: Int): Int = RustPlayerEngine.evaluateHoldSpeedDragKotlin(startSpeedIdx, startX, curX, speedsLen)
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
    ): VerticalDragResult = RustPlayerEngine.evaluateVerticalDrag(isBrightness, origBrightness, origVol, origMpvVol, curVol, curMpvVol, maxVol, boostCap, startY, mpvStartY, curY, deltaY, sensPercent)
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
    ): FloatArray = RustPlayerEngine.evaluateVerticalDragKotlin(isBrightness, origBrightness, origVol, origMpvVol, curVol, curMpvVol, maxVol, boostCap, startY, mpvStartY, curY, deltaY, sensPercent)
    fun computePinchZoomLog2(currentZoomLog2: Double, zoomFactor: Float): Double = RustPlayerEngine.computePinchZoomLog2(currentZoomLog2, zoomFactor)
    @VisibleForTesting
    internal fun computePinchZoomLog2Kotlin(currentZoomLog2: Double, zoomFactor: Float): Double = RustPlayerEngine.computePinchZoomLog2Kotlin(currentZoomLog2, zoomFactor)
    fun evaluateSeekAccumulation(
        posSec: Float,
        durationSec: Float,
        currentAccum: Int,
        value: Int,
        isAbsolute: Boolean,
    ): SeekAccumResult = RustPlayerEngine.evaluateSeekAccumulation(posSec, durationSec, currentAccum, value, isAbsolute)
    @VisibleForTesting
    internal fun evaluateSeekAccumulationKotlin(
        posSec: Float,
        durationSec: Float,
        currentAccum: Int,
        value: Int,
        isAbsolute: Boolean,
    ): IntArray = RustPlayerEngine.evaluateSeekAccumulationKotlin(posSec, durationSec, currentAccum, value, isAbsolute)
    fun findThumbnailTileIndex(sortedTimesMs: LongArray, targetMs: Long): Int = RustPlayerEngine.findThumbnailTileIndex(sortedTimesMs, targetMs)
    @VisibleForTesting
    internal fun findThumbnailTileIndexKotlin(sortedTimesMs: LongArray, targetMs: Long): Int = RustPlayerEngine.findThumbnailTileIndexKotlin(sortedTimesMs, targetMs)
    fun selectBestHosterVideo(
        hosterIndices: IntArray,
        videoIndices: IntArray,
        preferred: IntArray,
        hasUrl: IntArray,
        states: IntArray,
    ): Pair<Int, Int> = RustPlayerEngine.selectBestHosterVideo(hosterIndices, videoIndices, preferred, hasUrl, states)
    @VisibleForTesting
    internal fun selectBestHosterVideoKotlin(
        hosterIndices: IntArray,
        videoIndices: IntArray,
        preferred: IntArray,
        hasUrl: IntArray,
        states: IntArray,
    ): IntArray = RustPlayerEngine.selectBestHosterVideoKotlin(hosterIndices, videoIndices, preferred, hasUrl, states)
    fun filterPlaylistIndices(
        episodeIds: LongArray,
        flagsBitmask: IntArray,
        selectedEpisodeId: Long,
        unseenMode: Int,
        downloadedMode: Int,
        bookmarkedMode: Int,
        fillermarkedMode: Int,
    ): IntArray = RustPlayerEngine.filterPlaylistIndices(episodeIds, flagsBitmask, selectedEpisodeId, unseenMode, downloadedMode, bookmarkedMode, fillermarkedMode)
    @VisibleForTesting
    internal fun filterPlaylistIndicesKotlin(
        episodeIds: LongArray,
        flagsBitmask: IntArray,
        selectedEpisodeId: Long,
        unseenMode: Int,
        downloadedMode: Int,
        bookmarkedMode: Int,
        fillermarkedMode: Int,
    ): IntArray = RustPlayerEngine.filterPlaylistIndicesKotlin(episodeIds, flagsBitmask, selectedEpisodeId, unseenMode, downloadedMode, bookmarkedMode, fillermarkedMode)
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
    ): PostCompleteDecision = RustPlayerEngine.evaluatePostCompleteDecisions(currentEpIdx, playlistLen, removeAfterSeenSlots, downloadAheadAmount, incognito, hasTrackers, autoUpdateTrack, markDupEnabled, isNetworkStream)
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
    ): IntArray = RustPlayerEngine.evaluatePostCompleteDecisionsKotlin(currentEpIdx, playlistLen, removeAfterSeenSlots, downloadAheadAmount, incognito, hasTrackers, autoUpdateTrack, markDupEnabled, isNetworkStream)
    fun computeSkipIntroLength(defaultLen: Int, animeLen: Int, disableSkip: Boolean): Int = RustPlayerEngine.computeSkipIntroLength(defaultLen, animeLen, disableSkip)
    @VisibleForTesting
    internal fun computeSkipIntroLengthKotlin(defaultLen: Int, animeLen: Int, disableSkip: Boolean): Int = RustPlayerEngine.computeSkipIntroLengthKotlin(defaultLen, animeLen, disableSkip)
    fun parseLuaInvocation(property: String, value: String): LuaInvocationCommand = RustLibraryEngine.parseLuaInvocation(property, value)
    @VisibleForTesting
    internal fun parseLuaInvocationKotlin(property: String, value: String): Array<String> = RustLibraryEngine.parseLuaInvocationKotlin(property, value)
    fun filterLibraryIndices(
        flagsBitmask: IntArray,
        filterModes: IntArray,
        itemTrackMasks: LongArray,
        includedTrackMask: Long,
        excludedTrackMask: Long,
    ): IntArray = RustLibraryEngine.filterLibraryIndices(flagsBitmask, filterModes, itemTrackMasks, includedTrackMask, excludedTrackMask)
    @VisibleForTesting
    internal fun filterLibraryIndicesKotlin(
        flagsBitmask: IntArray,
        filterModes: IntArray,
        itemTrackMasks: LongArray,
        includedTrackMask: Long,
        excludedTrackMask: Long,
    ): IntArray = RustLibraryEngine.filterLibraryIndicesKotlin(flagsBitmask, filterModes, itemTrackMasks, includedTrackMask, excludedTrackMask)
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
    ): IntArray = RustLibraryEngine.sortLibraryIndices(titles, lastViewed, lastUpdate, unviewedCount, totalCount, latestUpload, fetchedAt, dateAdded, trackerScore, airingAt, sortType, ascending)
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
    ): IntArray = RustLibraryEngine.sortLibraryIndicesKotlin(titles, lastViewed, lastUpdate, unviewedCount, totalCount, latestUpload, fetchedAt, dateAdded, trackerScore, airingAt, sortType, ascending)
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
    ): IntArray = RustSyncEngine.sortBackupEntryIndices(backupSourceIds, backupUrls, backupModifiedAt, localSourceIds, localUrls)
    @VisibleForTesting
    internal fun sortBackupEntryIndicesKotlin(
        backupSourceIds: LongArray,
        backupUrls: Array<String>,
        backupModifiedAt: LongArray,
        localSourceIds: LongArray,
        localUrls: Array<String>,
    ): IntArray = RustSyncEngine.sortBackupEntryIndicesKotlin(backupSourceIds, backupUrls, backupModifiedAt, localSourceIds, localUrls)
    fun filterLibraryCategoryIndices(
        categoryIds: LongArray,
        selectedCategoryId: Long,
        includedCategoryIds: LongArray,
        excludedCategoryIds: LongArray,
    ): IntArray = RustLibraryEngine.filterLibraryCategoryIndices(categoryIds, selectedCategoryId, includedCategoryIds, excludedCategoryIds)
    @VisibleForTesting
    internal fun filterLibraryCategoryIndicesKotlin(
        categoryIds: LongArray,
        selectedCategoryId: Long,
        includedCategoryIds: LongArray,
        excludedCategoryIds: LongArray,
    ): IntArray = RustLibraryEngine.filterLibraryCategoryIndicesKotlin(categoryIds, selectedCategoryId, includedCategoryIds, excludedCategoryIds)
    fun filterLibraryValueIndices(values: LongArray, selectedValue: Long): IntArray = RustLibraryEngine.filterLibraryValueIndices(values, selectedValue)
    @VisibleForTesting
    internal fun filterLibraryValueIndicesKotlin(values: LongArray, selectedValue: Long): IntArray = RustLibraryEngine.filterLibraryValueIndicesKotlin(values, selectedValue)
    /** Returns the last contiguous seen/read number from ascending recognized entries. */
    fun continuousProgress(entryNumbers: DoubleArray, seenFlags: IntArray): Double = RustLibraryEngine.continuousProgress(entryNumbers, seenFlags)
    @VisibleForTesting
    internal fun continuousProgressKotlin(entryNumbers: DoubleArray, seenFlags: IntArray): Double = RustLibraryEngine.continuousProgressKotlin(entryNumbers, seenFlags)
    /** Selects logged-in tracker rows whose progress is behind the requested entry. */
    fun planEligibleTrackerIndices(loggedInFlags: IntArray, currentProgress: DoubleArray, targetProgress: Double): IntArray = RustTrackerEngine.planEligibleTrackerIndices(loggedInFlags, currentProgress, targetProgress)
    @VisibleForTesting
    internal fun planEligibleTrackerIndicesKotlin(loggedInFlags: IntArray, currentProgress: DoubleArray, targetProgress: Double): IntArray = RustTrackerEngine.planEligibleTrackerIndicesKotlin(loggedInFlags, currentProgress, targetProgress)
    /** Plans local entries to mark seen/read from remote tracker progress. */
    fun planTrackProgressUpdateIndices(entryNumbers: DoubleArray, seenFlags: IntArray, remoteProgress: Double): IntArray = RustTrackerEngine.planTrackProgressUpdateIndices(entryNumbers, seenFlags, remoteProgress)
    @VisibleForTesting
    internal fun planTrackProgressUpdateIndicesKotlin(entryNumbers: DoubleArray, seenFlags: IntArray, remoteProgress: Double): IntArray = RustTrackerEngine.planTrackProgressUpdateIndicesKotlin(entryNumbers, seenFlags, remoteProgress)
    /** Converts AniList's stored score to the selected API scale using Rust. */
    fun anilistScoreToApi(score: Double, scoreType: String): String = RustTrackerEngine.anilistScoreToApi(score, scoreType)

    /** Converts Kitsu's selected rating index to its native 2-20 score. */
    fun kitsuIndexToScore(index: Int, ratingType: String): Int = RustLibraryEngine.kitsuIndexToScore(index, ratingType)
    /** Returns the Kitsu score-list index after rounding a stored score down to its scale. */
    fun kitsuDisplayScoreIndex(score: Double, ratingType: String): Int = RustLibraryEngine.kitsuDisplayScoreIndex(score, ratingType)

    fun anilistIndexToScore(index: Int, scoreType: String): Double = RustTrackerEngine.anilistIndexToScore(index, scoreType)
    fun anilistDisplayScore(score: Double, scoreType: String): String? = RustTrackerEngine.anilistDisplayScore(score, scoreType)
    @VisibleForTesting
    internal fun anilistDisplayScoreKotlin(score: Double, scoreType: String): String = RustTrackerEngine.anilistDisplayScoreKotlin(score, scoreType)
    fun formatIntegerTrackerScore(score: Double): String = RustTrackerEngine.formatIntegerTrackerScore(score)
    /** Maps a remote tracker status to the shared TrackStatus enum ordinal, or -1. */
    fun parseTrackerStatus(trackerId: Long, status: Long): Int = RustTrackerEngine.parseTrackerStatus(trackerId, status)
    @VisibleForTesting
    internal fun parseTrackerStatusKotlin(trackerId: Long, status: Long): Int = RustTrackerEngine.parseTrackerStatusKotlin(trackerId, status)
    fun filterLibraryStringIndices(values: List<String>, selectedValue: String): IntArray = RustLibraryEngine.filterLibraryStringIndices(values, selectedValue)
    @VisibleForTesting
    internal fun filterLibraryStringIndicesKotlin(values: List<String>, selectedValue: String): IntArray = RustLibraryEngine.filterLibraryStringIndicesKotlin(values, selectedValue)
    fun evaluateLibraryUpdateFilters(flagsBitmask: IntArray, restrictionsMask: Int): IntArray = RustLibraryEngine.evaluateLibraryUpdateFilters(flagsBitmask, restrictionsMask)
    @VisibleForTesting
    internal fun evaluateLibraryUpdateFiltersKotlin(flagsBitmask: IntArray, restrictionsMask: Int): IntArray = RustLibraryEngine.evaluateLibraryUpdateFiltersKotlin(flagsBitmask, restrictionsMask)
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
    ): IntArray = RustLibraryEngine.filterReaderChapterIndices(chapterIds, flagsBitmask, selectedChapterId, skipRead, skipFiltered, downloadedOnly, unreadMode, downloadedMode, bookmarkedMode)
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
    ): IntArray = RustLibraryEngine.filterReaderChapterIndicesKotlin(chapterIds, flagsBitmask, selectedChapterId, skipRead, skipFiltered, downloadedOnly, unreadMode, downloadedMode, bookmarkedMode)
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
    ): ReaderPageTickDecision = RustLibraryEngine.evaluateReaderPageTick(pageIndex, pageNumber, totalPages, pageHasError, incognito, removeAfterReadSlots, downloadAheadAmount, currentChapIdx, totalChapters, isDownloadedLoader, markDupEnabled)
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
    ): IntArray = RustLibraryEngine.evaluateReaderPageTickKotlin(pageIndex, pageNumber, totalPages, pageHasError, incognito, removeAfterReadSlots, downloadAheadAmount, currentChapIdx, totalChapters, isDownloadedLoader, markDupEnabled)
    fun selectActiveDownloadIndices(
        sourceIds: LongArray,
        statuses: IntArray,
        maxActiveStatus: Int,
        maxSources: Int,
        maxPerSource: Int,
    ): IntArray = RustLibraryEngine.selectActiveDownloadIndices(sourceIds, statuses, maxActiveStatus, maxSources, maxPerSource)
    @VisibleForTesting
    internal fun selectActiveDownloadIndicesKotlin(
        sourceIds: LongArray,
        statuses: IntArray,
        maxActiveStatus: Int,
        maxSources: Int,
        maxPerSource: Int,
    ): IntArray = RustLibraryEngine.selectActiveDownloadIndicesKotlin(sourceIds, statuses, maxActiveStatus, maxSources, maxPerSource)
    fun computeShiftSelectionRange(
        itemIds: LongArray,
        selectedIds: LongArray,
        selectedIndex: Int,
        selected: Boolean,
        fromLongPress: Boolean,
        startPos: Int,
        endPos: Int,
    ): ShiftSelectionResult = RustLibraryEngine.computeShiftSelectionRange(itemIds, selectedIds, selectedIndex, selected, fromLongPress, startPos, endPos)
    @VisibleForTesting
    internal fun computeShiftSelectionRangeKotlin(
        itemIds: LongArray,
        selectedIds: LongArray,
        selectedIndex: Int,
        selected: Boolean,
        fromLongPress: Boolean,
        startPos: Int,
        endPos: Int,
    ): LongArray = RustLibraryEngine.computeShiftSelectionRangeKotlin(itemIds, selectedIds, selectedIndex, selected, fromLongPress, startPos, endPos)
    fun filterAndSortMediaItems(
        flagsBitmask: IntArray,
        filterModes: IntArray,
        sortType: Int,
        sortDescending: Boolean,
        sourceOrders: LongArray,
        numbers: DoubleArray,
        uploadDates: LongArray,
        names: List<String>,
    ): IntArray = RustMediaEngine.filterAndSortMediaItems(flagsBitmask, filterModes, sortType, sortDescending, sourceOrders, numbers, uploadDates, names)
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
    ): IntArray = RustMediaEngine.filterAndSortMediaItemsKotlin(flagsBitmask, filterModes, sortType, sortDescending, sourceOrders, numbers, uploadDates, names)
    fun removeDuplicateChapterIndices(
        chapterNumbers: DoubleArray,
        chapterIds: LongArray,
        scanlators: List<String>,
        currentChapterId: Long,
        currentScanlator: String,
    ): IntArray = RustLibraryEngine.removeDuplicateChapterIndices(chapterNumbers, chapterIds, scanlators, currentChapterId, currentScanlator)
    @VisibleForTesting
    internal fun removeDuplicateChapterIndicesKotlin(
        chapterNumbers: DoubleArray,
        chapterIds: LongArray,
        scanlators: List<String>,
        currentChapterId: Long,
        currentScanlator: String,
    ): IntArray = RustLibraryEngine.removeDuplicateChapterIndicesKotlin(chapterNumbers, chapterIds, scanlators, currentChapterId, currentScanlator)
    fun filterAndSortFeedSources(
        sourceIds: LongArray,
        names: List<String>,
        langs: List<String>,
        enabledLangs: Set<String>,
        disabledIds: Set<Long>,
        pinnedIds: Set<Long>,
    ): IntArray = RustLibraryEngine.filterAndSortFeedSources(sourceIds, names, langs, enabledLangs, disabledIds, pinnedIds)
    @VisibleForTesting
    internal fun filterAndSortFeedSourcesKotlin(
        sourceIds: LongArray,
        names: List<String>,
        langs: List<String>,
        enabledLangs: Set<String>,
        disabledIds: Set<Long>,
        pinnedIds: Set<Long>,
    ): IntArray = RustLibraryEngine.filterAndSortFeedSourcesKotlin(sourceIds, names, langs, enabledLangs, disabledIds, pinnedIds)
    /**
     * Returns source-to-database indices followed by a removal flag for each DB row.
     * Native work is pure planning; repository and download side effects remain in Kotlin.
     */
    fun planChapterSync(
        matchSourceUrls: List<String>,
        retainedSourceUrls: List<String>,
        dbUrls: List<String>,
    ): IntArray = RustSyncEngine.planChapterSync(matchSourceUrls, retainedSourceUrls, dbUrls)
    @VisibleForTesting
    internal fun planChapterSyncKotlin(
        matchSourceUrls: List<String>,
        retainedSourceUrls: List<String>,
        dbUrls: List<String>,
    ): IntArray = RustSyncEngine.planChapterSyncKotlin(matchSourceUrls, retainedSourceUrls, dbUrls)
    /**
     * Returns source-to-database season indices followed by a removal flag for each DB row.
     * Database and source operations remain owned by the Kotlin domain layer.
     */
    fun planSeasonSync(sourceUrls: List<String>, dbUrls: List<String>): IntArray = RustSyncEngine.planSeasonSync(sourceUrls, dbUrls)
    @VisibleForTesting
    internal fun planSeasonSyncKotlin(sourceUrls: List<String>, dbUrls: List<String>): IntArray = RustSyncEngine.planSeasonSyncKotlin(sourceUrls, dbUrls)
    fun planRelatedAnimeGroups(
        groupSizes: IntArray,
        urls: List<String>,
        currentUrl: String,
        maxPerGroup: Int,
    ): IntArray = RustLibraryEngine.planRelatedAnimeGroups(groupSizes, urls, currentUrl, maxPerGroup)
    @VisibleForTesting
    internal fun planRelatedAnimeGroupsKotlin(
        groupSizes: IntArray,
        urls: List<String>,
        currentUrl: String,
        maxPerGroup: Int,
    ): IntArray = RustLibraryEngine.planRelatedAnimeGroupsKotlin(groupSizes, urls, currentUrl, maxPerGroup)
    fun mergeVersionedKeyPairs(
        localKeys: List<String>,
        localVersions: LongArray,
        remoteKeys: List<String>,
        remoteVersions: LongArray,
        strictGt: Boolean = false,
    ): List<VersionMergeDecision> = RustLibraryEngine.mergeVersionedKeyPairs(localKeys, localVersions, remoteKeys, remoteVersions, strictGt)
    @VisibleForTesting
    internal fun mergeVersionedKeyPairsKotlin(
        localKeys: List<String>,
        localVersions: LongArray,
        remoteKeys: List<String>,
        remoteVersions: LongArray,
        strictGt: Boolean,
    ): IntArray = RustLibraryEngine.mergeVersionedKeyPairsKotlin(localKeys, localVersions, remoteKeys, remoteVersions, strictGt)
    fun resolveRestoreItemStates(
        localUrls: List<String>,
        localFlags: IntArray,
        localCompHashes: LongArray,
        remoteUrls: List<String>,
        remoteFlags: IntArray,
        remoteCompHashes: LongArray,
        isSync: Boolean,
    ): List<RestoreMergeDecision> = RustSyncEngine.resolveRestoreItemStates(localUrls, localFlags, localCompHashes, remoteUrls, remoteFlags, remoteCompHashes, isSync)
    @VisibleForTesting
    internal fun resolveRestoreItemStatesKotlin(
        localUrls: List<String>,
        localFlags: IntArray,
        localCompHashes: LongArray,
        remoteUrls: List<String>,
        remoteFlags: IntArray,
        remoteCompHashes: LongArray,
        isSync: Boolean,
    ): IntArray = RustSyncEngine.resolveRestoreItemStatesKotlin(localUrls, localFlags, localCompHashes, remoteUrls, remoteFlags, remoteCompHashes, isSync)
    fun parseAniSkipResponse(jsonBody: String): List<ParsedAniSkipStamp> = RustTrackerEngine.parseAniSkipResponse(jsonBody)
    @VisibleForTesting
    internal fun parseAniSkipResponseKotlin(jsonBody: String): Array<String> = RustTrackerEngine.parseAniSkipResponseKotlin(jsonBody)
    fun extractAnilistMalId(jsonBody: String): Long = RustTrackerEngine.extractAnilistMalId(jsonBody)
    @VisibleForTesting
    internal fun extractAnilistMalIdKotlin(jsonBody: String): Long = RustTrackerEngine.extractAnilistMalIdKotlin(jsonBody)
    fun evaluateStartupPlan(
        sdkInt: Int,
        packageName: String,
        processName: String,
        isDebugBuild: Boolean,
        verboseLogging: Boolean,
        syncEnabled: Boolean,
        syncOnAppStart: Boolean,
    ): StartupPlan = RustSyncEngine.evaluateStartupPlan(sdkInt, packageName, processName, isDebugBuild, verboseLogging, syncEnabled, syncOnAppStart)
    @VisibleForTesting
    internal fun evaluateStartupPlanKotlin(
        sdkInt: Int,
        packageName: String,
        processName: String,
        isDebugBuild: Boolean,
        verboseLogging: Boolean,
        syncEnabled: Boolean,
        syncOnAppStart: Boolean,
    ): IntArray = RustSyncEngine.evaluateStartupPlanKotlin(sdkInt, packageName, processName, isDebugBuild, verboseLogging, syncEnabled, syncOnAppStart)
    fun evaluateImageLoaderConfig(
        animatorDurationScale: Float,
        isLowRam: Boolean,
        verboseLogging: Boolean,
    ): ImageLoaderStartupConfig = RustMediaEngine.evaluateImageLoaderConfig(animatorDurationScale, isLowRam, verboseLogging)
    @VisibleForTesting
    internal fun evaluateImageLoaderConfigKotlin(
        animatorDurationScale: Float,
        isLowRam: Boolean,
        verboseLogging: Boolean,
    ): IntArray = RustMediaEngine.evaluateImageLoaderConfigKotlin(animatorDurationScale, isLowRam, verboseLogging)
    fun shouldSpoofChromiumPackageName(classNames: List<String>, methodNames: List<String>): Boolean = RustMediaEngine.shouldSpoofChromiumPackageName(classNames, methodNames)
    @VisibleForTesting
    internal fun shouldSpoofChromiumPackageNameKotlin(
        classNames: List<String>,
        methodNames: List<String>,
    ): Boolean = RustMediaEngine.shouldSpoofChromiumPackageNameKotlin(classNames, methodNames)
    fun evaluateLifecycleSyncTrigger(
        isResume: Boolean,
        syncEnabled: Boolean,
        syncOnAppResume: Boolean,
        syncOnAppStart: Boolean,
    ): Boolean = RustSyncEngine.evaluateLifecycleSyncTrigger(isResume, syncEnabled, syncOnAppResume, syncOnAppStart)
    @VisibleForTesting
    internal fun evaluateLifecycleSyncTriggerKotlin(
        isResume: Boolean,
        syncEnabled: Boolean,
        syncOnAppResume: Boolean,
        syncOnAppStart: Boolean,
    ): Boolean = RustSyncEngine.evaluateLifecycleSyncTriggerKotlin(isResume, syncEnabled, syncOnAppResume, syncOnAppStart)
    fun evaluateSplashKeepOnScreen(elapsedMs: Long, ready: Boolean): Boolean = RustLibraryEngine.evaluateSplashKeepOnScreen(elapsedMs, ready)
    @VisibleForTesting
    internal fun evaluateSplashKeepOnScreenKotlin(elapsedMs: Long, ready: Boolean): Boolean = RustLibraryEngine.evaluateSplashKeepOnScreenKotlin(elapsedMs, ready)
    fun shouldShowChangelog(didMigration: Boolean, isDebug: Boolean): Boolean = RustLibraryEngine.shouldShowChangelog(didMigration, isDebug)
    fun buildValidFilename(
        origName: String,
        maxBytes: Int = 240,
        disallowNonAscii: Boolean = false,
    ): String = RustLibraryEngine.buildValidFilename(origName, maxBytes, disallowNonAscii)
    fun getMediaItemDirName(
        itemName: String,
        scanlator: String?,
        itemUrl: String,
        isManga: Boolean,
        includeHash: Boolean,
        disallowNonAscii: Boolean,
    ): String = RustMediaEngine.getMediaItemDirName(itemName, scanlator, itemUrl, isManga, includeHash, disallowNonAscii)
    fun getValidMediaDirNames(
        itemName: String,
        scanlator: String?,
        itemUrl: String,
        isManga: Boolean,
        includeHash: Boolean,
        disallowNonAscii: Boolean,
    ): List<String> = RustMediaEngine.getValidMediaDirNames(itemName, scanlator, itemUrl, isManga, includeHash, disallowNonAscii)
    @VisibleForTesting
    internal fun cleanDeepSearchTitleKotlin(title: String): String = RustLibraryEngine.cleanDeepSearchTitleKotlin(title)
    @VisibleForTesting
    internal fun buildDeepSearchQueriesKotlin(cleanedTitle: String): List<String> = RustLibraryEngine.buildDeepSearchQueriesKotlin(cleanedTitle)
    fun cleanDeepSearchTitle(title: String): String = RustLibraryEngine.cleanDeepSearchTitle(title)
    fun buildDeepSearchQueries(cleanedTitle: String): List<String> = RustLibraryEngine.buildDeepSearchQueries(cleanedTitle)
    fun batchCanonicalHashes(titles: List<String>): LongArray = RustLibraryEngine.batchCanonicalHashes(titles)
    fun filterHistoryIndices(headerEpochDays: LongArray, minEpochDay: Long): IntArray = RustLibraryEngine.filterHistoryIndices(headerEpochDays, minEpochDay)
    @VisibleForTesting
    internal fun buildValidFilenameKotlin(
        origName: String,
        maxBytes: Int = 240,
        disallowNonAscii: Boolean = false,
    ): String = RustLibraryEngine.buildValidFilenameKotlin(origName, maxBytes, disallowNonAscii)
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
    ): MainIntentResolution = RustMediaEngine.resolveMainIntent(
        action, mimeType, dataScheme, dataHost, dataUri, hasVideoExt,
        shortcutKind, hasMangaExtra, hasAnimeExtra, searchQuery, searchFilter, searchType,
    )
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
    ): Array<String> = RustLibraryEngine.resolveMainIntentKotlin(action, mimeType, dataScheme, dataHost, dataUri, hasVideoExt, shortcutKind, hasMangaExtra, hasAnimeExtra, searchQuery, searchFilter, searchType)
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
    ): Boolean = RustLibraryEngine.matchesExtensionQuery(query, names, urls, ids, minFuzzyScore)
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
    ): List<T> = RustLibraryEngine.filterAndRankByRelevance(query, items, minScore, titleSelector, exactMatchPredicate, exactTitlePredicate, negativeExclusionPredicate)
    @Keep
    @JvmStatic
    /** Canonicalizes persisted local playlist records in Rust (limits, malformed rows, duplicates). */
    fun normalizeLocalMediaPlaylists(encoded: String): String = RustPlayerEngine.normalizeLocalMediaPlaylists(encoded)
    /** Sanitizes and bounds local playlist names in Rust. */
    fun normalizeLocalMediaPlaylistName(name: String): String = RustPlayerEngine.normalizeLocalMediaPlaylistName(name)
    /** Builds a stable, de-duplicated local playback queue in Rust. */
    fun orderLocalMediaPlaylistUris(uris: List<String>): List<String> = RustPlayerEngine.orderLocalMediaPlaylistUris(uris)
    /** Rust-backed queue editing operations. */
    fun removeLocalMediaQueueItem(uris: List<String>, index: Int): List<String> = RustMediaEngine.removeLocalMediaQueueItem(uris, index)
    fun moveLocalMediaQueueItem(uris: List<String>, from: Int, to: Int): List<String> = RustMediaEngine.moveLocalMediaQueueItem(uris, from, to)
    fun parseEpubMetadata(packageDocumentXml: String): String? = RustLibraryEngine.parseEpubMetadata(packageDocumentXml)
    fun classifyLocalFormat(isDirectory: Boolean, extension: String?, magicPrefix: ByteArray?): Int = RustLibraryEngine.classifyLocalFormat(isDirectory, extension, magicPrefix)
    @VisibleForTesting
    internal fun fastHash64Kotlin(input: String): Long = RustMediaEngine.fastHash64Kotlin(input)
    @VisibleForTesting
    internal fun canonicalTitleKotlin(raw: String): String = RustLibraryEngine.canonicalTitleKotlin(raw)
    @VisibleForTesting
    internal fun fuzzyScoreKotlin(query: String, candidate: String): Float = RustLibraryEngine.fuzzyScoreKotlin(query, candidate)
    @VisibleForTesting
    internal fun rankIndicesKotlin(
        query: String,
        candidates: List<String>,
        minScore: Float = 0f,
    ): IntArray = RustLibraryEngine.rankIndicesKotlin(query, candidates, minScore)
    @VisibleForTesting
    internal fun extractMediaNumberKotlin(raw: String): Float = RustMediaEngine.extractMediaNumberKotlin(raw)
    @VisibleForTesting
    internal fun naturalSortIndicesKotlin(items: List<String>): IntArray = RustLibraryEngine.naturalSortIndicesKotlin(items)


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


    data class AspectOverrideResult(
        val videoAspectOverride: Double,
        val panscan: Double,
    )


}
